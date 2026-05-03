
package com.bigleagues.stream.ui;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.TextView;
import androidx.annotation.OptIn;
import com.bigleagues.base.BaseAuthenticatedActivity;
import androidx.media3.common.C;
import androidx.media3.common.MediaItem;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.datasource.BaseDataSource;
import androidx.media3.datasource.DataSource;
import androidx.media3.datasource.DataSpec;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.source.ProgressiveMediaSource;
import androidx.media3.ui.PlayerView;

import com.bigleagues.R;
import com.bigleagues.data.ApiEndpoints;

import java.io.IOException;
import java.io.PipedInputStream;
import java.io.PipedOutputStream;
import java.util.LinkedList;
import java.util.concurrent.TimeUnit;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.WebSocket;
import okhttp3.WebSocketListener;
import okio.ByteString;

public class ViewStreamActivity extends BaseAuthenticatedActivity {
    public static final String EXTRA_LEAGUE_ID = "LEAGUE_ID";
    public static final String EXTRA_STREAM_ID = "STREAM_ID";

    private PlayerView playerView;
    private ExoPlayer player;
    private WebSocket webSocket;
    private OkHttpClient client;
    private PipedOutputStream pipedOutputStream;
    private final LinkedList<byte[]> pendingChunks = new LinkedList<>();
    private boolean pipeReady = false;
    private long leagueId = -1;
    private long streamId = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_view_stream);

        leagueId = getIntent().getLongExtra(EXTRA_LEAGUE_ID, -1);
        streamId = getIntent().getLongExtra(EXTRA_STREAM_ID, -1);
        if (leagueId <= 0 || streamId <= 0) {
            ((TextView) findViewById(R.id.statusText)).setText("Missing league/stream context");
            findViewById(R.id.overlayLayout).setVisibility(View.VISIBLE);
            return;
        }

        playerView = findViewById(R.id.playerView);

        findViewById(R.id.connectButton).setOnClickListener(v -> {
            ((TextView) findViewById(R.id.statusText)).setText("Connecting...");
            connectToStream();
        });
    }

    // ─── WebSocket ───────────────────────────────────────────────────────────────

    private void connectToStream() {
        client = new OkHttpClient.Builder()
                .readTimeout(0, TimeUnit.MILLISECONDS)
                .build();

        Request request = new Request.Builder()
                .url(ApiEndpoints.getStreamingUrl(leagueId, streamId))
                .build();

        webSocket = client.newWebSocket(request, new WebSocketListener() {

            @Override
            public void onOpen(WebSocket ws, Response response) {
                Log.d("WS View", "Connected to stream");
                runOnUiThread(() -> {
                    findViewById(R.id.statusText).setVisibility(View.GONE);
                    findViewById(R.id.overlayLayout).setVisibility(View.GONE);
                    initPlayer();
                });
            }

            @Override
            public void onMessage(WebSocket ws, ByteString bytes) {
                synchronized (pendingChunks) {
                    if (pipeReady && pipedOutputStream != null) {
                        writeToStream(bytes.toByteArray());
                    } else {
                        Log.d("WS View", "Pipe not ready, queuing chunk: " + bytes.size() + " bytes");
                        pendingChunks.add(bytes.toByteArray());
                    }
                }
            }

            @Override
            public void onFailure(WebSocket ws, Throwable t, Response response) {
                Log.e("WS View", "Stream error: " + (t != null ? t.getMessage() : "null"));
                runOnUiThread(() -> {
                    ((TextView) findViewById(R.id.statusText)).setText("Connection failed. Tap to retry.");
                    findViewById(R.id.statusText).setVisibility(View.VISIBLE);
                    findViewById(R.id.overlayLayout).setVisibility(View.VISIBLE);
                });
            }

            @Override
            public void onClosing(WebSocket ws, int code, String reason) {
                ws.close(1000, null);
                Log.d("WS View", "Stream closing: " + reason);
                runOnUiThread(() ->
                        ((TextView) findViewById(R.id.statusText)).setText("Stream ended")
                );
            }
        });
    }

    // ─── Pipe ────────────────────────────────────────────────────────────────────

    private void writeToStream(byte[] data) {
        try {
            pipedOutputStream.write(data);
            pipedOutputStream.flush();
        } catch (IOException e) {
            Log.e("WS View", "Failed to write bytes to pipe: " + e.getMessage());
        }
    }

    // ─── Player ──────────────────────────────────────────────────────────────────

    @OptIn(markerClass = UnstableApi.class)
    private void initPlayer() {
        try {
            pipedOutputStream = new PipedOutputStream();
            StreamDataSource dataSource = new StreamDataSource(pipedOutputStream);

            DataSource.Factory dataSourceFactory = () -> dataSource;
            ProgressiveMediaSource mediaSource = new ProgressiveMediaSource.Factory(dataSourceFactory)
                    .createMediaSource(MediaItem.fromUri(Uri.parse("stream://live")));

            player = new ExoPlayer.Builder(this).build();
            playerView.setPlayer(player);
            player.setMediaSource(mediaSource);
            player.prepare();
            player.play();

            // NOTE: pipeReady is NO longer set here — it moves to StreamDataSource.open()

        } catch (Exception e) {
            Log.e("WS View", "Failed to init player: " + e.getMessage());
        }
    }

    // ─── Lifecycle ───────────────────────────────────────────────────────────────

    @Override
    protected void onPause() {
        super.onPause();
        if (player != null) player.pause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (player != null) player.play();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (webSocket != null) webSocket.close(1000, "Activity destroyed");
        if (client != null) client.dispatcher().executorService().shutdown();
        if (player != null) {
            player.release();
            player = null;
        }
        synchronized (pendingChunks) {
            pipeReady = false;
            pendingChunks.clear();
        }
        try {
            if (pipedOutputStream != null) pipedOutputStream.close();
        } catch (IOException e) {
            Log.e("Viewer", "Error closing pipe: " + e.getMessage());
        }
    }

    // ─── StreamDataSource ────────────────────────────────────────────────────────

    @UnstableApi
    public class StreamDataSource extends BaseDataSource {

        private PipedInputStream inputStream;
        private final PipedOutputStream outputStream;

        public StreamDataSource(PipedOutputStream outputStream) {
            super(false);
            this.outputStream = outputStream;
        }

        @Override
        public long open(DataSpec dataSpec) throws IOException {
            // Connect the pipe — this must happen before any writes
            inputStream = new PipedInputStream(outputStream, 1024 * 1024);

            // Now the pipe is truly connected, safe to write
            synchronized (pendingChunks) {
                pipeReady = true;
                Log.d("WS View", "Pipe connected, draining " + pendingChunks.size() + " queued chunks");
                for (byte[] chunk : pendingChunks) {
                    writeToStream(chunk);
                }
                pendingChunks.clear();
            }

            return C.LENGTH_UNSET;
        }

        @Override
        public int read(byte[] buffer, int offset, int length) throws IOException {
            if (inputStream == null) return C.RESULT_END_OF_INPUT;
            int bytesRead = inputStream.read(buffer, offset, length);
            return bytesRead == -1 ? C.RESULT_END_OF_INPUT : bytesRead;
        }

        @Override
        public Uri getUri() {
            return Uri.parse("stream://live");
        }

        @Override
        public void close() throws IOException {
            if (inputStream != null) inputStream.close();
        }
    }
}

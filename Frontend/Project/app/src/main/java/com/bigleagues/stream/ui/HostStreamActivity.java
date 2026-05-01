package com.bigleagues.stream.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ImageFormat;
import android.graphics.Rect;
import android.graphics.YuvImage;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.util.Size;
import android.view.Surface;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import com.bigleagues.base.BaseAuthenticatedActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.core.SurfaceRequest;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;

import com.bigleagues.HomeActivity;
import com.bigleagues.R;
import com.bigleagues.data.ApiEndpoints;
import com.bigleagues.game.ui.CreateGameActivity;
import com.bigleagues.game.ui.GamesActivity;
import com.bigleagues.stream.model.StreamingEncoder;
import com.google.common.util.concurrent.ListenableFuture;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.WebSocket;
import okhttp3.WebSocketListener;
import okio.ByteString;

public class HostStreamActivity extends BaseAuthenticatedActivity {
    public static final String EXTRA_LEAGUE_ID = "LEAGUE_ID";
    public static final String EXTRA_STREAM_ID = "STREAM_ID";

    private PreviewView previewView;
    private Button recordButton, backButton;
    private StreamingEncoder streamingEncoder;
    private ProcessCameraProvider cameraProvider;
    private WebSocket webSocket;
    private OkHttpClient client;
    private boolean isStreaming = false;
    private long leagueId = -1;
    private long streamId = -1;

    private ActivityResultLauncher<String[]> requestPermissionsLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_host_stream);

        leagueId = getIntent().getLongExtra(EXTRA_LEAGUE_ID, -1);
        streamId = getIntent().getLongExtra(EXTRA_STREAM_ID, -1);
        if (leagueId <= 0 || streamId <= 0) {
            Toast.makeText(this, "Missing league/stream context", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        previewView = findViewById(R.id.previewView);
        recordButton = findViewById(R.id.recordButton);
        backButton = findViewById(R.id.startStreamBackButton);

        // Register permission launcher
        requestPermissionsLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestMultiplePermissions(),
                permissions -> {
                    boolean cameraGranted = Boolean.TRUE.equals(permissions.get(Manifest.permission.CAMERA));
                    boolean audioGranted = Boolean.TRUE.equals(permissions.get(Manifest.permission.RECORD_AUDIO));

                    if (cameraGranted && audioGranted) {
                        initEncoder();
                        connectWebSocket();
                        startCamera();
                    } else {
                        Toast.makeText(this, "Camera and audio permissions are required", Toast.LENGTH_LONG).show();
                    }
                }
        );

        backButton.setOnClickListener(v -> {
            startActivity(new Intent(HostStreamActivity.this, HomeActivity.class));
        });

        recordButton.setOnClickListener(v -> {
            if (isStreaming) {
                stopStreaming();
            } else {
                startStreaming();
            }
        });

        checkPermissions();
    }

    // ─── Permissions ────────────────────────────────────────────────────────────

    private void checkPermissions() {
        boolean cameraGranted = ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED;
        boolean audioGranted = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED;

        if (cameraGranted && audioGranted) {
            initEncoder();
            connectWebSocket();
            startCamera();
        } else {
            requestPermissionsLauncher.launch(new String[]{
                    Manifest.permission.CAMERA,
                    Manifest.permission.RECORD_AUDIO
            });
        }
    }

    // ─── Encoder ────────────────────────────────────────────────────────────────

    private void initEncoder() {
        streamingEncoder = new StreamingEncoder(this, chunk -> {
            Log.d("WS", "onChunkReady fired, isStreaming=" + isStreaming + " webSocket=" + (webSocket != null));
            Log.d("WS", "Chunk size: " + chunk.length + " bytes (" + (chunk.length / 1024) + " KB)");
            if (webSocket != null && isStreaming) {
                boolean sent = webSocket.send(ByteString.of(chunk));
                Log.d("Camera", "Sent fMP4 chunk: " + chunk.length + " bytes, success=" + sent);
            }
        });

        try {
            streamingEncoder.prepare();
        } catch (IOException e) {
            Log.e("Camera", "Failed to prepare encoder: " + e.getMessage());
        }
    }

    // ─── WebSocket ───────────────────────────────────────────────────────────────

    private void connectWebSocket() {
        client = new OkHttpClient.Builder()
                .readTimeout(0, TimeUnit.MILLISECONDS)
                .build();

        Request request = new Request.Builder()
                .url(ApiEndpoints.getStreamingUrl(leagueId, streamId))
                .build();

        webSocket = client.newWebSocket(request, new WebSocketListener() {
            @Override
            public void onOpen(WebSocket ws, Response response) {
                Log.d("WS", "WebSocket connected");
                runOnUiThread(() ->
                        recordButton.setEnabled(true)
                );
            }

            @Override
            public void onFailure(WebSocket ws, Throwable t, Response response) {
                Log.e("WS", "WebSocket error: " + (t != null ? t.getMessage() : "null"));
                Log.e("WS", "Response: " + (response != null ? response.code() : "null")); // add this
                webSocket = null;
                runOnUiThread(() -> {
                    recordButton.setEnabled(false);
                    Toast.makeText(HostStreamActivity.this, "Connection failed", Toast.LENGTH_SHORT).show();
                });
                // Reconnect after 2 seconds
                new Handler(Looper.getMainLooper()).postDelayed(() -> {
                    Log.d("WS", "Attempting reconnect...");
                    connectWebSocket();
                }, 2000);
            }

            @Override
            public void onClosing(WebSocket ws, int code, String reason) {
                ws.close(1000, null);
                webSocket = null;
                Log.d("WS", "WebSocket closing: " + reason);
            }
        });
    }

    // ─── Camera ──────────────────────────────────────────────────────────────────

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> future = ProcessCameraProvider.getInstance(this);

        future.addListener(() -> {
            try {
                cameraProvider = future.get();

                // Single Preview use case for the screen
                Preview preview = new Preview.Builder().build();
                preview.setSurfaceProvider(previewView.getSurfaceProvider());

                // ImageAnalysis feeds frames to the encoder
                ImageAnalysis imageAnalysis = new ImageAnalysis.Builder()
                        .setTargetResolution(new Size(640, 480))
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build();

                imageAnalysis.setAnalyzer(
                        Executors.newSingleThreadExecutor(),
                        image -> {
                            if (isStreaming) {
                                writeFrameToEncoderSurface(image);
                                streamingEncoder.drainEncoder();
                            }
                            image.close();
                        }
                );

                // Only bind ONE preview + imageAnalysis
                cameraProvider.unbindAll();
                cameraProvider.bindToLifecycle(
                        this,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        imageAnalysis
                );

            } catch (Exception e) {
                Log.e("Camera", "Failed to start camera: " + e.getMessage());
            }
        }, ContextCompat.getMainExecutor(this));
    }

    private void writeFrameToEncoderSurface(ImageProxy image) {
        Surface encoderSurface = streamingEncoder.getInputSurface();
        if (encoderSurface == null) return;

        // Get the YUV planes from the image
        ImageProxy.PlaneProxy[] planes = image.getPlanes();
        ByteBuffer yBuffer = planes[0].getBuffer();
        ByteBuffer uBuffer = planes[1].getBuffer();
        ByteBuffer vBuffer = planes[2].getBuffer();

        int ySize = yBuffer.remaining();
        int uSize = uBuffer.remaining();
        int vSize = vBuffer.remaining();

        byte[] nv21 = new byte[ySize + uSize + vSize];
        yBuffer.get(nv21, 0, ySize);
        vBuffer.get(nv21, ySize, vSize);
        uBuffer.get(nv21, ySize + vSize, uSize);

        // Convert NV21 to a Bitmap, then draw onto the encoder surface
        YuvImage yuvImage = new YuvImage(nv21, ImageFormat.NV21, image.getWidth(), image.getHeight(), null);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        yuvImage.compressToJpeg(new Rect(0, 0, image.getWidth(), image.getHeight()), 90, out);
        byte[] jpegBytes = out.toByteArray();
        Bitmap bitmap = BitmapFactory.decodeByteArray(jpegBytes, 0, jpegBytes.length);

        // Draw bitmap onto encoder surface
        Canvas canvas = encoderSurface.lockCanvas(null);
        if (canvas != null) {
            Log.d("Encoder", "Frame drawn to surface");

            canvas.drawBitmap(bitmap, 0, 0, null);
            encoderSurface.unlockCanvasAndPost(canvas);
        } else {Log.e("Encoder", "lockCanvas returned null");}

        bitmap.recycle();
    }

    // ─── Streaming Controls ──────────────────────────────────────────────────────

    private void startStreaming() {
        if (webSocket == null) {
            Toast.makeText(this, "Not connected to server", Toast.LENGTH_SHORT).show();
            return;
        }
        isStreaming = true;
        recordButton.setText("Stop Streaming");
        Log.d("Camera", "Streaming started");
    }

    private void stopStreaming() {
        isStreaming = false;
        recordButton.setText("Start Streaming");
        Log.d("Camera", "Streaming stopped");
    }

    // ─── Lifecycle ───────────────────────────────────────────────────────────────

    @Override
    protected void onPause() {
        super.onPause();
        if (isStreaming) stopStreaming();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (streamingEncoder != null) streamingEncoder.release();
        if (webSocket != null) webSocket.close(1000, "Activity destroyed");
        if (client != null) client.dispatcher().executorService().shutdown();
        if (cameraProvider != null) cameraProvider.unbindAll();
    }
}


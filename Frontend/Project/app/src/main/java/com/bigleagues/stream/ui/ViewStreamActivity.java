package com.bigleagues.stream.ui;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.android.volley.AuthFailureError;
import com.android.volley.toolbox.JsonObjectRequest;
import com.bigleagues.R;
import com.bigleagues.data.ApiEndpoints;
import com.bigleagues.data.SessionManager;
import com.bigleagues.data.VolleySingleton;

import org.json.JSONException;
import org.json.JSONObject;

import org.webrtc.AudioTrack;
import org.webrtc.DataChannel;
import org.webrtc.DefaultVideoDecoderFactory;
import org.webrtc.DefaultVideoEncoderFactory;
import org.webrtc.EglBase;
import org.webrtc.IceCandidate;
import org.webrtc.MediaConstraints;
import org.webrtc.MediaStream;
import org.webrtc.PeerConnection;
import org.webrtc.PeerConnectionFactory;
import org.webrtc.RtpTransceiver;
import org.webrtc.SdpObserver;
import org.webrtc.SessionDescription;
import org.webrtc.SurfaceViewRenderer;
import org.webrtc.VideoTrack;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.WebSocket;
import okhttp3.WebSocketListener;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

public class ViewStreamActivity extends AppCompatActivity {

    public static final String EXTRA_LEAGUE_ID = "LEAGUE_ID";
    public static final String EXTRA_STREAM_ID = "STREAM_ID";

    // ─── Views ───────────────────────────────────────────────────────────────────
    private SurfaceViewRenderer remoteRenderer;
    private TextView statusText;
    private View overlayLayout;

    // ─── WebRTC ──────────────────────────────────────────────────────────────────
    private EglBase eglBase;
    private PeerConnectionFactory peerConnectionFactory;
    private PeerConnection peerConnection;

    // ─── Signaling ───────────────────────────────────────────────────────────────
    private WebSocket signalingSocket;
    private OkHttpClient client;

    // ─── State ───────────────────────────────────────────────────────────────────
    private long leagueId = -1;
    private String signalingToken = null;
    private String streamId = null;
    private SessionManager sessionManager;
    private boolean isWebRtcInitialized = false;
    private boolean hasConnectStarted = false;
    private int connectTapCount = 0;
    private static final String DEBUG_LOG_PATH = "C:\\Users\\Mason\\Desktop\\coms309\\2_sc_7\\Frontend\\Project\\debug-092281.log";
    private static final String DEBUG_SESSION_ID = "092281";
    private static final String DEBUG_RUN_ID = "viewstream-pre-fix-1";

    // ─── Lifecycle ───────────────────────────────────────────────────────────────

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_view_stream);

        leagueId = getIntent().getLongExtra(EXTRA_LEAGUE_ID, -1);

        streamId = getIntent().getStringExtra(EXTRA_STREAM_ID);
        if (streamId != null) {
            streamId = streamId.trim();
        }
        sessionManager = new SessionManager(this);

        remoteRenderer = findViewById(R.id.remoteRenderer);
        statusText      = findViewById(R.id.statusText);
        overlayLayout   = findViewById(R.id.overlayLayout);

        if (leagueId <= 0) {
            statusText.setText("Missing league context");
            overlayLayout.setVisibility(View.VISIBLE);
            return;
        }

        if (streamId == null || streamId.isEmpty()) {
            statusText.setText("Missing stream id");
            overlayLayout.setVisibility(View.VISIBLE);
            return;
        }

        findViewById(R.id.connectButton).setOnClickListener(v -> {
            if (hasConnectStarted) {
                return;
            }
            hasConnectStarted = true;
            connectTapCount++;
            // #region agent log
            debugLog("H1", "ViewStreamActivity:onConnectTap", "Connect tapped", connectTapCount, streamId, signalingToken, eglBase != null, peerConnection != null);
            // #endregion
            statusText.setText("Connecting...");
            initWebRTC();
            connectSignaling();
        });
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Video keeps rendering in background — pause audio only if needed
    }

    @Override
    protected void onDestroy() {
        // #region agent log
        debugLog("H5", "ViewStreamActivity:onDestroy", "onDestroy invoked", connectTapCount, streamId, signalingToken, signalingSocket != null, client != null);
        // #endregion
        super.onDestroy();
        releaseResources();
    }

    // ─── WebRTC Init ─────────────────────────────────────────────────────────────

    private void initWebRTC() {
        if (isWebRtcInitialized) {
            Log.w("WebRTC", "initWebRTC skipped: renderer already initialized");
            return;
        }

        // #region agent log
        debugLog("H2", "ViewStreamActivity:initWebRTC:entry", "Entering initWebRTC", connectTapCount, streamId, signalingToken, eglBase != null, peerConnectionFactory != null);
        // #endregion
        try {
            // 1. EGL context for the renderer
            eglBase = EglBase.create();
            // #region agent log
            debugLog("H3", "ViewStreamActivity:initWebRTC:beforeRendererInit", "About to init remoteRenderer", connectTapCount, streamId, signalingToken, true, remoteRenderer != null);
            // #endregion
            remoteRenderer.init(eglBase.getEglBaseContext(), null);
            remoteRenderer.setMirror(false); // remote feed — no mirror
            isWebRtcInitialized = true;

            // 2. Initialize the WebRTC engine
            PeerConnectionFactory.initialize(
                    PeerConnectionFactory.InitializationOptions.builder(getApplicationContext())
                            .setEnableInternalTracer(true)
                            .createInitializationOptions()
            );

            // 3. Build factory — viewer only decodes, but factory still needs encoder for SDP negotiation
            peerConnectionFactory = PeerConnectionFactory.builder()
                    .setVideoEncoderFactory(new DefaultVideoEncoderFactory(eglBase.getEglBaseContext(), true, true))
                    .setVideoDecoderFactory(new DefaultVideoDecoderFactory(eglBase.getEglBaseContext()))
                    .createPeerConnectionFactory();

            // 4. Create peer connection — no local tracks added, viewer only receives
            createPeerConnection();
            // #region agent log
            debugLog("H4", "ViewStreamActivity:initWebRTC:exit", "initWebRTC completed", connectTapCount, streamId, signalingToken, peerConnectionFactory != null, peerConnection != null);
            // #endregion
        } catch (RuntimeException e) {
            hasConnectStarted = false;
            isWebRtcInitialized = false;
            throw e;
        }
    }

    private void createPeerConnection() {
        PeerConnection.RTCConfiguration rtcConfig = new PeerConnection.RTCConfiguration(
                Collections.singletonList(
                        PeerConnection.IceServer.builder("stun:stun.l.google.com:19302")
                                .createIceServer()
                )
        );
        rtcConfig.sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN;

        peerConnection = peerConnectionFactory.createPeerConnection(rtcConfig, new PeerConnection.Observer() {

            @Override
            public void onTrack(RtpTransceiver transceiver) {
                // This is where the host's media arrives — render it
                if (transceiver.getReceiver().track() instanceof VideoTrack) {
                    VideoTrack remoteVideo = (VideoTrack) transceiver.getReceiver().track();
                    runOnUiThread(() -> remoteVideo.addSink(remoteRenderer));
                }
            }

            @Override
            public void onIceCandidate(IceCandidate candidate) {
                // Send our ICE candidate back to the host via signaling
                sendSignalingMessage("ice_candidate", iceToJson(candidate));
            }

            @Override
            public void onConnectionChange(PeerConnection.PeerConnectionState newState) {
                Log.d("WebRTC", "Connection state: " + newState);
                runOnUiThread(() -> {
                    switch (newState) {
                        case CONNECTED:
                            // Hide the overlay once media is flowing
                            overlayLayout.setVisibility(View.GONE);
                            break;
                        case FAILED:
                            statusText.setText("Connection failed. Tap to retry.");
                            overlayLayout.setVisibility(View.VISIBLE);
                            break;
                        case DISCONNECTED:
                            statusText.setText("Stream ended.");
                            overlayLayout.setVisibility(View.VISIBLE);
                            break;
                    }
                });
            }

            @Override public void onSignalingChange(PeerConnection.SignalingState s) {}
            @Override public void onIceConnectionChange(PeerConnection.IceConnectionState s) {}
            @Override public void onIceConnectionReceivingChange(boolean b) {}
            @Override public void onIceGatheringChange(PeerConnection.IceGatheringState s) {}
            @Override public void onIceCandidatesRemoved(IceCandidate[] c) {}
            @Override public void onAddStream(MediaStream s) {}
            @Override public void onRemoveStream(MediaStream s) {}
            @Override public void onDataChannel(DataChannel d) {}
            @Override public void onRenegotiationNeeded() {}
        });
    }

    // ─── Signaling ───────────────────────────────────────────────────────────────

    private void connectSignaling() {
        client = new OkHttpClient.Builder()
                .readTimeout(0, TimeUnit.MILLISECONDS)
                .build();

        JsonObjectRequest req = new JsonObjectRequest(
                com.android.volley.Request.Method.POST,
                ApiEndpoints.getViewingTokenUrl(leagueId, streamId),
                null,
                response -> {
                    String token = response.optString("signalingToken", "");
                    if (token.isEmpty()) {
                        token = response.optString("token", "");
                    }

                    if (token.isEmpty()) {
                        Log.e("Signaling", "Missing signaling token in response: " + response);
                        runOnUiThread(() -> {
                            statusText.setText("Failed to fetch stream token. Retrying...");
                            overlayLayout.setVisibility(View.VISIBLE);
                        });
                        new Handler(Looper.getMainLooper()).postDelayed(this::connectSignaling, 2000);
                        return;
                    }

                    signalingToken = token;
                    initWebSocket();
                },
                error -> {
                    Log.e("Signaling", "Token request failed: " + error);
                    runOnUiThread(() -> {
                        statusText.setText("Connection failed. Tap to retry.");
                        overlayLayout.setVisibility(View.VISIBLE);
                    });
                    new Handler(Looper.getMainLooper()).postDelayed(this::connectSignaling, 2000);
                }
        ) {
            @Override
            public Map<String, String> getHeaders() throws AuthFailureError {
                Map<String, String> headers = new HashMap<>();
                headers.put("Authorization", "Bearer " + sessionManager.getAccessToken());
                headers.put("Content-Type", "application/json");
                return headers;
            }
        };

        VolleySingleton.getInstance(this).addToRequestQueue(req);
    }

    private void initWebSocket() {
        if (streamId == null || streamId.isEmpty() || signalingToken == null || signalingToken.isEmpty()) {
            return;
        }

        Request request = new Request.Builder()
                .url(ApiEndpoints.getStreamingUrl(leagueId, streamId, signalingToken))
                .build();

        signalingSocket = client.newWebSocket(request, new WebSocketListener() {

            @Override
            public void onOpen(WebSocket ws, Response response) {
                Log.d("Signaling", "Connected to signaling server");
                // Let the server know we are a viewer joining this stream
                sendSignalingMessage("join", "{}");
            }

            @Override
            public void onMessage(WebSocket ws, String text) {
                handleSignalingMessage(text);
            }

            @Override
            public void onFailure(WebSocket ws, Throwable t, Response response) {
                Log.e("Signaling", "Error: " + (t != null ? t.getMessage() : "null"));
                runOnUiThread(() -> {
                    statusText.setText("Connection failed. Tap to retry.");
                    overlayLayout.setVisibility(View.VISIBLE);
                });

                // Re-fetch token before reconnect in case token expired.
                new Handler(Looper.getMainLooper()).postDelayed(
                        () -> connectSignaling(), 2000
                );
            }

            @Override
            public void onClosing(WebSocket ws, int code, String reason) {
                ws.close(1000, null);
                Log.d("Signaling", "Closing: " + reason);
                runOnUiThread(() -> statusText.setText("Stream ended."));
            }
        });
    }

    private void handleSignalingMessage(String json) {
        try {
            JSONObject msg = new JSONObject(json);
            String type = msg.getString("type");

            switch (type) {
                case "offer":
                    // Host sent us their SDP offer — set it as remote, then answer
                    SessionDescription offer = new SessionDescription(
                            SessionDescription.Type.OFFER,
                            msg.getString("sdp")
                    );
                    handleOffer(offer);
                    break;

                case "ice_candidate":
                    // Host sent an ICE candidate — add it to our connection
                    IceCandidate candidate = new IceCandidate(
                            msg.getString("sdpMid"),
                            msg.getInt("sdpMLineIndex"),
                            msg.getString("candidate")
                    );
                    peerConnection.addIceCandidate(candidate);
                    break;

                case "stream_ended":
                    runOnUiThread(() -> {
                        statusText.setText("Stream has ended.");
                        overlayLayout.setVisibility(View.VISIBLE);
                    });
                    break;
            }
        } catch (JSONException e) {
            Log.e("Signaling", "Failed to parse message: " + e.getMessage());
        }
    }

    private void handleOffer(SessionDescription offer) {
        // Step 1 — set the host's offer as our remote description
        peerConnection.setRemoteDescription(simpleSdpObserver("setRemoteDesc"), offer);

        // Step 2 — create our answer
        MediaConstraints constraints = new MediaConstraints();
        peerConnection.createAnswer(new SdpObserver() {
            @Override
            public void onCreateSuccess(SessionDescription sdp) {
                // Step 3 — set it locally
                peerConnection.setLocalDescription(simpleSdpObserver("setLocalDesc"), sdp);
                // Step 4 — send it back to the host
                sendSignalingMessage("answer", sdpToJson(sdp));
            }
            @Override public void onSetSuccess() {}
            @Override public void onCreateFailure(String s) { Log.e("WebRTC", "Answer failed: " + s); }
            @Override public void onSetFailure(String s)    { Log.e("WebRTC", "Set SDP failed: " + s); }
        }, constraints);
    }

    private void sendSignalingMessage(String type, String payload) {
        if (signalingSocket == null) return;
        try {
            JSONObject msg = new JSONObject();
            msg.put("type", type);
            msg.put("data", payload);
            signalingSocket.send(msg.toString());
        } catch (JSONException e) {
            Log.e("Signaling", "Failed to send: " + e.getMessage());
        }
    }

    // ─── Helpers ─────────────────────────────────────────────────────────────────

    private SdpObserver simpleSdpObserver(String tag) {
        return new SdpObserver() {
            @Override public void onCreateSuccess(SessionDescription s) {}
            @Override public void onSetSuccess() { Log.d("WebRTC", tag + " success"); }
            @Override public void onCreateFailure(String s) { Log.e("WebRTC", tag + " create fail: " + s); }
            @Override public void onSetFailure(String s)    { Log.e("WebRTC", tag + " set fail: " + s); }
        };
    }

    private String sdpToJson(SessionDescription sdp) {
        try {
            JSONObject obj = new JSONObject();
            obj.put("type", sdp.type.canonicalForm());
            obj.put("sdp", sdp.description);
            return obj.toString();
        } catch (JSONException e) { return "{}"; }
    }

    private String iceToJson(IceCandidate candidate) {
        try {
            JSONObject obj = new JSONObject();
            obj.put("sdpMid", candidate.sdpMid);
            obj.put("sdpMLineIndex", candidate.sdpMLineIndex);
            obj.put("candidate", candidate.sdp);
            return obj.toString();
        } catch (JSONException e) { return "{}"; }
    }

    // ─── Cleanup ─────────────────────────────────────────────────────────────────

    private void releaseResources() {
        // #region agent log
        debugLog("H5", "ViewStreamActivity:releaseResources", "releaseResources invoked", connectTapCount, streamId, signalingToken, peerConnection != null, eglBase != null);
        // #endregion
        if (peerConnection != null)        peerConnection.close();
        if (peerConnectionFactory != null) peerConnectionFactory.dispose();
        if (remoteRenderer != null)        remoteRenderer.release();
        if (eglBase != null)               eglBase.release();
        if (signalingSocket != null)       signalingSocket.close(1000, "Activity destroyed");
        if (client != null)                client.dispatcher().executorService().shutdown();
        isWebRtcInitialized = false;
        hasConnectStarted = false;
    }

    private void debugLog(
            String hypothesisId,
            String location,
            String message,
            int tapCount,
            String stream,
            String token,
            boolean flag1,
            boolean flag2
    ) {
        try {
            JSONObject data = new JSONObject();
            data.put("tapCount", tapCount);
            data.put("streamIdPresent", stream != null && !stream.isEmpty());
            data.put("tokenPresent", token != null && !token.isEmpty());
            data.put("flag1", flag1);
            data.put("flag2", flag2);

            JSONObject payload = new JSONObject();
            payload.put("sessionId", DEBUG_SESSION_ID);
            payload.put("runId", DEBUG_RUN_ID);
            payload.put("hypothesisId", hypothesisId);
            payload.put("location", location);
            payload.put("message", message);
            payload.put("data", data);
            payload.put("timestamp", System.currentTimeMillis());

            try (FileWriter fw = new FileWriter(new File(DEBUG_LOG_PATH), true)) {
                fw.write(payload.toString());
                fw.write("\n");
            }
        } catch (JSONException | IOException ignored) {
        }
    }
}
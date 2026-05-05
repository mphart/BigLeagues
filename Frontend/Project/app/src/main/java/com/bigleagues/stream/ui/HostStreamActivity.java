package com.bigleagues.stream.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.Button;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.android.volley.AuthFailureError;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.JsonObjectRequest;
import com.bigleagues.data.ApiEndpoints;
import com.bigleagues.R;
import com.bigleagues.data.SessionManager;
import com.bigleagues.data.VolleySingleton;
import com.bigleagues.game.ui.GameInfoActivity;
import com.bigleagues.game.ui.GamesActivity;

import org.json.JSONException;
import org.json.JSONObject;

import org.webrtc.AudioSource;
import org.webrtc.AudioTrack;
import org.webrtc.Camera2Enumerator;
import org.webrtc.CameraVideoCapturer;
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
import org.webrtc.SurfaceTextureHelper;
import org.webrtc.SurfaceViewRenderer;
import org.webrtc.VideoSource;
import org.webrtc.VideoTrack;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.WebSocket;
import okhttp3.WebSocketListener;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

public class HostStreamActivity extends AppCompatActivity {
    private SessionManager session;

    public static final String EXTRA_LEAGUE_ID = "LEAGUE_ID";
    public static final String EXTRA_GAME_ID = "GAME_ID";
    public static final String EXTRA_STREAM_ID = "STREAM_ID";

    // ─── Views ───────────────────────────────────────────────────────────────────
    private SurfaceViewRenderer localRenderer;
    private Button recordButton, backButton;

    // ─── WebRTC ──────────────────────────────────────────────────────────────────
    private EglBase eglBase;
    private PeerConnectionFactory peerConnectionFactory;
    private PeerConnection peerConnection;
    private VideoTrack localVideoTrack;
    private AudioTrack localAudioTrack;
    private CameraVideoCapturer videoCapturer;
    private SurfaceTextureHelper surfaceTextureHelper;

    // ─── Signaling ───────────────────────────────────────────────────────────────
    private WebSocket signalingSocket;
    private OkHttpClient client;

    // ─── State ───────────────────────────────────────────────────────────────────
    private boolean isStreaming = false;
    private boolean resourcesReleased = false;
    private long leagueId = 1;
    private long gameId = -1;
    private String streamId = null;
    private String signalingToken = null;
    private String localSessionId = null;
    private String viewerSessionId = null;

    private ActivityResultLauncher<String[]> requestPermissionsLauncher;

    // ─── Lifecycle ───────────────────────────────────────────────────────────────

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_host_stream);


        leagueId = getIntent().getLongExtra(EXTRA_LEAGUE_ID, 1);
        if (leagueId <= 0) {
            Toast.makeText(this, "Missing league context", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        gameId = getIntent().getLongExtra(EXTRA_GAME_ID, -1);

        this.session = new SessionManager(this);

        localRenderer = findViewById(R.id.localRenderer);
        recordButton = findViewById(R.id.recordButton);
        backButton = findViewById(R.id.startStreamBackButton);
        recordButton.setEnabled(false); // enabled once signaling connects

        requestPermissionsLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestMultiplePermissions(),
                permissions -> {
                    boolean cameraOk = Boolean.TRUE.equals(permissions.get(Manifest.permission.CAMERA));
                    boolean audioOk  = Boolean.TRUE.equals(permissions.get(Manifest.permission.RECORD_AUDIO));
                    if (cameraOk && audioOk) {
                        initWebRTC();
                        connectSignaling();
                    } else {
                        Toast.makeText(this, "Camera and audio permissions required", Toast.LENGTH_LONG).show();
                    }
                }
        );

        backButton.setOnClickListener(v -> {
            if (isStreaming) {
                stopStreaming();
            }
            releaseResources();
            Intent intent;
            if (gameId > 0) {
                intent = new Intent(this, GameInfoActivity.class);
                intent.putExtra("GAME_ID", gameId);
                intent.putExtra("LEAGUE_ID", leagueId);
            } else {
                intent = new Intent(this, GamesActivity.class);
                intent.putExtra("LEAGUE_ID", leagueId);
            }
            startActivity(intent);
            finish();
        });

        recordButton.setOnClickListener(v -> {
            if (isStreaming) stopStreaming();
            else             startStreaming();
        });

        checkPermissions();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (isStreaming) stopStreaming();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        releaseResources();
    }

    // ─── Permissions ─────────────────────────────────────────────────────────────

    private void checkPermissions() {
        boolean cameraOk = ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED;
        boolean audioOk  = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED;

        if (cameraOk && audioOk) {
            initWebRTC();
            connectSignaling();
        } else {
            requestPermissionsLauncher.launch(new String[]{
                    Manifest.permission.CAMERA,
                    Manifest.permission.RECORD_AUDIO
            });
        }
    }

    // ─── WebRTC Init ─────────────────────────────────────────────────────────────

    private void initWebRTC() {
        // 1. EGL context — shared between capturer, encoder, and renderer
        eglBase = EglBase.create();

        // 2. Init the local preview surface
        localRenderer.init(eglBase.getEglBaseContext(), null);
        localRenderer.setMirror(true);

        // 3. Initialize the WebRTC engine (call once per process)
        PeerConnectionFactory.initialize(
                PeerConnectionFactory.InitializationOptions.builder(getApplicationContext())
                        .setEnableInternalTracer(true)
                        .createInitializationOptions()
        );

        // 4. Build the factory with hardware encode/decode
        peerConnectionFactory = PeerConnectionFactory.builder()
                .setVideoEncoderFactory(new DefaultVideoEncoderFactory(eglBase.getEglBaseContext(), true, true))
                .setVideoDecoderFactory(new DefaultVideoDecoderFactory(eglBase.getEglBaseContext()))
                .createPeerConnectionFactory();

        // 5. Camera capturer — prefers front camera, falls back to any available
        videoCapturer = createCameraCapturer();
        surfaceTextureHelper = SurfaceTextureHelper.create("CaptureThread", eglBase.getEglBaseContext());

        VideoSource videoSource = peerConnectionFactory.createVideoSource(false);
        videoCapturer.initialize(surfaceTextureHelper, getApplicationContext(), videoSource.getCapturerObserver());
        videoCapturer.startCapture(1280, 720, 30);

        localVideoTrack = peerConnectionFactory.createVideoTrack("video0", videoSource);
        localVideoTrack.addSink(localRenderer); // show preview immediately

        AudioSource audioSource = peerConnectionFactory.createAudioSource(new MediaConstraints());
        localAudioTrack = peerConnectionFactory.createAudioTrack("audio0", audioSource);

        // 6. Create the peer connection (no remote peer yet — offer sent on startStreaming)
        createPeerConnection();
    }

    private CameraVideoCapturer createCameraCapturer() {
        Camera2Enumerator enumerator = new Camera2Enumerator(this);
        for (String name : enumerator.getDeviceNames()) {
            if (enumerator.isFrontFacing(name)) {
                return enumerator.createCapturer(name, null);
            }
        }
        // Fallback to any available camera
        return enumerator.createCapturer(enumerator.getDeviceNames()[0], null);
    }

    private void createPeerConnection() {
        List<PeerConnection.IceServer> iceServers = Collections.singletonList(
                PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer()
                // Add your TURN server here for production:
                // PeerConnection.IceServer.builder("turn:your.turn.server")
                //     .setUsername("user").setPassword("pass").createIceServer()
        );

        PeerConnection.RTCConfiguration rtcConfig = new PeerConnection.RTCConfiguration(iceServers);
        rtcConfig.sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN;

        peerConnection = peerConnectionFactory.createPeerConnection(rtcConfig, new PeerConnection.Observer() {
            @Override
            public void onIceCandidate(IceCandidate candidate) {
                // Forward ICE candidate to the server/viewer via signaling
                JSONObject payload = iceToJson(candidate);
                if (viewerSessionId != null && !viewerSessionId.isEmpty()) {
                    try {
                        payload.put("targetSessionId", viewerSessionId);
                    } catch (JSONException ignored) {
                    }
                }
                sendSignalingMessage("ice_candidate", payload);
            }

            @Override
            public void onConnectionChange(PeerConnection.PeerConnectionState newState) {
                Log.d("WebRTC", "Connection state: " + newState);
                if (newState == PeerConnection.PeerConnectionState.FAILED) {
                    runOnUiThread(() ->
                            Toast.makeText(HostStreamActivity.this, "Connection failed", Toast.LENGTH_SHORT).show()
                    );
                }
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
            @Override public void onTrack(RtpTransceiver t) {}
        });

        // Add local tracks to the connection so they're included in the SDP offer
        if (peerConnection != null) {
            peerConnection.addTrack(localVideoTrack);
            peerConnection.addTrack(localAudioTrack);
        }
    }

    // ─── Signaling ───────────────────────────────────────────────────────────────

    private void connectSignaling() {
        client = new OkHttpClient.Builder()
                .readTimeout(0, TimeUnit.MILLISECONDS)
                .build();

        JSONObject body = new JSONObject();
        try{
            body.put("gameId", gameId);
        } catch(JSONException e){
            Log.e("JSON Error", e.toString());
        }

        JsonObjectRequest req = new JsonObjectRequest(
                com.android.volley.Request.Method.POST,
                ApiEndpoints.getStreamingIdUrl(leagueId),
                body,
                new com.android.volley.Response.Listener<JSONObject>() {
                    @Override
                    public void onResponse(JSONObject response) {
                        try {
                            // 1. Extract nested data
                            JSONObject streamObject = response.getJSONObject("stream");

                            // 2. Assign to CLASS-LEVEL variables (remove the 'String' prefix)
                            streamId = streamObject.getString("id");
                            signalingToken = response.getString("signalingToken");

                            Log.d("Signaling", "Ready to connect. StreamID: " + streamId);

                            // 3. NOW initiate the WebSocket connection using the fresh credentials
                            initWebSocket();

                        } catch (JSONException e) {
                            Log.e("Signaling", "JSON Parsing error: " + e.getMessage());
                        }
                    }
                },
                error -> Log.e("Volley Error", error.toString())
        ) {
            @Override
            public Map<String, String> getHeaders() throws AuthFailureError {
                Map<String, String> headers = new HashMap<>();
                headers.put("Authorization", "Bearer " + session.getAccessToken());
                headers.put("Content-Type", "application/json");
                return headers;
            }
        };

        VolleySingleton.getInstance(this).addToRequestQueue(req);
    }

    // Move the WebSocket setup into its own method called from inside onResponse
    private void initWebSocket() {
        if (streamId == null || signalingToken == null) return;

        Request request = new Request.Builder()
                .url(ApiEndpoints.getStreamingUrl(leagueId, streamId, signalingToken))
                .build();

        signalingSocket = client.newWebSocket(request, new WebSocketListener() {
            @Override
            public void onOpen(WebSocket ws, Response response) {
                Log.d("Signaling", "WebSocket Connected");
                runOnUiThread(() -> recordButton.setEnabled(true));
            }

            @Override
            public void onMessage(WebSocket ws, String text) {
                handleSignalingMessage(text);
            }

            @Override
            public void onFailure(WebSocket ws, Throwable t, Response response) {
                Log.e("Signaling", "WebSocket Failure: " + (t != null ? t.getMessage() : "null"));
                // Optional: Retry connectSignaling() here after a delay
            }
        });
    }

    private void handleSignalingMessage(String json) {
        try {
            JSONObject msg = new JSONObject(json);
            String type = msg.getString("type");
            JSONObject payload = msg.optJSONObject("data");
            if (payload == null) {
                payload = msg.optJSONObject("payload");
            }
            if (payload == null) {
                payload = msg;
            }

            switch (type) {
                case "SYSTEM_WELCOME":
                    localSessionId = payload.optString("sessionId", null);
                    break;

                case "join":
                    viewerSessionId = payload.optString("senderSessionId", viewerSessionId);
                    if (isStreaming && viewerSessionId != null && !viewerSessionId.isEmpty()) {
                        createAndSendOffer(viewerSessionId);
                    }
                    break;

                case "answer":
                    // Viewer's answer to our offer — set as remote description
                    viewerSessionId = payload.optString("senderSessionId", viewerSessionId);
                    SessionDescription answer = new SessionDescription(
                            SessionDescription.Type.ANSWER,
                            payload.getString("sdp")
                    );
                    peerConnection.setRemoteDescription(simpleSdpObserver("setRemoteDesc"), answer);
                    break;

                case "ice_candidate":
                    // Viewer sent us their ICE candidate
                    viewerSessionId = payload.optString("senderSessionId", viewerSessionId);
                    IceCandidate candidate = new IceCandidate(
                            payload.getString("sdpMid"),
                            payload.getInt("sdpMLineIndex"),
                            payload.getString("candidate")
                    );
                    peerConnection.addIceCandidate(candidate);
                    break;
            }
        } catch (JSONException e) {
            Log.e("Signaling", "Failed to parse message: " + e.getMessage());
        }
    }

    private void sendSignalingMessage(String type, JSONObject payload) {
        if (signalingSocket == null) return;
        try {
            JSONObject msg = new JSONObject();
            msg.put("type", type);
            msg.put("data", payload);
            signalingSocket.send(msg.toString());
        } catch (JSONException e) {
            Log.e("Signaling", "Failed to send message: " + e.getMessage());
        }
    }

    // ─── Streaming Controls ──────────────────────────────────────────────────────

    private void startStreaming() {
        if (signalingSocket == null) {
            Toast.makeText(this, "Not connected to signaling server", Toast.LENGTH_SHORT).show();
            return;
        }

        createAndSendOffer(viewerSessionId);

        isStreaming = true;
        recordButton.setText("Stop Streaming");
    }

    private void stopStreaming() {
        isStreaming = false;
        recordButton.setText("Start Streaming");
        sendSignalingMessage("stop", new JSONObject());
    }

    private void createAndSendOffer(String targetSessionId) {
        // Create and send SDP offer — this kicks off (or refreshes) the WebRTC handshake.
        MediaConstraints constraints = new MediaConstraints();
        constraints.mandatory.add(new MediaConstraints.KeyValuePair("OfferToReceiveAudio", "false"));
        constraints.mandatory.add(new MediaConstraints.KeyValuePair("OfferToReceiveVideo", "false"));

        peerConnection.createOffer(new SdpObserver() {
            @Override
            public void onCreateSuccess(SessionDescription sdp) {
                peerConnection.setLocalDescription(simpleSdpObserver("setLocalDesc"), sdp);
                JSONObject payload = sdpToJson(sdp);
                if (targetSessionId != null && !targetSessionId.isEmpty()) {
                    try {
                        payload.put("targetSessionId", targetSessionId);
                    } catch (JSONException ignored) {
                    }
                }
                sendSignalingMessage("offer", payload);
            }
            @Override public void onSetSuccess() {}
            @Override public void onCreateFailure(String s) { Log.e("WebRTC", "Offer failed: " + s); }
            @Override public void onSetFailure(String s)    { Log.e("WebRTC", "Set SDP failed: " + s); }
        }, constraints);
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

    private JSONObject sdpToJson(SessionDescription sdp) {
        try {
            JSONObject obj = new JSONObject();
            obj.put("type", sdp.type.canonicalForm());
            obj.put("sdp", sdp.description);
            return obj;
        } catch (JSONException e) {
            return new JSONObject();
        }
    }

    private JSONObject iceToJson(IceCandidate candidate) {
        try {
            JSONObject obj = new JSONObject();
            obj.put("sdpMid", candidate.sdpMid);
            obj.put("sdpMLineIndex", candidate.sdpMLineIndex);
            obj.put("candidate", candidate.sdp);
            return obj;
        } catch (JSONException e) {
            return new JSONObject();
        }
    }

    // ─── Cleanup ─────────────────────────────────────────────────────────────────

    private void releaseResources() {
        if (resourcesReleased) {
            return;
        }
        resourcesReleased = true;

        if (videoCapturer != null) {
            try { videoCapturer.stopCapture(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            videoCapturer.dispose();
            videoCapturer = null;
        }
        if (surfaceTextureHelper != null) {
            surfaceTextureHelper.dispose();
            surfaceTextureHelper = null;
        }
        if (localVideoTrack != null) {
            localVideoTrack.dispose();
            localVideoTrack = null;
        }
        if (localAudioTrack != null) {
            localAudioTrack.dispose();
            localAudioTrack = null;
        }
        if (peerConnection != null) {
            peerConnection.close();
            peerConnection = null;
        }
        if (peerConnectionFactory != null) {
            peerConnectionFactory.dispose();
            peerConnectionFactory = null;
        }
        if (eglBase != null) {
            eglBase.release();
            eglBase = null;
        }
        if (localRenderer != null) {
            localRenderer.release();
        }
        if (signalingSocket != null) {
            signalingSocket.close(1000, "Activity destroyed");
            signalingSocket = null;
        }
        if (client != null) {
            client.dispatcher().executorService().shutdown();
            client = null;
        }

        // Disable internal WebRTC tracing so background trace logs stop after leaving this screen.
        try {
            PeerConnectionFactory.stopInternalTracingCapture();
            PeerConnectionFactory.shutdownInternalTracer();
        } catch (Throwable ignored) {
            // Tracing APIs may vary by WebRTC version.
        }
    }
}

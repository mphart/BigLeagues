package com.bigleagues.stream.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.util.Log;
import android.util.Size;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;

import com.bigleagues.HomeActivity;
import com.bigleagues.R;
import com.bigleagues.data.ApiEndpoints;
import com.bigleagues.game.ui.CreateGameActivity;
import com.bigleagues.game.ui.GamesActivity;
import com.google.common.util.concurrent.ListenableFuture;

import java.nio.ByteBuffer;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.WebSocket;
import okhttp3.WebSocketListener;
import okio.ByteString;

public class HostStreamActivity extends AppCompatActivity {

    private ActivityResultLauncher<String> requestPermissionLauncher;
    private ProcessCameraProvider cameraProvider;
    private PreviewView cameraView;
    private Button startRecordingButton, backButton;
    private boolean isStreaming = false;

    private WebSocket webSocket;
    private OkHttpClient client;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_host_stream);

        bindViews();

        connectWebSocket();

        requestPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                isGranted -> {
                    if (isGranted) {
                        startStream();
                    } else {
                        Toast.makeText(this, "Camera permission is required to stream", Toast.LENGTH_SHORT).show();
                    }
                }
        );
    }

    private void bindViews() {
        cameraView = findViewById(R.id.previewView); // uncommented
        startRecordingButton = findViewById(R.id.recordButton);
        backButton = findViewById(R.id.startStreamBackButton);

        startRecordingButton.setOnClickListener(v -> {
            if (!isStreaming) {
                checkAndRequestCameraPermission();
            } else {
                stopStream();
            }
        });
        backButton.setOnClickListener(v -> {
            startActivity(new Intent(HostStreamActivity.this, HomeActivity.class));
        });
    }

    private void connectWebSocket() {
        client = new OkHttpClient.Builder()
                .readTimeout(0, TimeUnit.MILLISECONDS)
                .build();

        Request request = new Request.Builder()
                .url(ApiEndpoints.getStreamingUrl(1,1))
                .build();

        webSocket = client.newWebSocket(request, new WebSocketListener() {
            @Override
            public void onOpen(WebSocket ws, Response response) {
                Log.d("WS", "Connected, ready to stream");
            }

            @Override
            public void onFailure(WebSocket ws, Throwable t, Response response) {
                Log.e("WS", "Connection failed: " + t.getMessage());
                webSocket = null;
            }

            @Override
            public void onClosing(WebSocket ws, int code, String reason) {
                ws.close(1000, null);
                webSocket = null;
                Log.d("WS", "Connection closed: " + reason);
            }
        });
    }

    private void checkAndRequestCameraPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            startStream();
        } else if (shouldShowRequestPermissionRationale(Manifest.permission.CAMERA)) {
            new AlertDialog.Builder(this)
                    .setTitle("Camera Permission Needed")
                    .setMessage("This app needs camera access to stream live video.")
                    .setPositiveButton("OK", (dialog, which) ->
                            requestPermissionLauncher.launch(Manifest.permission.CAMERA))
                    .setNegativeButton("Cancel", null)
                    .show();
        } else {
            requestPermissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    private void startStream() {
        isStreaming = true;
        startRecordingButton.setText("Stop Stream");

        ListenableFuture<ProcessCameraProvider> cameraProviderFuture =
                ProcessCameraProvider.getInstance(this);

        cameraProviderFuture.addListener(() -> {
            try {
                cameraProvider = cameraProviderFuture.get();

                // Preview use case — shows camera feed on screen
                Preview preview = new Preview.Builder().build();
                preview.setSurfaceProvider(cameraView.getSurfaceProvider());

                // ImageAnalysis use case — gives us raw frames as bytes
                ImageAnalysis imageAnalysis = new ImageAnalysis.Builder()
                        .setTargetResolution(new Size(1280, 720))
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_YUV_420_888)
                        .build();

                imageAnalysis.setAnalyzer(ContextCompat.getMainExecutor(this), this::processFrame);

                // Bind both use cases to lifecycle
                CameraSelector cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA;
                cameraProvider.unbindAll();
                cameraProvider.bindToLifecycle(this, cameraSelector, preview, imageAnalysis);

            } catch (ExecutionException | InterruptedException e) {
                Log.e("CameraX", "Failed to start camera: " + e.getMessage());
            }
        }, ContextCompat.getMainExecutor(this));
    }

    private int frameCount = 0;
    private static final int FRAME_SKIP = 4; // send every 3rd frame (~10fps)
    private void processFrame(ImageProxy image) {
        byte[] frameBytes = imageToByteArray(image);
        frameCount++;
        if (frameCount % FRAME_SKIP == 0 && webSocket != null) {
            boolean sent = webSocket.send(ByteString.of(frameBytes));
            Log.d("CameraX", "Frame captured: " + frameBytes.length + " bytes");
            if (!sent) {
                Log.e("CameraX", "Failed to send frame");
            }
        }
        image.close();
    }

    private byte[] imageToByteArray(ImageProxy image) {
        ImageProxy.PlaneProxy[] planes = image.getPlanes();

        // YUV_420_888 has 3 planes: Y, U, V
        ByteBuffer yBuffer = planes[0].getBuffer();
        ByteBuffer uBuffer = planes[1].getBuffer();
        ByteBuffer vBuffer = planes[2].getBuffer();

        int ySize = yBuffer.remaining();
        int uSize = uBuffer.remaining();
        int vSize = vBuffer.remaining();

        byte[] data = new byte[ySize + uSize + vSize];
        yBuffer.get(data, 0, ySize);
        uBuffer.get(data, ySize, uSize);
        vBuffer.get(data, ySize + uSize, vSize);

        return data;
    }

    private void stopStream() {
        isStreaming = false;
        startRecordingButton.setText("Start Stream");

        if (cameraProvider != null) {
            cameraProvider.unbindAll();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (webSocket != null) {
            webSocket.close(1000, "Activity destroyed");
        }
        if (client != null) {
            client.dispatcher().executorService().shutdown();
        }
        if (cameraProvider != null) {
            cameraProvider.unbindAll();
        }
    }
}

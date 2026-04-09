package com.bigleagues.stream.api;

import android.util.Log;

import java.util.concurrent.TimeUnit;

import okhttp3.Request;
import okhttp3.OkHttpClient;
import okhttp3.Response;
import okhttp3.WebSocket;
import okhttp3.WebSocketListener;
import okio.ByteString;

public class StreamService {

    private OkHttpClient client;
    private WebSocket webSocket;
    private WebSocketListener listener;

    public StreamService() {
        client = new OkHttpClient.Builder()
                .readTimeout(0, TimeUnit.MILLISECONDS) // no timeout for long-lived connection
                .build();
    }

    public void connect(String url) {
        Request request = new Request.Builder()
                .url(url)
                .build();

        listener = new WebSocketListener() {
            @Override
            public void onOpen(WebSocket webSocket, Response response) {
                Log.d("WS", "Connected!");
                // Connection is ready, safe to start sending bytes here
            }

            @Override
            public void onMessage(WebSocket webSocket, String text) {
                Log.d("WS", "Received text: " + text);
            }

            @Override
            public void onMessage(WebSocket webSocket, ByteString bytes) {
                Log.d("WS", "Received bytes: " + bytes.size());
            }

            @Override
            public void onClosing(WebSocket webSocket, int code, String reason) {
                webSocket.close(1000, null);
                Log.d("WS", "Closing: " + reason);
            }

            @Override
            public void onFailure(WebSocket webSocket, Throwable t, Response response) {
                Log.e("WS", "Error: " + t.getMessage());
                // Implement retry logic here
            }
        };

        webSocket = client.newWebSocket(request, listener);
    }

    public void sendBytes(byte[] data) {
        if (webSocket != null) {
            webSocket.send(ByteString.of(data));
        }
    }

    public void disconnect() {
        if (webSocket != null) {
            webSocket.close(1000, "Stream ended");
        }
    }
}

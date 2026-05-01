package com.bigleagues;

import android.content.Context;

import com.android.volley.AuthFailureError;
import com.bigleagues.data.SessionManager;

import java.util.HashMap;
import java.util.Map;

public abstract class Service {

    public interface Callback<T> {
        void onSuccess(T data);
        void onError(int statusCode, String message);
    }

    private Context ctx;
    private SessionManager session;

    public Service(Context ctx){
        this.ctx = ctx.getApplicationContext();
        this.session = new SessionManager(this.ctx);
    }

    private Map<String, String> authHeaders() throws AuthFailureError {
        String token = session.getAccessToken();

        if (token == null || token.isEmpty()) {
            throw new AuthFailureError("Missing token, please sign in");
        }

        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer " + token);
        headers.put("Content-Type", "application/json");

        return headers;
    }



}

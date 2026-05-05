package com.bigleagues;

import android.content.Context;

import com.android.volley.AuthFailureError;
import com.android.volley.VolleyError;
import com.bigleagues.data.SessionManager;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public abstract class Service {

    public interface Callback<T> {
        void onSuccess(T data);
        void onError(int statusCode, String message);
    }

    protected Context ctx;
    protected SessionManager session;

    public Service(Context ctx){
        this.ctx = ctx.getApplicationContext();
        this.session = new SessionManager(this.ctx);
    }

    protected Map<String, String> authHeaders() throws AuthFailureError {
        String token = session.getAccessToken();

        if (token == null || token.isEmpty()) {
            throw new AuthFailureError("Missing token, please sign in");
        }

        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer " + token);
        headers.put("Content-Type", "application/json");

        return headers;
    }

    protected String parseError(VolleyError error) {
        if (error.networkResponse != null && error.networkResponse.data != null) {
            return new String(error.networkResponse.data, StandardCharsets.UTF_8);
        }
        if (error.getMessage() != null) {
            return error.getMessage();
        }

        return "Unknown error";
    }

}

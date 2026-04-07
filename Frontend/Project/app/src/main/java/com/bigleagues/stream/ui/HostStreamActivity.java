package com.bigleagues.stream.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.bigleagues.R;
import com.bigleagues.game.ui.CreateGameActivity;
import com.bigleagues.game.ui.GamesActivity;

public class HostStreamActivity extends AppCompatActivity {

    private ActivityResultLauncher<String> requestPermissionLauncher;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_host_stream);

        bindViews();

        requestPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                isGranted -> {
                    if (isGranted) {
                        // Permission granted, open camera
                    } else {
                        Toast.makeText(this, "Camera permission is required to stream", Toast.LENGTH_SHORT).show();
                    }
                }
        );


    }

    private void checkAndRequestCameraPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            // Already have permission
            startStream();
        } else if (shouldShowRequestPermissionRationale(Manifest.permission.CAMERA)) {
            // User previously denied, explain why you need it then ask again
            new AlertDialog.Builder(this)
                    .setTitle("Camera Permission Needed")
                    .setMessage("This app needs camera access to stream live video.")
                    .setPositiveButton("OK", (dialog, which) ->
                            requestPermissionLauncher.launch(Manifest.permission.CAMERA))
                    .setNegativeButton("Cancel", null)
                    .show();
        } else {
            // Ask for the first time
            requestPermissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    private void startStream(){

    }

    private void bindViews(){

    }
}

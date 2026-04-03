package com.example.androidexample;

import static com.example.androidexample.ImageReqActivity.URL_IMAGE;

import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.MediaController;
import android.widget.VideoView;

import androidx.appcompat.app.AppCompatActivity;

import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.ImageRequest;

public class VideoReqActivity extends AppCompatActivity {

    VideoView videoView;
    Button videoReqBtn;
    String videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4";

    @Override
    protected void onCreate(Bundle savedInstanceState){
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_video_req);

        videoView = findViewById(R.id.videoView);
        videoReqBtn = findViewById(R.id.btnVideoReq);

//        makeVideoRequest();

        videoReqBtn.setOnClickListener(new View.OnClickListener(){
            @Override
            public void onClick(View view) {
                makeVideoRequest();
            }
        });
    }

    private void makeVideoRequest() {

        Uri uri = Uri.parse(videoUrl);
        videoView.setVideoURI(uri);

        MediaController mediaController = new MediaController(this);
        mediaController.setAnchorView(videoView);
        videoView.setMediaController(mediaController);

        videoView.setOnPreparedListener(mp -> videoView.start());
    }

}
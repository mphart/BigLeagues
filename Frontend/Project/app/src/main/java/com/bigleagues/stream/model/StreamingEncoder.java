package com.bigleagues.stream.model;

import android.content.Context;
import android.media.MediaCodec;
import android.media.MediaCodecInfo;
import android.media.MediaFormat;
import android.media.MediaMuxer;
import android.net.Uri;
import android.os.Build;
import android.util.Log;
import android.view.Surface;

import androidx.media3.common.C;
import androidx.media3.datasource.BaseDataSource;
import androidx.media3.datasource.DataSpec;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileDescriptor;
import java.io.IOException;
import java.io.PipedInputStream;
import java.io.PipedOutputStream;
import java.nio.ByteBuffer;
import java.nio.file.Files;

public class StreamingEncoder {

    private MediaCodec encoder;
    private MediaMuxer muxer;
    private int trackIndex = -1;
    private boolean muxerStarted = false;
    private File tempChunkFile;
    private Context context;
    private Surface inputSurface;
    private OnChunkReadyListener chunkListener;

    private static final int WIDTH = 640;
    private static final int HEIGHT = 480;
    private static final int BIT_RATE = 500_000;
    private static final int FRAME_RATE = 15;
    private static final int I_FRAME_INTERVAL = 1;

    public interface OnChunkReadyListener {
        void onChunkReady(byte[] fmp4Chunk);
    }

    public StreamingEncoder(Context context, OnChunkReadyListener listener) {
        this.context = context;
        this.chunkListener = listener;
    }

    public void prepare() throws IOException {
        MediaFormat format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, WIDTH, HEIGHT);
        format.setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface);
        format.setInteger(MediaFormat.KEY_BIT_RATE, BIT_RATE);
        format.setInteger(MediaFormat.KEY_FRAME_RATE, FRAME_RATE);
        format.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, I_FRAME_INTERVAL);

        encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC);
        encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);

        // Create input surface — CameraX will write frames directly to this
        inputSurface = encoder.createInputSurface();

        encoder.start();

        resetMuxer();
    }

    public Surface getInputSurface() {
        return inputSurface;
    }

    private void resetMuxer() throws IOException {
        tempChunkFile = File.createTempFile("chunk", ".mp4", context.getCacheDir());
        muxer = new MediaMuxer(tempChunkFile.getAbsolutePath(), MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
        trackIndex = -1;
        muxerStarted = false;
    }

    public void drainEncoder() {
        MediaCodec.BufferInfo bufferInfo = new MediaCodec.BufferInfo();

        while (true) {
            int outputBufferId = encoder.dequeueOutputBuffer(bufferInfo, 0);

            Log.d("Encoder", "dequeueOutputBuffer result: " + outputBufferId);

            if (outputBufferId == MediaCodec.INFO_TRY_AGAIN_LATER) {

                Log.d("Encoder", "No output available yet");
                break;

            } else if (outputBufferId == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                MediaFormat newFormat = encoder.getOutputFormat();
                trackIndex = muxer.addTrack(newFormat);
                muxer.start();
                muxerStarted = true;
                Log.d("Encoder", "Muxer started");

            } else if (outputBufferId >= 0) {
                ByteBuffer encodedData = encoder.getOutputBuffer(outputBufferId);

                if ((bufferInfo.flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
                    bufferInfo.size = 0;
                }

                if (bufferInfo.size > 0 && muxerStarted) {
                    encodedData.position(bufferInfo.offset);
                    encodedData.limit(bufferInfo.offset + bufferInfo.size);
                    muxer.writeSampleData(trackIndex, encodedData, bufferInfo);

                    // Flush a new chunk on every keyframe
                    if ((bufferInfo.flags & MediaCodec.BUFFER_FLAG_KEY_FRAME) != 0) {
                        flushChunk();
                    }
                }

                encoder.releaseOutputBuffer(outputBufferId, false);

                if ((bufferInfo.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                    break;
                }
            }
        }
    }

    private void flushChunk() {
        try {
            muxer.stop();
            muxer.release();

            byte[] chunk = null;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                chunk = Files.readAllBytes(tempChunkFile.toPath());
            }
            tempChunkFile.delete();

            if (chunk.length > 0) {
                Log.d("Encoder", "fMP4 chunk ready: " + chunk.length + " bytes");
                chunkListener.onChunkReady(chunk);
            }

            resetMuxer();

            // Re-add track to the new muxer instance
            if (encoder != null) {
                MediaFormat format = encoder.getOutputFormat();
                if (format != null) {
                    trackIndex = muxer.addTrack(format);
                    muxer.start();
                    muxerStarted = true;
                }
            }

        } catch (IOException e) {
            Log.e("Encoder", "Failed to flush chunk: " + e.getMessage());
        }
    }

    public void release() {
        try {
            if (muxerStarted) {
                muxer.stop();
                muxer.release();
            }
        } catch (Exception e) {
            Log.e("Encoder", "Error releasing muxer: " + e.getMessage());
        }
        try {
            if (encoder != null) {
                encoder.stop();
                encoder.release();
                encoder = null;
            }
        } catch (Exception e) {
            Log.e("Encoder", "Error releasing encoder: " + e.getMessage());
        }
        if (inputSurface != null) {
            inputSurface.release();
            inputSurface = null;
        }
        if (tempChunkFile != null && tempChunkFile.exists()) {
            tempChunkFile.delete();
        }
    }
}
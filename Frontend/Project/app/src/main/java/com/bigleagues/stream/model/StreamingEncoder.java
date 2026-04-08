package com.bigleagues.stream.model;

import android.media.MediaCodec;
import android.media.MediaCodecInfo;
import android.media.MediaFormat;
import android.media.MediaMuxer;
import android.net.Uri;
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
//
//    private MediaCodec encoder;
//    private MediaMuxer muxer;
//    private int trackIndex = -1;
//    private boolean muxerStarted = false;
//
//    private ByteArrayOutputStream bufferStream;
//    private OnChunkReadyListener chunkListener;
//    private File tempChunkFile;
//
//    private static final int WIDTH = 640;
//    private static final int HEIGHT = 480;
//    private static final int BIT_RATE = 500_000;
//    private static final int FRAME_RATE = 15;
//    private static final int I_FRAME_INTERVAL = 1; // keyframe every 1 second
//
//    public interface OnChunkReadyListener {
//        void onChunkReady(byte[] fmp4Chunk);
//    }
//
//    public StreamingEncoder(OnChunkReadyListener listener) {
//        this.chunkListener = listener;
//    }
//
//    public void prepare() throws IOException {
//        // Set up MediaCodec H.264 encoder
//        MediaFormat format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, WIDTH, HEIGHT);
//        format.setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface);
//        format.setInteger(MediaFormat.KEY_BIT_RATE, BIT_RATE);
//        format.setInteger(MediaFormat.KEY_FRAME_RATE, FRAME_RATE);
//        format.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, I_FRAME_INTERVAL);
//
//        encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC);
//        encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
//        encoder.start();
//
//        resetMuxer();
//    }
//
//    private void resetMuxer() throws IOException {
//        // Write to a temp file
//        tempChunkFile = File.createTempFile("chunk", ".mp4", getCacheDir());
//        muxer = new MediaMuxer(tempChunkFile.getAbsolutePath(), MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
//        trackIndex = -1;
//        muxerStarted = false;
//    }
//
//    public Surface getInputSurface() {
//        return encoder.createInputSurface();
//    }
//
//    public void drainEncoder() {
//        MediaCodec.BufferInfo bufferInfo = new MediaCodec.BufferInfo();
//
//        while (true) {
//            int outputBufferId = encoder.dequeueOutputBuffer(bufferInfo, 0);
//
//            if (outputBufferId == MediaCodec.INFO_TRY_AGAIN_LATER) {
//                break;
//
//            } else if (outputBufferId == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
//                // Format is ready, now we can start the muxer
//                MediaFormat newFormat = encoder.getOutputFormat();
//                trackIndex = muxer.addTrack(newFormat);
//                muxer.start();
//                muxerStarted = true;
//                Log.d("Encoder", "Muxer started");
//
//            } else if (outputBufferId >= 0) {
//                ByteBuffer encodedData = encoder.getOutputBuffer(outputBufferId);
//
//                if ((bufferInfo.flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
//                    // Codec config handled by format change, skip
//                    bufferInfo.size = 0;
//                }
//
//                if (bufferInfo.size > 0 && muxerStarted) {
//                    encodedData.position(bufferInfo.offset);
//                    encodedData.limit(bufferInfo.offset + bufferInfo.size);
//                    muxer.writeSampleData(trackIndex, encodedData, bufferInfo);
//
//                    // If this is a keyframe, flush the chunk and start a new one
//                    if ((bufferInfo.flags & MediaCodec.BUFFER_FLAG_KEY_FRAME) != 0) {
//                        flushChunk();
//                    }
//                }
//
//                encoder.releaseOutputBuffer(outputBufferId, false);
//
//                if ((bufferInfo.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
//                    break;
//                }
//            }
//        }
//    }
//
//    private void flushChunk() {
//        try {
//            // Stop current muxer and grab the bytes
//            muxer.stop();
//            muxer.release();
//
//            byte[] chunk = bufferStream.toByteArray();
//            if (chunk.length > 0) {
//                Log.d("Encoder", "fMP4 chunk ready: " + chunk.length + " bytes");
//                chunkListener.onChunkReady(chunk);
//            }
//
//            // Reset for next chunk
//            resetMuxer();
//
//            // Re-add the track for the new muxer instance
//            if (encoder != null) {
//                MediaFormat format = encoder.getOutputFormat();
//                trackIndex = muxer.addTrack(format);
//                muxer.start();
//                muxerStarted = true;
//            }
//
//        } catch (IOException e) {
//            Log.e("Encoder", "Failed to flush chunk: " + e.getMessage());
//        }
//    }
//
//    public void release() {
//        try {
//            if (muxerStarted) {
//                muxer.stop();
//                muxer.release();
//            }
//            if (encoder != null) {
//                encoder.stop();
//                encoder.release();
//            }
//        } catch (Exception e) {
//            Log.e("Encoder", "Error releasing encoder: " + e.getMessage());
//        }
//    }
//
//    private void flushChunk() {
//        try {
//            muxer.stop();
//            muxer.release();
//
//            // Read the temp file as bytes
//            byte[] chunk = Files.readAllBytes(tempChunkFile.toPath());
//            tempChunkFile.delete();
//
//            if (chunk.length > 0) {
//                chunkListener.onChunkReady(chunk);
//            }
//
//            resetMuxer();
//
//            if (encoder != null) {
//                MediaFormat format = encoder.getOutputFormat();
//                trackIndex = muxer.addTrack(format);
//                muxer.start();
//                muxerStarted = true;
//            }
//
//        } catch (IOException e) {
//            Log.e("Encoder", "Failed to flush chunk: " + e.getMessage());
//        }
//    }
}
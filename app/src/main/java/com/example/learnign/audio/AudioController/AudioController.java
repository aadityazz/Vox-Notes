package com.example.learnign.audio.AudioController;

import android.content.ComponentName;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Log;
import androidx.core.content.ContextCompat;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MediaMetadata;
import androidx.media3.session.MediaController;
import androidx.media3.session.SessionToken;

import com.example.learnign.R;
import com.example.learnign.service.AudioService;
import com.google.common.util.concurrent.ListenableFuture;

import java.io.ByteArrayOutputStream;
import java.util.concurrent.Executor;

public class AudioController {

    private static final String TAG = "AudioController";

    private final Context context;
    private final Executor executor;

    private MediaController controller;
    private ListenableFuture<MediaController> futureController;

    public AudioController(Context context) {
        this.context = context.getApplicationContext();
        this.executor = ContextCompat.getMainExecutor(this.context);
    }

    public void connect(final Runnable onConnected) {
        SessionToken sessionToken = new SessionToken(
                context,
                new ComponentName(context, AudioService.class)
        );

        futureController = new MediaController.Builder(context, sessionToken)
                .buildAsync();

        futureController.addListener(() -> {
            try {
                controller = futureController.get();
                if (onConnected != null) {
                    onConnected.run();
                }
            } catch (Exception e) {
                Log.e(TAG, "Failed to build AudioController", e);
            }
        }, executor);
    }

    public void play(String title, String url) {
        if (controller == null) return;

        Bitmap bitmap = BitmapFactory.decodeResource(
                context.getResources(),
                R.drawable.ic_music_note
        );

        MediaMetadata md = new MediaMetadata.Builder()
                .setTitle(title)
                .setArtist("playing with love ...")
                .setArtworkData(
                        bitmapToByteArray(bitmap),
                        MediaMetadata.PICTURE_TYPE_FRONT_COVER
                )
                .build();

        MediaItem mediaItem = new MediaItem.Builder()
                .setUri(url)
                .setMediaMetadata(md)
                .build();
        controller.setMediaItem(mediaItem);
        controller.prepare();
        controller.play();
    }

    private byte[] bitmapToByteArray(Bitmap bitmap) {
        ByteArrayOutputStream stream = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream);
        return stream.toByteArray();
    }

    public void pause() {
        if (controller == null) return;
        controller.pause();
    }

    public void stop() {
        if (controller == null) return;
        controller.stop();
    }

    public void seekTo(long position) {
        if (controller == null) return;
        controller.seekTo(position);
    }

    public long getCurrentPosition() {
        if (controller == null) return 0L;
        return controller.getCurrentPosition();
    }

    public long getDuration() {
        if (controller == null) return 0L;
        return controller.getDuration();
    }

    public void release() {
        try {
            if (controller != null) {
                controller.release();
                controller = null;
            }
            futureController = null;
        } catch (Exception e) {
            Log.e(TAG, "Failed to release AudioController", e);
        }
    }


}

package com.techgenius.tvoslauncher;

import android.content.Context;
import android.graphics.SurfaceTexture;
import android.media.MediaPlayer;
import android.net.Uri;
import android.view.Surface;
import android.view.TextureView;
import android.widget.FrameLayout;

/** Silent, looping video background for the launcher home screen. */
final class VideoWallpaperView extends FrameLayout implements TextureView.SurfaceTextureListener {
    private final TextureView texture;
    private MediaPlayer player;
    private Uri videoUri;
    private Surface surface;
    private boolean prepared;
    private Runnable playbackErrorListener;

    void setOnPlaybackErrorListener(Runnable listener) { playbackErrorListener = listener; }

    private void reportPlaybackError() {
        setVisibility(GONE);
        if (playbackErrorListener != null) playbackErrorListener.run();
    }

    VideoWallpaperView(Context context) {
        super(context);
        setBackgroundColor(0xFF000000);
        texture = new TextureView(context);
        texture.setSurfaceTextureListener(this);
        addView(texture, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
    }

    void setVideoUri(Uri uri) {
        if (uri == null) {
            videoUri = null;
            releasePlayer();
            return;
        }
        if (uri.equals(videoUri)) {
            if (player != null && prepared && !player.isPlaying()) {
                try { player.start(); } catch (IllegalStateException ignored) { }
            }
            return;
        }
        videoUri = uri;
        releasePlayer();
        if (texture.isAvailable()) startPlayer(texture.getSurfaceTexture());
    }

    private void startPlayer(SurfaceTexture textureSurface) {
        if (videoUri == null || textureSurface == null || player != null) return;
        try {
            surface = new Surface(textureSurface);
            MediaPlayer mp = new MediaPlayer();
            player = mp;
            mp.setSurface(surface);
            mp.setVolume(0f, 0f);
            mp.setLooping(true);
            mp.setOnPreparedListener(p -> {
                if (player != p) return;
                prepared = true;
                try { p.start(); } catch (IllegalStateException ignored) { }
            });
            mp.setOnErrorListener((p, what, extra) -> {
                releasePlayer();
                reportPlaybackError();
                return true;
            });
            mp.setDataSource(getContext(), videoUri);
            mp.prepareAsync();
        } catch (Exception error) {
            releasePlayer();
            reportPlaybackError();
        }
    }

    private void releasePlayer() {
        prepared = false;
        if (player != null) {
            try { player.setOnPreparedListener(null); player.setOnErrorListener(null); player.stop(); } catch (Exception ignored) { }
            try { player.reset(); } catch (Exception ignored) { }
            try { player.release(); } catch (Exception ignored) { }
            player = null;
        }
        if (surface != null) {
            try { surface.release(); } catch (Exception ignored) { }
            surface = null;
        }
    }

    void pausePlayback() {
        if (player != null && prepared) {
            try { if (player.isPlaying()) player.pause(); } catch (IllegalStateException ignored) { }
        }
    }

    void resumePlayback() {
        if (player != null && prepared) {
            try { if (!player.isPlaying()) player.start(); } catch (IllegalStateException ignored) { }
        } else if (texture.isAvailable() && videoUri != null) {
            startPlayer(texture.getSurfaceTexture());
        }
    }

    @Override public void onSurfaceTextureAvailable(SurfaceTexture st, int width, int height) {
        startPlayer(st);
    }
    @Override public void onSurfaceTextureSizeChanged(SurfaceTexture st, int width, int height) { }
    @Override public boolean onSurfaceTextureDestroyed(SurfaceTexture st) {
        releasePlayer();
        return true;
    }
    @Override public void onSurfaceTextureUpdated(SurfaceTexture st) { }

    @Override protected void onDetachedFromWindow() {
        releasePlayer();
        super.onDetachedFromWindow();
    }
}

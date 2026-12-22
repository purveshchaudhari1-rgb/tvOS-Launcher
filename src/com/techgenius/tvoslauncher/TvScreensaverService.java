package com.techgenius.tvoslauncher;

import android.service.dreams.DreamService;

/** Android TV system screensaver entry point. */
public final class TvScreensaverService extends DreamService {
    @Override public void onAttachedToWindow() {
        super.onAttachedToWindow();
        setInteractive(false);
        setFullscreen(true);
        setScreenBright(false);
        setContentView(new TvScreensaverView(this));
    }
}

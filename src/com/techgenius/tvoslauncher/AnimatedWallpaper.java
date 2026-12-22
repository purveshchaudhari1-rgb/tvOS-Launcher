package com.techgenius.tvoslauncher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.View;

/** Lightweight procedural animated backgrounds; no external wallpaper provider required. */
final class AnimatedWallpaper {
    private static final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private AnimatedWallpaper() { }

    static void draw(Canvas canvas, int width, int height, String style) {
        if (width <= 0 || height <= 0) return;
        float w = width, h = height;
        long now = SystemClock.uptimeMillis();
        float t = now / 10000f;
        int top, bottom, a, b, c;
        if ("ocean".equals(style)) {
            top = Color.rgb(3, 22, 48); bottom = Color.rgb(1, 7, 24);
            a = 0xFF007F91; b = 0xFF1649A0; c = 0xFF00B8A9;
        } else if ("nebula".equals(style)) {
            top = Color.rgb(20, 8, 42); bottom = Color.rgb(3, 5, 20);
            a = 0xFF7737C8; b = 0xFF2455A8; c = 0xFFB23A91;
        } else {
            top = Color.rgb(8, 19, 48); bottom = Color.rgb(2, 5, 20);
            a = 0xFF2457A6; b = 0xFF0D9C9A; c = 0xFF7044B8;
        }
        paint.setShader(new android.graphics.LinearGradient(0, 0, w, h,
                new int[]{top, bottom}, null, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, w, h, paint);
        paint.setShader(null);
        drawGlow(canvas, w * (0.22f + 0.12f * (float)Math.sin(t)), h * (0.34f + 0.12f * (float)Math.cos(t * 0.8f)), Math.min(w,h)*0.72f, a);
        drawGlow(canvas, w * (0.72f + 0.13f * (float)Math.cos(t * 0.72f)), h * (0.58f + 0.15f * (float)Math.sin(t * 0.9f)), Math.min(w,h)*0.78f, b);
        drawGlow(canvas, w * (0.48f + 0.17f * (float)Math.sin(t * 0.55f + 2f)), h * (0.12f + 0.10f * (float)Math.cos(t * 0.65f)), Math.min(w,h)*0.54f, c);
        paint.setShader(null);
        paint.setColor(0x18FFFFFF);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Math.max(1f, Math.min(w,h) * 0.0012f));
        float phase = (now % 18000L) / 18000f;
        for (int i=0;i<3;i++) {
            float radius = Math.min(w,h) * (0.18f + i*0.12f);
            float cx = w * (0.5f + 0.12f * (float)Math.sin(phase * 6.283f + i));
            float cy = h * (0.5f + 0.10f * (float)Math.cos(phase * 6.283f + i*1.7f));
            canvas.drawCircle(cx, cy, radius, paint);
        }
        paint.setStyle(Paint.Style.FILL);
    }

    private static void drawGlow(Canvas canvas, float cx, float cy, float radius, int color) {
        paint.setColor(Color.WHITE);
        paint.setShader(new RadialGradient(cx, cy, radius,
                new int[]{(color & 0x00FFFFFF) | 0x66000000, (color & 0x00FFFFFF) | 0x22000000, Color.TRANSPARENT},
                new float[]{0f, 0.48f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawCircle(cx, cy, radius, paint);
        paint.setShader(null);
    }
}

/** Classic-home animated wallpaper surface. */
final class AnimatedWallpaperView extends View {
    private String style = "aurora";
    private boolean active;
    AnimatedWallpaperView(Context context, String scope) {
        super(context);
        setLayerType(View.LAYER_TYPE_HARDWARE, null);
        setClickable(false);
        setFocusable(false);
    }
    void setStyle(String style) { this.style = style == null ? "aurora" : style; invalidate(); }
    @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); active = true; invalidate(); }
    @Override protected void onDetachedFromWindow() { active = false; super.onDetachedFromWindow(); }
    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        AnimatedWallpaper.draw(canvas, getWidth(), getHeight(), style);
        if (active && getVisibility() == VISIBLE) postInvalidateDelayed(50L);
    }
}

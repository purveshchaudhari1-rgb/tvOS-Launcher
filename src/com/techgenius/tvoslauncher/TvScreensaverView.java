package com.techgenius.tvoslauncher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.service.dreams.DreamService;
import android.text.format.DateFormat;
import android.view.View;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

/** Low-power five-style TV screensaver, including a Gujarati analogue clock. */
public final class TvScreensaverView extends View {
    public static final String PREFS = "tv_screensaver";
    public static final String STYLE_KEY = "style";
    public static final String[] STYLE_NAMES = {
        "StandBy Digital + Weather + Alarm",
        "StandBy Analog + Weather",
        "StandBy Analog + Calendar",
        "Gujarati Analog + Gujarati Date",
        "Widget Clock + Weather + Calendar"
    };
    private static final String SIGNATURE = "🧸ྀི𝗦⃪𝗛⃪𝗥⃪𝗜⃪𝗬⃪𝗔⃪𝗡⃪ꨄ𓂃✍︎";
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Calendar now = Calendar.getInstance();
    private final int style;
    private final float density;
    private final Runnable ticker = new Runnable() {
        @Override public void run() {
            if (attached) {
                invalidate();
                postDelayed(this, style == 3 ? 16L : 1000L);
            }
        }
    };
    private boolean attached;

    public TvScreensaverView(Context context) {
        super(context);
        density = getResources().getDisplayMetrics().density;
        style = Math.max(0, Math.min(STYLE_NAMES.length - 1,
                context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(STYLE_KEY, 3)));
        setLayerType(View.LAYER_TYPE_SOFTWARE, null);
    }

    public static String styleLabel(Context c) {
        int i = Math.max(0, Math.min(STYLE_NAMES.length - 1,
                c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(STYLE_KEY, 3)));
        return STYLE_NAMES[i];
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        attached = true;
        post(ticker);
    }

    @Override protected void onDetachedFromWindow() {
        attached = false;
        removeCallbacks(ticker);
        super.onDetachedFromWindow();
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        now.setTimeInMillis(System.currentTimeMillis());
        float w = getWidth(), h = getHeight(), cx = w / 2f, cy = h / 2f;
        canvas.drawColor(0xFF000000);
        switch (style) {
            case 0:
                digital(canvas, w * .38f, h * .57f, 112, 0xFFFFD88A);
                label(canvas, currentWeather(), w * .72f, h * .43f, 20, 0xFFB8C2D0);
                label(canvas, dateEnglish(), w * .72f, h * .52f, 19, 0xFFFFFFFF);
                label(canvas, nextAlarm(), w * .72f, h * .61f, 18, 0xFFFFE8B0);
                break;
            case 1:
                analog(canvas, w * .30f, cy, Math.min(h * .31f, w * .20f), false);
                label(canvas, currentWeather(), w * .70f, h * .48f, 24, 0xFFB8C2D0);
                label(canvas, dateEnglish(), w * .70f, h * .56f, 18, 0xFFFFFFFF);
                break;
            case 2:
                analog(canvas, w * .30f, cy, Math.min(h * .31f, w * .20f), false);
                calendar(canvas, w * .70f, cy);
                break;
            case 3:
                analog(canvas, cx, h * .46f, Math.min(h * .34f, w * .22f), true);
                label(canvas, gujaratiDate(), cx, h * .86f, 22, 0xFFFFE8B0);
                break;
            default:
                digital(canvas, w * .30f, h * .50f, 105, 0xFFFFD88A);
                label(canvas, dateEnglish(), w * .30f, h * .61f, 20, 0xFFE8E8E8);
                calendar(canvas, w * .72f, h * .49f);
                label(canvas, currentWeather(), w * .72f, h * .83f, 18, 0xFFB8C2D0);
                break;
        }
    }

    private void digital(Canvas c, float x, float y, float size, int color) {
        p.setColor(color); p.setTextSize(size * density); p.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        p.setTextAlign(Paint.Align.CENTER);
        c.drawText(DateFormat.is24HourFormat(getContext())
                ? new SimpleDateFormat("HH:mm", Locale.getDefault()).format(now.getTime())
                : new SimpleDateFormat("h:mm", Locale.getDefault()).format(now.getTime()), x, y, p);
    }

    private void analog(Canvas c, float x, float y, float r, boolean gujarati) {
        p.setStyle(Paint.Style.FILL); p.setColor(0xFF080B10); c.drawCircle(x, y, r * 1.04f, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.2f * density); p.setColor(0x99FFFFFF);
        c.drawCircle(x, y, r, p);
        for (int i = 0; i < 12; i++) {
            double a = Math.PI * i / 6d;
            float tx = x + (float)Math.sin(a) * r * .82f;
            float ty = y - (float)Math.cos(a) * r * .82f;
            if (gujarati) {
                String[] nums = {"૧","૨","૩","૪","૫","૬","૭","૮","૯","૧૦","૧૧","૧૨"};
                p.setStyle(Paint.Style.FILL); p.setTextAlign(Paint.Align.CENTER);
                p.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
                p.setTextSize(r * .145f); p.setColor(0xFFFFE8B0);
                c.drawText(nums[i], tx, ty + r * .045f, p);
            } else {
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(i % 3 == 0 ? 3*density : 1.4f*density);
                p.setColor(0xFFDCE3EE);
                c.drawLine(x+(float)Math.sin(a)*r*.86f, y-(float)Math.cos(a)*r*.86f,
                           x+(float)Math.sin(a)*r*.94f, y-(float)Math.cos(a)*r*.94f, p);
            }
        }
        double ms = now.get(Calendar.MILLISECOND);
        double sec = now.get(Calendar.SECOND) + ms / 1000d;
        double min = now.get(Calendar.MINUTE) + sec / 60d;
        double hour = (now.get(Calendar.HOUR) % 12) + min / 60d;
        hand(c,x,y,r*.48f,hour*Math.PI/6d,5*density,0xFFF5F7FF);
        hand(c,x,y,r*.70f,min*Math.PI/30d,3*density,0xFFE2ECFA);
        hand(c,x,y,r*.79f,sec*Math.PI/30d,1.4f*density,0xFFFF7777);
        p.setStyle(Paint.Style.FILL); p.setColor(0xFFFFFFFF); c.drawCircle(x,y,4*density,p);
        if (gujarati) {
            p.setTextAlign(Paint.Align.CENTER); p.setTextSize(Math.max(8*density, r*.055f));
            p.setTypeface(Typeface.create("sans-serif", Typeface.BOLD)); p.setColor(0xFFFFE8B0);
            c.drawText(SIGNATURE, x, y + r*.57f, p);
        }
    }

    private void hand(Canvas c,float x,float y,float length,double angle,float width,int color) {
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(width); p.setStrokeCap(Paint.Cap.ROUND); p.setColor(color);
        c.drawLine(x,y,x+(float)Math.sin(angle)*length,y-(float)Math.cos(angle)*length,p);
    }

    private void calendar(Canvas c, float x, float y) {
        Calendar first = (Calendar) now.clone(); first.set(Calendar.DAY_OF_MONTH, 1);
        int offset = (first.get(Calendar.DAY_OF_WEEK) + 5) % 7;
        int days = now.getActualMaximum(Calendar.DAY_OF_MONTH);
        label(c, new SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(now.getTime()).toUpperCase(Locale.getDefault()),
                x, y - 112*density, 21, 0xFFFFA49D);
        String[] heads = {"M","T","W","T","F","S","S"};
        for (int col=0; col<7; col++) label(c, heads[col], x+(col-3)*31*density, y-70*density, 14, 0xFF9BA6B5);
        for (int day=1; day<=days; day++) {
            int idx=offset+day-1, row=idx/7, col=idx%7;
            float dx=x+(col-3)*31*density, dy=y-30*density+row*31*density;
            if (day == now.get(Calendar.DAY_OF_MONTH)) {
                p.setStyle(Paint.Style.FILL); p.setColor(0xFFB76B66); c.drawCircle(dx,dy-5*density,13*density,p);
            }
            label(c, String.valueOf(day), dx, dy, 14, 0xFFFFFFFF);
        }
    }

    private void label(Canvas c, String value, float x, float y, float size, int color) {
        p.setStyle(Paint.Style.FILL); p.setColor(color); p.setTextSize(size*density);
        p.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL)); p.setTextAlign(Paint.Align.CENTER);
        c.drawText(value, x, y, p);
    }

    private String nextAlarm() {
        String alarm = android.provider.Settings.System.getString(
                getContext().getContentResolver(), "next_alarm_formatted");
        return alarm == null || alarm.trim().isEmpty() ? "Alarm not set" : "Alarm · " + alarm;
    }

    private String currentWeather() {
        Weather.Data data = Weather.cached(getContext());
        if (data == null) return "Weather loading…";
        String condition = Weather.describe(getContext(), data.code, data.day);
        String place = data.place == null || data.place.isEmpty() ? "Weather" : data.place;
        return place + " · " + data.temp + "° · " + condition;
    }

    private String dateEnglish() {
        return new SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).format(now.getTime());
    }

    private String gujaratiDate() {
        String raw = new SimpleDateFormat("EEEE, d MMMM yyyy", new Locale("gu", "IN")).format(now.getTime());
        String latin = "0123456789", guj = "૦૧૨૩૪૫૬૭૮૯";
        StringBuilder out = new StringBuilder();
        for (int i=0; i<raw.length(); i++) {
            char ch=raw.charAt(i); int digit=latin.indexOf(ch);
            out.append(digit >= 0 ? guj.charAt(digit) : ch);
        }
        return out.toString();
    }
}

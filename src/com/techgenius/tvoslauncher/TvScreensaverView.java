package com.techgenius.tvoslauncher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.service.dreams.DreamService;
import android.text.format.DateFormat;
import android.view.View;
import android.view.KeyEvent;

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
        "Widget Clock + Weather + Calendar",
        "StandBy Roman Numeral Analog",
        "StandBy Cartier-Style Analog"
    };
    private static final String SIGNATURE = "🧸ྀི𝗦⃪𝗛⃪𝗥⃪𝗜⃪𝗬⃪𝗔⃪𝗡⃪ꨄ𓂃✍︎";
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Calendar now = Calendar.getInstance();
    private final int style;
    private final float density;
    private int themeIndex = 0;
    private static final int[][] CLOCK_THEMES = {{0xFF000000,0xFF8A8F98,0xFFFFFFFF,0xFFFF7A1A},{0xFF0D1B2A,0xFF7FA7C9,0xFFF1F6FF,0xFFFFD166},{0xFFF5F5F2,0xFF6B6B6B,0xFF111111,0xFFE63946},{0xFF1B1030,0xFFA99BD1,0xFFF6F0FF,0xFF2EE6A6}};
    private final Runnable ticker = new Runnable() {
        @Override public void run() {
            if (attached) {
                invalidate();
                postDelayed(this, (style == 3 || style == 5 || style == 6) ? 16L : 1000L);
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
        setFocusable(true);
        setFocusableInTouchMode(true);
        setOnClickListener(v -> { themeIndex = (themeIndex + 1) % CLOCK_THEMES.length; invalidate(); });
    }

    @Override public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (style == 3 && (keyCode == KeyEvent.KEYCODE_DPAD_CENTER || keyCode == KeyEvent.KEYCODE_ENTER || keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER)) {
            themeIndex = (themeIndex + 1) % CLOCK_THEMES.length; invalidate(); return true;
        }
        return super.onKeyDown(keyCode, event);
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
                int[] theme = CLOCK_THEMES[themeIndex];
                canvas.drawColor(theme[0]);
                analog(canvas, cx, h * .445f, Math.min(h * .405f, w * .34f), true, theme[1], theme[2], theme[3], false);
                label(canvas, gujaratiDate(), cx, h * .91f, 28, theme[3]);
                break;
            case 5:
                canvas.drawColor(0xFF05070B);
                romanDial(canvas, cx, cy, Math.min(h * .475f, w * .445f), false);
                break;
            case 6:
                canvas.drawColor(0xFF08090B);
                romanDial(canvas, cx, cy, Math.min(h * .475f, w * .445f), true);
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
        analog(c,x,y,r,gujarati,0xFF8A8F98,0xFFFFFFFF,0xFFFF7A1A,true);
    }

    private void analog(Canvas c,float x,float y,float r,boolean gujarati,int ringColor,int numeralColor,int accentColor,boolean showSignature) {
        p.setStyle(Paint.Style.FILL); p.setColor(0xFF080B10); c.drawCircle(x,y,r*1.04f,p);
        // The reference design uses a crisp white dial rim and subtle minute dots.
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.2f*density);
        p.setColor(gujarati ? numeralColor : ringColor); c.drawCircle(x,y,r,p);
        if (gujarati) {
            for (int minuteMark = 0; minuteMark < 60; minuteMark++) {
                if (minuteMark % 5 == 0) continue;
                double markAngle = Math.PI * minuteMark / 30d;
                float dotX = x + (float)Math.sin(markAngle) * r * .965f;
                float dotY = y - (float)Math.cos(markAngle) * r * .965f;
                p.setStyle(Paint.Style.FILL); p.setColor(ringColor);
                p.setAlpha(105); c.drawCircle(dotX, dotY, Math.max(1.5f*density, r*.006f), p);
            }
        }
        String[] nums = {"૧","૨","૩","૪","૫","૬","૭","૮","૯","૧૦","૧૧","૧૨"};
        for (int n = 1; n <= 12; n++) {
            double a = Math.PI * n / 6d;
            float tx = x + (float)Math.sin(a) * r * .82f;
            float ty = y - (float)Math.cos(a) * r * .82f;
            if (gujarati) {
                p.setStyle(Paint.Style.FILL); p.setTextAlign(Paint.Align.CENTER);
                p.setTypeface(Typeface.create("serif", Typeface.BOLD));
                boolean cardinal = n == 12 || n == 3 || n == 6 || n == 9;
                p.setTextSize(r * (cardinal ? .175f : .145f));
                p.setColor(cardinal ? accentColor : numeralColor);
                c.drawText(nums[n - 1], tx, ty + r * .045f, p);
            } else {
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(n % 3 == 0 ? 3*density : 1.4f*density);
                p.setColor(0xFFDCE3EE);
                c.drawLine(x+(float)Math.sin(a)*r*.86f, y-(float)Math.cos(a)*r*.86f,
                           x+(float)Math.sin(a)*r*.94f, y-(float)Math.cos(a)*r*.94f, p);
            }
        }
        double ms = now.get(Calendar.MILLISECOND);
        double sec = now.get(Calendar.SECOND) + ms / 1000d;
        double min = now.get(Calendar.MINUTE) + sec / 60d;
        double hour = (now.get(Calendar.HOUR) % 12) + min / 60d;
        hand(c,x,y,r*.48f,hour*Math.PI/6d,Math.max(5*density,r*.018f),numeralColor);
        hand(c,x,y,r*.70f,min*Math.PI/30d,Math.max(3*density,r*.011f),gujarati ? ringColor : numeralColor);
        hand(c,x,y,r*.79f,sec*Math.PI/30d,Math.max(1.4f*density,r*.004f),accentColor);
        p.setStyle(Paint.Style.FILL); p.setColor(accentColor); c.drawCircle(x,y,Math.max(4*density,r*.018f),p);
        if (gujarati && showSignature) {
            p.setTextAlign(Paint.Align.CENTER); p.setTextSize(Math.max(8*density, r*.055f));
            p.setTypeface(Typeface.create("sans-serif", Typeface.BOLD)); p.setColor(0xFFFFE8B0);
            c.drawText(SIGNATURE, x, y + r*.57f, p);
        }
    }


    /** Oversized luxury-style Roman numeral dials for TV standby viewing. */
    private void romanDial(Canvas c, float x, float y, float r, boolean cartierStyle) {
        int face = cartierStyle ? 0xFFFFFEFA : 0xFFEEE8D8;
        int ink = cartierStyle ? 0xFF17191D : 0xFF18202A;
        int rim = cartierStyle ? 0xFFC9B99A : 0xFF9A8358;
        int hand = cartierStyle ? 0xFF174A86 : 0xFF9A7136;
        int accent = cartierStyle ? 0xFF174A86 : 0xFFB08A45;
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF000000);
        c.drawCircle(x, y, r * 1.045f, p);
        p.setColor(face);
        c.drawCircle(x, y, r, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(2.5f * density, r * .008f));
        p.setColor(rim);
        c.drawCircle(x, y, r * .985f, p);
        p.setStrokeWidth(Math.max(1.2f * density, r * .0025f));
        c.drawCircle(x, y, r * .955f, p);
        for (int i = 0; i < 60; i++) {
            double a = i * Math.PI / 30d;
            float inner = r * (i % 5 == 0 ? .885f : .925f);
            float outer = r * .948f;
            p.setColor(i % 5 == 0 ? rim : 0xFF9A9A94);
            p.setStrokeWidth(i % 5 == 0 ? Math.max(2f*density, r*.006f) : Math.max(1f*density, r*.002f));
            c.drawLine(x+(float)Math.sin(a)*inner, y-(float)Math.cos(a)*inner,
                    x+(float)Math.sin(a)*outer, y-(float)Math.cos(a)*outer, p);
        }
        String[] roman = {"XII","I","II","III","IV","V","VI","VII","VIII","IX","X","XI"};
        p.setStyle(Paint.Style.FILL);
        p.setTypeface(Typeface.create("serif", Typeface.BOLD));
        p.setTextAlign(Paint.Align.CENTER);
        p.setTextSize(r * (cartierStyle ? .105f : .112f));
        p.setColor(ink);
        for (int n = 0; n < 12; n++) {
            double a = n * Math.PI / 6d;
            float tx = x + (float)Math.sin(a) * r * .77f;
            float ty = y - (float)Math.cos(a) * r * .77f;
            c.drawText(roman[n], tx, ty + r * .035f, p);
        }
        double sec = now.get(Calendar.SECOND) + now.get(Calendar.MILLISECOND) / 1000d;
        double min = now.get(Calendar.MINUTE) + sec / 60d;
        double hour = (now.get(Calendar.HOUR) % 12) + min / 60d;
        luxuryHand(c, x, y, r*.43f, hour*Math.PI/6d, r*.026f, hand, true);
        luxuryHand(c, x, y, r*.66f, min*Math.PI/30d, r*.016f, hand, true);
        luxuryHand(c, x, y, r*.79f, sec*Math.PI/30d, Math.max(1.5f*density,r*.004f), accent, false);
        p.setStyle(Paint.Style.FILL);
        p.setColor(accent);
        c.drawCircle(x, y, r*.026f, p);
        p.setColor(cartierStyle ? 0xFFB6A27C : 0xFF8B754E);
        c.drawCircle(x, y, r*.009f, p);
    }

    private void luxuryHand(Canvas c, float x, float y, float length,
                            double angle, float width, int color, boolean tapered) {
        float ex = x + (float)Math.sin(angle) * length;
        float ey = y - (float)Math.cos(angle) * length;
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(Math.max(1.5f*density, width));
        p.setColor(color);
        c.drawLine(x, y, ex, ey, p);
        if (tapered) {
            p.setStrokeWidth(Math.max(1f*density, width*.38f));
            p.setColor(0xFFD9CBAE);
            c.drawLine(x, y, ex, ey, p);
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

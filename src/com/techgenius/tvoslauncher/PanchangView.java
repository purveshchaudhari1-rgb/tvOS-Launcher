package com.techgenius.tvoslauncher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.view.View;

import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

final class PanchangView extends View {
    private final Paint title = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint body = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint muted = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private JSONObject data;

    PanchangView(Context context) {
        super(context);
        setLayerType(View.LAYER_TYPE_HARDWARE, null);
        title.setColor(0xFFF8F8FC);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        title.setTextSize(dp(17));
        body.setColor(0xFFF5F5F8);
        body.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        body.setTextSize(dp(14));
        muted.setColor(0xFFB9BBC5);
        muted.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        muted.setTextSize(dp(11));
        line.setColor(0x35FFFFFF);
        line.setStrokeWidth(dp(1));
        setFocusable(false);
        setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        setContentDescription("ગુજરાતી પંચાંગ");
    }

    void setData(JSONObject value) {
        data = value;
        invalidate();
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private String tithiGujarati(int number, String paksha) {
        String[] names = {"", "પડવો", "બીજ", "ત્રીજ", "ચોથ", "પાંચમ", "છઠ્ઠ", "સાતમ",
                "આઠમ", "નોમ", "દશમ", "એકાદશી", "બારસ", "તેરસ", "ચૌદશ", "પૂનમ"};
        if (number == 30) return "અમાસ";
        if (number >= 1 && number <= 15) {
            return (number == 15 ? "" : "શુક્લ ") + names[number];
        }
        int n = number - 15;
        if (n >= 1 && n <= 14) return "કૃષ્ણ " + names[n];
        return "—";
    }

    private String choghadiyaGujarati(String name) {
        if ("Amrit".equalsIgnoreCase(name)) return "અમૃત";
        if ("Shubh".equalsIgnoreCase(name)) return "શુભ";
        if ("Labh".equalsIgnoreCase(name)) return "લાભ";
        if ("Char".equalsIgnoreCase(name)) return "ચર";
        if ("Chal".equalsIgnoreCase(name)) return "ચલ";
        if ("Kaal".equalsIgnoreCase(name)) return "કાળ";
        if ("Udveg".equalsIgnoreCase(name)) return "ઉદ્વેગ";
        if ("Rog".equalsIgnoreCase(name)) return "રોગ";
        return name == null || name.isEmpty() ? "—" : name;
    }

    private String festivalGujarati(String name) {
        if (name == null || name.isEmpty()) return "";
        switch (name) {
            case "Makar Sankranti": return "મકર સંક્રાંતિ / ઉત્તરાયણ";
            case "Vasant Panchami": return "વસંત પંચમી";
            case "Ratha Saptami": return "રથ સપ્તમી";
            case "Maha Shivaratri": return "મહાશિવરાત્રી";
            case "Holika Dahan": return "હોલિકા દહન";
            case "Holi": return "હોળી";
            case "Ram Navami": return "રામ નવમી";
            case "Mahavir Jayanti": return "મહાવીર જયંતિ";
            case "Hanuman Jayanti": return "હનુમાન જયંતિ";
            case "Akshaya Tritiya": return "અખાત્રીજ";
            case "Buddha Purnima": return "બુદ્ધ પૂર્ણિમા";
            case "Ganga Dussehra": return "ગંગા દશેરા";
            case "Vat Savitri": return "વટ સાવિત્રી";
            case "Jagannath Rath Yatra": return "જગન્નાથ રથયાત્રા";
            case "Guru Purnima": return "ગુરુ પૂર્ણિમા";
            case "Nag Panchami": return "નાગ પંચમી";
            case "Janmashtami": return "જન્માષ્ટમી";
            case "Ganesh Chaturthi": return "ગણેશ ચતુર્થી";
            case "Navratri": return "નવરાત્રી";
            case "Dussehra": return "દશેરા";
            case "Diwali": return "દિવાળી";
            case "Dhanteras": return "ધનતેરસ";
            case "Bhai Dooj": return "ભાઈબીજ";
            case "Sharad Purnima": return "શરદ પૂર્ણિમા";
            case "Karva Chauth": return "કરવા ચોથ";
            case "Sakat Chauth": return "સંકટ ચોથ";
            case "Pausha Putrada Ekadashi": return "પોષ પુત્રદા એકાદશી";
            default: return name;
        }
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float x = dp(16), y = dp(25);
        canvas.drawText("આજનું પંચાંગ", x, y, title);
        String date = new SimpleDateFormat("EEEE, d MMMM yyyy", new Locale("gu", "IN"))
                .format(new Date());
        body.setTextSize(dp(12));
        canvas.drawText(date, x, y + dp(22), body);
        body.setTextSize(dp(14));

        if (data == null) {
            canvas.drawText("પંચાંગ માહિતી મેળવી રહ્યા છીએ…", x, y + dp(65), muted);
            return;
        }

        String festival = festivalGujarati(data.optString("festival", ""));
        if (!festival.isEmpty()) {
            canvas.drawText("વિશેષ: " + festival, x, y + dp(47), body);
        }
        canvas.drawLine(x, y + dp(59), getWidth() - x, y + dp(59), line);

        int number = data.optInt("tithiNumber", 0);
        String paksha = data.optString("paksha", "");
        String tithi = tithiGujarati(number, paksha);
        canvas.drawText("તિથિ: " + tithi, x, y + dp(82), body);

        String current = choghadiyaGujarati(data.optString("currentName", ""));
        String currentTime = data.optString("currentStart", "--:--") + " – " + data.optString("currentEnd", "--:--");
        String next = choghadiyaGujarati(data.optString("nextName", ""));
        String nextTime = data.optString("nextStart", "--:--") + " – " + data.optString("nextEnd", "--:--");

        body.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        canvas.drawText("હાલનું: " + current, x, y + dp(112), body);
        body.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        canvas.drawText(currentTime, x + dp(12), y + dp(132), muted);
        body.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        canvas.drawText("આગળનું: " + next, x, y + dp(158), body);
        body.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        canvas.drawText(nextTime, x + dp(12), y + dp(178), muted);

        long synced = data.optLong("syncedAt", 0);
        boolean stale = data.optBoolean("stale", false);
        String syncText = synced > 0
                ? (stale ? "છેલ્લો સાચો ડેટા: " : "સિંક: ")
                    + new SimpleDateFormat("HH:mm", Locale.ROOT).format(new Date(synced))
                : "સિંકની રાહમાં";
        canvas.drawText(syncText, x, y + dp(202), muted);
    }
}

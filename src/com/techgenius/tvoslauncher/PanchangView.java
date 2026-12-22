package com.techgenius.tvoslauncher;

/* SPDX-License-Identifier: AGPL-3.0-only */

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
        if (name.contains(" / ")) {
            StringBuilder translated = new StringBuilder();
            for (String part : name.split(" / ")) {
                String value = festivalGujarati(part.trim());
                if (value.isEmpty()) continue;
                if (translated.length() > 0) translated.append(" / ");
                translated.append(value);
            }
            return translated.toString();
        }
        switch (name) {
            case "Makar Sankranti": return "મકર સંક્રાંતિ / ઉત્તરાયણ";
            case "Karka Sankranti": return "કર્ક સંક્રાંતિ";
            case "Lohri": return "લોહરી";
            case "Thai Pongal": return "થાઈ પોંગલ";
            case "Baisakhi": return "બૈસાખી";
            case "Vasant Panchami": return "વસંત પંચમી";
            case "Ratha Saptami": return "રથ સપ્તમી";
            case "Bhishma Ashtami": return "ભીષ્મ અષ્ટમી";
            case "Maha Shivaratri": return "મહાશિવરાત્રી";
            case "Holika Dahan": return "હોલિકા દહન";
            case "Holi": return "હોળી";
            case "Ugadi": return "ઉગાદી";
            case "Gudi Padwa": return "ગુડી પડવો";
            case "Cheti Chand": return "ચેટીચાંદ";
            case "Gauri Teej": return "ગૌરી ત્રીજ";
            case "Ram Navami": return "રામ નવમી";
            case "Mahavir Jayanti": return "મહાવીર જયંતિ";
            case "Hanuman Jayanti": return "હનુમાન જયંતિ";
            case "Akshaya Tritiya": return "અખાત્રીજ";
            case "Parashurama Jayanti": return "પરશુરામ જયંતિ";
            case "Buddha Purnima": return "બુદ્ધ પૂર્ણિમા";
            case "Ganga Dussehra": return "ગંગા દશેરા";
            case "Vat Savitri": return "વટ સાવિત્રી";
            case "Jagannath Rath Yatra": return "જગન્નાથ રથયાત્રા";
            case "Guru Purnima": return "ગુરુ પૂર્ણિમા";
            case "Nag Panchami": return "નાગ પંચમી";
            case "Hariyali Teej": return "હરિયાળી ત્રીજ";
            case "Raksha Bandhan": return "રક્ષાબંધન";
            case "Kajari Teej": return "કજરી ત્રીજ";
            case "Hartalika Teej": return "હરતાલિકા ત્રીજ";
            case "Ganesh Chaturthi": return "ગણેશ ચતુર્થી";
            case "Rishi Panchami": return "ઋષિ પંચમી";
            case "Radha Ashtami": return "રાધા અષ્ટમી";
            case "Anant Chaturdashi": return "અનંત ચતુર્દશી";
            case "Onam (Thiruvonam)": return "ઓણમ";
            case "Janmashtami": return "જન્માષ્ટમી";
            case "Sharad Navaratri": return "શારદીય નવરાત્રી";
            case "Durga Ashtami": return "દુર્ગા અષ્ટમી";
            case "Maha Navami": return "મહા નવમી";
            case "Dussehra": return "દશેરા";
            case "Sharad Purnima": return "શરદ પૂર્ણિમા";
            case "Karva Chauth": return "કરવા ચોથ";
            case "Ahoi Ashtami": return "અહોઈ અષ્ટમી";
            case "Dhanteras": return "ધનતેરસ";
            case "Narak Chaturdashi": return "નરક ચતુર્દશી";
            case "Diwali": return "દિવાળી";
            case "Govardhan Puja": return "ગોવર્ધન પૂજા";
            case "Bhai Dooj": return "ભાઈબીજ";
            case "Chhath Puja": return "છઠ પૂજા";
            case "Tulsi Vivah": return "તુલસી વિવાહ";
            case "Dev Deepawali": return "દેવ દિવાળી";
            case "Gita Jayanti": return "ગીતા જયંતિ";
            case "Dattatreya Jayanti": return "દત્તાત્રેય જયંતિ";
            case "Putrada Ekadashi": return "પુત્રદા એકાદશી";
            case "Chaitra Navaratri": return "ચૈત્રી નવરાત્રી";
            case "Chaitra Purnima": return "ચૈત્ર પૂર્ણિમા";
            case "Sita Navami": return "સીતા નવમી";
            case "Narasimha Jayanti": return "નૃસિંહ જયંતિ";
            case "Shani Jayanti": return "શનિ જયંતિ";
            case "Vaman Jayanti": return "વામન જયંતિ";
            case "Mahalaya Amavasya": return "મહાલય અમાસ";
            case "Kali Puja": return "કાળી પૂજા";
            case "Skanda Sashti": return "સ્કંદ ષષ્ઠી";
            case "Gopashtami": return "ગોપાષ્ટમી";
            case "Kartik Purnima": return "કાર્તિક પૂર્ણિમા";
            case "Sakat Chauth": return "સંકટ ચોથ";
            default: return name;
        }
    }

    @Override protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        float widest = title.measureText("આજનું પંચાંગ");
        SimpleDateFormat dateFormat = new SimpleDateFormat("EEEE, d MMMM yyyy", new Locale("gu", "IN"));
        dateFormat.setTimeZone(TimeZone.getTimeZone("Asia/Kolkata"));
        body.setTextSize(dp(12));
        widest = Math.max(widest, body.measureText(dateFormat.format(new Date())));
        body.setTextSize(dp(14));
        if (data != null) {
            String festival = festivalGujarati(data.optString("festival", ""));
            if (!festival.isEmpty()) widest = Math.max(widest, body.measureText("વિશેષ: " + festival));
            widest = Math.max(widest, body.measureText("તિથિ: " + tithiGujarati(
                    data.optInt("tithiNumber", 0), data.optString("paksha", ""))));
            widest = Math.max(widest, body.measureText("હાલનું: " +
                    choghadiyaGujarati(data.optString("currentName", ""))));
            widest = Math.max(widest, muted.measureText(data.optString("currentStart", "--:--") +
                    " – " + data.optString("currentEnd", "--:--")) + dp(12));
            widest = Math.max(widest, body.measureText("આગળનું: " +
                    choghadiyaGujarati(data.optString("nextName", ""))));
            widest = Math.max(widest, muted.measureText(data.optString("nextStart", "--:--") +
                    " – " + data.optString("nextEnd", "--:--")) + dp(12));
            SimpleDateFormat syncFormat = new SimpleDateFormat("HH:mm", Locale.ROOT);
            syncFormat.setTimeZone(TimeZone.getTimeZone("Asia/Kolkata"));
            long synced = data.optLong("syncedAt", 0);
            String syncText = synced > 0
                    ? (data.optBoolean("stale", false) ? "છેલ્લો સાચો ડેટા: " : "સિંક: ") +
                        syncFormat.format(new Date(synced))
                    : "સિંકની રાહમાં";
            widest = Math.max(widest, muted.measureText(syncText));
        } else {
            widest = Math.max(widest, muted.measureText("પંચાંગ માહિતી મેળવી રહ્યા છીએ…"));
        }
        int desiredWidth = (int) Math.ceil(widest) + dp(32);
        int width = resolveSize(desiredWidth, widthMeasureSpec);
        int height = resolveSize(dp(230), heightMeasureSpec);
        setMeasuredDimension(width, height);
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float x = dp(16), y = dp(25);
        canvas.drawText("આજનું પંચાંગ", x, y, title);
        SimpleDateFormat dateFormat = new SimpleDateFormat("EEEE, d MMMM yyyy", new Locale("gu", "IN"));
        dateFormat.setTimeZone(TimeZone.getTimeZone("Asia/Kolkata"));
        String date = dateFormat.format(new Date());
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
        SimpleDateFormat syncFormat = new SimpleDateFormat("HH:mm", Locale.ROOT);
        syncFormat.setTimeZone(TimeZone.getTimeZone("Asia/Kolkata"));
        String syncText = synced > 0
                ? (stale ? "છેલ્લો સાચો ડેટા: " : "સિંક: ") + syncFormat.format(new Date(synced))
                : "સિંકની રાહમાં";
        canvas.drawText(syncText, x, y + dp(202), muted);
    }
}

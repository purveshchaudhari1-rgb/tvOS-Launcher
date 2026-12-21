package com.techgenius.tvoslauncher;

final class PanchangEngine {
    static {
        System.loadLibrary("panchang_android");
    }

    private PanchangEngine() {}

    static native String computeNative(int year, int month, int day, int hour, int minute,
            double latitude, double longitude, double altitude, int utcOffsetSeconds);
}

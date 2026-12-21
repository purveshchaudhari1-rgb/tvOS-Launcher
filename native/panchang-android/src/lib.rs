// Android JNI bridge for the Vibzart Panchang Rust engine.
// The upstream Rust modules are fetched at the exact commit pinned in build.sh.
// Copyright (C) 2026 tvOS Launcher contributors.
// SPDX-License-Identifier: AGPL-3.0-only

#[path = "../../../build/panchang-src/crates/panchang-core/src/angles.rs"] pub mod angles;
#[path = "../../../build/panchang-src/crates/panchang-core/src/batch.rs"] pub mod batch;
#[path = "../../../build/panchang-src/crates/panchang-core/src/constants.rs"] pub mod constants;
#[path = "../../../build/panchang-src/crates/panchang-core/src/ephemeris.rs"] pub mod ephemeris;
#[path = "../../../build/panchang-src/crates/panchang-core/src/festival.rs"] pub mod festival;
#[path = "../../../build/panchang-src/crates/panchang-core/src/ffi.rs"] pub mod ffi;
#[path = "../../../build/panchang-src/crates/panchang-core/src/julian.rs"] pub mod julian;
#[path = "../../../build/panchang-src/crates/panchang-core/src/lagna.rs"] pub mod lagna;
#[path = "../../../build/panchang-src/crates/panchang-core/src/lunar_month.rs"] pub mod lunar_month;
#[path = "../../../build/panchang-src/crates/panchang-core/src/muhurat.rs"] pub mod muhurat;
#[path = "../../../build/panchang-src/crates/panchang-core/src/observance.rs"] pub mod observance;
#[path = "../../../build/panchang-src/crates/panchang-core/src/panchang.rs"] pub mod panchang;
#[path = "../../../build/panchang-src/crates/panchang-core/src/samvat.rs"] pub mod samvat;
#[path = "../../../build/panchang-src/crates/panchang-core/src/sankranti.rs"] pub mod sankranti;
#[path = "../../../build/panchang-src/crates/panchang-core/src/search.rs"] pub mod search;
#[path = "../../../build/panchang-src/crates/panchang-core/src/shraddha.rs"] pub mod shraddha;
#[path = "../../../build/panchang-src/crates/panchang-core/src/sun.rs"] pub mod sun;
#[path = "../../../build/panchang-src/crates/panchang-core/src/types.rs"] pub mod types;

use jni::objects::JClass;
use jni::sys::{jdouble, jint, jstring};
use jni::JNIEnv;
use observance::{AdhikaMaasa, Kaala, Priority};
use lunar_month::CalendarSystem;
use std::panic::{catch_unwind, AssertUnwindSafe};
use std::sync::Mutex;

static ENGINE_LOCK: Mutex<()> = Mutex::new(());

fn local_time(jd: f64, offset: i32) -> String {
    let d = julian::jd_to_datetime(jd + offset as f64 / 86400.0);
    format!("{:02}:{:02}", d.hour, d.minute)
}

fn epoch_millis(jd: f64) -> i64 {
    ((jd - 2440587.5) * 86_400_000.0).round() as i64
}

fn weekday(y: i32, m: u32, d: u32) -> u32 {
    let a = (14 - m as i32) / 12;
    let y = y + 4800 - a;
    let m = m as i32 + 12 * a - 3;
    ((d as i32 + (153 * m + 2) / 5 + 365 * y + y / 4 - y / 100 + y / 400 + 2) % 7) as u32
}

fn value_str<'a>(v: &'a serde_yaml::Value, key: &str, default: &'a str) -> &'a str {
    v.get(key).and_then(|x| x.as_str()).unwrap_or(default)
}

fn festival_defs() -> Vec<festival::FestivalDef> {
    let yaml: serde_yaml::Value = serde_yaml::from_str(include_str!("../assets/festivals.yaml"))
        .expect("bundled festival definitions must parse");
    let Some(items) = yaml.get("festivals").and_then(|v| v.as_sequence()) else { return Vec::new(); };
    let mut defs = Vec::new();
    for item in items {
        let regions = item.get("regions").and_then(|v| v.as_sequence());
        let applies = regions.map(|rs| rs.iter().any(|r| {
            r.as_str().map(|s| s == "all" || s == "gujarat").unwrap_or(false)
        })).unwrap_or(true);
        if !applies { continue; }
        let rule = value_str(item, "rule", "");
        let id = value_str(item, "id", "");
        let name = value_str(item, "name", id);
        if id.is_empty() || name.is_empty() || rule.is_empty() { continue; }
        let sankranti_index = item.get("sankranti_index").and_then(|v| v.as_u64()).map(|v| v as u32);
        let nakshatra = item.get("nakshatra").and_then(|v| v.as_u64()).map(|v| v as u32);
        let priority = Priority::from_label(value_str(item, "priority", "paraviddha"));
        let kaala = Kaala::from_label(value_str(item, "kaala", "sunrise"));
        let adhika_maasa = AdhikaMaasa::from_label(value_str(item, "adhika_maasa", "nija"));
        defs.push(festival::FestivalDef {
            id: id.to_string(), name: name.to_string(), rule: rule.to_string(),
            lunar_month: item.get("lunar_month").and_then(|v| v.as_u64()).unwrap_or(0) as u32,
            tithi: item.get("tithi").and_then(|v| v.as_u64()).unwrap_or(0) as u32,
            sankranti_index, nakshatra, priority, kaala,
            vyapti_tie_purva: value_str(item, "vyapti_tie", "para") == "purva",
            day_offset: item.get("day_offset").and_then(|v| v.as_i64()).unwrap_or(0) as i32,
            adhika_maasa,
        });
    }
    defs
}

fn compute_json(
    year: i32, month: u32, day: u32, hour: u32, minute: u32,
    lat: f64, lon: f64, alt: f64, offset: i32,
) -> Result<String, String> {
    let _guard = ENGINE_LOCK.lock().map_err(|_| "engine lock poisoned")?;
    if !lat.is_finite() || !lon.is_finite() || lat.abs() > 90.0 || lon.abs() > 180.0 {
        return Err("invalid location".into());
    }

    let local_now = julian::datetime_to_jd(year, month, day, hour, minute, 0.0);
    let now_jd = local_now - offset as f64 / 86400.0;
    let today_sun = sun::compute_sun_data(year, month, day, lat, lon, alt, offset);
    if !today_sun.sunrise_jd.is_finite() || !today_sun.sunset_jd.is_finite() {
        return Err("sunrise/sunset unavailable for this location".into());
    }

    let panchanga = panchang::compute_at_jd(now_jd);
    let panchanga_with_transitions = panchang::compute(now_jd, weekday(year, month, day));
    let mut window_date = (year, month, day);
    let mut window_weekday = weekday(year, month, day);
    let mut window_sun = today_sun.clone();
    if now_jd < today_sun.sunrise_jd {
        let midnight = julian::midnight_jd(year, month, day, offset);
        let prev_local = julian::jd_to_datetime(midnight + offset as f64 / 86400.0 - 1.0);
        window_date = (prev_local.year, prev_local.month, prev_local.day);
        window_weekday = (window_weekday + 6) % 7;
        window_sun = sun::compute_sun_data(window_date.0, window_date.1, window_date.2, lat, lon, alt, offset);
    }
    if !window_sun.sunrise_jd.is_finite() || !window_sun.sunset_jd.is_finite() {
        return Err("Choghadiya calculation unavailable".into());
    }
    let mut windows = muhurat::choghadiya(
        window_weekday, window_sun.sunrise_jd, window_sun.sunset_jd, window_sun.day_duration_hours,
    );
    let mut current_idx = windows.iter().position(|w| now_jd >= w.start_jd && now_jd < w.end_jd);
    if current_idx.is_none() {
        current_idx = windows.iter().position(|w| w.start_jd > now_jd);
    }
    let Some(idx) = current_idx else { return Err("current Choghadiya unavailable".into()); };
    let current = &windows[idx];
    let current_name = current.name.clone();
    let current_start = current.start_jd;
    let current_end = current.end_jd;
    let mut next = windows.get(idx + 1).map(|w| (w.name.clone(), w.start_jd, w.end_jd));
    if next.is_none() {
        let next_local = julian::jd_to_datetime(
            julian::midnight_jd(window_date.0, window_date.1, window_date.2, offset)
                + offset as f64 / 86400.0 + 1.0
        );
        let next_sun = sun::compute_sun_data(next_local.year, next_local.month, next_local.day, lat, lon, alt, offset);
        if next_sun.sunrise_jd.is_finite() && next_sun.sunset_jd.is_finite() {
            let next_windows = muhurat::choghadiya(
                (window_weekday + 1) % 7, next_sun.sunrise_jd, next_sun.sunset_jd, next_sun.day_duration_hours,
            );
            if let Some(w) = next_windows.first() { next = Some((w.name.clone(), w.start_jd, w.end_jd)); }
        }
    }
    let (next_name, next_start, next_end) = next.ok_or("next Choghadiya unavailable")?;

    let defs = festival_defs();
    let festivals = festival::compute_festivals(&defs, year, lat, lon, alt, offset, CalendarSystem::Amant);
    let festival_name = festivals.iter()
        .filter(|f| f.year == year && f.month == month && f.day == day)
        .map(|f| f.festival_name.clone())
        .collect::<Vec<_>>()
        .join(" / ");

    let result = serde_json::json!({
        "tithiNumber": panchanga.tithi_number,
        "paksha": panchanga.paksha,
        "festival": festival_name,
        "currentName": current_name,
        "currentStart": local_time(current_start, offset),
        "currentEnd": local_time(current_end, offset),
        "currentEndMillis": epoch_millis(current_end),
        "nextName": next_name,
        "nextStart": local_time(next_start, offset),
        "nextEnd": local_time(next_end, offset),
        "nextEndMillis": epoch_millis(next_end),
        "sunrise": local_time(today_sun.sunrise_jd, offset),
        "sunset": local_time(today_sun.sunset_jd, offset),
        "computedAtMillis": epoch_millis(now_jd),
        "tithiEndMillis": epoch_millis(panchanga_with_transitions.tithi.end_jd),
        "nextMidnightMillis": epoch_millis(julian::midnight_jd(year, month, day, offset) + 1.0),
        "locationLat": lat,
        "locationLon": lon
    });
    Ok(result.to_string())
}

#[no_mangle]
pub extern "system" fn Java_com_techgenius_tvoslauncher_PanchangEngine_computeNative(
    mut env: JNIEnv<'_>, _class: JClass<'_>, year: jint, month: jint, day: jint,
    hour: jint, minute: jint, lat: jdouble, lon: jdouble, alt: jdouble, offset: jint,
) -> jstring {
    let value = catch_unwind(AssertUnwindSafe(|| {
        compute_json(year, month as u32, day as u32, hour as u32, minute as u32,
            lat, lon, alt, offset)
    }));
    let output = match value {
        Ok(Ok(s)) => s,
        Ok(Err(e)) => serde_json::json!({"error": e}).to_string(),
        Err(_) => serde_json::json!({"error": "calculation failed"}).to_string(),
    };
    env.new_string(output).map(|s| s.into_raw()).unwrap_or(std::ptr::null_mut())
}

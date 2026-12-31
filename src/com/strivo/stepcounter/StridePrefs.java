package com.strivo.stepcounter;

import android.content.Context;
import android.graphics.Color;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Iterator;
import java.util.Locale;

public class StridePrefs {
    public static final String DEFAULT_ACCENT = "#E30512";
    public static final String[] SWATCHES = new String[]{
            "#E30512", // Red (Default)
            "#CCFF00", // Lime
            "#007BFF", // Blue
            "#22C55E", // Green
            "#F2821E"  // Orange
    };

    private final StrideDatabase db;
    private JSONObject root;

    public StridePrefs(Context context) {
        this.db = StrideDatabase.getInstance(context);
        reload();
    }

    public synchronized void reload() {
        String raw = db.loadStateJson();
        if (raw == null || raw.isEmpty()) {
            root = new JSONObject();
        } else {
            try {
                root = new JSONObject(raw);
            } catch (JSONException e) {
                root = new JSONObject();
            }
        }
        ensureDefaults();
    }

    private void ensureDefaults() {
        try {
            if (!root.has("settings")) root.put("settings", new JSONObject());
            JSONObject s = root.getJSONObject("settings");
            if (!s.has("goal")) s.put("goal", 10000);
            if (!s.has("accentHex")) s.put("accentHex", DEFAULT_ACCENT);
            if (!s.has("theme")) s.put("theme", "dark"); // system | light | dark | midnight | purple | forest
            if (!s.has("homeStyle")) s.put("homeStyle", "classic"); // classic | ring_dashboard | minimal_ring
            if (!s.has("appIcon")) s.put("appIcon", "red"); // red | blue | green | purple | orange | black
            if (!s.has("stepCalibrationPct")) s.put("stepCalibrationPct", 0); // -15..+15
            if (!s.has("fontStyle")) s.put("fontStyle", Fonts.STYLE_IOS_BOLD);
            if (!s.has("language")) s.put("language", "system"); // system | en | hi | es | fr | de | pt | ar | ru
            if (!s.has("flexibleGoals")) s.put("flexibleGoals", false);
            if (!s.has("flexiblePercent")) s.put("flexiblePercent", 70);
            if (!s.has("units")) s.put("units", "metric"); // metric | imperial
            if (!s.has("strideCm")) s.put("strideCm", 76);
            if (!s.has("weightKg")) s.put("weightKg", 70);
            if (!s.has("vehicleFilter")) s.put("vehicleFilter", "high"); // off | low | medium | high
            if (!s.has("hcSyncSteps")) s.put("hcSyncSteps", false);
            if (!s.has("hcSyncCalories")) s.put("hcSyncCalories", false);
            if (!s.has("autoBackup")) s.put("autoBackup", false);
            if (!s.has("backupDirUri")) s.put("backupDirUri", "");
            if (!s.has("backupDirName")) s.put("backupDirName", "");
            if (!s.has("lastAutoBackupDate")) s.put("lastAutoBackupDate", "");
            if (!s.has("notifOngoing")) s.put("notifOngoing", false);
            if (!s.has("notifGoal")) s.put("notifGoal", true);
            if (!s.has("haptics")) s.put("haptics", true);
            if (!s.has("hapticLevel")) s.put("hapticLevel", "medium"); // off | light | medium | strong
            if (!s.has("hapticGoal")) s.put("hapticGoal", true);
            if (!s.has("bgService")) s.put("bgService", true);
            if (!s.has("useSimulator")) s.put("useSimulator", false);
            if (!root.has("profile")) root.put("profile", new JSONObject());
            JSONObject pf = root.getJSONObject("profile");
            if (!pf.has("name")) pf.put("name", "");
            if (!pf.has("username")) pf.put("username", "");
            if (!pf.has("age")) pf.put("age", 0);
            if (!pf.has("heightCm")) pf.put("heightCm", 172);
            if (!pf.has("gender")) pf.put("gender", "");
            if (!pf.has("bio")) pf.put("bio", "");
            if (!pf.has("city")) pf.put("city", "");
            if (!pf.has("tickBadge")) pf.put("tickBadge", "none"); // none | blue | silver | gold
            if (!pf.has("bannerStyle")) pf.put("bannerStyle", "accent"); // accent | midnight | sunset | aurora | obsidian | image
            if (!pf.has("hasDp")) pf.put("hasDp", false);
            if (!pf.has("hasBanner")) pf.put("hasBanner", false);
            if (!root.has("records")) root.put("records", new JSONObject());
            if (!root.has("days")) root.put("days", new JSONObject());
        } catch (JSONException ignored) {
        }
    }

    public synchronized void save() {
        db.saveStateJson(root.toString());
    }

    public synchronized JSONObject settings() {
        try {
            return root.getJSONObject("settings");
        } catch (JSONException e) {
            return new JSONObject();
        }
    }

    public synchronized JSONObject profile() {
        try {
            if (!root.has("profile")) root.put("profile", new JSONObject());
            return root.getJSONObject("profile");
        } catch (JSONException e) {
            return new JSONObject();
        }
    }

    public String getProfileName() { return profile().optString("name", "").trim(); }
    public String getProfileUsername() { return profile().optString("username", "").trim(); }
    public int getProfileAge() { return Math.max(0, Math.min(120, profile().optInt("age", 0))); }
    public int getProfileHeightCm() { return Math.max(100, Math.min(250, profile().optInt("heightCm", 172))); }
    public int getWeightKg() { return Math.max(20, Math.min(300, settings().optInt("weightKg", 70))); }
    public String getProfileGender() { return profile().optString("gender", "").trim(); }
    public String getProfileBio() { return profile().optString("bio", "").trim(); }
    public String getProfileCity() { return profile().optString("city", "").trim(); }
    public String getTickBadge() { return profile().optString("tickBadge", "none"); }
    public String getBannerStyle() { return profile().optString("bannerStyle", "accent"); }
    public boolean hasProfileDp() { return profile().optBoolean("hasDp", false); }
    public boolean hasProfileBanner() { return profile().optBoolean("hasBanner", false); }

    public String getHapticLevel() {
        if (!settings().optBoolean("haptics", true)) return "off";
        String lv = settings().optString("hapticLevel", "medium");
        if ("off".equals(lv) || "light".equals(lv) || "medium".equals(lv) || "strong".equals(lv)) return lv;
        return "medium";
    }

    public void setHapticLevel(String level) {
        try {
            boolean on = !"off".equals(level);
            settings().put("haptics", on);
            settings().put("hapticLevel", level);
            save();
        } catch (JSONException ignored) {}
    }

    public boolean isGoalHapticEnabled() {
        return settings().optBoolean("haptics", true) && settings().optBoolean("hapticGoal", true);
    }

    public void setGoalHapticEnabled(boolean enabled) {
        try {
            settings().put("hapticGoal", enabled);
            save();
        } catch (JSONException ignored) {}
    }

    public synchronized JSONObject days() {
        try {
            return root.getJSONObject("days");
        } catch (JSONException e) {
            return new JSONObject();
        }
    }

    public synchronized String exportJson() {
        try {
            return root.toString(2);
        } catch (JSONException e) {
            return root.toString();
        }
    }

    public synchronized boolean importJson(String json) {
        if (json == null || json.trim().isEmpty()) return false;
        try {
            JSONObject parsed = new JSONObject(json);
            if (!parsed.has("days") && !parsed.has("settings")) return false;
            root = parsed;
            ensureDefaults();
            save();
            return true;
        } catch (JSONException e) {
            return false;
        }
    }

    public synchronized String exportCsv() {
        StringBuilder sb = new StringBuilder("date,steps,walk_steps,run_steps,distance_km,calories_kcal,active_min\n");
        JSONObject days = days();
        java.util.List<String> keys = new java.util.ArrayList<>();
        Iterator<String> it = days.keys();
        while (it.hasNext()) keys.add(it.next());
        java.util.Collections.sort(keys);
        for (String k : keys) {
            JSONObject d = days.optJSONObject(k);
            if (d == null) continue;
            int st = Math.max(0, d.optInt("steps", 0));
            int run = Math.max(0, d.optInt("runSteps", 0));
            int walk = d.has("walkSteps") ? Math.max(0, d.optInt("walkSteps", 0)) : Math.max(0, st - run);
            double km = calcMeters(st) / 1000.0;
            int cal = calcCalories(st);
            int min = Math.round(st / 100f);
            sb.append(k).append(',').append(st).append(',').append(walk).append(',').append(run)
                    .append(',').append(String.format(Locale.US, "%.2f", km))
                    .append(',').append(cal).append(',').append(min).append('\n');
        }
        return sb.toString();
    }

    public static String todayKey() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
    }

    public static String shiftKey(String dateKey, int deltaDays) {
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
            Date dt = sdf.parse(dateKey);
            Calendar cal = Calendar.getInstance();
            if (dt != null) cal.setTime(dt);
            cal.add(Calendar.DAY_OF_YEAR, deltaDays);
            return sdf.format(cal.getTime());
        } catch (Exception e) {
            return todayKey();
        }
    }

    public static String dayLetter(String dateKey) {
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
            Date dt = sdf.parse(dateKey);
            Calendar cal = Calendar.getInstance();
            if (dt != null) cal.setTime(dt);
            String[] letters = {"S", "M", "T", "W", "T", "F", "S"};
            return letters[cal.get(Calendar.DAY_OF_WEEK) - 1];
        } catch (Exception e) {
            return "";
        }
    }

    public static String prettyDate(String dateKey) {
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
            Date dt = sdf.parse(dateKey);
            if (dt != null) {
                return new SimpleDateFormat("d MMMM", Locale.getDefault()).format(dt);
            }
        } catch (Exception ignored) {
        }
        return dateKey;
    }

    public static String prettyDateWithYear(String dateKey) {
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
            Date dt = sdf.parse(dateKey);
            if (dt != null) {
                return new SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(dt);
            }
        } catch (Exception ignored) {
        }
        return dateKey;
    }

    public static String fullDateLabel(String dateKey) {
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
            Date dt = sdf.parse(dateKey);
            if (dt != null) {
                return new SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).format(dt);
            }
        } catch (Exception ignored) {
        }
        return dateKey;
    }

    public static String shortDayName(String dateKey) {
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
            Date dt = sdf.parse(dateKey);
            if (dt != null) {
                return new SimpleDateFormat("EEE", Locale.getDefault()).format(dt).toUpperCase(Locale.getDefault());
            }
        } catch (Exception ignored) {
        }
        return "";
    }

    public static String dateKeyFor(int year, int monthZeroBased, int dayOfMonth) {
        return String.format(Locale.US, "%04d-%02d-%02d", year, monthZeroBased + 1, dayOfMonth);
    }

    public int getGoal() {
        return Math.max(100, Math.min(100000, settings().optInt("goal", 10000)));
    }

    public void setGoal(int goal) {
        try {
            settings().put("goal", Math.max(100, Math.min(100000, goal)));
            save();
        } catch (JSONException ignored) {
        }
    }

    public boolean isFlexibleGoals() {
        return settings().optBoolean("flexibleGoals", false);
    }

    public void setFlexibleGoals(boolean enabled) {
        try {
            settings().put("flexibleGoals", enabled);
            save();
        } catch (JSONException ignored) {
        }
    }

    public int getFlexiblePercent() {
        int p = settings().optInt("flexiblePercent", 70);
        return Math.max(30, Math.min(100, p));
    }

    public void setFlexiblePercent(int pct) {
        try {
            settings().put("flexiblePercent", Math.max(30, Math.min(100, pct)));
            save();
        } catch (JSONException ignored) {
        }
    }

    public int getStreakThreshold() {
        int goal = getGoal();
        if (!isFlexibleGoals()) return goal;
        int pct = getFlexiblePercent();
        return Math.max(1, Math.round(goal * (pct / 100f)));
    }

    public boolean meetsStreakGoal(int steps) {
        return steps >= getStreakThreshold();
    }

    public String getAccentHex() {
        String hex = settings().optString("accentHex", DEFAULT_ACCENT);
        return parseHexSafe(hex) == null ? DEFAULT_ACCENT : normalizeHex(hex);
    }

    public int getAccentColor() {
        Integer c = parseHexSafe(getAccentHex());
        return c != null ? c : Color.parseColor(DEFAULT_ACCENT);
    }

    public boolean setAccentHex(String hex) {
        Integer c = parseHexSafe(hex);
        if (c == null) return false;
        try {
            settings().put("accentHex", normalizeHex(hex));
            save();
            return true;
        } catch (JSONException e) {
            return false;
        }
    }

    public static Integer parseHexSafe(String raw) {
        if (raw == null) return null;
        String s = raw.replaceAll("\\s+", "").toUpperCase(Locale.US);
        if (s.startsWith("0X")) s = s.substring(2);
        if (s.startsWith("#")) s = s.substring(1);
        if (s.length() == 3) {
            s = "" + s.charAt(0) + s.charAt(0)
                    + s.charAt(1) + s.charAt(1)
                    + s.charAt(2) + s.charAt(2);
        } else if (s.length() == 8) {
            // Strip alpha channel so accents are always fully opaque and visible
            s = s.substring(2);
        }
        if (s.length() != 6) return null;
        try {
            int parsed = Color.parseColor("#" + s);
            return 0xFF000000 | (parsed & 0x00FFFFFF);
        } catch (Exception e) {
            return null;
        }
    }

    public static String normalizeHex(String raw) {
        Integer c = parseHexSafe(raw);
        if (c == null) return DEFAULT_ACCENT;
        return String.format(Locale.US, "#%06X", 0xFFFFFF & c);
    }

    public static boolean isColorLight(int color) {
        double lum = (0.299 * Color.red(color) + 0.587 * Color.green(color) + 0.114 * Color.blue(color)) / 255.0;
        return lum > 0.62;
    }

    public String getThemeMode() {
        String m = settings().optString("theme", "dark");
        if ("light".equals(m) || "system".equals(m)) return m;
        return "dark";
    }

    public void setThemeMode(String mode) {
        try {
            if ("light".equals(mode) || "system".equals(mode)) settings().put("theme", mode);
            else settings().put("theme", "dark");
            save();
        } catch (JSONException ignored) {
        }
    }

    public String getThemeDisplayName() {
        String m = getThemeMode();
        if ("light".equals(m)) return "Light";
        if ("system".equals(m)) return "System";
        return "AMOLED Dark";
    }

    public String getHomeStyle() {
        String hs = settings().optString("homeStyle", "classic");
        if ("ring_dashboard".equals(hs) || "minimal_ring".equals(hs)) return hs;
        return "classic";
    }

    public void setHomeStyle(String style) {
        try {
            if ("ring_dashboard".equals(style) || "minimal_ring".equals(style)) {
                settings().put("homeStyle", style);
            } else {
                settings().put("homeStyle", "classic");
            }
            save();
        } catch (JSONException ignored) {
        }
    }

    public String getHomeStyleDisplayName() {
        String hs = getHomeStyle();
        if ("ring_dashboard".equals(hs)) return "Ring Dashboard";
        if ("minimal_ring".equals(hs)) return "Minimal Ring";
        return "Classic Fill";
    }

    public int getStepCalibrationPct() {
        int pct = settings().optInt("stepCalibrationPct", 0);
        return Math.max(-15, Math.min(15, pct));
    }

    public void setStepCalibrationPct(int pct) {
        try {
            settings().put("stepCalibrationPct", Math.max(-15, Math.min(15, pct)));
            save();
        } catch (JSONException ignored) {
        }
    }

    public String getFontStyle() {
        String s = settings().optString("fontStyle", Fonts.STYLE_IOS_BOLD);
        return Fonts.sanitizeStyle(s);
    }

    public void setFontStyle(String style) {
        try {
            settings().put("fontStyle", Fonts.sanitizeStyle(style));
            save();
        } catch (JSONException ignored) {
        }
    }

    public static final String[] APP_ICON_IDS = new String[]{
            "red", "rose", "orange", "gold",
            "lime", "green", "teal", "blue",
            "indigo", "purple", "pink", "black"
    };

    public static final String[] APP_ICON_NAMES = new String[]{
            "Red", "Rose", "Orange", "Gold",
            "Lime", "Green", "Teal", "Blue",
            "Indigo", "Purple", "Pink", "Black"
    };

    public static final String[] APP_ICON_HEXES = new String[]{
            "#F50004", "#E11D48", "#FF6B00", "#F5B700",
            "#A3E635", "#22C55E", "#14B8A6", "#007BFF",
            "#6366F1", "#A855F7", "#EC4899", "#1C1C21"
    };

    public static String nearestAppIconForHex(String rawHex) {
        Integer c = parseHexSafe(rawHex);
        if (c == null) return "red";
        int r1 = Color.red(c), g1 = Color.green(c), b1 = Color.blue(c);
        int bestIdx = 0;
        double bestDist = Double.MAX_VALUE;
        for (int i = 0; i < APP_ICON_HEXES.length; i++) {
            int p = Color.parseColor(APP_ICON_HEXES[i]);
            int r2 = Color.red(p), g2 = Color.green(p), b2 = Color.blue(p);
            double rMean = (r1 + r2) * 0.5;
            double dr = r1 - r2, dg = g1 - g2, db = b1 - b2;
            // Perceptual redmean color distance gives accurate visual hue matching
            double d = (2.0 + rMean / 256.0) * dr * dr
                    + 4.0 * dg * dg
                    + (2.0 + (255.0 - rMean) / 256.0) * db * db;
            if (d < bestDist) {
                bestDist = d;
                bestIdx = i;
            }
        }
        return APP_ICON_IDS[bestIdx];
    }

    public static String getAppIconHex(String iconId) {
        for (int i = 0; i < APP_ICON_IDS.length; i++) {
            if (APP_ICON_IDS[i].equals(iconId)) return APP_ICON_HEXES[i];
        }
        return APP_ICON_HEXES[0];
    }

    public String getAppIcon() {
        String icon = settings().optString("appIcon", "red");
        for (String valid : APP_ICON_IDS) {
            if (valid.equals(icon)) return icon;
        }
        return "red";
    }

    public void setAppIcon(String icon) {
        try {
            settings().put("appIcon", icon);
            save();
        } catch (JSONException ignored) {
        }
    }

    public String getLanguage() {
        return settings().optString("language", "system");
    }

    public String getEffectiveLanguage() {
        String lang = getLanguage();
        if (!"system".equals(lang)) return lang;
        String sys = Locale.getDefault().getLanguage().toLowerCase(Locale.US);
        if (sys.startsWith("hi")) return "hi";
        if (sys.startsWith("es")) return "es";
        if (sys.startsWith("fr")) return "fr";
        if (sys.startsWith("de")) return "de";
        if (sys.startsWith("pt")) return "pt";
        if (sys.startsWith("ar")) return "ar";
        if (sys.startsWith("ru")) return "ru";
        if (sys.startsWith("zh")) return "zh";
        if (sys.startsWith("bn")) return "bn";
        if (sys.startsWith("ur")) return "ur";
        if (sys.startsWith("id") || sys.startsWith("in")) return "id";
        if (sys.startsWith("ja")) return "ja";
        if (sys.startsWith("ko")) return "ko";
        if (sys.startsWith("tr")) return "tr";
        if (sys.startsWith("it")) return "it";
        return "en";
    }

    public String getLanguageDisplayName() {
        String lang = getLanguage();
        if ("en".equals(lang)) return "English";
        if ("hi".equals(lang)) return "हिन्दी (Hindi)";
        if ("es".equals(lang)) return "Español (Spanish)";
        if ("fr".equals(lang)) return "Français (French)";
        if ("de".equals(lang)) return "Deutsch (German)";
        if ("pt".equals(lang)) return "Português (Portuguese)";
        if ("ar".equals(lang)) return "العربية (Arabic)";
        if ("ru".equals(lang)) return "Русский (Russian)";
        if ("zh".equals(lang)) return "中文 (Chinese)";
        if ("bn".equals(lang)) return "বাংলা (Bengali)";
        if ("ur".equals(lang)) return "اردو (Urdu)";
        if ("id".equals(lang)) return "Bahasa Indonesia";
        if ("ja".equals(lang)) return "日本語 (Japanese)";
        if ("ko".equals(lang)) return "한국어 (Korean)";
        if ("tr".equals(lang)) return "Türkçe (Turkish)";
        if ("it".equals(lang)) return "Italiano (Italian)";
        return "System default";
    }

    public void setLanguage(String lang) {
        try {
            settings().put("language", lang);
            save();
        } catch (JSONException ignored) {
        }
    }

    public boolean isHindi() {
        return "hi".equals(getEffectiveLanguage());
    }

    public String tr(String en, String hi) {
        String l = getEffectiveLanguage();
        if ("hi".equals(l)) return hi;
        if ("en".equals(l)) return en;
        String mapped = Translations.get(en, l);
        return mapped != null ? mapped : en;
    }

    public boolean isImperial() {
        return "imperial".equals(settings().optString("units", "metric"));
    }

    public double calcMeters(int steps) {
        int strideCm = Math.max(30, Math.min(140, settings().optInt("strideCm", 76)));
        return (steps * strideCm) / 100.0;
    }

    public String formatDistance(int steps) {
        double m = calcMeters(steps);
        if (isImperial()) {
            return String.format(Locale.US, "%.2f mi", m / 1609.344);
        }
        return String.format(Locale.US, "%.2f km", m / 1000.0);
    }

    public int calcCalories(int steps) {
        int weightKg = Math.max(25, Math.min(300, settings().optInt("weightKg", 70)));
        double km = calcMeters(steps) / 1000.0;
        return (int) Math.round(km * weightKg * 0.57);
    }

    public int calcActiveMinutes(int steps) {
        return Math.round(steps / 100f);
    }

    public String formatActive(int steps) {
        int m = calcActiveMinutes(steps);
        if (m < 60) return m + "m";
        return (m / 60) + "h " + (m % 60) + "m";
    }

    public synchronized JSONObject ensureDay(String key) {
        JSONObject days = days();
        JSONObject day = days.optJSONObject(key);
        if (day == null) {
            day = new JSONObject();
            try {
                day.put("steps", 0);
                day.put("walkSteps", 0);
                day.put("runSteps", 0);
                JSONArray h = new JSONArray();
                for (int i = 0; i < 24; i++) h.put(0);
                day.put("hourly", h);
                day.put("logs", new JSONArray());
                day.put("goalCelebrated", false);
                days.put(key, day);
            } catch (JSONException ignored) {
            }
        }
        return day;
    }

    public synchronized int getStepsForDay(String key) {
        JSONObject d = days().optJSONObject(key);
        return d != null ? Math.max(0, d.optInt("steps", 0)) : 0;
    }

    public synchronized int[] getWalkRunToday() {
        JSONObject d = ensureDay(todayKey());
        int total = Math.max(0, d.optInt("steps", 0));
        int run = Math.max(0, d.optInt("runSteps", 0));
        int walk = d.has("walkSteps") ? Math.max(0, d.optInt("walkSteps", 0)) : Math.max(0, total - run);
        if (walk + run != total) {
            walk = Math.max(0, total - run);
        }
        return new int[]{walk, run};
    }

    // 4 buckets: NIGHT (0-5), MORNING (6-11), AFTERNOON (12-17), EVENING (18-23)
    public synchronized int[] getHourlyBucketsToday() {
        JSONObject d = days().optJSONObject(todayKey());
        if (d == null) return new int[]{0, 0, 0, 0};
        int total = Math.max(0, d.optInt("steps", 0));
        if (total == 0) return new int[]{0, 0, 0, 0};

        JSONArray h = d.optJSONArray("hourly");
        int[] out = new int[4];
        if (h != null) {
            for (int i = 0; i < Math.min(24, h.length()); i++) {
                out[i / 6] += Math.max(0, h.optInt(i, 0));
            }
        }
        // Strict period isolation: never dump unbucketed totals into the current hour.
        // If legacy DB entries exceed today's total, trim excess from the largest bucket(s)
        // so valid counts in smaller periods remain untouched.
        int excess = (out[0] + out[1] + out[2] + out[3]) - total;
        while (excess > 0) {
            int maxIdx = 0;
            for (int i = 1; i < 4; i++) {
                if (out[i] > out[maxIdx]) maxIdx = i;
            }
            if (out[maxIdx] <= 0) break;
            int cut = Math.min(excess, out[maxIdx]);
            out[maxIdx] -= cut;
            excess -= cut;
        }
        return out;
    }

    public synchronized boolean addSteps(String key, int delta, boolean isRun, String label) {
        synchronized (db) {
            reload();
            JSONObject d = ensureDay(key);
            int prev = Math.max(0, d.optInt("steps", 0));
            int next = Math.max(0, prev + delta);
            int applied = next - prev;
            if (applied == 0) return false;
            try {
                Calendar nowCal = Calendar.getInstance();
                d.put("steps", next);
                int walk = d.optInt("walkSteps", prev);
                int run = d.optInt("runSteps", 0);
                if (isRun) {
                    run = Math.max(0, run + applied);
                } else {
                    walk = Math.max(0, walk + applied);
                }
                if (walk + run > next) walk = Math.max(0, next - run);
                d.put("walkSteps", walk);
                d.put("runSteps", run);

                JSONArray h = d.optJSONArray("hourly");
                if (h == null || h.length() != 24) {
                    h = new JSONArray();
                    for (int i = 0; i < 24; i++) h.put(0);
                    d.put("hourly", h);
                }
                int hr = nowCal.get(Calendar.HOUR_OF_DAY);
                h.put(hr, Math.max(0, h.optInt(hr, 0) + applied));

                JSONArray logs = d.optJSONArray("logs");
                if (logs == null) {
                    logs = new JSONArray();
                    d.put("logs", logs);
                }
                JSONObject entry = new JSONObject();
                entry.put("id", "m_" + nowCal.getTimeInMillis());
                entry.put("ts", nowCal.getTimeInMillis());
                entry.put("delta", applied);
                entry.put("label", label != null ? label : (isRun ? "Run" : "Walk"));
                JSONArray updated = new JSONArray();
                updated.put(entry);
                for (int i = 0; i < Math.min(logs.length(), 49); i++) updated.put(logs.opt(i));
                d.put("logs", updated);

                int goal = getGoal();
                boolean justCompleted = prev < goal && next >= goal && !d.optBoolean("goalCelebrated", false);
                d.put("goalCelebrated", next >= goal);
                save();
                return justCompleted;
            } catch (JSONException e) {
                return false;
            }
        }
    }

    public synchronized void setStepsForDay(String key, int target) {
        synchronized (db) {
            reload();
            int val = Math.max(0, target);
            JSONObject d = ensureDay(key);
            try {
                int run = Math.round(val * 0.08f);
                int walk = val - run;
                d.put("steps", val);
                d.put("walkSteps", walk);
                d.put("runSteps", run);
                JSONArray h = d.optJSONArray("hourly");
                if (h == null || h.length() != 24 || val == 0) {
                    h = new JSONArray();
                    for (int i = 0; i < 24; i++) h.put(0);
                    if (val > 0) {
                        int hr = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
                        h.put(hr, val);
                    }
                    d.put("hourly", h);
                } else {
                    int[] hours = new int[24];
                    int sum = 0;
                    for (int i = 0; i < 24; i++) {
                        hours[i] = Math.max(0, h.optInt(i, 0));
                        sum += hours[i];
                    }
                    if (sum == 0 || val > sum) {
                        int hr = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
                        hours[hr] += (val - sum);
                    } else if (val < sum) {
                        // Trim excess strictly from the largest hour(s) so other periods keep exact counts
                        int excess = sum - val;
                        while (excess > 0) {
                            int maxIdx = 0;
                            for (int i = 1; i < 24; i++) {
                                if (hours[i] > hours[maxIdx]) maxIdx = i;
                            }
                            if (hours[maxIdx] <= 0) break;
                            int cut = Math.min(excess, hours[maxIdx]);
                            hours[maxIdx] -= cut;
                            excess -= cut;
                        }
                    }
                    for (int i = 0; i < 24; i++) h.put(i, hours[i]);
                    d.put("hourly", h);
                }
                d.put("goalCelebrated", val >= getGoal());
                save();
            } catch (JSONException ignored) {
            }
        }
    }

    public synchronized void resetToday() {
        synchronized (db) {
            reload();
            try {
                days().remove(todayKey());
                ensureDay(todayKey());
                save();
            } catch (Exception ignored) {
            }
        }
    }

    public synchronized void resetAll() {
        synchronized (db) {
            reload();
            try {
                root.put("days", new JSONObject());
                root.put("records", new JSONObject());
                ensureDay(todayKey());
                save();
            } catch (JSONException ignored) {
            }
        }
    }

    public synchronized int getCurrentStreak() {
        String today = todayKey();
        int threshold = getStreakThreshold();
        int cur = 0;
        String ptr;
        if (getStepsForDay(today) >= threshold) {
            cur = 1;
            ptr = shiftKey(today, -1);
        } else {
            // Keep yesterday's active streak visible until today ends
            ptr = shiftKey(today, -1);
        }
        for (int i = 0; i < 3650; i++) {
            int s = getStepsForDay(ptr);
            if (s >= threshold) {
                cur++;
                ptr = shiftKey(ptr, -1);
            } else {
                break;
            }
        }
        return cur;
    }

    public synchronized int getBestStreak() {
        int threshold = getStreakThreshold();
        java.util.List<String> keys = new java.util.ArrayList<>();
        Iterator<String> it = days().keys();
        while (it.hasNext()) keys.add(it.next());
        java.util.Collections.sort(keys);
        int best = 0, run = 0;
        String prev = null;
        for (String k : keys) {
            int s = getStepsForDay(k);
            if (s >= threshold) {
                if (prev != null && shiftKey(prev, 1).equals(k)) run++;
                else run = 1;
                prev = k;
                if (run > best) best = run;
            } else {
                run = 0;
                prev = null;
            }
        }
        return Math.max(best, getCurrentStreak());
    }

    public synchronized int[] getRangeSummary(int daysBack) {
        String today = todayKey();
        int goal = getGoal();
        int total = 0;
        int activeDays = 0;
        int goalsMet = 0;
        int threshold = getStreakThreshold();
        for (int i = 0; i < daysBack; i++) {
            String k = shiftKey(today, -i);
            int s = getStepsForDay(k);
            total += s;
            if (s > 0) activeDays++;
            if (s >= threshold) goalsMet++;
        }
        int avg = activeDays > 0 ? Math.round(total / (float) activeDays) : 0;
        return new int[]{total, activeDays, goalsMet, avg};
    }

    public synchronized int getWalkForDay(String key) {
        JSONObject d = days().optJSONObject(key);
        if (d == null) return 0;
        int total = Math.max(0, d.optInt("steps", 0));
        int run = Math.max(0, d.optInt("runSteps", 0));
        return d.has("walkSteps") ? Math.max(0, d.optInt("walkSteps", 0)) : Math.max(0, total - run);
    }

    public synchronized int getRunForDay(String key) {
        JSONObject d = days().optJSONObject(key);
        return d != null ? Math.max(0, d.optInt("runSteps", 0)) : 0;
    }

    public synchronized int getLifetimeSteps() {
        int total = 0;
        Iterator<String> it = days().keys();
        while (it.hasNext()) {
            total += getStepsForDay(it.next());
        }
        return total;
    }

    public synchronized String[] getBestDayAndDate() {
        int best = 0;
        String bestKey = "—";
        Iterator<String> it = days().keys();
        while (it.hasNext()) {
            String k = it.next();
            int s = getStepsForDay(k);
            if (s > best) {
                best = s;
                bestKey = k;
            }
        }
        return new String[]{String.valueOf(best), bestKey};
    }

    private void putDayStepsNoSave(String key, int val) {
        val = Math.max(0, val);
        JSONObject d = ensureDay(key);
        try {
            int run = Math.round(val * 0.09f);
            int walk = val - run;
            d.put("steps", val);
            d.put("walkSteps", walk);
            d.put("runSteps", run);
            JSONArray h = new JSONArray();
            for (int i = 0; i < 24; i++) h.put(0);
            h.put(8, Math.round(val * 0.28f));
            h.put(13, Math.round(val * 0.22f));
            h.put(18, val - Math.round(val * 0.28f) - Math.round(val * 0.22f));
            d.put("hourly", h);
            d.put("goalCelebrated", val >= getGoal());
        } catch (JSONException ignored) {
        }
    }

    public synchronized void loadSampleData() {
        String t = todayKey();
        int[] samples = {989, 1431, 1210, 1080, 6420, 10240, 8150};
        for (int i = 1; i <= samples.length; i++) {
            String k = shiftKey(t, -i);
            if (getStepsForDay(k) == 0) {
                putDayStepsNoSave(k, samples[i - 1]);
            }
        }
        if (getStepsForDay(t) == 0) {
            putDayStepsNoSave(t, 4520);
        }
        save();
    }

    public synchronized void loadYearSampleData() {
        String t = todayKey();
        java.util.Random rng = new java.util.Random(42L);
        int goal = getGoal();
        for (int i = 1; i <= 364; i++) {
            String k = shiftKey(t, -i);
            if (getStepsForDay(k) > 0) continue;
            // Realistic mix: ~10% rest/low days, ~55% moderate days, ~35% goal-met days
            int roll = rng.nextInt(100);
            int steps;
            if (roll < 8) steps = 0;
            else if (roll < 20) steps = 800 + rng.nextInt(2500);
            else if (roll < 62) steps = (int) (goal * (0.45f + rng.nextFloat() * 0.50f));
            else steps = (int) (goal * (1.0f + rng.nextFloat() * 0.55f));
            if (steps > 0) putDayStepsNoSave(k, steps);
        }
        if (getStepsForDay(t) == 0) {
            putDayStepsNoSave(t, Math.round(goal * 0.54f));
        }
        save();
    }

    public synchronized String getDbSummary() {
        long bytes = db.getDbSizeBytes();
        double kb = Math.max(0.1, bytes / 1024.0);
        return db.getDayCount() + " days · " + String.format(Locale.US, "%.1f KB", kb);
    }
}

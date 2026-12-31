package com.strivo.stepcounter;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.appwidget.AppWidgetManager;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Rect;
import android.graphics.drawable.GradientDrawable;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.provider.DocumentsContract;
import android.provider.Settings;
import android.text.InputType;
import android.view.Display;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity implements SensorEventListener {
    private static final String PREFS_NAME = "strivo_prefs";
    private static final String KEY_LAST_HW_COUNTER = "last_hw_counter";
    private static final String KEY_TRACKING_ENABLED = "tracking_enabled";
    private static final String KEY_BG_ENABLED = "bg_service_enabled";

    private static final int REQ_ACTIVITY_REC = 1001;
    private static final int REQ_NOTIF = 1002;
    private static final int REQ_HC = 1003;
    private static final int REQ_EXPORT_JSON = 2001;
    private static final int REQ_IMPORT_JSON = 2002;
    private static final int REQ_EXPORT_CSV = 2003;
    private static final int REQ_PICK_DIR = 2004;
    private static final int REQ_PICK_DP = 2005;
    private static final int REQ_PICK_BANNER = 2006;

    private static final int TAB_TODAY = 0;
    private static final int TAB_STATS = 1;
    private static final int TAB_SETTINGS = 2;
    private static final int TAB_GOAL = 3;
    private static final int TAB_HISTORY = 4;
    private static final int TAB_SET_APPEARANCE = 10;
    private static final int TAB_SET_FONTS = 11;
    private static final int TAB_SET_GOALS = 12;
    private static final int TAB_SET_UNITS = 13;
    private static final int TAB_SET_MOTION = 14;
    private static final int TAB_SET_HEALTH = 15;
    private static final int TAB_SET_BACKUP = 16;
    private static final int TAB_SET_TOOLS = 17;
    private static final int TAB_SET_ABOUT = 18;
    private static final int TAB_SET_PROFILE = 19;
    private static final int TAB_SET_VIBRATION = 20;
    private static final int TAB_SET_NOTIFS = 21;

    private static final String REPO_URL = "https://github.com/rachitsharma029/Strivo";
    private static final String DEV_INSTAGRAM_URL = "https://www.instagram.com/rachitsharma029";
    private static final String SUPPORT_CHAI_URL = "https://buymeachai.ezee.li/rachitsharma029";
    private static final String DEV_HANDLE = "@RachitSharma029";
    private static final String APP_VERSION_LABEL = "v1.0.2";

    private int activeTab = TAB_TODAY;
    private int goalReturnTab = TAB_TODAY;
    private boolean profileEditMode = false;
    private boolean draftInit = false;
    private String draftName = "", draftUser = "", draftBio = "", draftCity = "", draftGender = "";
    private String draftAgeStr = "", draftWtStr = "", draftHtStr = "";
    private String draftTick = "none", draftBannerStyle = "accent";
    private boolean draftHasDp = false, draftHasBanner = false;
    private boolean draftDpDirty = false, draftBannerDirty = false;
    private boolean pendingScrollToCalendar = false;
    private ScrollView activeScroll;
    private int lastScrollTab = -1;
    private int lastScrollY = 0;
    private View settingsHubView;
    private String settingsHubSig = "";
    private int settingsHubScrollY = 0;
    private int lastPillTab = -1;
    private android.animation.AnimatorSet activeTransition;
    private View transitioningOutView;
    private final android.view.animation.PathInterpolator smoothCurve =
            new android.view.animation.PathInterpolator(0.22f, 1.0f, 0.36f, 1.0f);
    private final android.view.animation.OvershootInterpolator springCurve =
            new android.view.animation.OvershootInterpolator(1.15f);
    private StridePrefs sp;
    private SharedPreferences sysPrefs;
    private SensorManager sensorManager;
    private Sensor stepCounterSensor;
    private Sensor accelerometerSensor;
    private boolean receiverRegistered = false;
    private boolean isFgSensorRegistered = false;
    private float accelGravity = 9.81f;
    private float accelDynamicSmooth = 0f;
    private boolean accelAbove = false;
    private long lastAccelStepTime = 0L;
    private int pendingConfirmSteps = 0;
    private long lastStepEventMs = 0L;

    // Calendar & 1-Year History state
    private int calYear;
    private int calMonthZero;
    private String selectedDateKey = "";
    private int calViewMode = 0; // 0 = month grid, 1 = 1-year heatmap
    private int historyFilter = 0; // 0 = active days, 1 = goal met, 2 = all 365 days

    // Root views
    private FrameLayout windowRoot;
    private View statusSpacer;
    private View navSpacer;
    private FrameLayout contentHost;
    private FrameLayout bottomNavWrap;
    private LinearLayout bottomNav;
    private LinearLayout navTodayTab, navStatsTab, navSettingsTab;
    private View navTodayIcon, navStatsIcon, navSettingsIcon;
    private TextView navTodayBtn, navStatsBtn, navSettingsBtn;

    // Today screen references for fast live updates
    private FrameLayout todayView;
    private WaveFillView waveView;
    private TextView tvGoalLabel, tvGoalVal, tvRemLabel, tvRemVal;
    private TextView tvHeroSteps, tvDailyStepsLabel;
    private TextView tvDistVal, tvDistLbl, tvCalVal, tvCalLbl, tvActiveVal, tvActiveLbl;
    private View ivDist, ivCal, ivActive;

    // Walk simulator
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private boolean simRunning = false;
    private final Runnable simRunnable = new Runnable() {
        @Override public void run() {
            if (!simRunning) return;
            boolean isRun = (Math.random() < 0.08);
            onNewSteps(1, isRun, isRun ? "Run (sim)" : "Walk (sim)");
            mainHandler.postDelayed(this, isRun ? 380L : 520L);
        }
    };

    private final BroadcastReceiver bgReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            if (intent == null || !StepCounterService.ACTION_STEPS_UPDATED.equals(intent.getAction())) return;
            sp.reload();
            refreshCurrentView();
        }
    };

    private final Runnable widgetSyncRunnable = () -> {
        try { syncWidgetsAndNotif(); } catch (Exception ignored) {}
    };

    private void scheduleWidgetsAndNotif() {
        mainHandler.removeCallbacks(widgetSyncRunnable);
        mainHandler.postDelayed(widgetSyncRunnable, 140L);
    }

    private void enableHighRefreshRate() {
        if (Build.VERSION.SDK_INT < 23) return;
        try {
            Window w = getWindow();
            if (w == null) return;
            Display display = (Build.VERSION.SDK_INT >= 30) ? getDisplay() : getWindowManager().getDefaultDisplay();
            if (display == null) return;
            Display.Mode cur = display.getMode();
            Display.Mode[] modes = display.getSupportedModes();
            if (cur == null || modes == null) return;
            Display.Mode best = cur;
            for (Display.Mode m : modes) {
                if (m.getPhysicalWidth() == cur.getPhysicalWidth()
                        && m.getPhysicalHeight() == cur.getPhysicalHeight()
                        && m.getRefreshRate() > best.getRefreshRate() + 0.5f) {
                    best = m;
                }
            }
            WindowManager.LayoutParams lp = w.getAttributes();
            if (lp != null && lp.preferredDisplayModeId != best.getModeId()) {
                lp.preferredDisplayModeId = best.getModeId();
                w.setAttributes(lp);
            }
        } catch (Exception ignored) {
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        enableHighRefreshRate();
        Fonts.init(this);
        Icons.init(this);
        sp = new StridePrefs(this);
        Fonts.setStyle(sp.getFontStyle());
        sysPrefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        if (sensorManager != null) {
            stepCounterSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER);
            accelerometerSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        }
        NotificationHelper.ensureChannels(this);

        Calendar now = Calendar.getInstance();
        calYear = now.get(Calendar.YEAR);
        calMonthZero = now.get(Calendar.MONTH);
        selectedDateKey = StridePrefs.todayKey();

        buildShell();
        setContentView(windowRoot);
        renderTab(TAB_TODAY, false);

        // Request activity recognition once cleanly on Android 10+ so auto-tracking starts immediately
        if (Build.VERSION.SDK_INT >= 29 && stepCounterSensor != null && !hasActivityPerm()) {
            requestPermissions(new String[]{Manifest.permission.ACTIVITY_RECOGNITION}, REQ_ACTIVITY_REC);
        } else {
            ensureTrackingActive();
        }

        // Handle Health Connect privacy rationale launch intent
        Intent launch = getIntent();
        if (launch != null && ("androidx.health.ACTION_SHOW_PERMISSIONS_RATIONALE".equals(launch.getAction())
                || Intent.ACTION_VIEW_PERMISSION_USAGE.equals(launch.getAction()))) {
            showPrivacyDialog();
        }
    }

    private boolean isDarkTheme() {
        String mode = sp.getThemeMode();
        if ("light".equals(mode)) return false;
        if ("system".equals(mode)) {
            return (getResources().getConfiguration().uiMode
                    & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        }
        return true; // AMOLED dark
    }

    private int bgColor() {
        return isDarkTheme() ? 0xFF000000 : 0xFFFFFFFF;
    }

    private int cardColor() {
        return isDarkTheme() ? 0xFF0D0D10 : 0xFFF4F4F5;
    }

    private int innerCardColor() {
        return isDarkTheme() ? 0xFF050507 : 0xFFEAEAEF;
    }

    private int pillBgColor() {
        return isDarkTheme() ? 0xFF1B1B1F : 0xFFE4E4E7;
    }

    private int textPrimary() {
        return isDarkTheme() ? 0xFFFFFFFF : 0xFF09090B;
    }

    private int textMuted() {
        return isDarkTheme() ? 0xFF909096 : 0xFF6B7280;
    }

    private int trackColor() {
        return isDarkTheme() ? 0xFF202025 : 0xFFE0E0E5;
    }

    private int dialogBgColor() {
        return isDarkTheme() ? 0xFF050507 : 0xFFFFFFFF;
    }

    private int dialogBorderColor() {
        return isDarkTheme() ? 0xFF202026 : 0xFFE4E4E7;
    }

    private int accentColor() { return sp.getAccentColor(); }
    private int onAccentColor() { return StridePrefs.isColorLight(accentColor()) ? 0xFF000000 : 0xFFFFFFFF; }

    private void buildShell() {
        windowRoot = new FrameLayout(this);
        windowRoot.setBackgroundColor(bgColor());

        LinearLayout shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));

        // Explicit spacer views guarantee zero overlap with Android status bar / cutout / gesture bar
        statusSpacer = new View(this);
        statusSpacer.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0));

        contentHost = new FrameLayout(this);
        contentHost.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        navSpacer = new View(this);
        navSpacer.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0));

        shell.addView(statusSpacer);
        shell.addView(contentHost);
        shell.addView(navSpacer);
        windowRoot.addView(shell);

        // Floating pill navigation bar at bottom: Today | Stats | Settings
        bottomNavWrap = new FrameLayout(this);
        FrameLayout.LayoutParams wrapLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
        bottomNavWrap.setPadding(UIHelper.dp(this, 22), 0, UIHelper.dp(this, 22), UIHelper.dp(this, 14));
        bottomNavWrap.setLayoutParams(wrapLp);

        bottomNav = new LinearLayout(this);
        bottomNav.setOrientation(LinearLayout.HORIZONTAL);
        bottomNav.setGravity(Gravity.CENTER_VERTICAL);
        bottomNav.setPadding(UIHelper.dp(this, 6), UIHelper.dp(this, 6), UIHelper.dp(this, 6), UIHelper.dp(this, 6));
        bottomNav.setElevation(UIHelper.dp(this, 10));
        FrameLayout.LayoutParams navLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, UIHelper.dp(this, 60), Gravity.CENTER_HORIZONTAL);
        bottomNav.setLayoutParams(navLp);

        LinearLayout t1 = makePillNavItem(Icons.Kind.HOME, sp.tr("Today", "आज"), TAB_TODAY);
        navTodayTab = t1; navTodayIcon = t1.getChildAt(0); navTodayBtn = (TextView) t1.getChildAt(1);
        LinearLayout t2 = makePillNavItem(Icons.Kind.BAR_CHART, sp.tr("Stats", "आँकड़े"), TAB_STATS);
        navStatsTab = t2; navStatsIcon = t2.getChildAt(0); navStatsBtn = (TextView) t2.getChildAt(1);
        LinearLayout t3 = makePillNavItem(Icons.Kind.GEAR, sp.tr("Settings", "सेटिंग्स"), TAB_SETTINGS);
        navSettingsTab = t3; navSettingsIcon = t3.getChildAt(0); navSettingsBtn = (TextView) t3.getChildAt(1);

        bottomNav.addView(t1);
        bottomNav.addView(t2);
        bottomNav.addView(t3);
        bottomNavWrap.addView(bottomNav);
        windowRoot.addView(bottomNavWrap);

        windowRoot.setOnApplyWindowInsetsListener((view, insets) -> {
            int top, bottom, left, right;
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets sys = insets.getInsets(
                        WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
                top = sys.top; bottom = sys.bottom; left = sys.left; right = sys.right;
            } else {
                top = insets.getSystemWindowInsetTop(); bottom = insets.getSystemWindowInsetBottom();
                left = insets.getSystemWindowInsetLeft(); right = insets.getSystemWindowInsetRight();
            }
            ViewGroup.LayoutParams tl = statusSpacer.getLayoutParams();
            if (tl.height != top) { tl.height = top; statusSpacer.setLayoutParams(tl); }
            ViewGroup.LayoutParams bl = navSpacer.getLayoutParams();
            if (bl.height != bottom) { bl.height = bottom; navSpacer.setLayoutParams(bl); }
            shell.setPadding(left, 0, right, 0);
            FrameLayout.LayoutParams nl = (FrameLayout.LayoutParams) bottomNavWrap.getLayoutParams();
            nl.bottomMargin = bottom;
            nl.leftMargin = left;
            nl.rightMargin = right;
            bottomNavWrap.setLayoutParams(nl);
            return insets;
        });

        // Pre-build Today view with flat progress fill
        buildTodayView();
    }

    private LinearLayout makePillNavItem(Icons.Kind kind, String label, int targetTab) {
        LinearLayout item = new LinearLayout(this);
        item.setOrientation(LinearLayout.HORIZONTAL);
        item.setGravity(Gravity.CENTER);
        item.setPadding(UIHelper.dp(this, 8), UIHelper.dp(this, 0), UIHelper.dp(this, 8), UIHelper.dp(this, 0));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        item.setLayoutParams(lp);

        View icon = new View(this);
        icon.setTag(kind);
        int isz = UIHelper.dp(this, 18);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(isz, isz);
        ilp.rightMargin = UIHelper.dp(this, 6);
        item.addView(icon, ilp);

        TextView tv = UIHelper.label(this, label, 13f, textMuted(), Fonts.medium());
        tv.setSingleLine(true);
        tv.setGravity(Gravity.CENTER);
        item.addView(tv);

        item.setClickable(true);
        item.setOnClickListener(v -> { tapHaptic(v); renderTab(targetTab, targetTab == TAB_TODAY); });
        return item;
    }

    private void updateBottomPillNav(int tab) {
        boolean dark = isDarkTheme();
        int accent = accentColor();
        int onAccent = onAccentColor();
        int pillSurface = dark ? 0xEA18181C : 0xF2FFFFFF;
        int pillStroke = dark ? 0x33FFFFFF : 0x1F000000;
        int inactiveCol = dark ? 0xFFA1A1AA : 0xFF52525B;

        bottomNav.setBackground(UIHelper.roundRectStroke(pillSurface, UIHelper.dp(this, 30), pillStroke, UIHelper.dp(this, 1)));

        navTodayBtn.setText(sp.tr("Today", "आज"));
        navStatsBtn.setText(sp.tr("Stats", "आँकड़े"));
        navSettingsBtn.setText(sp.tr("Settings", "सेटिंग्स"));

        boolean tabChanged = (lastPillTab != -1 && lastPillTab != tab);
        stylePillItem(navTodayTab, navTodayIcon, navTodayBtn, Icons.Kind.HOME, tab == TAB_TODAY, tabChanged && tab == TAB_TODAY, accent, onAccent, inactiveCol);
        stylePillItem(navStatsTab, navStatsIcon, navStatsBtn, Icons.Kind.BAR_CHART, tab == TAB_STATS, tabChanged && tab == TAB_STATS, accent, onAccent, inactiveCol);
        stylePillItem(navSettingsTab, navSettingsIcon, navSettingsBtn, Icons.Kind.GEAR, tab == TAB_SETTINGS, tabChanged && tab == TAB_SETTINGS, accent, onAccent, inactiveCol);
        lastPillTab = tab;
    }

    private void stylePillItem(LinearLayout tabView, View icon, TextView label, Icons.Kind kind,
                               boolean active, boolean animatePop, int accent, int onAccent, int inactive) {
        int isz = UIHelper.dp(this, 18);
        if (active) {
            tabView.setBackground(UIHelper.roundRect(accent, UIHelper.dp(this, 24)));
            icon.setBackground(Icons.of(kind, onAccent, isz));
            label.setTextColor(onAccent);
            label.setTypeface(Fonts.bold());
            if (animatePop) {
                tabView.animate().cancel();
                tabView.setScaleX(0.91f);
                tabView.setScaleY(0.91f);
                tabView.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .setDuration(240L)
                        .setInterpolator(springCurve)
                        .start();
            }
        } else {
            tabView.setBackground(null);
            tabView.setScaleX(1f);
            tabView.setScaleY(1f);
            icon.setBackground(Icons.of(kind, inactive, isz));
            label.setTextColor(inactive);
            label.setTypeface(Fonts.medium());
        }
    }

    /** Subtle 120Hz spring press feedback that preserves clicks and parent ScrollView drags. */
    private void attachPressAnim(View v) {
        v.setOnTouchListener((view, event) -> {
            int act = event.getActionMasked();
            if (act == android.view.MotionEvent.ACTION_DOWN) {
                view.animate().cancel();
                view.animate().scaleX(0.965f).scaleY(0.965f).setDuration(85L)
                        .setInterpolator(smoothCurve).start();
            } else if (act == android.view.MotionEvent.ACTION_UP || act == android.view.MotionEvent.ACTION_CANCEL) {
                view.animate().cancel();
                view.animate().scaleX(1f).scaleY(1f).setDuration(170L)
                        .setInterpolator(springCurve).start();
            }
            return false;
        });
    }

    private void buildTodayView() {
        todayView = new FrameLayout(this);
        todayView.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        waveView = new WaveFillView(this);
        waveView.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        todayView.addView(waveView);

        // Foreground UI layered directly above the liquid wave
        LinearLayout fg = new LinearLayout(this);
        fg.setOrientation(LinearLayout.VERTICAL);
        fg.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // Top Row: GOAL (left) | REMAINING (right)
        LinearLayout topRow = new LinearLayout(this);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setPadding(UIHelper.dp(this, 22), UIHelper.dp(this, 14), UIHelper.dp(this, 22), 0);

        LinearLayout goalBox = new LinearLayout(this);
        goalBox.setOrientation(LinearLayout.VERTICAL);
        goalBox.setGravity(Gravity.START);
        goalBox.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        tvGoalLabel = UIHelper.label(this, sp.tr("GOAL", "लक्ष्य"), 11.5f, textMuted(), Fonts.medium());
        tvGoalLabel.setLetterSpacing(0.08f);
        tvGoalLabel.setIncludeFontPadding(false);
        tvGoalLabel.setGravity(Gravity.START);
        tvGoalVal = UIHelper.label(this, "10,000", 25f, textPrimary(), Fonts.regular());
        tvGoalVal.setFontFeatureSettings("tnum");
        tvGoalVal.setIncludeFontPadding(false);
        tvGoalVal.setGravity(Gravity.START);
        LinearLayout.LayoutParams gvlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        gvlp.topMargin = UIHelper.dp(this, 4);
        goalBox.addView(tvGoalLabel, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        goalBox.addView(tvGoalVal, gvlp);
        goalBox.setOnClickListener(v -> { tapHaptic(v); showGoalDialog(); });

        LinearLayout remBox = new LinearLayout(this);
        remBox.setOrientation(LinearLayout.VERTICAL);
        remBox.setGravity(Gravity.END);
        remBox.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        tvRemLabel = UIHelper.label(this, sp.tr("REMAINING", "शेष"), 11.5f, textMuted(), Fonts.medium());
        tvRemLabel.setLetterSpacing(0.08f);
        tvRemLabel.setIncludeFontPadding(false);
        tvRemLabel.setGravity(Gravity.END);
        tvRemVal = UIHelper.label(this, "10,000", 25f, textPrimary(), Fonts.regular());
        tvRemVal.setFontFeatureSettings("tnum");
        tvRemVal.setIncludeFontPadding(false);
        tvRemVal.setGravity(Gravity.END);
        LinearLayout.LayoutParams rvlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rvlp.topMargin = UIHelper.dp(this, 4);
        remBox.addView(tvRemLabel, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        remBox.addView(tvRemVal, rvlp);

        topRow.addView(goalBox);
        topRow.addView(remBox);
        fg.addView(topRow);

        // Center hero: Giant crisp Google Sans step number + "Daily Steps" + 3 icon metrics
        LinearLayout center = new LinearLayout(this);
        center.setOrientation(LinearLayout.VERTICAL);
        center.setGravity(Gravity.CENTER);
        center.setPadding(UIHelper.dp(this, 20), 0, UIHelper.dp(this, 20), UIHelper.dp(this, 86));
        center.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        tvHeroSteps = UIHelper.label(this, "0", Fonts.heroSizeSp(0), textPrimary(), Fonts.hero());
        tvHeroSteps.setGravity(Gravity.CENTER);
        tvHeroSteps.setIncludeFontPadding(false);
        tvHeroSteps.setMaxLines(1);
        tvHeroSteps.setFontFeatureSettings("tnum");
        tvHeroSteps.setLetterSpacing(-0.02f);
        tvHeroSteps.setLongClickable(false);
        tvHeroSteps.setOnLongClickListener(null);

        tvDailyStepsLabel = UIHelper.label(this, sp.tr("Daily Steps", "दैनिक कदम"), 21f, textPrimary(), Fonts.regular());
        tvDailyStepsLabel.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams dslp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dslp.topMargin = UIHelper.dp(this, 16);
        dslp.bottomMargin = UIHelper.dp(this, 32);

        LinearLayout statsRow = new LinearLayout(this);
        statsRow.setOrientation(LinearLayout.HORIZONTAL);
        statsRow.setGravity(Gravity.CENTER);
        statsRow.setLayoutParams(UIHelper.llMatchWrap());

        int iconSz = UIHelper.dp(this, 27);
        LinearLayout c1 = makeHeroMetric(iconSz, Icons.Kind.RULER);
        ivDist = c1.getChildAt(0); tvDistVal = (TextView) c1.getChildAt(1); tvDistLbl = (TextView) c1.getChildAt(2);
        LinearLayout c2 = makeHeroMetric(iconSz, Icons.Kind.FLAME);
        ivCal = c2.getChildAt(0); tvCalVal = (TextView) c2.getChildAt(1); tvCalLbl = (TextView) c2.getChildAt(2);
        LinearLayout c3 = makeHeroMetric(iconSz, Icons.Kind.STOPWATCH);
        ivActive = c3.getChildAt(0); tvActiveVal = (TextView) c3.getChildAt(1); tvActiveLbl = (TextView) c3.getChildAt(2);

        statsRow.addView(c1);
        statsRow.addView(c2);
        statsRow.addView(c3);

        center.addView(tvHeroSteps);
        center.addView(tvDailyStepsLabel, dslp);
        center.addView(statsRow);

        fg.addView(center);
        todayView.addView(fg);
    }

    private LinearLayout makeHeroMetric(int iconSz, Icons.Kind kind) {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER);
        col.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        View iv = new View(this);
        iv.setTag(kind);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(iconSz, iconSz);
        ilp.bottomMargin = UIHelper.dp(this, 10);
        col.addView(iv, ilp);

        TextView val = UIHelper.label(this, "0", 17f, textPrimary(), Fonts.regular());
        val.setFontFeatureSettings("tnum");
        val.setGravity(Gravity.CENTER);
        col.addView(val);

        TextView lbl = UIHelper.label(this, "", 11f, textMuted(), Fonts.regular());
        lbl.setLetterSpacing(0.06f);
        lbl.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        llp.topMargin = UIHelper.dp(this, 2);
        col.addView(lbl, llp);
        return col;
    }

    @SuppressWarnings("deprecation")
    private void updateSystemBars() {
        boolean dark = isDarkTheme();
        boolean isClassic = "classic".equals(sp.getHomeStyle());
        int steps = sp.getStepsForDay(StridePrefs.todayKey());
        int goal = sp.getGoal();
        boolean fullFill = activeTab == TAB_TODAY && isClassic && steps >= goal;

        int bg = bgColor();
        int topBg = fullFill ? accentColor() : bg;
        int botBg = (activeTab == TAB_TODAY && isClassic && steps > 0) ? accentColor() : bg;
        windowRoot.setBackgroundColor(bg);
        statusSpacer.setBackgroundColor(topBg);
        navSpacer.setBackgroundColor(botBg);

        boolean lightIcons = fullFill ? StridePrefs.isColorLight(accentColor()) : !dark;
        Window win = getWindow();
        if (win != null) {
            win.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(bg));
            win.setStatusBarColor(topBg);
            win.setNavigationBarColor(botBg);
            if (Build.VERSION.SDK_INT >= 29) {
                win.setStatusBarContrastEnforced(false);
                win.setNavigationBarContrastEnforced(false);
            }
            if (Build.VERSION.SDK_INT >= 30) {
                WindowInsetsController ctrl = win.getInsetsController();
                if (ctrl != null) {
                    int mask = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                            | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                    ctrl.setSystemBarsAppearance(lightIcons ? mask : 0, mask);
                }
            } else {
                int flags = win.getDecorView().getSystemUiVisibility();
                if (lightIcons) {
                    flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                    if (Build.VERSION.SDK_INT >= 26) flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
                } else {
                    flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                    if (Build.VERSION.SDK_INT >= 26) flags &= ~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
                }
                win.getDecorView().setSystemUiVisibility(flags);
            }
        }
    }

    private boolean isSettingsSubTab(int t) {
        return t >= TAB_SET_APPEARANCE && t <= TAB_SET_NOTIFS;
    }

    private int computeNavDirection(int fromTab, int toTab) {
        if (fromTab == toTab) return 0;
        if (fromTab == TAB_SETTINGS && isSettingsSubTab(toTab)) return 1;
        if (isSettingsSubTab(fromTab) && toTab == TAB_SETTINGS) return -1;
        if (fromTab == TAB_SET_APPEARANCE && toTab == TAB_SET_FONTS) return 1;
        if (fromTab == TAB_SET_FONTS && toTab == TAB_SET_APPEARANCE) return -1;
        if (toTab == TAB_GOAL) return 1;
        if (fromTab == TAB_GOAL) return -1;
        if (toTab == TAB_HISTORY) return 1;
        if (fromTab >= TAB_TODAY && fromTab <= TAB_SETTINGS
                && toTab >= TAB_TODAY && toTab <= TAB_SETTINGS) {
            return toTab > fromTab ? 1 : -1;
        }
        return 0;
    }

    private void finishActiveTransition() {
        if (activeTransition != null) {
            android.animation.AnimatorSet set = activeTransition;
            activeTransition = null;
            set.cancel();
        }
        if (transitioningOutView != null) {
            View old = transitioningOutView;
            transitioningOutView = null;
            old.setTranslationX(0f);
            old.setAlpha(1f);
            old.setElevation(0f);
            old.setLayerType(View.LAYER_TYPE_NONE, null);
            if (old.getParent() == contentHost) {
                contentHost.removeView(old);
            }
        }
        for (int i = 0; i < contentHost.getChildCount(); i++) {
            View c = contentHost.getChildAt(i);
            c.setTranslationX(0f);
            c.setAlpha(1f);
            c.setElevation(0f);
            c.setLayerType(View.LAYER_TYPE_NONE, null);
        }
    }

    private void setBottomPillVisible(boolean show, boolean animate) {
        bottomNavWrap.animate().cancel();
        if (!animate) {
            bottomNavWrap.setAlpha(show ? 1f : 0f);
            bottomNavWrap.setTranslationY(0f);
            bottomNavWrap.setVisibility(show ? View.VISIBLE : View.GONE);
            return;
        }
        float offset = UIHelper.dp(this, 22);
        if (show) {
            if (bottomNavWrap.getVisibility() != View.VISIBLE) {
                bottomNavWrap.setAlpha(0f);
                bottomNavWrap.setTranslationY(offset);
                bottomNavWrap.setVisibility(View.VISIBLE);
            }
            bottomNavWrap.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setDuration(240L)
                    .setInterpolator(smoothCurve)
                    .withEndAction(null)
                    .start();
        } else if (bottomNavWrap.getVisibility() == View.VISIBLE) {
            bottomNavWrap.animate()
                    .alpha(0f)
                    .translationY(offset)
                    .setDuration(190L)
                    .setInterpolator(smoothCurve)
                    .withEndAction(() -> {
                        bottomNavWrap.setVisibility(View.GONE);
                        bottomNavWrap.setTranslationY(0f);
                    })
                    .start();
        }
    }

    private void renderTab(int tab, boolean animateWave) {
        finishActiveTransition();

        int prevTab = activeTab;
        View outgoing = contentHost.getChildCount() > 0 ? contentHost.getChildAt(0) : null;
        int navDir = outgoing != null ? computeNavDirection(prevTab, tab) : 0;

        // Always capture Settings hub scroll offset before leaving or refreshing Settings
        if (activeTab == TAB_SETTINGS && activeScroll != null) {
            settingsHubScrollY = activeScroll.getScrollY();
        }

        // Save scroll offset if re-rendering the same tab (e.g. toggling switch, pill, or month arrow)
        int restoreY = 0;
        if (tab == TAB_SETTINGS) {
            restoreY = settingsHubScrollY;
            lastScrollTab = tab;
            lastScrollY = restoreY;
        } else if (tab == activeTab && activeScroll != null) {
            restoreY = activeScroll.getScrollY();
            lastScrollTab = tab;
            lastScrollY = restoreY;
        } else {
            activeScroll = null;
            lastScrollTab = tab;
            lastScrollY = 0;
        }

        activeTab = tab;
        if (navDir == 0 || outgoing == null) {
            contentHost.removeAllViews();
        }

        boolean showPill = (tab == TAB_TODAY || tab == TAB_STATS || tab == TAB_SETTINGS);
        if (showPill) {
            updateBottomPillNav(tab);
        }
        setBottomPillVisible(showPill, outgoing != null && navDir != 0);

        View nextView;
        if (tab == TAB_TODAY) {
            String hs = sp.getHomeStyle();
            if ("ring_dashboard".equals(hs)) {
                nextView = buildRingTodayView(true);
            } else if ("minimal_ring".equals(hs)) {
                nextView = buildRingTodayView(false);
            } else {
                nextView = todayView;
                updateTodayView(animateWave);
            }
        } else if (tab == TAB_STATS) {
            nextView = buildStatsView();
        } else if (tab == TAB_SETTINGS) {
            nextView = getOrBuildSettingsHubView();
        } else if (tab == TAB_GOAL) {
            nextView = buildGoalView();
        } else if (tab == TAB_SET_APPEARANCE) {
            nextView = buildAppearanceSettingsView();
        } else if (tab == TAB_SET_FONTS) {
            nextView = buildFontPickerView();
        } else if (tab == TAB_SET_GOALS) {
            nextView = buildGoalsStreakSettingsView();
        } else if (tab == TAB_SET_UNITS) {
            nextView = buildUnitsDisplaySettingsView();
        } else if (tab == TAB_SET_MOTION) {
            nextView = buildMotionSettingsView();
        } else if (tab == TAB_SET_HEALTH) {
            nextView = buildHealthSettingsView();
        } else if (tab == TAB_SET_BACKUP) {
            nextView = buildBackupSettingsView();
        } else if (tab == TAB_SET_TOOLS) {
            nextView = buildToolsSettingsView();
        } else if (tab == TAB_HISTORY) {
            calViewMode = 1;
            pendingScrollToCalendar = true;
            activeTab = TAB_STATS;
            updateBottomPillNav(TAB_STATS);
            setBottomPillVisible(true, outgoing != null && navDir != 0);
            nextView = buildStatsView();
        } else if (tab == TAB_SET_ABOUT) {
            nextView = buildAboutSettingsView();
        } else if (tab == TAB_SET_PROFILE) {
            nextView = buildProfileSettingsView();
        } else if (tab == TAB_SET_VIBRATION) {
            nextView = buildVibrationSettingsView();
        } else if (tab == TAB_SET_NOTIFS) {
            nextView = buildNotificationsSettingsView();
        } else {
            nextView = getOrBuildSettingsHubView();
        }

        // Prevent accidental duplicate-parent crash or same-instance animation conflict
        if (outgoing == nextView) {
            navDir = 0;
        }
        if (nextView.getBackground() == null) {
            nextView.setBackgroundColor(bgColor());
        }
        if (navDir == 0 && nextView.getParent() instanceof ViewGroup) {
            ((ViewGroup) nextView.getParent()).removeView(nextView);
        } else if (navDir != 0 && nextView.getParent() instanceof ViewGroup) {
            ((ViewGroup) nextView.getParent()).removeView(nextView);
        }

        // Ensure z-order: forward puts incoming ON TOP; back puts outgoing ON TOP peeling right
        if (navDir < 0 && outgoing != null) {
            contentHost.addView(nextView, 0);
        } else {
            contentHost.addView(nextView);
        }

        activeScroll = findPrimaryScroll(nextView);
        if (activeScroll != null && tab != TAB_SET_APPEARANCE && tab != TAB_SET_PROFILE) {
            // Prevent child focus searches from unexpectedly scrolling parent ScrollViews
            activeScroll.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
            activeScroll.setFocusable(false);
            activeScroll.setFocusableInTouchMode(false);
        }
        if (activeScroll != null && !pendingScrollToCalendar && (restoreY > 0 || tab == TAB_SETTINGS)) {
            final ScrollView target = activeScroll;
            final int y = Math.max(0, restoreY);
            target.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
                @Override
                public boolean onPreDraw() {
                    if (target.getViewTreeObserver().isAlive()) {
                        target.getViewTreeObserver().removeOnPreDrawListener(this);
                    }
                    if (target.getScrollY() != y) {
                        target.scrollTo(0, y);
                    }
                    return true;
                }
            });
        }

        if (navDir != 0 && outgoing != null) {
            int hostW = contentHost.getWidth();
            if (hostW <= 0) hostW = getResources().getDisplayMetrics().widthPixels;
            float parallax = hostW * 0.28f;
            boolean isSubTransition = isSettingsSubTab(prevTab) || isSettingsSubTab(tab) || prevTab == TAB_GOAL || tab == TAB_GOAL;
            long dur = isSubTransition ? 290L : 240L;

            outgoing.setLayerType(View.LAYER_TYPE_HARDWARE, null);
            nextView.setLayerType(View.LAYER_TYPE_HARDWARE, null);
            transitioningOutView = outgoing;

            android.animation.ObjectAnimator outX, outA, inX, inA;
            if (navDir > 0) {
                // Forward push: current screen glides LEFT, new option page slides IN from RIGHT
                nextView.setElevation(UIHelper.dp(this, 8));
                nextView.setTranslationX(hostW);
                nextView.setAlpha(1f);
                outX = android.animation.ObjectAnimator.ofFloat(outgoing, View.TRANSLATION_X, 0f, -parallax);
                outA = android.animation.ObjectAnimator.ofFloat(outgoing, View.ALPHA, 1f, 0.50f);
                inX = android.animation.ObjectAnimator.ofFloat(nextView, View.TRANSLATION_X, hostW, 0f);
                inA = android.animation.ObjectAnimator.ofFloat(nextView, View.ALPHA, 1f, 1f);
            } else {
                // Back pop: current option page slides RIGHT, previous page glides back IN from LEFT
                outgoing.setElevation(UIHelper.dp(this, 8));
                nextView.setElevation(0f);
                nextView.setTranslationX(-parallax);
                nextView.setAlpha(0.55f);
                outX = android.animation.ObjectAnimator.ofFloat(outgoing, View.TRANSLATION_X, 0f, hostW);
                outA = android.animation.ObjectAnimator.ofFloat(outgoing, View.ALPHA, 1f, 1f);
                inX = android.animation.ObjectAnimator.ofFloat(nextView, View.TRANSLATION_X, -parallax, 0f);
                inA = android.animation.ObjectAnimator.ofFloat(nextView, View.ALPHA, 0.55f, 1f);
            }

            android.animation.AnimatorSet set = new android.animation.AnimatorSet();
            set.playTogether(outX, outA, inX, inA);
            set.setDuration(dur);
            set.setInterpolator(smoothCurve);
            final View finalOut = outgoing;
            final View finalIn = nextView;
            set.addListener(new android.animation.AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(android.animation.Animator animation) {
                    if (activeTransition == set) activeTransition = null;
                    finalOut.setTranslationX(0f);
                    finalOut.setAlpha(1f);
                    finalOut.setElevation(0f);
                    finalOut.setLayerType(View.LAYER_TYPE_NONE, null);
                    if (finalOut.getParent() == contentHost) {
                        contentHost.removeView(finalOut);
                    }
                    if (transitioningOutView == finalOut) transitioningOutView = null;
                    finalIn.setTranslationX(0f);
                    finalIn.setAlpha(1f);
                    finalIn.setElevation(0f);
                    finalIn.setLayerType(View.LAYER_TYPE_NONE, null);
                }

                @Override
                public void onAnimationCancel(android.animation.Animator animation) {
                    onAnimationEnd(animation);
                }
            });
            activeTransition = set;
            set.start();
        } else {
            nextView.setTranslationX(0f);
            nextView.setAlpha(1f);
            nextView.setElevation(0f);
        }

        if (waveView != null) {
            waveView.setAnimating(tab == TAB_TODAY && "classic".equals(sp.getHomeStyle()));
        }
        updateSystemBars();
    }

    private String computeSettingsHubSig() {
        return isDarkTheme() + "|"
                + sp.getThemeMode() + "|"
                + sp.getAccentHex() + "|"
                + sp.getHomeStyle() + "|"
                + sp.getFontStyle() + "|"
                + sp.getLanguage() + "|"
                + sp.getGoal() + "|"
                + sp.isFlexibleGoals() + "|"
                + sp.getFlexiblePercent() + "|"
                + sp.isImperial() + "|"
                + sp.getHapticLevel() + "|"
                + sp.isGoalHapticEnabled() + "|"
                + sp.settings().optBoolean("notifOngoing", false) + "|"
                + sp.settings().optBoolean("notifGoal", true) + "|"
                + sp.settings().optString("vehicleFilter", "high") + "|"
                + sp.getStepCalibrationPct() + "|"
                + sp.settings().optBoolean("hcSyncSteps", false) + "|"
                + sp.getDbSummary() + "|"
                + sp.getProfileName() + "|"
                + sp.getProfileAge() + "|"
                + sp.getWeightKg() + "|"
                + sp.getProfileUsername() + "|"
                + sp.getTickBadge() + "|"
                + sp.hasProfileDp() + "|"
                + (new File(getFilesDir(), "profile_dp.jpg").exists()
                        ? new File(getFilesDir(), "profile_dp.jpg").lastModified() : 0L);
    }

    private View getOrBuildSettingsHubView() {
        String sig = computeSettingsHubSig();
        if (settingsHubView != null && sig.equals(settingsHubSig)) {
            return settingsHubView;
        }
        settingsHubView = buildSettingsHubView();
        settingsHubSig = sig;
        return settingsHubView;
    }

    private ScrollView findPrimaryScroll(View v) {
        if (v instanceof ScrollView) return (ScrollView) v;
        if (v instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) v;
            for (int i = 0; i < vg.getChildCount(); i++) {
                View c = vg.getChildAt(i);
                if (c instanceof ScrollView) return (ScrollView) c;
            }
        }
        return null;
    }

    private void refreshCurrentView() {
        if (activeTab == TAB_TODAY) {
            if ("classic".equals(sp.getHomeStyle())) {
                updateTodayView(true);
                updateSystemBars();
            } else {
                renderTab(TAB_TODAY, false);
            }
        } else if (activeTab == TAB_STATS) {
            renderTab(TAB_STATS, false);
        } else if (activeTab == TAB_SET_GOALS) {
            renderTab(TAB_SET_GOALS, false);
        }
    }

    // Alternate Home Themes inspired by user's AMOLED Ring Dashboard screenshot (fixed non-scrolling layout!)
    private View buildRingTodayView(boolean includeMiniChart) {
        int accent = accentColor();
        int card = cardColor();
        int fg = textPrimary();
        int muted = textMuted();
        int track = trackColor();
        int steps = sp.getStepsForDay(StridePrefs.todayKey());
        int goal = sp.getGoal();
        int rem = Math.max(0, goal - steps);
        float frac = goal > 0 ? Math.min(1f, steps / (float) goal) : 0f;
        NumberFormat nf = NumberFormat.getIntegerInstance(Locale.getDefault());

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(bgColor());
        root.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        root.setPadding(UIHelper.dp(this, 18), UIHelper.dp(this, 14), UIHelper.dp(this, 18), UIHelper.dp(this, 96));

        // Top Row: Goal (left) | Remaining (right) — explicit MATCH_PARENT so both align cleanly to edges!
        LinearLayout topRow = new LinearLayout(this);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);
        topRow.setPadding(UIHelper.dp(this, 4), 0, UIHelper.dp(this, 4), UIHelper.dp(this, 6));
        topRow.setLayoutParams(UIHelper.llMatchWrap());

        LinearLayout gBox = new LinearLayout(this);
        gBox.setOrientation(LinearLayout.VERTICAL);
        gBox.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView gl = UIHelper.label(this, sp.tr("Goal", "लक्ष्य"), 12f, muted, Fonts.medium());
        gl.setGravity(Gravity.START);
        TextView gv = UIHelper.label(this, nf.format(goal), 21f, fg, Fonts.bold());
        gv.setGravity(Gravity.START);
        gv.setFontFeatureSettings("tnum");
        gBox.addView(gl, UIHelper.llMatchWrap());
        gBox.addView(gv, UIHelper.llMatchWrap());
        gBox.setOnClickListener(v -> { tapHaptic(v); showGoalDialog(); });

        LinearLayout rBox = new LinearLayout(this);
        rBox.setOrientation(LinearLayout.VERTICAL);
        rBox.setGravity(Gravity.END);
        rBox.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView rl = UIHelper.label(this, rem == 0 ? sp.tr("Goal Met", "लक्ष्य पूर्ण") : sp.tr("Remaining", "शेष"), 12f, muted, Fonts.medium());
        rl.setGravity(Gravity.END);
        TextView rv = UIHelper.label(this, rem == 0 ? "✓" : nf.format(rem), 21f, fg, Fonts.bold());
        rv.setGravity(Gravity.END);
        rv.setFontFeatureSettings("tnum");
        rBox.addView(rl, UIHelper.llMatchWrap());
        rBox.addView(rv, UIHelper.llMatchWrap());

        topRow.addView(gBox);
        topRow.addView(rBox);
        root.addView(topRow);

        // Centered Glowing Arc Ring Zone (uses weight so it adapts to ANY phone screen height without scrolling!)
        FrameLayout ringZone = new FrameLayout(this);
        ringZone.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        int ringSz = UIHelper.dp(this, includeMiniChart ? 228 : 276);
        FrameLayout ringWrap = new FrameLayout(this);
        FrameLayout.LayoutParams rlp = new FrameLayout.LayoutParams(ringSz, ringSz, Gravity.CENTER);

        ChartsView.ProgressRingView ringView = new ChartsView.ProgressRingView(this);
        ringView.setData(frac, accent, track);
        ringWrap.addView(ringView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout ringCenter = new LinearLayout(this);
        ringCenter.setOrientation(LinearLayout.VERTICAL);
        ringCenter.setGravity(Gravity.CENTER);
        ringCenter.setPadding(UIHelper.dp(this, 24), 0, UIHelper.dp(this, 24), 0);

        View fpIco = new View(this);
        int fpsz = UIHelper.dp(this, includeMiniChart ? 28 : 34);
        fpIco.setBackground(Icons.of(Icons.Kind.FOOTPRINT, accent, fpsz));
        LinearLayout.LayoutParams fplp = new LinearLayout.LayoutParams(fpsz, fpsz);
        fplp.bottomMargin = UIHelper.dp(this, 6);
        ringCenter.addView(fpIco, fplp);

        float heroSp = steps >= 100000 ? 30f : steps >= 10000 ? 36f : (includeMiniChart ? 42f : 50f);
        TextView hero = UIHelper.label(this, nf.format(steps), heroSp, fg, Fonts.hero());
        hero.setFontFeatureSettings("tnum");
        hero.setIncludeFontPadding(false);
        hero.setMaxLines(1);
        hero.setGravity(Gravity.CENTER);
        ringCenter.addView(hero, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView lbl = UIHelper.label(this,
                steps >= goal ? sp.tr("Goal Complete!", "लक्ष्य पूरा!") : sp.tr("Daily Steps", "दैनिक कदम"),
                13f, muted, Fonts.regular());
        lbl.setGravity(Gravity.CENTER);
        lbl.setMaxLines(1);
        lbl.setEllipsize(android.text.TextUtils.TruncateAt.END);
        lbl.setPadding(0, UIHelper.dp(this, 4), 0, 0);
        ringCenter.addView(lbl, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        ringWrap.addView(ringCenter, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        ringWrap.setLongClickable(false);
        ringWrap.setOnLongClickListener(null);
        ringZone.addView(ringWrap, rlp);
        root.addView(ringZone);

        // 3 Rounded Metric Cards (Distance | Calories | Active)
        LinearLayout mRow = new LinearLayout(this);
        mRow.setOrientation(LinearLayout.HORIZONTAL);
        mRow.setLayoutParams(UIHelper.llMatchWrapMargin(this, 0, 0, 0, includeMiniChart ? 12 : 16));
        mRow.addView(makeRingMetricCard(Icons.Kind.RULER, accent, sp.formatDistance(steps), sp.tr("Distance", "दूरी"), card, fg, muted, true));
        mRow.addView(makeRingMetricCard(Icons.Kind.FLAME, accent, sp.calcCalories(steps) + " kcal", sp.tr("Calories", "कैलोरी"), card, fg, muted, true));
        mRow.addView(makeRingMetricCard(Icons.Kind.STOPWATCH, accent, sp.formatActive(steps), sp.tr("Active", "सक्रिय"), card, fg, muted, false));
        root.addView(mRow);

        if (includeMiniChart) {
            // 7-day thick rounded mini bar chart (compact height so entire screen locks cleanly!)
            LinearLayout chartCard = new LinearLayout(this);
            chartCard.setOrientation(LinearLayout.VERTICAL);
            chartCard.setPadding(UIHelper.dp(this, 12), UIHelper.dp(this, 12), UIHelper.dp(this, 12), UIHelper.dp(this, 8));
            chartCard.setBackground(UIHelper.roundRect(card, UIHelper.dp(this, 20)));
            chartCard.setLayoutParams(UIHelper.llMatchWrapMargin(this, 0, 0, 0, 12));

            String todayKey = StridePrefs.todayKey();
            int[] vals = new int[7];
            String[] lbls = new String[7];
            for (int i = 0; i < 7; i++) {
                String k = StridePrefs.shiftKey(todayKey, i - 6);
                vals[i] = sp.getStepsForDay(k);
                lbls[i] = StridePrefs.dayLetter(k);
            }
            ChartsView.ActivityBarChartView bar = new ChartsView.ActivityBarChartView(this);
            bar.setData(vals, lbls, goal, accent, track, muted);
            bar.setOnBarTap(null);
            chartCard.addView(bar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, UIHelper.dp(this, 114)));
            root.addView(chartCard);

            // Motivational Pill Banner (COMPLETELY NON-TOUCHABLE)
            String motTitle = steps >= goal ? sp.tr("Goal Complete!", "लक्ष्य पूरा!")
                    : steps >= goal / 2 ? sp.tr("Keep Going!", "चलते रहें!")
                    : sp.tr("Go for a walk! You can do it.", "टहलने निकलें! आप कर सकते हैं।");
            String motSub = steps >= goal ? sp.tr("You crushed your daily step target.", "आपने आज का लक्ष्य पूरा कर लिया।")
                    : nf.format(rem) + " " + sp.tr("steps left", "कदम शेष");

            LinearLayout mot = new LinearLayout(this);
            mot.setOrientation(LinearLayout.HORIZONTAL);
            mot.setGravity(Gravity.CENTER_VERTICAL);
            mot.setPadding(UIHelper.dp(this, 16), UIHelper.dp(this, 12), UIHelper.dp(this, 16), UIHelper.dp(this, 12));
            int motBg = Color.argb(38, Color.red(accent), Color.green(accent), Color.blue(accent));
            mot.setBackground(UIHelper.roundRectStroke(motBg, UIHelper.dp(this, 18),
                    Color.argb(115, Color.red(accent), Color.green(accent), Color.blue(accent)), UIHelper.dp(this, 1)));
            mot.setClickable(false);
            mot.setLongClickable(false);
            mot.setFocusable(false);
            mot.setFocusableInTouchMode(false);
            mot.setOnClickListener(null);
            View ico = new View(this);
            int isz = UIHelper.dp(this, 22);
            ico.setBackground(Icons.of(Icons.Kind.RUN, fg, isz));
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(isz, isz);
            ilp.rightMargin = UIHelper.dp(this, 12);
            mot.addView(ico, ilp);
            LinearLayout tCol = new LinearLayout(this);
            tCol.setOrientation(LinearLayout.VERTICAL);
            tCol.addView(UIHelper.label(this, motTitle, 13.5f, fg, Fonts.bold()));
            tCol.addView(UIHelper.label(this, motSub, 11f, muted, Fonts.regular()));
            mot.addView(tCol);
            root.addView(mot);
        }

        return root;
    }

    private LinearLayout makeRingMetricCard(Icons.Kind kind, int accent, String value, String label,
                                            int cardBg, int fg, int muted, boolean rightGap) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(UIHelper.dp(this, 8), UIHelper.dp(this, 14), UIHelper.dp(this, 8), UIHelper.dp(this, 14));
        box.setBackground(UIHelper.roundRect(cardBg, UIHelper.dp(this, 18)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        if (rightGap) lp.rightMargin = UIHelper.dp(this, 10);
        box.setLayoutParams(lp);

        View iv = new View(this);
        int sz = UIHelper.dp(this, 20);
        iv.setBackground(Icons.of(kind, accent, sz));
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(sz, sz);
        ilp.bottomMargin = UIHelper.dp(this, 8);
        box.addView(iv, ilp);

        TextView v = UIHelper.label(this, value, 14f, fg, Fonts.bold());
        v.setSingleLine(true);
        v.setFontFeatureSettings("tnum");
        box.addView(v);

        TextView l = UIHelper.label(this, label, 10.5f, muted, Fonts.regular());
        l.setPadding(0, UIHelper.dp(this, 2), 0, 0);
        box.addView(l);
        return box;
    }

    private void updateTodayView(boolean animate) {
        int steps = sp.getStepsForDay(StridePrefs.todayKey());
        int goal = sp.getGoal();
        int rem = Math.max(0, goal - steps);
        float frac = goal > 0 ? Math.min(1f, steps / (float) goal) : 0f;
        int accent = accentColor();
        int onAccent = onAccentColor();
        int iconSz = UIHelper.dp(this, 27);

        todayView.setBackgroundColor(bgColor());
        waveView.setAccentColor(accent);
        waveView.setProgress(frac, animate);

        // Adaptive contrast as the accent fill rises past each band
        int topText = frac >= 0.90f ? onAccent : textPrimary();
        int topMuted = frac >= 0.90f ? Color.argb(200, Color.red(onAccent), Color.green(onAccent), Color.blue(onAccent)) : textMuted();
        int heroText = frac >= 0.56f ? onAccent : textPrimary();
        int subText = frac >= 0.45f ? onAccent : textPrimary();
        int metricsText = frac >= 0.34f ? onAccent : textPrimary();
        int metricsMuted = frac >= 0.34f ? Color.argb(200, Color.red(onAccent), Color.green(onAccent), Color.blue(onAccent)) : textMuted();

        boolean boldStyle = Fonts.usesBoldWeight();
        NumberFormat nf = NumberFormat.getIntegerInstance(Locale.getDefault());
        tvGoalLabel.setText(sp.tr("GOAL", "लक्ष्य"));
        tvGoalLabel.setTypeface(Fonts.medium());
        tvGoalLabel.setTextColor(topMuted);
        tvGoalVal.setText(nf.format(goal));
        tvGoalVal.setTypeface(boldStyle ? Fonts.bold() : Fonts.regular());
        tvGoalVal.setTextColor(topText);

        tvRemLabel.setText(rem == 0 ? sp.tr("GOAL MET", "लक्ष्य पूर्ण") : sp.tr("REMAINING", "शेष"));
        tvRemLabel.setTypeface(Fonts.medium());
        tvRemLabel.setTextColor(topMuted);
        tvRemVal.setText(rem == 0 ? "✓" : nf.format(rem));
        tvRemVal.setTypeface(boldStyle ? Fonts.bold() : Fonts.regular());
        tvRemVal.setTextColor(topText);

        tvHeroSteps.setText(nf.format(steps));
        tvHeroSteps.setTypeface(Fonts.hero());
        tvHeroSteps.setTextSize(Fonts.heroSizeSp(steps));
        tvHeroSteps.setTextColor(heroText);
        tvDailyStepsLabel.setText(steps >= goal
                ? sp.tr("Goal Complete!", "लक्ष्य पूरा हुआ!")
                : sp.tr("Daily Steps", "दैनिक कदम"));
        tvDailyStepsLabel.setTypeface(boldStyle ? Fonts.medium() : Fonts.regular());
        tvDailyStepsLabel.setTextColor(subText);

        ivDist.setBackground(Icons.of(Icons.Kind.RULER, metricsText, iconSz));
        tvDistVal.setText(sp.formatDistance(steps));
        tvDistVal.setTypeface(boldStyle ? Fonts.bold() : Fonts.regular());
        tvDistVal.setTextColor(metricsText);
        tvDistLbl.setText(sp.tr("DISTANCE", "दूरी"));
        tvDistLbl.setTypeface(Fonts.regular());
        tvDistLbl.setTextColor(metricsMuted);

        ivCal.setBackground(Icons.of(Icons.Kind.FLAME, metricsText, iconSz));
        tvCalVal.setText(sp.calcCalories(steps) + " kcal");
        tvCalVal.setTypeface(boldStyle ? Fonts.bold() : Fonts.regular());
        tvCalVal.setTextColor(metricsText);
        tvCalLbl.setText(sp.tr("CALORIES", "कैलोरी"));
        tvCalLbl.setTypeface(Fonts.regular());
        tvCalLbl.setTextColor(metricsMuted);

        ivActive.setBackground(Icons.of(Icons.Kind.STOPWATCH, metricsText, iconSz));
        tvActiveVal.setText(sp.formatActive(steps));
        tvActiveVal.setTypeface(boldStyle ? Fonts.bold() : Fonts.regular());
        tvActiveVal.setTextColor(metricsText);
        tvActiveLbl.setText(sp.tr("ACTIVE", "सक्रिय"));
        tvActiveLbl.setTypeface(Fonts.regular());
        tvActiveLbl.setTextColor(metricsMuted);

        updateBottomPillNav(TAB_TODAY);
    }

    private View buildStatsView() {
        int accent = accentColor();
        int card = cardColor();
        int muted = textMuted();
        int fg = textPrimary();
        int track = trackColor();
        NumberFormat nf = NumberFormat.getIntegerInstance(Locale.getDefault());

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(bgColor());
        scroll.setVerticalScrollBarEnabled(false);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(UIHelper.dp(this, 16), UIHelper.dp(this, 16), UIHelper.dp(this, 16), UIHelper.dp(this, 118));
        scroll.addView(root);

        // Top Streak Header (tappable to jump straight to Streak & Goal settings) + Gear Icon
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setLayoutParams(UIHelper.llMatchWrapMargin(this, 2, 0, 2, 16));

        LinearLayout streakCol = new LinearLayout(this);
        streakCol.setOrientation(LinearLayout.VERTICAL);
        streakCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout streakLabelRow = new LinearLayout(this);
        streakLabelRow.setOrientation(LinearLayout.HORIZONTAL);
        streakLabelRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView sl = UIHelper.label(this, sp.tr("STREAK", "स्ट्रीक"), 12f, muted, Fonts.regular());
        sl.setLetterSpacing(0.10f);
        streakLabelRow.addView(sl);
        if (sp.isFlexibleGoals()) {
            TextView flexBadge = UIHelper.label(this, "  ·  " + sp.getFlexiblePercent() + "% " + sp.tr("FLEX", "फ्लेक्स"), 10.5f, accent, Fonts.medium());
            flexBadge.setLetterSpacing(0.06f);
            streakLabelRow.addView(flexBadge);
        }
        streakCol.addView(streakLabelRow);

        int curStreak = sp.getCurrentStreak();
        ChartsView.StreakBarView sb = new ChartsView.StreakBarView(this);
        sb.setData(curStreak, accent, track);
        LinearLayout.LayoutParams sblp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, UIHelper.dp(this, 10));
        sblp.topMargin = UIHelper.dp(this, 8);
        sblp.bottomMargin = UIHelper.dp(this, 8);
        streakCol.addView(sb, sblp);

        String streakWord = curStreak == 1 ? sp.tr("DAY STREAK", "दिन की स्ट्रीक") : sp.tr("DAYS STREAK", "दिन की स्ट्रीक");
        TextView stxt = UIHelper.label(this, curStreak + " " + streakWord + "  ·  " + sp.tr("Target: ", "लक्ष्य: ") + nf.format(sp.getStreakThreshold()), 13.5f, fg, Fonts.regular());
        streakCol.addView(stxt);
        streakCol.setOnClickListener(v -> { tapHaptic(v); renderTab(TAB_SET_GOALS, false); });

        top.addView(streakCol);
        root.addView(top);

        // Motivation Banner Pill
        int todaySteps = sp.getStepsForDay(StridePrefs.todayKey());
        int goal = sp.getGoal();
        String msg;
        if (todaySteps >= goal) msg = sp.tr("Goal complete! Incredible work today.", "लक्ष्य पूरा! आज शानदार काम किया।");
        else if (todaySteps >= goal / 2) msg = sp.tr("Over halfway there! Keep going.", "आधे से ज़्यादा पूरा! चलते रहें।");
        else msg = sp.tr("Go for a walk! You can do it.", "टहलने निकलें! आप कर सकते हैं।");

        LinearLayout motCard = new LinearLayout(this);
        motCard.setOrientation(LinearLayout.HORIZONTAL);
        motCard.setGravity(Gravity.CENTER_VERTICAL);
        motCard.setPadding(UIHelper.dp(this, 18), UIHelper.dp(this, 16), UIHelper.dp(this, 18), UIHelper.dp(this, 16));
        motCard.setBackground(UIHelper.roundRect(card, UIHelper.dp(this, 18)));
        motCard.setLayoutParams(UIHelper.llMatchWrapMargin(this, 0, 0, 0, 14));
        View walkIco = new View(this);
        walkIco.setBackground(Icons.of(Icons.Kind.WALK, accent, UIHelper.dp(this, 22)));
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(UIHelper.dp(this, 22), UIHelper.dp(this, 22));
        wlp.rightMargin = UIHelper.dp(this, 14);
        motCard.addView(walkIco, wlp);
        motCard.addView(UIHelper.label(this, msg, 14.5f, fg, Fonts.regular()));
        motCard.setClickable(false);
        motCard.setLongClickable(false);
        motCard.setFocusable(false);
        motCard.setFocusableInTouchMode(false);
        motCard.setOnClickListener(null);
        root.addView(motCard);

        // ACTIVITY Card (7-day tall pill bars)
        LinearLayout actCard = new LinearLayout(this);
        actCard.setOrientation(LinearLayout.VERTICAL);
        actCard.setPadding(UIHelper.dp(this, 18), UIHelper.dp(this, 18), UIHelper.dp(this, 18), UIHelper.dp(this, 16));
        actCard.setBackground(UIHelper.roundRect(card, UIHelper.dp(this, 22)));
        actCard.setLayoutParams(UIHelper.llMatchWrapMargin(this, 0, 0, 0, 14));

        LinearLayout actHead = new LinearLayout(this);
        actHead.setOrientation(LinearLayout.HORIZONTAL);
        actHead.setLayoutParams(UIHelper.llMatchWrapMargin(this, 0, 0, 0, 16));
        TextView at = UIHelper.label(this, sp.tr("ACTIVITY (7 DAYS)", "गतिविधि (7 दिन)"), 12.5f, muted, Fonts.regular());
        at.setLetterSpacing(0.10f);
        at.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView ag = UIHelper.label(this, sp.tr("Goal: ", "लक्ष्य: ") + nf.format(goal), 12.5f, muted, Fonts.regular());
        actHead.addView(at);
        actHead.addView(ag);
        actCard.addView(actHead);

        String todayKey = StridePrefs.todayKey();
        int[] vals = new int[7];
        String[] lbls = new String[7];
        String[] keys = new String[7];
        for (int i = 0; i < 7; i++) {
            String k = StridePrefs.shiftKey(todayKey, i - 6);
            keys[i] = k;
            vals[i] = sp.getStepsForDay(k);
            lbls[i] = StridePrefs.dayLetter(k);
        }
        ChartsView.ActivityBarChartView barChart = new ChartsView.ActivityBarChartView(this);
        barChart.setData(vals, lbls, goal, accent, track, muted);
        barChart.setOnBarTap(null);
        actCard.addView(barChart, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, UIHelper.dp(this, 154)));
        root.addView(actCard);

        // INTERACTIVE 1-YEAR CALENDAR & HISTORY CARD
        final LinearLayout calCardRef = buildCalendarCard(todayKey, card, accent, onAccentColor(), fg, muted, track, nf);
        root.addView(calCardRef);

        // TODAY BREAKDOWN Card (Walk vs Run)
        int[] wr = sp.getWalkRunToday();
        int walk = wr[0], run = wr[1];
        int sumWr = Math.max(1, walk + run);
        int walkPct = todaySteps == 0 ? 0 : Math.round((walk * 100f) / sumWr);
        int runPct = todaySteps == 0 ? 0 : (100 - walkPct);

        LinearLayout bdCard = new LinearLayout(this);
        bdCard.setOrientation(LinearLayout.VERTICAL);
        bdCard.setPadding(UIHelper.dp(this, 18), UIHelper.dp(this, 18), UIHelper.dp(this, 18), UIHelper.dp(this, 18));
        bdCard.setBackground(UIHelper.roundRect(card, UIHelper.dp(this, 22)));
        bdCard.setLayoutParams(UIHelper.llMatchWrapMargin(this, 0, 0, 0, 14));

        TextView bdTitle = UIHelper.label(this, sp.tr("TODAY BREAKDOWN", "आज का विवरण"), 12.5f, muted, Fonts.regular());
        bdTitle.setLetterSpacing(0.10f);
        bdCard.addView(bdTitle);

        ChartsView.BreakdownBarView bdBar = new ChartsView.BreakdownBarView(this);
        bdBar.setData(walk, run, accent, track);
        LinearLayout.LayoutParams bdlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, UIHelper.dp(this, 12));
        bdlp.topMargin = UIHelper.dp(this, 14);
        bdlp.bottomMargin = UIHelper.dp(this, 14);
        bdCard.addView(bdBar, bdlp);

        LinearLayout bdRow = new LinearLayout(this);
        bdRow.setOrientation(LinearLayout.HORIZONTAL);
        bdRow.setGravity(Gravity.CENTER_VERTICAL);
        bdRow.addView(makeBreakdownLegend(Icons.Kind.WALK, accent, "Walk: " + nf.format(walk) + " (" + walkPct + "%)", fg));
        LinearLayout runLeg = makeBreakdownLegend(Icons.Kind.RUN, 0xFFF59E0B, "Run: " + nf.format(run) + " (" + runPct + "%)", fg);
        runLeg.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        bdRow.addView(runLeg);
        bdCard.addView(bdRow);
        root.addView(bdCard);

        // HOURLY DISTRIBUTION Card (4 columns: NIGHT / MORNING / AFTERNOON / EVENING)
        int[] buckets = sp.getHourlyBucketsToday();
        LinearLayout hdCard = new LinearLayout(this);
        hdCard.setOrientation(LinearLayout.VERTICAL);
        hdCard.setPadding(UIHelper.dp(this, 18), UIHelper.dp(this, 18), UIHelper.dp(this, 18), UIHelper.dp(this, 18));
        hdCard.setBackground(UIHelper.roundRect(card, UIHelper.dp(this, 22)));
        hdCard.setLayoutParams(UIHelper.llMatchWrapMargin(this, 0, 0, 0, 14));

        TextView hdTitle = UIHelper.label(this, sp.tr("HOURLY DISTRIBUTION", "घंटेवार वितरण"), 12.5f, muted, Fonts.regular());
        hdTitle.setLetterSpacing(0.10f);
        hdCard.addView(hdTitle);

        ChartsView.HourlyDistView hdChart = new ChartsView.HourlyDistView(this);
        hdChart.setData(buckets, accent, track, fg);
        LinearLayout.LayoutParams hdlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, UIHelper.dp(this, 160));
        hdlp.topMargin = UIHelper.dp(this, 14);
        hdCard.addView(hdChart, hdlp);

        LinearLayout hdIcons = new LinearLayout(this);
        hdIcons.setOrientation(LinearLayout.HORIZONTAL);
        hdIcons.setPadding(0, UIHelper.dp(this, 10), 0, 0);
        hdIcons.addView(makeDistCol(Icons.Kind.NIGHT, sp.tr("NIGHT", "रात"), "12a–6a", muted));
        hdIcons.addView(makeDistCol(Icons.Kind.MORNING, sp.tr("MORNING", "सुबह"), "6a–12p", muted));
        hdIcons.addView(makeDistCol(Icons.Kind.AFTERNOON, sp.tr("AFTERNOON", "दोपहर"), "12p–6p", muted));
        hdIcons.addView(makeDistCol(Icons.Kind.EVENING, sp.tr("EVENING", "शाम"), "6p–12a", muted));
        hdCard.addView(hdIcons);
        root.addView(hdCard);

        // PERSONAL RECORDS & BADGES 2x2 Card
        LinearLayout prCard = new LinearLayout(this);
        prCard.setOrientation(LinearLayout.VERTICAL);
        prCard.setPadding(UIHelper.dp(this, 18), UIHelper.dp(this, 18), UIHelper.dp(this, 18), UIHelper.dp(this, 18));
        prCard.setBackground(UIHelper.roundRect(card, UIHelper.dp(this, 22)));
        prCard.setLayoutParams(UIHelper.llMatchWrapMargin(this, 0, 0, 0, 14));

        TextView prTitle = UIHelper.label(this, sp.tr("PERSONAL RECORDS", "व्यक्तिगत रिकॉर्ड"), 12.5f, muted, Fonts.regular());
        prTitle.setLetterSpacing(0.10f);
        prTitle.setPadding(0, 0, 0, UIHelper.dp(this, 12));
        prCard.addView(prTitle);

        String[] best = sp.getBestDayAndDate();
        int bestDay = Integer.parseInt(best[0]);
        int bestStreak = sp.getBestStreak();
        int lifetime = sp.getLifetimeSteps();
        String bestDateFmt = "—".equals(best[1]) ? "—" : StridePrefs.prettyDateWithYear(best[1]);

        LinearLayout prRow1 = new LinearLayout(this);
        prRow1.setOrientation(LinearLayout.HORIZONTAL);
        prRow1.setLayoutParams(UIHelper.llMatchWrapMargin(this, 0, 0, 0, 10));
        prRow1.addView(makeRecordTile(Icons.Kind.TROPHY, 0xFFF5B700, nf.format(bestDay),
                sp.tr("ALL-TIME BEST", "सर्वश्रेष्ठ दिन"), bestDateFmt, true));
        prRow1.addView(makeRecordTile(Icons.Kind.FLAME, 0xFFFF7A00, bestStreak + (bestStreak == 1 ? " DAY" : " DAYS"),
                sp.tr("BEST STREAK", "सर्वश्रेष्ठ स्ट्रीक"),
                sp.isFlexibleGoals() ? (sp.getFlexiblePercent() + "% Goal") : "100% Goal", false));

        LinearLayout prRow2 = new LinearLayout(this);
        prRow2.setOrientation(LinearLayout.HORIZONTAL);
        prRow2.addView(makeRecordTile(Icons.Kind.TREND, accent, nf.format(lifetime),
                sp.tr("LIFETIME STEPS", "कुल कदम"), "", true));
        prRow2.addView(makeRecordTile(Icons.Kind.MAP, 0xFF2F80ED, sp.formatDistance(lifetime),
                sp.tr("TOTAL DISTANCE", "कुल दूरी"), "", false));

        prCard.addView(prRow1);
        prCard.addView(prRow2);
        root.addView(prCard);

        // Recent History (STRICTLY LAST 7 DAYS — each day in its own thin rounded box)
        LinearLayout recHead = new LinearLayout(this);
        recHead.setOrientation(LinearLayout.HORIZONTAL);
        recHead.setGravity(Gravity.CENTER_VERTICAL);
        recHead.setLayoutParams(UIHelper.llMatchWrapMargin(this, 4, 8, 4, 10));
        TextView rhLbl = UIHelper.label(this, sp.tr("RECENT HISTORY (7 DAYS)", "हालिया इतिहास (7 दिन)"), 12f, muted, Fonts.regular());
        rhLbl.setLetterSpacing(0.10f);
        recHead.addView(rhLbl);
        root.addView(recHead);

        int thresh = sp.getStreakThreshold();
        for (int i = 0; i < 7; i++) {
            final String k = StridePrefs.shiftKey(todayKey, -i);
            int s = sp.getStepsForDay(k);
            boolean met = s >= thresh;

            LinearLayout hBox = new LinearLayout(this);
            hBox.setOrientation(LinearLayout.HORIZONTAL);
            hBox.setGravity(Gravity.CENTER_VERTICAL);
            hBox.setPadding(UIHelper.dp(this, 14), UIHelper.dp(this, 11), UIHelper.dp(this, 14), UIHelper.dp(this, 11));
            hBox.setBackground(UIHelper.roundRectStroke(card, UIHelper.dp(this, 14),
                    met ? Color.argb(120, Color.red(accent), Color.green(accent), Color.blue(accent)) : track,
                    UIHelper.dp(this, 1)));
            hBox.setLayoutParams(UIHelper.llMatchWrapMargin(this, 0, 0, 0, 8));

            LinearLayout left = new LinearLayout(this);
            left.setOrientation(LinearLayout.VERTICAL);
            left.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            String tag = i == 0 ? sp.tr("TODAY", "आज") : i == 1 ? sp.tr("YESTERDAY", "कल") : StridePrefs.shortDayName(k);
            TextView dt = UIHelper.label(this, tag, 10f, met ? accent : muted, Fonts.medium());
            dt.setLetterSpacing(0.08f);
            TextView dd = UIHelper.label(this, StridePrefs.prettyDateWithYear(k), 15f, fg, Fonts.regular());
            dd.setPadding(0, UIHelper.dp(this, 1), 0, 0);
            left.addView(dt);
            left.addView(dd);

            TextView dv = UIHelper.label(this, nf.format(s), 18f, met ? accent : fg, Fonts.bold());
            dv.setFontFeatureSettings("tnum");
            hBox.addView(left);
            hBox.addView(dv);
            hBox.setOnClickListener(v -> { tapHaptic(v); showEditDayDialog(k); });
            root.addView(hBox);
        }

        if (pendingScrollToCalendar) {
            pendingScrollToCalendar = false;
            scroll.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
                @Override
                public boolean onPreDraw() {
                    if (scroll.getViewTreeObserver().isAlive()) {
                        scroll.getViewTreeObserver().removeOnPreDrawListener(this);
                    }
                    int targetY = Math.max(0, calCardRef.getTop() - UIHelper.dp(MainActivity.this, 10));
                    scroll.scrollTo(0, targetY);
                    return false;
                }
            });
        }

        return scroll;
    }

    private LinearLayout buildCalendarCard(String todayKey, int card, int accent, int onAccent,
                                           int fg, int muted, int track, NumberFormat nf) {
        if (selectedDateKey == null || selectedDateKey.isEmpty()) selectedDateKey = todayKey;
        String minDateKey = StridePrefs.shiftKey(todayKey, -364);
        int pillBg = pillBgColor();
        int goal = sp.getGoal();
        int threshold = sp.getStreakThreshold();

        LinearLayout calCard = new LinearLayout(this);
        calCard.setOrientation(LinearLayout.VERTICAL);
        calCard.setPadding(UIHelper.dp(this, 16), UIHelper.dp(this, 16), UIHelper.dp(this, 16), UIHelper.dp(this, 16));
        calCard.setBackground(UIHelper.roundRect(card, UIHelper.dp(this, 22)));
        calCard.setLayoutParams(UIHelper.llMatchWrapMargin(this, 0, 0, 0, 14));

        // Title + Mode toggle (MONTH | 1 YEAR)
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setLayoutParams(UIHelper.llMatchWrapMargin(this, 2, 0, 2, 12));

        LinearLayout titleBox = new LinearLayout(this);
        titleBox.setOrientation(LinearLayout.HORIZONTAL);
        titleBox.setGravity(Gravity.CENTER_VERTICAL);
        titleBox.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        View calIco = new View(this);
        int csz = UIHelper.dp(this, 17);
        calIco.setBackground(Icons.of(Icons.Kind.CALENDAR, accent, csz));
        LinearLayout.LayoutParams cilp = new LinearLayout.LayoutParams(csz, csz);
        cilp.rightMargin = UIHelper.dp(this, 8);
        titleBox.addView(calIco, cilp);
        TextView ct = UIHelper.label(this, sp.tr("HISTORY CALENDAR", "इतिहास कैलेंडर"), 12f, muted, Fonts.regular());
        ct.setLetterSpacing(0.10f);
        titleBox.addView(ct);
        head.addView(titleBox);

        LinearLayout modeRow = new LinearLayout(this);
        modeRow.setOrientation(LinearLayout.HORIZONTAL);
        modeRow.setPadding(UIHelper.dp(this, 3), UIHelper.dp(this, 3), UIHelper.dp(this, 3), UIHelper.dp(this, 3));
        modeRow.setBackground(UIHelper.roundRect(innerCardColor(), UIHelper.dp(this, 12)));
        TextView mMonth = makeMiniToggle(sp.tr("MONTH", "माह"), calViewMode == 0, accent, onAccent, muted);
        TextView mYear = makeMiniToggle(sp.tr("1 YEAR", "1 साल"), calViewMode == 1, accent, onAccent, muted);
        mMonth.setOnClickListener(v -> { tapHaptic(v); calViewMode = 0; renderTab(TAB_STATS, false); });
        mYear.setOnClickListener(v -> { tapHaptic(v); calViewMode = 1; renderTab(TAB_STATS, false); });
        modeRow.addView(mMonth);
        modeRow.addView(mYear);
        head.addView(modeRow);
        calCard.addView(head);

        // Selected day detail panel (updates live when user taps ANY date!)
        LinearLayout detailBox = new LinearLayout(this);
        detailBox.setOrientation(LinearLayout.VERTICAL);
        detailBox.setPadding(UIHelper.dp(this, 14), UIHelper.dp(this, 12), UIHelper.dp(this, 14), UIHelper.dp(this, 12));
        detailBox.setBackground(UIHelper.roundRect(innerCardColor(), UIHelper.dp(this, 16)));
        detailBox.setLayoutParams(UIHelper.llMatchWrapMargin(this, 0, 12, 0, 0));

        if (calViewMode == 0) {
            // Month navigation row (< Month Year >), bounded cleanly to last 12 months
            Calendar now = Calendar.getInstance();
            int nowYear = now.get(Calendar.YEAR);
            int nowMonth = now.get(Calendar.MONTH);
            Calendar minCal = Calendar.getInstance();
            minCal.add(Calendar.DAY_OF_YEAR, -364);
            int minYm = minCal.get(Calendar.YEAR) * 12 + minCal.get(Calendar.MONTH);
            int curYm = calYear * 12 + calMonthZero;
            int maxYm = nowYear * 12 + nowMonth;
            if (curYm < minYm) { calYear = minCal.get(Calendar.YEAR); calMonthZero = minCal.get(Calendar.MONTH); curYm = minYm; }
            if (curYm > maxYm) { calYear = nowYear; calMonthZero = nowMonth; curYm = maxYm; }

            Calendar displayCal = Calendar.getInstance();
            displayCal.clear();
            displayCal.set(calYear, calMonthZero, 1);
            String monthTitle = new java.text.SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(displayCal.getTime());

            LinearLayout navRow = new LinearLayout(this);
            navRow.setOrientation(LinearLayout.HORIZONTAL);
            navRow.setGravity(Gravity.CENTER_VERTICAL);
            navRow.setLayoutParams(UIHelper.llMatchWrapMargin(this, 0, 0, 0, 8));

            boolean canPrev = curYm > minYm;
            boolean canNext = curYm < maxYm;

            FrameLayout prevBtn = new FrameLayout(this);
            prevBtn.setLayoutParams(new LinearLayout.LayoutParams(UIHelper.dp(this, 36), UIHelper.dp(this, 36)));
            prevBtn.setBackground(UIHelper.roundRect(pillBg, UIHelper.dp(this, 10)));
            View prevIco = new View(this);
            prevIco.setBackground(Icons.of(Icons.Kind.BACK, canPrev ? fg : track, UIHelper.dp(this, 18)));
            prevBtn.addView(prevIco, new FrameLayout.LayoutParams(UIHelper.dp(this, 18), UIHelper.dp(this, 18), Gravity.CENTER));
            if (canPrev) {
                prevBtn.setOnClickListener(v -> {
                    tapHaptic(v);
                    calMonthZero--;
                    if (calMonthZero < 0) { calMonthZero = 11; calYear--; }
                    renderTab(TAB_STATS, false);
                });
            }

            TextView mLabel = UIHelper.label(this, monthTitle, 15.5f, fg, Fonts.medium());
            mLabel.setGravity(Gravity.CENTER);
            mLabel.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            FrameLayout nextBtn = new FrameLayout(this);
            nextBtn.setLayoutParams(new LinearLayout.LayoutParams(UIHelper.dp(this, 36), UIHelper.dp(this, 36)));
            nextBtn.setBackground(UIHelper.roundRect(pillBg, UIHelper.dp(this, 10)));
            View nextIco = new View(this);
            nextIco.setBackground(Icons.of(Icons.Kind.CHEVRON_RIGHT, canNext ? fg : track, UIHelper.dp(this, 18)));
            nextBtn.addView(nextIco, new FrameLayout.LayoutParams(UIHelper.dp(this, 18), UIHelper.dp(this, 18), Gravity.CENTER));
            if (canNext) {
                nextBtn.setOnClickListener(v -> {
                    tapHaptic(v);
                    calMonthZero++;
                    if (calMonthZero > 11) { calMonthZero = 0; calYear++; }
                    renderTab(TAB_STATS, false);
                });
            }

            navRow.addView(prevBtn);
            navRow.addView(mLabel);
            navRow.addView(nextBtn);
            calCard.addView(navRow);

            // Populate step array for this month
            int[] daySteps = new int[32];
            int maxDay = displayCal.getActualMaximum(Calendar.DAY_OF_MONTH);
            for (int d = 1; d <= maxDay; d++) {
                daySteps[d] = sp.getStepsForDay(StridePrefs.dateKeyFor(calYear, calMonthZero, d));
            }
            ChartsView.MonthCalendarView mcv = new ChartsView.MonthCalendarView(this);
            mcv.setData(calYear, calMonthZero, daySteps, goal, threshold, todayKey, minDateKey, selectedDateKey,
                    accent, onAccent, track, fg, muted);
            mcv.setOnDateSelect(dateKey -> {
                tapHaptic(mcv);
                selectedDateKey = dateKey;
                populateSelectedDayCard(detailBox, dateKey, accent, onAccent, fg, muted, pillBg, nf);
            });
            calCard.addView(mcv, UIHelper.llMatchWrap());
        } else {
            // 1-Year (365-day) scrollable contribution heatmap
            TextView tip = UIHelper.label(this, sp.tr("Tap any square to see steps on that date (past 365 days).", "किसी भी दिन पर टैप करके उसके कदम देखें (पिछले 365 दिन)।"), 12f, muted, Fonts.regular());
            tip.setPadding(UIHelper.dp(this, 2), 0, UIHelper.dp(this, 2), UIHelper.dp(this, 8));
            calCard.addView(tip);

            android.widget.HorizontalScrollView hsv = new android.widget.HorizontalScrollView(this);
            hsv.setHorizontalScrollBarEnabled(false);
            hsv.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
            ChartsView.YearHeatmapView yhv = new ChartsView.YearHeatmapView(this);
            yhv.setData(todayKey, sp, selectedDateKey, accent, track, fg, muted);
            yhv.setOnDateSelect(dateKey -> {
                tapHaptic(yhv);
                selectedDateKey = dateKey;
                populateSelectedDayCard(detailBox, dateKey, accent, onAccent, fg, muted, pillBg, nf);
            });
            hsv.addView(yhv);
            calCard.addView(hsv, UIHelper.llMatchWrap());
            hsv.post(() -> hsv.scrollTo(yhv.getMeasuredWidth(), 0));
        }

        // Intensity legend row
        LinearLayout leg = new LinearLayout(this);
        leg.setOrientation(LinearLayout.HORIZONTAL);
        leg.setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
        leg.setPadding(0, UIHelper.dp(this, 10), 0, 0);
        leg.addView(UIHelper.label(this, sp.tr("Less  ", "कम  "), 10.5f, muted, Fonts.regular()));
        int[] legCols = {
                track,
                Color.argb(75, Color.red(accent), Color.green(accent), Color.blue(accent)),
                Color.argb(145, Color.red(accent), Color.green(accent), Color.blue(accent)),
                accent
        };
        for (int lc : legCols) {
            View sq = new View(this);
            sq.setBackground(UIHelper.roundRect(lc, UIHelper.dp(this, 3)));
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(UIHelper.dp(this, 11), UIHelper.dp(this, 11));
            slp.rightMargin = UIHelper.dp(this, 4);
            leg.addView(sq, slp);
        }
        leg.addView(UIHelper.label(this, sp.tr(" Goal", " लक्ष्य"), 10.5f, muted, Fonts.regular()));
        calCard.addView(leg);

        // Selected Date Detail Box
        populateSelectedDayCard(detailBox, selectedDateKey, accent, onAccent, fg, muted, pillBg, nf);
        calCard.addView(detailBox);

        return calCard;
    }

    private TextView makeMiniToggle(String text, boolean active, int accent, int onAccent, int muted) {
        TextView tv = UIHelper.label(this, text, 10.5f, active ? onAccent : muted, Fonts.medium());
        tv.setLetterSpacing(0.06f);
        tv.setPadding(UIHelper.dp(this, 10), UIHelper.dp(this, 6), UIHelper.dp(this, 10), UIHelper.dp(this, 6));
        if (active) tv.setBackground(UIHelper.roundRect(accent, UIHelper.dp(this, 9)));
        return tv;
    }

    private void populateSelectedDayCard(LinearLayout box, String dateKey, int accent, int onAccent,
                                         int fg, int muted, int pillBg, NumberFormat nf) {
        box.removeAllViews();
        int s = sp.getStepsForDay(dateKey);
        int walk = sp.getWalkForDay(dateKey);
        int run = sp.getRunForDay(dateKey);
        int goal = sp.getGoal();
        int threshold = sp.getStreakThreshold();
        boolean metGoal = s >= threshold;

        LinearLayout topRow = new LinearLayout(this);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout leftCol = new LinearLayout(this);
        leftCol.setOrientation(LinearLayout.VERTICAL);
        leftCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        String dateTitle = dateKey.equals(StridePrefs.todayKey())
                ? sp.tr("Today · ", "आज · ") + StridePrefs.prettyDateWithYear(dateKey)
                : StridePrefs.fullDateLabel(dateKey);
        TextView dt = UIHelper.label(this, dateTitle, 12.5f, muted, Fonts.medium());
        leftCol.addView(dt);

        LinearLayout stepRow = new LinearLayout(this);
        stepRow.setOrientation(LinearLayout.HORIZONTAL);
        stepRow.setGravity(Gravity.BOTTOM);
        TextView bigNum = UIHelper.label(this, nf.format(s), 28f, fg, Fonts.bold());
        bigNum.setFontFeatureSettings("tnum");
        TextView unit = UIHelper.label(this, "  " + sp.tr("steps", "कदम"), 13f, muted, Fonts.regular());
        unit.setPadding(0, 0, 0, UIHelper.dp(this, 4));
        stepRow.addView(bigNum);
        stepRow.addView(unit);
        leftCol.addView(stepRow);
        topRow.addView(leftCol);

        // Edit button
        FrameLayout editBtn = new FrameLayout(this);
        editBtn.setBackground(UIHelper.roundRect(pillBg, UIHelper.dp(this, 10)));
        editBtn.setLayoutParams(new LinearLayout.LayoutParams(UIHelper.dp(this, 36), UIHelper.dp(this, 36)));
        View editIco = new View(this);
        editIco.setBackground(Icons.of(Icons.Kind.EDIT, fg, UIHelper.dp(this, 16)));
        editBtn.addView(editIco, new FrameLayout.LayoutParams(UIHelper.dp(this, 16), UIHelper.dp(this, 16), Gravity.CENTER));
        editBtn.setOnClickListener(v -> { tapHaptic(v); showEditDayDialog(dateKey); });
        topRow.addView(editBtn);
        box.addView(topRow);

        // Status pill + metrics line
        String statusText;
        int statusBg;
        int statusFg;
        if (s <= 0) {
            statusText = sp.tr("No steps recorded", "कोई कदम दर्ज नहीं");
            statusBg = pillBg;
            statusFg = muted;
        } else if (metGoal) {
            statusText = s >= goal ? sp.tr("Goal Met ✓", "लक्ष्य पूरा ✓") : sp.tr("Streak Goal Met ✓", "स्ट्रीक लक्ष्य पूरा ✓");
            statusBg = accent;
            statusFg = onAccent;
        } else {
            statusText = nf.format(Math.max(0, goal - s)) + " " + sp.tr("to goal", "शेष");
            statusBg = pillBg;
            statusFg = fg;
        }

        LinearLayout metaRow = new LinearLayout(this);
        metaRow.setOrientation(LinearLayout.HORIZONTAL);
        metaRow.setGravity(Gravity.CENTER_VERTICAL);
        metaRow.setPadding(0, UIHelper.dp(this, 8), 0, 0);

        TextView badge = UIHelper.label(this, statusText, 10.5f, statusFg, Fonts.medium());
        badge.setPadding(UIHelper.dp(this, 9), UIHelper.dp(this, 4), UIHelper.dp(this, 9), UIHelper.dp(this, 4));
        badge.setBackground(UIHelper.roundRect(statusBg, UIHelper.dp(this, 8)));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.rightMargin = UIHelper.dp(this, 10);
        metaRow.addView(badge, blp);

        TextView statsTxt = UIHelper.label(this,
                sp.formatDistance(s) + "  ·  " + sp.calcCalories(s) + " kcal  ·  " + sp.formatActive(s),
                12f, muted, Fonts.regular());
        metaRow.addView(statsTxt);
        box.addView(metaRow);

        if (s > 0 && (walk > 0 || run > 0)) {
            TextView wrTxt = UIHelper.label(this,
                    sp.tr("Walk: ", "चलना: ") + nf.format(walk) + "  ·  " + sp.tr("Run: ", "दौड़ना: ") + nf.format(run),
                    11.5f, muted, Fonts.regular());
            wrTxt.setPadding(0, UIHelper.dp(this, 6), 0, 0);
            box.addView(wrTxt);
        }
    }

    private View buildFullHistoryView() {
        int accent = accentColor();
        int onAccent = onAccentColor();
        int card = cardColor();
        int fg = textPrimary();
        int muted = textMuted();
        int pillBg = pillBgColor();
        NumberFormat nf = NumberFormat.getIntegerInstance(Locale.getDefault());
        String todayKey = StridePrefs.todayKey();
        int threshold = sp.getStreakThreshold();

        LinearLayout outer = makeSubScreenOuter(sp.tr("1-YEAR HISTORY", "1 साल का इतिहास"), TAB_STATS);
        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(UIHelper.dp(this, 16), UIHelper.dp(this, 4), UIHelper.dp(this, 16), UIHelper.dp(this, 40));
        scroll.addView(body);
        outer.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // 365-Day Summary Card
        int[] sum = sp.getRangeSummary(365);
        LinearLayout sumCard = makeSettingsCard(card);
        sumCard.addView(makeSmallCaps(sp.tr("PAST 365 DAYS OVERVIEW", "पिछले 365 दिनों का सारांश"), muted));
        LinearLayout r1 = new LinearLayout(this);
        r1.setOrientation(LinearLayout.HORIZONTAL);
        r1.setLayoutParams(UIHelper.llMatchWrapMargin(this, 0, 12, 0, 10));
        r1.addView(makeRecordTile(Icons.Kind.TREND, accent, nf.format(sum[0]), sp.tr("TOTAL STEPS", "कुल कदम"), "", true));
        r1.addView(makeRecordTile(Icons.Kind.WALK, 0xFF2F80ED, nf.format(sum[3]), sp.tr("DAILY AVERAGE", "दैनिक औसत"), sp.tr("active days", "सक्रिय दिन"), false));
        LinearLayout r2 = new LinearLayout(this);
        r2.setOrientation(LinearLayout.HORIZONTAL);
        r2.addView(makeRecordTile(Icons.Kind.CALENDAR, 0xFF22C55E, String.valueOf(sum[1]), sp.tr("ACTIVE DAYS", "सक्रिय दिन"), sp.tr("of 365 days", "365 में से"), true));
        r2.addView(makeRecordTile(Icons.Kind.TROPHY, 0xFFF5B700, String.valueOf(sum[2]), sp.tr("GOALS MET", "लक्ष्य पूर्ण"), "", false));
        sumCard.addView(r1);
        sumCard.addView(r2);
        body.addView(sumCard);

        // Filter pills
        LinearLayout filterRow = makePillGroup(
                new String[]{sp.tr("ACTIVE", "सक्रिय"), sp.tr("GOAL MET", "लक्ष्य पूर्ण"), sp.tr("ALL 365", "सभी 365")},
                new String[]{"0", "1", "2"},
                String.valueOf(historyFilter),
                accent, onAccent, pillBg, muted,
                val -> { historyFilter = Integer.parseInt(val); renderTab(TAB_HISTORY, false); });
        LinearLayout.LayoutParams flp = UIHelper.llMatchWrapMargin(this, 0, 8, 0, 12);
        body.addView(filterRow, flp);

        LinearLayout listCard = makeSettingsCard(card);
        int count = 0;
        for (int i = 0; i < 365; i++) {
            String k = StridePrefs.shiftKey(todayKey, -i);
            int s = sp.getStepsForDay(k);
            if (historyFilter == 0 && s <= 0) continue;
            if (historyFilter == 1 && s < threshold) continue;
            if (count > 0) {
                View div = new View(this);
                div.setBackgroundColor(trackColor());
                listCard.addView(div, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, UIHelper.dp(this, 1)));
            }
            count++;

            LinearLayout hRow = new LinearLayout(this);
            hRow.setOrientation(LinearLayout.HORIZONTAL);
            hRow.setGravity(Gravity.CENTER_VERTICAL);
            hRow.setPadding(0, UIHelper.dp(this, 12), 0, UIHelper.dp(this, 12));

            LinearLayout left = new LinearLayout(this);
            left.setOrientation(LinearLayout.VERTICAL);
            left.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            String tag = i == 0 ? sp.tr("TODAY", "आज") : i == 1 ? sp.tr("YESTERDAY", "कल") : StridePrefs.shortDayName(k);
            TextView dt = UIHelper.label(this, tag + "  ·  " + sp.formatDistance(s), 10.5f, muted, Fonts.regular());
            dt.setLetterSpacing(0.06f);
            TextView dd = UIHelper.label(this, StridePrefs.prettyDateWithYear(k), 15.5f, fg, Fonts.medium());
            left.addView(dt);
            left.addView(dd);

            boolean met = s >= threshold;
            TextView dv = UIHelper.label(this, nf.format(s) + (met ? " ✓" : ""), 17f, met ? accent : fg, Fonts.bold());
            dv.setFontFeatureSettings("tnum");
            hRow.addView(left);
            hRow.addView(dv);
            hRow.setOnClickListener(v -> { tapHaptic(v); showEditDayDialog(k); });
            listCard.addView(hRow);
        }

        if (count == 0) {
            TextView empty = UIHelper.label(this,
                    sp.tr("No days match this filter yet. Walk or load sample history in Settings → Widgets & Tools.",
                            "इस फ़िल्टर के लिए अभी कोई डेटा नहीं है।"),
                    13.5f, muted, Fonts.regular());
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(UIHelper.dp(this, 12), UIHelper.dp(this, 24), UIHelper.dp(this, 12), UIHelper.dp(this, 24));
            listCard.addView(empty);
        }
        body.addView(listCard);
        return outer;
    }

    private LinearLayout makeBreakdownLegend(Icons.Kind icon, int iconColor, String text, int textColor) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        l.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        View iv = new View(this);
        int sz = UIHelper.dp(this, 18);
        iv.setBackground(Icons.of(icon, iconColor, sz));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(sz, sz);
        lp.rightMargin = UIHelper.dp(this, 6);
        l.addView(iv, lp);
        l.addView(UIHelper.label(this, text, 13.5f, textColor, Fonts.regular()));
        return l;
    }

    private LinearLayout makeDistCol(Icons.Kind icon, String lbl, String timeRange, int muted) {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        View iv = new View(this);
        int sz = UIHelper.dp(this, 20);
        iv.setBackground(Icons.of(icon, muted, sz));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(sz, sz);
        lp.bottomMargin = UIHelper.dp(this, 6);
        col.addView(iv, lp);
        TextView tv = UIHelper.label(this, lbl, 10f, muted, Fonts.medium());
        tv.setGravity(Gravity.CENTER);
        tv.setSingleLine(true);
        tv.setEllipsize(android.text.TextUtils.TruncateAt.END);
        tv.setLetterSpacing(0.05f);
        col.addView(tv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        if (timeRange != null && !timeRange.isEmpty()) {
            int subCol = Color.argb(150, Color.red(muted), Color.green(muted), Color.blue(muted));
            TextView rng = UIHelper.label(this, timeRange, 8.5f, subCol, Fonts.regular());
            rng.setGravity(Gravity.CENTER);
            rng.setSingleLine(true);
            rng.setPadding(0, UIHelper.dp(this, 2), 0, 0);
            col.addView(rng, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
        return col;
    }

    private LinearLayout makeRecordTile(Icons.Kind icon, int icColor, String big, String title, String sub, boolean addRightGap) {
        LinearLayout tile = new LinearLayout(this);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setPadding(UIHelper.dp(this, 14), UIHelper.dp(this, 14), UIHelper.dp(this, 14), UIHelper.dp(this, 14));
        tile.setBackground(UIHelper.roundRect(innerCardColor(), UIHelper.dp(this, 16)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        if (addRightGap) lp.rightMargin = UIHelper.dp(this, 10);
        tile.setLayoutParams(lp);

        View iv = new View(this);
        int sz = UIHelper.dp(this, 22);
        iv.setBackground(Icons.of(icon, icColor, sz));
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(sz, sz);
        ilp.bottomMargin = UIHelper.dp(this, 10);
        tile.addView(iv, ilp);

        tile.addView(UIHelper.label(this, big, 18f, textPrimary(), Fonts.regular()));
        TextView t = UIHelper.label(this, title, 10.5f, textMuted(), Fonts.regular());
        t.setLetterSpacing(0.06f);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = UIHelper.dp(this, 2);
        tile.addView(t, tlp);

        if (sub != null && !sub.isEmpty()) {
            tile.addView(UIHelper.label(this, sub, 10.5f, textMuted(), Fonts.regular()));
        }
        return tile;
    }

    private LinearLayout makeSubScreenOuter(String titleText, int backTab) {
        int fg = textPrimary();
        LinearLayout outer = new LinearLayout(this);
        outer.setOrientation(LinearLayout.VERTICAL);
        outer.setBackgroundColor(bgColor());
        outer.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(UIHelper.dp(this, 8), UIHelper.dp(this, 8), UIHelper.dp(this, 52), UIHelper.dp(this, 8));

        FrameLayout backBtn = new FrameLayout(this);
        int bsz = UIHelper.dp(this, 44);
        backBtn.setLayoutParams(new LinearLayout.LayoutParams(bsz, bsz));
        View backIco = new View(this);
        int bis = UIHelper.dp(this, 24);
        backIco.setBackground(Icons.of(Icons.Kind.BACK, fg, bis));
        backBtn.addView(backIco, new FrameLayout.LayoutParams(bis, bis, Gravity.CENTER));
        backBtn.setOnClickListener(v -> { tapHaptic(v); hideKeyboard(windowRoot); renderTab(backTab, false); });

        TextView title = UIHelper.label(this, titleText, 15.5f, fg, Fonts.medium());
        title.setLetterSpacing(0.12f);
        title.setGravity(Gravity.CENTER);
        title.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        header.addView(backBtn);
        header.addView(title);
        outer.addView(header);
        return outer;
    }

    private LinearLayout makeSettingsMenuRow(Icons.Kind icon, int iconBg, int iconFg, String title, String subtitle,
                                             int fg, int muted, int targetTab) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(UIHelper.dp(this, 4), UIHelper.dp(this, 13), UIHelper.dp(this, 4), UIHelper.dp(this, 13));

        FrameLayout badge = new FrameLayout(this);
        int bsz = UIHelper.dp(this, 40);
        badge.setBackground(UIHelper.roundRect(iconBg, UIHelper.dp(this, 12)));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(bsz, bsz);
        blp.rightMargin = UIHelper.dp(this, 14);
        View iv = new View(this);
        int isz = UIHelper.dp(this, 20);
        iv.setBackground(Icons.of(icon, iconFg, isz));
        badge.addView(iv, new FrameLayout.LayoutParams(isz, isz, Gravity.CENTER));
        row.addView(badge, blp);

        LinearLayout textCol = new LinearLayout(this);
        textCol.setOrientation(LinearLayout.VERTICAL);
        textCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        textCol.addView(UIHelper.label(this, title, 15.5f, fg, Fonts.medium()));
        if (subtitle != null && !subtitle.isEmpty()) {
            TextView sub = UIHelper.label(this, subtitle, 12f, muted, Fonts.regular());
            sub.setPadding(0, UIHelper.dp(this, 2), 0, 0);
            sub.setSingleLine(true);
            textCol.addView(sub);
        }
        row.addView(textCol);

        View chev = new View(this);
        chev.setBackground(Icons.of(Icons.Kind.CHEVRON_RIGHT, muted, UIHelper.dp(this, 18)));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(UIHelper.dp(this, 18), UIHelper.dp(this, 18));
        clp.leftMargin = UIHelper.dp(this, 8);
        row.addView(chev, clp);

        row.setClickable(true);
        attachPressAnim(row);
        row.setOnClickListener(v -> { tapHaptic(v); renderTab(targetTab, false); });
        return row;
    }

    private void addRowDivider(LinearLayout parent) {
        View div = new View(this);
        div.setBackgroundColor(trackColor());
        parent.addView(div, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, UIHelper.dp(this, 1)));
    }

    private View buildSettingsHubView() {
        int accent = accentColor();
        int onAccent = onAccentColor();
        int card = cardColor();
        int fg = textPrimary();
        int muted = textMuted();
        int pillBg = pillBgColor();
        NumberFormat nf = NumberFormat.getIntegerInstance(Locale.getDefault());

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(bgColor());
        scroll.setVerticalScrollBarEnabled(false);

        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(UIHelper.dp(this, 16), UIHelper.dp(this, 16), UIHelper.dp(this, 16), UIHelper.dp(this, 118));
        scroll.addView(body);

        // Clean top header
        TextView head = UIHelper.label(this, sp.tr("Settings", "सेटिंग्स"), 28f, fg, Fonts.bold());
        head.setPadding(UIHelper.dp(this, 4), UIHelper.dp(this, 4), UIHelper.dp(this, 4), UIHelper.dp(this, 4));
        body.addView(head);
        TextView headSub = UIHelper.label(this, sp.tr("Tap any category to open its options", "ऑप्शन खोलने के लिए किसी भी श्रेणी पर टैप करें"), 13f, muted, Fonts.regular());
        headSub.setPadding(UIHelper.dp(this, 4), 0, UIHelper.dp(this, 4), UIHelper.dp(this, 14));
        body.addView(headSub);

        // Top Profile Card (DP + Name + Verified Tick + Age/Weight summary)
        LinearLayout profCard = makeSettingsCard(card);
        profCard.setOrientation(LinearLayout.HORIZONTAL);
        profCard.setGravity(Gravity.CENTER_VERTICAL);
        profCard.setPadding(UIHelper.dp(this, 14), UIHelper.dp(this, 14), UIHelper.dp(this, 14), UIHelper.dp(this, 14));
        profCard.setLayoutParams(UIHelper.llMatchWrapMargin(this, 0, 0, 0, 12));

        int avSz = UIHelper.dp(this, 56);
        FrameLayout avWrap = buildProfileAvatarView(avSz, accent, onAccent);
        LinearLayout.LayoutParams avLp = new LinearLayout.LayoutParams(avSz, avSz);
        avLp.rightMargin = UIHelper.dp(this, 14);
        profCard.addView(avWrap, avLp);

        LinearLayout pText = new LinearLayout(this);
        pText.setOrientation(LinearLayout.VERTICAL);
        pText.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout nameLine = new LinearLayout(this);
        nameLine.setOrientation(LinearLayout.HORIZONTAL);
        nameLine.setGravity(Gravity.CENTER_VERTICAL);
        String pName = sp.getProfileName();
        String shownName = pName.isEmpty() ? sp.tr("Your Profile", "आपकी प्रोफ़ाइल") : pName;
        TextView pntv = UIHelper.label(this, shownName, 17f, fg, Fonts.bold());
        pntv.setSingleLine(true);
        pntv.setEllipsize(android.text.TextUtils.TruncateAt.END);
        nameLine.addView(pntv);
        String tick = sp.getTickBadge();
        if ("blue".equals(tick) || "silver".equals(tick) || "gold".equals(tick)) {
            View tickView = new View(this);
            int tsz = UIHelper.dp(this, 18);
            tickView.setBackground(Icons.verifiedBadge(tick, tsz));
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(tsz, tsz);
            tlp.leftMargin = UIHelper.dp(this, 6);
            nameLine.addView(tickView, tlp);
        }
        pText.addView(nameLine);

        StringBuilder pMeta = new StringBuilder();
        int pAge = sp.getProfileAge();
        if (pAge > 0) pMeta.append(pAge).append(" yrs");
        if (pMeta.length() > 0) pMeta.append(" · ");
        pMeta.append(sp.isImperial() ? Math.round(sp.getWeightKg() * 2.20462f) + " lb" : sp.getWeightKg() + " kg");
        String pUser = sp.getProfileUsername();
        if (!pUser.isEmpty()) pMeta.append(" · ").append(pUser.startsWith("@") ? pUser : "@" + pUser);
        if (pName.isEmpty()) {
            pMeta.setLength(0);
            pMeta.append(sp.tr("Add name, DP, banner, age, weight & tick", "नाम, DP, बैनर, उम्र, वजन और टिक जोड़ें"));
        }
        TextView pSub = UIHelper.label(this, pMeta.toString(), 12f, muted, Fonts.regular());
        pSub.setPadding(0, UIHelper.dp(this, 3), 0, 0);
        pSub.setSingleLine(true);
        pSub.setEllipsize(android.text.TextUtils.TruncateAt.END);
        pText.addView(pSub);
        profCard.addView(pText);

        View pChev = new View(this);
        pChev.setBackground(Icons.of(Icons.Kind.CHEVRON_RIGHT, muted, UIHelper.dp(this, 18)));
        LinearLayout.LayoutParams pclp = new LinearLayout.LayoutParams(UIHelper.dp(this, 18), UIHelper.dp(this, 18));
        pclp.leftMargin = UIHelper.dp(this, 8);
        profCard.addView(pChev, pclp);

        profCard.setClickable(true);
        attachPressAnim(profCard);
        profCard.setOnClickListener(v -> { tapHaptic(v); discardProfileDraft(); renderTab(TAB_SET_PROFILE, false); });
        body.addView(profCard);

        // Group 1: Personalization & Preferences (FIXED distinct icon colors — never affected by accent color!)
        LinearLayout g1Label = UIHelper.sectionHeader(this, Icons.Kind.PALETTE, sp.tr("PERSONALIZE", "व्यक्तिगत"), 0xFF8B5CF6, muted);
        ((LinearLayout.LayoutParams) g1Label.getLayoutParams()).topMargin = UIHelper.dp(this, 8);
        body.addView(g1Label);

        String appSub = sp.getThemeDisplayName() + " · " + sp.getHomeStyleDisplayName() + " · " + Fonts.getDisplayName(sp.getFontStyle());
        String goalSub = nf.format(sp.getGoal()) + " " + sp.tr("steps", "कदम") + " · " + (sp.isFlexibleGoals()
                ? ("Flexible " + sp.getFlexiblePercent() + "%") : "Strict 100%");
        String unitSub = sp.isImperial() ? "Imperial (Miles / lb)" : "Metric (KM / kg)";
        String vibSub = "off".equals(sp.getHapticLevel())
                ? "Off"
                : sp.getHapticLevel().toUpperCase(Locale.US) + (sp.isGoalHapticEnabled() ? " · Goal pulse ON" : "");
        String notifSub = (sp.settings().optBoolean("notifOngoing", false) ? "Status bar ON" : "Status bar OFF")
                + " · " + (sp.settings().optBoolean("notifGoal", true) ? "Goal alert ON" : "Goal alert OFF");

        LinearLayout c1 = makeSettingsCard(card);
        c1.setPadding(UIHelper.dp(this, 14), UIHelper.dp(this, 6), UIHelper.dp(this, 14), UIHelper.dp(this, 6));
        c1.addView(makeSettingsMenuRow(Icons.Kind.PALETTE, 0xFF8B5CF6, 0xFFFFFFFF,
                sp.tr("Appearance & Themes", "दिखावट और थीम्स"), appSub, fg, muted, TAB_SET_APPEARANCE));
        addRowDivider(c1);
        c1.addView(makeSettingsMenuRow(Icons.Kind.TARGET, 0xFFEF4444, 0xFFFFFFFF,
                sp.tr("Daily Goal & Streak", "दैनिक लक्ष्य और स्ट्रीक"), goalSub, fg, muted, TAB_SET_GOALS));
        addRowDivider(c1);
        c1.addView(makeSettingsMenuRow(Icons.Kind.RULER, 0xFF0EA5E9, 0xFFFFFFFF,
                sp.tr("Units & Display", "इकाई और डिस्प्ले"), unitSub, fg, muted, TAB_SET_UNITS));
        addRowDivider(c1);
        c1.addView(makeSettingsMenuRow(Icons.Kind.VIBRATE, 0xFFF59E0B, 0xFFFFFFFF,
                sp.tr("Vibration & Haptics", "वाइब्रेशन और हैप्टिक्स"), vibSub, fg, muted, TAB_SET_VIBRATION));
        addRowDivider(c1);
        c1.addView(makeSettingsMenuRow(Icons.Kind.BELL, 0xFFEC4899, 0xFFFFFFFF,
                sp.tr("Notifications", "नोटिफिकेशन"), notifSub, fg, muted, TAB_SET_NOTIFS));
        body.addView(c1);

        // Group 2: Tracking & Data
        body.addView(UIHelper.sectionHeader(this, Icons.Kind.SLIDERS, sp.tr("TRACKING & DATA", "ट्रैकिंग और डेटा"), 0xFF10B981, muted));

        String filterLbl = sp.settings().optString("vehicleFilter", "high").toUpperCase(Locale.US);
        String hcSub = sp.settings().optBoolean("hcSyncSteps", false) ? "Sync enabled" : "Off";

        LinearLayout c2 = makeSettingsCard(card);
        c2.setPadding(UIHelper.dp(this, 14), UIHelper.dp(this, 6), UIHelper.dp(this, 14), UIHelper.dp(this, 6));
        c2.addView(makeSettingsMenuRow(Icons.Kind.SLIDERS, 0xFF10B981, 0xFFFFFFFF,
                sp.tr("Motion & Battery", "सेंसर और बैटरी"),
                "Filter: " + filterLbl + " · Cal: " + (sp.getStepCalibrationPct() >= 0 ? "+" : "") + sp.getStepCalibrationPct() + "%",
                fg, muted, TAB_SET_MOTION));
        addRowDivider(c2);
        c2.addView(makeSettingsMenuRow(Icons.Kind.HEART, 0xFFF43F5E, 0xFFFFFFFF,
                "Health Connect", hcSub, fg, muted, TAB_SET_HEALTH));
        addRowDivider(c2);
        c2.addView(makeSettingsMenuRow(Icons.Kind.CLOUD, 0xFF6366F1, 0xFFFFFFFF,
                sp.tr("Backup & Restore", "बैकअप और रीस्टोर"), sp.getDbSummary(), fg, muted, TAB_SET_BACKUP));
        addRowDivider(c2);
        c2.addView(makeSettingsMenuRow(Icons.Kind.PHONE, 0xFF14B8A6, 0xFFFFFFFF,
                sp.tr("Widgets & Tools", "विजेट और टूल्स"), "5 home widgets · Sample data", fg, muted, TAB_SET_TOOLS));
        body.addView(c2);

        // Group 3: About & Share
        body.addView(UIHelper.sectionHeader(this, Icons.Kind.INFO, sp.tr("APP INFO", "ऐप जानकारी"), 0xFF3B82F6, muted));
        LinearLayout c3 = makeSettingsCard(card);
        c3.setPadding(UIHelper.dp(this, 14), UIHelper.dp(this, 6), UIHelper.dp(this, 14), UIHelper.dp(this, 6));
        c3.addView(makeSettingsMenuRow(Icons.Kind.INFO, 0xFF3B82F6, 0xFFFFFFFF,
                sp.tr("About & Share", "परिचय और शेयर"), "Strivo " + APP_VERSION_LABEL + " · " + DEV_HANDLE, fg, muted, TAB_SET_ABOUT));
        body.addView(c3);

        return scroll;
    }

    // Sub-screen 1: Appearance
    private View buildAppearanceSettingsView() {
        int accent = accentColor();
        int onAccent = onAccentColor();
        int card = cardColor();
        int fg = textPrimary();
        int muted = textMuted();
        int pillBg = pillBgColor();

        LinearLayout outer = makeSubScreenOuter(sp.tr("APPEARANCE", "दिखावट"), TAB_SETTINGS);
        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(UIHelper.dp(this, 16), UIHelper.dp(this, 8), UIHelper.dp(this, 16), UIHelper.dp(this, 40));
        scroll.addView(body);
        outer.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout appCard = makeSettingsCard(card);
        appCard.addView(makeSmallCaps(sp.tr("ACCENT COLOR", "एक्सेंट कलर"), muted));
        LinearLayout swatches = new LinearLayout(this);
        swatches.setOrientation(LinearLayout.HORIZONTAL);
        swatches.setPadding(0, UIHelper.dp(this, 12), 0, UIHelper.dp(this, 18));
        for (int i = 0; i < StridePrefs.SWATCHES.length; i++) {
            final String hex = StridePrefs.SWATCHES[i];
            int cVal = Color.parseColor(hex);
            boolean active = hex.equalsIgnoreCase(sp.getAccentHex());
            FrameLayout slot = new FrameLayout(this);
            slot.setLayoutParams(new LinearLayout.LayoutParams(0, UIHelper.dp(this, 50), 1f));
            View dot = new View(this);
            dot.setBackground(UIHelper.circle(cVal, fg, active ? UIHelper.dp(this, 2) : 0));
            slot.addView(dot, new FrameLayout.LayoutParams(UIHelper.dp(this, 44), UIHelper.dp(this, 44), Gravity.CENTER));
            slot.setOnClickListener(v -> { tapHaptic(v); sp.setAccentHex(hex); renderTab(TAB_SET_APPEARANCE, false); scheduleWidgetsAndNotif(); });
            swatches.addView(slot);
        }
        appCard.addView(swatches);

        appCard.addView(makeSmallCaps(sp.tr("CUSTOM HEX COLOR", "कस्टम हेक्स कलर"), muted));
        LinearLayout hexRow = new LinearLayout(this);
        hexRow.setOrientation(LinearLayout.HORIZONTAL);
        hexRow.setGravity(Gravity.CENTER_VERTICAL);
        hexRow.setPadding(0, UIHelper.dp(this, 8), 0, UIHelper.dp(this, 18));

        EditText hexIn = new EditText(this);
        hexIn.setText(sp.getAccentHex());
        hexIn.setHint("#E30512");
        hexIn.setTextColor(fg);
        hexIn.setHintTextColor(muted);
        hexIn.setTextSize(15f);
        hexIn.setTypeface(Fonts.medium());
        hexIn.setSingleLine(true);
        hexIn.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
                | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
        hexIn.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(10)});
        hexIn.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
        hexIn.setPadding(UIHelper.dp(this, 16), UIHelper.dp(this, 12), UIHelper.dp(this, 16), UIHelper.dp(this, 12));
        hexIn.setBackground(UIHelper.roundRect(pillBg, UIHelper.dp(this, 12)));
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        hlp.rightMargin = UIHelper.dp(this, 12);
        hexRow.addView(hexIn, hlp);

        FrameLayout applyHexBtn = new FrameLayout(this);
        applyHexBtn.setBackground(UIHelper.circle(accent, fg, UIHelper.dp(this, 2)));
        int ab = UIHelper.dp(this, 46);
        applyHexBtn.setLayoutParams(new LinearLayout.LayoutParams(ab, ab));
        View checkIco = new View(this);
        int csz = UIHelper.dp(this, 22);
        checkIco.setBackground(Icons.of(Icons.Kind.CHECK, onAccent, csz));
        applyHexBtn.addView(checkIco, new FrameLayout.LayoutParams(csz, csz, Gravity.CENTER));
        applyHexBtn.setClickable(true);

        hexIn.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(android.text.Editable s) {
                Integer preview = StridePrefs.parseHexSafe(s != null ? s.toString() : "");
                if (preview != null) {
                    int checkCol = StridePrefs.isColorLight(preview) ? 0xFF000000 : 0xFFFFFFFF;
                    applyHexBtn.setBackground(UIHelper.circle(preview, fg, UIHelper.dp(MainActivity.this, 2)));
                    checkIco.setBackground(Icons.of(Icons.Kind.CHECK, checkCol, csz));
                }
            }
        });

        Runnable applyCustomHex = () -> {
            hideKeyboard(hexIn);
            String raw = hexIn.getText() != null ? hexIn.getText().toString() : "";
            if (sp.setAccentHex(raw)) {
                renderTab(TAB_SET_APPEARANCE, false);
                scheduleWidgetsAndNotif();
            } else {
                Toast.makeText(this, "Enter valid hex like #E30512 or #F50", Toast.LENGTH_SHORT).show();
            }
        };
        applyHexBtn.setOnClickListener(v -> { tapHaptic(v); applyCustomHex.run(); });
        hexIn.setOnEditorActionListener((tv, actionId, event) -> {
            if (actionId == android.view.inputmethod.EditorInfo.IME_ACTION_DONE) {
                applyCustomHex.run();
                return true;
            }
            return false;
        });
        hexRow.addView(applyHexBtn);
        appCard.addView(hexRow);

        appCard.addView(makeSmallCaps(sp.tr("HOME SCREEN STYLE", "होम स्क्रीन स्टाइल"), muted));
        TextView hsNote = UIHelper.label(this,
                sp.tr("Classic Fill is default. Switch to Ring Dashboard for the circular arc view.",
                        "Classic Fill डिफ़ॉल्ट है। रिंग व्यू के लिए Ring Dashboard चुनें।"),
                11.5f, muted, Fonts.regular());
        hsNote.setPadding(0, UIHelper.dp(this, 4), 0, UIHelper.dp(this, 8));
        appCard.addView(hsNote);

        LinearLayout hsRow = makePillGroup(
                new String[]{
                        sp.tr("CLASSIC", "क्लासिक"),
                        sp.tr("RING DASH", "रिंग डैश"),
                        sp.tr("MIN RING", "मिन रिंग")
                },
                new String[]{"classic", "ring_dashboard", "minimal_ring"},
                sp.getHomeStyle(), accent, onAccent, pillBg, muted,
                val -> {
                    sp.setHomeStyle(val);
                    renderTab(TAB_SET_APPEARANCE, false);
                });
        appCard.addView(hsRow);

        appCard.addView(makeSmallCapsTop(sp.tr("APP THEME", "ऐप थीम"), muted, 18));
        appCard.addView(buildThemeSwatchGrid(accent, fg, muted));

        appCard.addView(makeSmallCapsTop(sp.tr("APP ICON (HOME SCREEN)", "ऐप आइकन (होम स्क्रीन)"), muted, 18));
        TextView icNote = UIHelper.label(this,
                sp.tr("12 borderless HD shoe icons. Tap any color or enter a hex code below to match your icon.",
                        "12 बॉर्डरलेस HD शू आइकन। कोई भी रंग चुनें या नीचे हेक्स कोड डालकर मैच करें।"),
                11.5f, muted, Fonts.regular());
        icNote.setPadding(0, UIHelper.dp(this, 4), 0, UIHelper.dp(this, 6));
        appCard.addView(icNote);
        appCard.addView(buildAppIconGrid(accent, fg, muted, pillBg));

        appCard.addView(makeSmallCapsTop(sp.tr("FONT STYLE", "फ़ॉन्ट स्टाइल"), muted, 18));
        LinearLayout fontLink = makeSettingsMenuRow(Icons.Kind.FONT, pillBg, accent,
                Fonts.getDisplayName(sp.getFontStyle()),
                sp.tr("Tap to preview & choose from ", "सभी ") + Fonts.ALL_STYLES.length + sp.tr(" fonts", " फ़ॉन्ट्स चुनें"),
                fg, muted, TAB_SET_FONTS);
        appCard.addView(fontLink);

        appCard.addView(makeSmallCapsTop(sp.tr("Language", "भाषा").toUpperCase(Locale.getDefault()), muted, 14));
        LinearLayout langBox = new LinearLayout(this);
        langBox.setOrientation(LinearLayout.HORIZONTAL);
        langBox.setGravity(Gravity.CENTER_VERTICAL);
        langBox.setPadding(UIHelper.dp(this, 16), UIHelper.dp(this, 14), UIHelper.dp(this, 14), UIHelper.dp(this, 14));
        langBox.setBackground(UIHelper.roundRect(pillBg, UIHelper.dp(this, 12)));
        langBox.setLayoutParams(UIHelper.llMatchWrapMargin(this, 0, 8, 0, 0));
        TextView ltv = UIHelper.label(this, sp.getLanguageDisplayName(), 14.5f, fg, Fonts.regular());
        ltv.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        View chev = new View(this);
        chev.setBackground(Icons.of(Icons.Kind.CHEVRON_DOWN, fg, UIHelper.dp(this, 18)));
        langBox.addView(ltv);
        langBox.addView(chev, new LinearLayout.LayoutParams(UIHelper.dp(this, 18), UIHelper.dp(this, 18)));
        langBox.setOnClickListener(v -> showLanguageDialog());
        appCard.addView(langBox);
        body.addView(appCard);
        return outer;
    }

    private LinearLayout buildAppIconGrid(int accent, int fg, int muted, int pillBg) {
        final String[] ids = StridePrefs.APP_ICON_IDS;
        final String[] names = StridePrefs.APP_ICON_NAMES;
        final int[] drawables = {
                R.drawable.icon_preview_red,
                R.drawable.icon_preview_rose,
                R.drawable.icon_preview_orange,
                R.drawable.icon_preview_gold,
                R.drawable.icon_preview_lime,
                R.drawable.icon_preview_green,
                R.drawable.icon_preview_teal,
                R.drawable.icon_preview_blue,
                R.drawable.icon_preview_indigo,
                R.drawable.icon_preview_purple,
                R.drawable.icon_preview_pink,
                R.drawable.icon_preview_black
        };
        final int count = ids.length;
        String cur = sp.getAppIcon();
        final LinearLayout[] tiles = new LinearLayout[count];
        final TextView[] labels = new TextView[count];
        final int innerBg = innerCardColor();
        final int idleBorder = dialogBorderColor();
        final int onAccent = onAccentColor();

        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setPadding(0, UIHelper.dp(this, 6), 0, 0);

        final int cols = 4;
        final int rows = (count + cols - 1) / cols;
        final FrameLayout livePreviewBg = new FrameLayout(this);
        final ImageView livePreviewShoe = new ImageView(this);
        final EditText iconHexIn = new EditText(this);
        final TextView matchStatus = UIHelper.label(this, "", 10.5f, muted, Fonts.regular());

        final Runnable[] refreshPreviewRef = new Runnable[1];
        final java.util.function.Consumer<String> selectIconInPlace = chosenId -> {
            int chosenIdx = 0;
            for (int j = 0; j < count; j++) {
                if (ids[j].equals(chosenId)) { chosenIdx = j; break; }
            }
            String actualId = ids[chosenIdx];
            if (!actualId.equals(sp.getAppIcon())) {
                sp.setAppIcon(actualId);
                final String target = actualId;
                mainHandler.postDelayed(() -> new Thread(() -> applyLauncherIcon(target)).start(), 90L);
            }
            for (int j = 0; j < count; j++) {
                boolean sel = j == chosenIdx;
                tiles[j].setBackground(UIHelper.roundRectStroke(
                        innerBg, UIHelper.dp(this, 14),
                        sel ? accent : idleBorder,
                        UIHelper.dp(this, sel ? 2 : 1)));
                labels[j].setTextColor(sel ? accent : fg);
                labels[j].setTypeface(sel ? Fonts.bold() : Fonts.medium());
            }
            matchStatus.setText(sp.tr("Active icon: ", "सक्रिय आइकन: ")
                    + names[chosenIdx] + " (" + StridePrefs.APP_ICON_HEXES[chosenIdx] + ")");
        };

        for (int r = 0; r < rows; r++) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            if (r < rows - 1) row.setLayoutParams(UIHelper.llMatchWrapMargin(this, 0, 0, 0, 8));
            for (int c = 0; c < cols; c++) {
                final int idx = r * cols + c;
                final String id = ids[idx];
                boolean active = id.equals(cur);

                LinearLayout tile = new LinearLayout(this);
                tile.setOrientation(LinearLayout.VERTICAL);
                tile.setGravity(Gravity.CENTER);
                tile.setPadding(UIHelper.dp(this, 4), UIHelper.dp(this, 8), UIHelper.dp(this, 4), UIHelper.dp(this, 7));
                tile.setBackground(UIHelper.roundRectStroke(
                        innerBg, UIHelper.dp(this, 14),
                        active ? accent : idleBorder,
                        UIHelper.dp(this, active ? 2 : 1)));
                LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                if (c < cols - 1) tlp.rightMargin = UIHelper.dp(this, 6);
                tile.setLayoutParams(tlp);

                ImageView iv = new ImageView(this);
                iv.setImageResource(drawables[idx]);
                iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
                LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(UIHelper.dp(this, 42), UIHelper.dp(this, 42));
                ilp.bottomMargin = UIHelper.dp(this, 5);
                tile.addView(iv, ilp);

                TextView lbl = UIHelper.label(this, names[idx], 10.5f, active ? accent : fg, active ? Fonts.bold() : Fonts.medium());
                lbl.setSingleLine(true);
                tile.addView(lbl);
                tiles[idx] = tile;
                labels[idx] = lbl;

                tile.setOnClickListener(v -> {
                    tapHaptic(v);
                    selectIconInPlace.accept(id);
                    iconHexIn.setText(StridePrefs.APP_ICON_HEXES[idx]);
                    iconHexIn.setSelection(iconHexIn.getText().length());
                    if (refreshPreviewRef[0] != null) refreshPreviewRef[0].run();
                });
                row.addView(tile);
            }
            wrap.addView(row);
        }

        // Hex color matcher row with live exact-hex preview
        wrap.addView(makeSmallCapsTop(sp.tr("ICON HEX COLOR MATCHER", "आइकन हेक्स कलर मैचर"), muted, 16));
        LinearLayout matcherRow = new LinearLayout(this);
        matcherRow.setOrientation(LinearLayout.HORIZONTAL);
        matcherRow.setGravity(Gravity.CENTER_VERTICAL);
        matcherRow.setPadding(0, UIHelper.dp(this, 8), 0, UIHelper.dp(this, 6));

        int prevSz = UIHelper.dp(this, 46);
        livePreviewBg.setLayoutParams(new LinearLayout.LayoutParams(prevSz, prevSz));
        livePreviewShoe.setScaleType(ImageView.ScaleType.FIT_CENTER);
        livePreviewBg.addView(livePreviewShoe, new FrameLayout.LayoutParams(prevSz, prevSz, Gravity.CENTER));
        ((LinearLayout.LayoutParams) livePreviewBg.getLayoutParams()).rightMargin = UIHelper.dp(this, 10);
        matcherRow.addView(livePreviewBg);

        iconHexIn.setText(StridePrefs.getAppIconHex(cur));
        iconHexIn.setHint("#00B894");
        iconHexIn.setTextColor(fg);
        iconHexIn.setHintTextColor(muted);
        iconHexIn.setTextSize(14f);
        iconHexIn.setTypeface(Fonts.medium());
        iconHexIn.setSingleLine(true);
        iconHexIn.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
                | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
        iconHexIn.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(10)});
        iconHexIn.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
        iconHexIn.setPadding(UIHelper.dp(this, 14), UIHelper.dp(this, 11), UIHelper.dp(this, 14), UIHelper.dp(this, 11));
        iconHexIn.setBackground(UIHelper.roundRect(pillBg, UIHelper.dp(this, 12)));
        LinearLayout.LayoutParams ihlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        ihlp.rightMargin = UIHelper.dp(this, 8);
        matcherRow.addView(iconHexIn, ihlp);

        TextView matchBtn = UIHelper.label(this, sp.tr("APPLY", "लागू"), 11.5f, onAccent, Fonts.bold());
        matchBtn.setGravity(Gravity.CENTER);
        matchBtn.setPadding(UIHelper.dp(this, 14), UIHelper.dp(this, 12), UIHelper.dp(this, 14), UIHelper.dp(this, 12));
        matchBtn.setBackground(UIHelper.roundRect(accent, UIHelper.dp(this, 12)));
        matcherRow.addView(matchBtn);
        wrap.addView(matcherRow);

        refreshPreviewRef[0] = () -> {
            String raw = iconHexIn.getText() != null ? iconHexIn.getText().toString() : "";
            Integer parsed = StridePrefs.parseHexSafe(raw);
            int col = parsed != null ? parsed : Color.parseColor(StridePrefs.getAppIconHex(sp.getAppIcon()));
            livePreviewBg.setBackground(UIHelper.roundRect(col, UIHelper.dp(this, 11)));
            double lum = (0.299 * Color.red(col) + 0.587 * Color.green(col) + 0.114 * Color.blue(col)) / 255.0;
            livePreviewShoe.setImageResource(lum < 0.18 ? R.drawable.ic_shoe_preview_light : R.drawable.ic_shoe_preview_dark);
        };
        refreshPreviewRef[0].run();

        iconHexIn.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(android.text.Editable s) {
                if (refreshPreviewRef[0] != null) refreshPreviewRef[0].run();
            }
        });

        Runnable applyHexIcon = () -> {
            hideKeyboard(iconHexIn);
            String raw = iconHexIn.getText() != null ? iconHexIn.getText().toString() : "";
            if (StridePrefs.parseHexSafe(raw) == null) {
                matchStatus.setText(sp.tr("Enter valid hex like #00B894 or #E30512", "सही हेक्स डालें जैसे #00B894"));
                return;
            }
            String matched = StridePrefs.nearestAppIconForHex(raw);
            selectIconInPlace.accept(matched);
        };
        matchBtn.setOnClickListener(v -> { tapHaptic(v); applyHexIcon.run(); });
        iconHexIn.setOnEditorActionListener((tv, actionId, event) -> {
            if (actionId == android.view.inputmethod.EditorInfo.IME_ACTION_DONE) {
                applyHexIcon.run();
                return true;
            }
            return false;
        });

        LinearLayout quickMatchRow = new LinearLayout(this);
        quickMatchRow.setOrientation(LinearLayout.HORIZONTAL);
        quickMatchRow.setGravity(Gravity.CENTER_VERTICAL);
        quickMatchRow.setPadding(0, UIHelper.dp(this, 2), 0, UIHelper.dp(this, 4));
        TextView useAccentBtn = UIHelper.label(this, sp.tr("MATCH ACCENT HEX", "ऐप कलर से मैच करें"), 10.5f, accent, Fonts.bold());
        useAccentBtn.setPadding(UIHelper.dp(this, 10), UIHelper.dp(this, 6), UIHelper.dp(this, 10), UIHelper.dp(this, 6));
        useAccentBtn.setBackground(UIHelper.roundRectStroke(pillBg, UIHelper.dp(this, 10), idleBorder, UIHelper.dp(this, 1)));
        useAccentBtn.setOnClickListener(v -> {
            tapHaptic(v);
            String ax = sp.getAccentHex();
            iconHexIn.setText(ax);
            iconHexIn.setSelection(ax.length());
            String matched = StridePrefs.nearestAppIconForHex(ax);
            selectIconInPlace.accept(matched);
            if (refreshPreviewRef[0] != null) refreshPreviewRef[0].run();
        });
        quickMatchRow.addView(useAccentBtn);
        LinearLayout.LayoutParams mslp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        mslp.leftMargin = UIHelper.dp(this, 10);
        int curIdx = 0;
        for (int j = 0; j < count; j++) {
            if (ids[j].equals(cur)) { curIdx = j; break; }
        }
        matchStatus.setText(sp.tr("Active icon: ", "सक्रिय आइकन: ")
                + names[curIdx] + " (" + StridePrefs.APP_ICON_HEXES[curIdx] + ")");
        quickMatchRow.addView(matchStatus, mslp);
        wrap.addView(quickMatchRow);

        TextView hexNote = UIHelper.label(this,
                sp.tr("Android allows pre-built launcher icons only, so any hex automatically selects the closest match from 12 HD icons.",
                        "Android केवल प्री-बिल्ट आइकन अनुमति देता है, इसलिए कोई भी हेक्स अपने-आप सबसे क़रीबी HD आइकन चुनता है।"),
                10.5f, muted, Fonts.regular());
        hexNote.setLineSpacing(UIHelper.dp(this, 2), 1f);
        wrap.addView(hexNote);

        return wrap;
    }

    private void applyLauncherIcon(String iconId) {
        try {
            android.content.pm.PackageManager pm = getPackageManager();
            String pkg = getPackageName();
            String[] aliasIds = StridePrefs.APP_ICON_IDS;
            String[] aliasNames = {
                    pkg + ".IconRed",
                    pkg + ".IconRose",
                    pkg + ".IconOrange",
                    pkg + ".IconGold",
                    pkg + ".IconLime",
                    pkg + ".IconGreen",
                    pkg + ".IconTeal",
                    pkg + ".IconBlue",
                    pkg + ".IconIndigo",
                    pkg + ".IconPurple",
                    pkg + ".IconPink",
                    pkg + ".IconBlack"
            };
            String target = "red";
            for (String id : aliasIds) {
                if (id.equals(iconId)) {
                    target = id;
                    break;
                }
            }
            // Enable chosen launcher alias FIRST so app never vanishes from launcher
            // and keep .MainActivity always enabled for widgets/notifications/Health Connect.
            for (int i = 0; i < aliasIds.length; i++) {
                if (aliasIds[i].equals(target)) {
                    pm.setComponentEnabledSetting(new ComponentName(pkg, aliasNames[i]),
                            PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP);
                }
            }
            for (int i = 0; i < aliasIds.length; i++) {
                if (!aliasIds[i].equals(target)) {
                    pm.setComponentEnabledSetting(new ComponentName(pkg, aliasNames[i]),
                            PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP);
                }
            }
        } catch (Exception ignored) {
        }
    }

    private LinearLayout buildThemeSwatchGrid(int accent, int fg, int muted) {
        String[] ids = {"dark", "light", "system"};
        String[] names = {"AMOLED", "Light", "System"};
        int[] bgs = {0xFF000000, 0xFFFFFFFF, 0xFF1E1E22};
        int[] chips = {0xFF1A1A1E, 0xFFEAEAEF, 0xFF3A3A40};
        int[] icons = {accent, 0xFF09090B, 0xFFFFFFFF};
        String cur = sp.getThemeMode();

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, UIHelper.dp(this, 10), 0, 0);

        for (int c = 0; c < 3; c++) {
            final String id = ids[c];
            boolean active = id.equals(cur);

            LinearLayout tile = new LinearLayout(this);
            tile.setOrientation(LinearLayout.VERTICAL);
            tile.setGravity(Gravity.CENTER);
            tile.setPadding(UIHelper.dp(this, 8), UIHelper.dp(this, 12), UIHelper.dp(this, 8), UIHelper.dp(this, 10));
            tile.setBackground(UIHelper.roundRectStroke(
                    bgs[c], UIHelper.dp(this, 16),
                    active ? accent : dialogBorderColor(),
                    UIHelper.dp(this, active ? 2 : 1)));
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (c < 2) tlp.rightMargin = UIHelper.dp(this, 8);
            tile.setLayoutParams(tlp);

            FrameLayout iconWrap = new FrameLayout(this);
            iconWrap.setBackground(UIHelper.roundRect(chips[c], UIHelper.dp(this, 10)));
            LinearLayout.LayoutParams iwlp = new LinearLayout.LayoutParams(UIHelper.dp(this, 36), UIHelper.dp(this, 36));
            iwlp.bottomMargin = UIHelper.dp(this, 8);
            View fp = new View(this);
            fp.setBackground(Icons.of(Icons.Kind.FOOTPRINT, icons[c], UIHelper.dp(this, 20)));
            iconWrap.addView(fp, new FrameLayout.LayoutParams(UIHelper.dp(this, 20), UIHelper.dp(this, 20), Gravity.CENTER));
            tile.addView(iconWrap, iwlp);

            int txtCol = "light".equals(id) ? 0xFF09090B : 0xFFFFFFFF;
            TextView lbl = UIHelper.label(this, names[c], 11.5f, active ? accent : txtCol, active ? Fonts.bold() : Fonts.medium());
            lbl.setSingleLine(true);
            tile.addView(lbl);

            tile.setOnClickListener(v -> {
                tapHaptic(v);
                sp.setThemeMode(id);
                renderTab(TAB_SET_APPEARANCE, false);
                scheduleWidgetsAndNotif();
            });
            row.addView(tile);
        }
        return row;
    }

    // Sub-screen 2: Live Font Style Picker (7 Fonts!)
    private View buildFontPickerView() {
        int accent = accentColor();
        int onAccent = onAccentColor();
        int card = cardColor();
        int fg = textPrimary();
        int muted = textMuted();
        int activeIdx = 0;
        String curStyle = sp.getFontStyle();
        for (int i = 0; i < Fonts.ALL_STYLES.length; i++) {
            if (Fonts.ALL_STYLES[i].equals(curStyle)) activeIdx = i;
        }
        int todaySteps = sp.getStepsForDay(StridePrefs.todayKey());
        String previewNum = NumberFormat.getIntegerInstance(Locale.getDefault()).format(todaySteps > 0 ? todaySteps : 10000);

        LinearLayout outer = makeSubScreenOuter(sp.tr("FONT STYLE", "फ़ॉन्ट स्टाइल"), TAB_SET_APPEARANCE);
        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(UIHelper.dp(this, 16), UIHelper.dp(this, 6), UIHelper.dp(this, 16), UIHelper.dp(this, 40));
        scroll.addView(body);
        outer.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        TextView intro = UIHelper.label(this,
                sp.tr("All fonts are bundled offline and apply instantly across the app and home widgets.",
                        "सभी फ़ॉन्ट्स ऑफ़लाइन उपलब्ध हैं और पूरे ऐप व विजेट पर तुरंत लागू होते हैं।"),
                13f, muted, Fonts.regular());
        intro.setPadding(UIHelper.dp(this, 4), 0, UIHelper.dp(this, 4), UIHelper.dp(this, 14));
        body.addView(intro);

        for (int i = 0; i < Fonts.ALL_STYLES.length; i++) {
            final String styleId = Fonts.ALL_STYLES[i];
            boolean selected = (i == activeIdx);
            LinearLayout fCard = new LinearLayout(this);
            fCard.setOrientation(LinearLayout.HORIZONTAL);
            fCard.setGravity(Gravity.CENTER_VERTICAL);
            fCard.setPadding(UIHelper.dp(this, 18), UIHelper.dp(this, 16), UIHelper.dp(this, 18), UIHelper.dp(this, 16));
            fCard.setBackground(selected
                    ? UIHelper.roundRectStroke(card, UIHelper.dp(this, 20), accent, UIHelper.dp(this, 2))
                    : UIHelper.roundRect(card, UIHelper.dp(this, 20)));
            fCard.setLayoutParams(UIHelper.llMatchWrapMargin(this, 0, 0, 0, 12));

            LinearLayout left = new LinearLayout(this);
            left.setOrientation(LinearLayout.VERTICAL);
            left.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView sample = UIHelper.label(this, previewNum, 32f, selected ? accent : fg, Fonts.heroFor(styleId));
            sample.setIncludeFontPadding(false);
            sample.setFontFeatureSettings("tnum");
            left.addView(sample);

            TextView nm = UIHelper.label(this, Fonts.STYLE_NAMES[i], 15f, fg, Fonts.regularFor(styleId));
            nm.setPadding(0, UIHelper.dp(this, 6), 0, 0);
            left.addView(nm);

            TextView sub = UIHelper.label(this, Fonts.STYLE_SUBS[i], 11.5f, muted, Fonts.regular());
            sub.setPadding(0, UIHelper.dp(this, 2), 0, 0);
            left.addView(sub);

            fCard.addView(left);

            FrameLayout radio = new FrameLayout(this);
            int rsz = UIHelper.dp(this, 28);
            radio.setLayoutParams(new LinearLayout.LayoutParams(rsz, rsz));
            if (selected) {
                radio.setBackground(UIHelper.circle(accent, accent, 0));
                View ck = new View(this);
                ck.setBackground(Icons.of(Icons.Kind.CHECK, onAccent, UIHelper.dp(this, 16)));
                radio.addView(ck, new FrameLayout.LayoutParams(UIHelper.dp(this, 16), UIHelper.dp(this, 16), Gravity.CENTER));
            } else {
                radio.setBackground(UIHelper.circle(Color.TRANSPARENT, trackColor(), UIHelper.dp(this, 2)));
            }
            fCard.addView(radio);

            fCard.setOnClickListener(v -> {
                tapHaptic(v);
                sp.setFontStyle(styleId);
                Fonts.setStyle(styleId);
                renderTab(TAB_SET_FONTS, false);
                scheduleWidgetsAndNotif();
            });
            body.addView(fCard);
        }
        return outer;
    }

    // Sub-screen 3: Daily Goal & Fixed Streak Settings
    private View buildGoalsStreakSettingsView() {
        int accent = accentColor();
        int onAccent = onAccentColor();
        int card = cardColor();
        int fg = textPrimary();
        int muted = textMuted();
        int pillBg = pillBgColor();
        int track = trackColor();
        NumberFormat nf = NumberFormat.getIntegerInstance(Locale.getDefault());

        int goal = sp.getGoal();
        boolean flexible = sp.isFlexibleGoals();
        int flexPct = sp.getFlexiblePercent();
        int threshold = sp.getStreakThreshold();
        int curStreak = sp.getCurrentStreak();
        int bestStreak = sp.getBestStreak();
        int todaySteps = sp.getStepsForDay(StridePrefs.todayKey());
        boolean todayMet = todaySteps >= threshold;

        LinearLayout outer = makeSubScreenOuter(sp.tr("GOAL & STREAK", "लक्ष्य और स्ट्रीक"), TAB_SETTINGS);
        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(UIHelper.dp(this, 16), UIHelper.dp(this, 6), UIHelper.dp(this, 16), UIHelper.dp(this, 40));
        scroll.addView(body);
        outer.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // Live Streak Status Card
        LinearLayout statusCard = makeSettingsCard(card);
        statusCard.setLayoutParams(UIHelper.llMatchWrapMargin(this, 0, 0, 0, 14));
        statusCard.addView(makeSmallCaps(sp.tr("STREAK STATUS (LIVE)", "स्ट्रीक स्थिति (लाइव)"), muted));

        LinearLayout tiles = new LinearLayout(this);
        tiles.setOrientation(LinearLayout.HORIZONTAL);
        tiles.setLayoutParams(UIHelper.llMatchWrapMargin(this, 0, 12, 0, 12));
        tiles.addView(makeRecordTile(Icons.Kind.FLAME, accent, curStreak + (curStreak == 1 ? " DAY" : " DAYS"),
                sp.tr("CURRENT STREAK", "वर्तमान स्ट्रीक"), todayMet ? sp.tr("Today counted ✓", "आज शामिल ✓") : sp.tr("Walk today to grow", "आज चलकर बढ़ाएं"), true));
        tiles.addView(makeRecordTile(Icons.Kind.TROPHY, 0xFFF5B700, bestStreak + (bestStreak == 1 ? " DAY" : " DAYS"),
                sp.tr("BEST STREAK", "सर्वश्रेष्ठ स्ट्रीक"), sp.tr("Target: ", "लक्ष्य: ") + nf.format(threshold), false));
        statusCard.addView(tiles);

        ChartsView.StreakBarView sb = new ChartsView.StreakBarView(this);
        sb.setData(curStreak, accent, track);
        statusCard.addView(sb, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, UIHelper.dp(this, 7)));

        TextView todayLine = UIHelper.label(this,
                sp.tr("Today: ", "आज: ") + nf.format(todaySteps) + " / " + nf.format(threshold) + " "
                        + sp.tr("steps for streak", "कदम (स्ट्रीक के लिए)")
                        + (todayMet ? "  ✓" : "  (" + nf.format(threshold - todaySteps) + " left)"),
                12.5f, todayMet ? accent : muted, Fonts.medium());
        todayLine.setPadding(0, UIHelper.dp(this, 10), 0, 0);
        statusCard.addView(todayLine);
        body.addView(statusCard);

        // Daily Step Goal Card
        LinearLayout goalCard = makeSettingsCard(card);
        goalCard.setLayoutParams(UIHelper.llMatchWrapMargin(this, 0, 0, 0, 14));
        goalCard.addView(makeSmallCaps(sp.tr("DAILY STEP GOAL", "दैनिक कदम लक्ष्य"), muted));
        TextView gBig = UIHelper.label(this, nf.format(goal) + " " + sp.tr("steps", "कदम"), 26f, fg, Fonts.bold());
        gBig.setPadding(0, UIHelper.dp(this, 6), 0, UIHelper.dp(this, 4));
        goalCard.addView(gBig);

        String activeGoalPill = (goal == 5000 || goal == 10000 || goal == 15000) ? String.valueOf(goal) : "custom";
        goalCard.addView(makePillGroup(new String[]{"5K", "10K", "15K", "CUSTOM"},
                new String[]{"5000", "10000", "15000", "custom"}, activeGoalPill, accent, onAccent, pillBg, muted,
                val -> {
                    if ("custom".equals(val)) showGoalDialog();
                    else { sp.setGoal(Integer.parseInt(val)); syncWidgetsAndNotif(); renderTab(TAB_SET_GOALS, false); }
                }));
        body.addView(goalCard);

        // Streak Rules Card (Fixed Flexible Threshold!)
        LinearLayout strCard = makeSettingsCard(card);
        strCard.setLayoutParams(UIHelper.llMatchWrapMargin(this, 0, 0, 0, 14));
        strCard.addView(makeSwitchRow(
                sp.tr("FLEXIBLE STREAK GOALS", "लचीला स्ट्रीक लक्ष्य"),
                sp.tr("Count a day toward your streak when you hit a percentage of your daily goal (strictly enforced).",
                        "जब आप अपने लक्ष्य का तय प्रतिशत पूरा करें तो स्ट्रीक गिनी जाएगी।"),
                flexible, accent, pillBg, fg, muted, checked -> {
                    sp.setFlexibleGoals(checked);
                    renderTab(TAB_SET_GOALS, false);
                }));

        if (flexible) {
            strCard.addView(makeSmallCapsTop(sp.tr("STREAK THRESHOLD", "स्ट्रीक सीमा") + "  ·  " + nf.format(threshold) + " steps", muted, 10));
            strCard.addView(makePillGroup(
                    new String[]{"50%", "60%", "70%", "80%", "90%"},
                    new String[]{"50", "60", "70", "80", "90"},
                    String.valueOf(flexPct), accent, onAccent, pillBg, muted,
                    val -> {
                        sp.setFlexiblePercent(Integer.parseInt(val));
                        renderTab(TAB_SET_GOALS, false);
                    }));
        } else {
            TextView strictNote = UIHelper.label(this,
                    sp.tr("Strict mode active: a day counts only when you reach 100% (", "सख्त मोड चालू: केवल 100% (")
                            + nf.format(goal) + sp.tr(" steps).", " कदम) पूरे होने पर स्ट्रीक गिनी जाएगी।"),
                    12f, muted, Fonts.regular());
            strictNote.setPadding(0, UIHelper.dp(this, 6), 0, 0);
            strCard.addView(strictNote);
        }

        addRowDivider(strCard);
        TextView infoTxt = UIHelper.label(this,
                sp.tr("How streaks work:\n• Today adds +1 as soon as you hit your threshold.\n• Before the day ends, yesterday's active streak stays visible so it never disappears at midnight/morning.\n• Both Current & Best Streak now use the exact same threshold rule.",
                        "स्ट्रीक कैसे काम करती है:\n• लक्ष्य पूरा होते ही आज +1 जुड़ जाता है।\n• दिन खत्म होने से पहले कल की सक्रिय स्ट्रीक सुरक्षित दिखती है।\n• वर्तमान और सर्वश्रेष्ठ स्ट्रीक दोनों एक ही नियम से गिने जाते हैं।"),
                12f, muted, Fonts.regular());
        infoTxt.setPadding(0, UIHelper.dp(this, 12), 0, 0);
        infoTxt.setLineSpacing(UIHelper.dp(this, 3), 1f);
        strCard.addView(infoTxt);
        body.addView(strCard);
        return outer;
    }

    // Sub-screen 4: Units & Display (Distance Unit only — Vibration & Notifications each have their own dedicated screen!)
    private View buildUnitsDisplaySettingsView() {
        int accent = accentColor();
        int onAccent = onAccentColor();
        int card = cardColor();
        int fg = textPrimary();
        int muted = textMuted();
        int pillBg = pillBgColor();

        LinearLayout outer = makeSubScreenOuter(sp.tr("UNITS & DISPLAY", "इकाई और डिस्प्ले"), TAB_SETTINGS);
        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(UIHelper.dp(this, 16), UIHelper.dp(this, 6), UIHelper.dp(this, 16), UIHelper.dp(this, 40));
        scroll.addView(body);
        outer.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout unitCard = makeSettingsCard(card);
        unitCard.setLayoutParams(UIHelper.llMatchWrapMargin(this, 0, 0, 0, 14));
        unitCard.addView(makeSmallCaps("DISTANCE & WEIGHT UNIT", muted));
        unitCard.addView(makePillGroup(new String[]{"METRIC (KM / KG)", "IMPERIAL (MI / LB)"},
                new String[]{"metric", "imperial"}, sp.isImperial() ? "imperial" : "metric",
                accent, onAccent, pillBg, muted, val -> {
                    try { sp.settings().put("units", val); sp.save(); scheduleWidgetsAndNotif(); renderTab(TAB_SET_UNITS, false); } catch (Exception ignored) {}
                }));
        body.addView(unitCard);

        LinearLayout strideCard = makeSettingsCard(card);
        strideCard.addView(makeSmallCaps("STRIDE LENGTH", muted));
        int strideCm = Math.max(40, Math.min(120, sp.settings().optInt("strideCm", 76)));
        TextView stVal = UIHelper.label(this, strideCm + " cm  (" + String.format(Locale.US, "%.1f in", strideCm / 2.54f) + ")", 18f, fg, Fonts.bold());
        stVal.setPadding(0, UIHelper.dp(this, 6), 0, UIHelper.dp(this, 8));
        strideCard.addView(stVal);
        strideCard.addView(makePillGroup(
                new String[]{"65 CM", "72 CM", "76 CM", "82 CM"},
                new String[]{"65", "72", "76", "82"},
                String.valueOf(strideCm), accent, onAccent, pillBg, muted, val -> {
                    try { sp.settings().put("strideCm", Integer.parseInt(val)); sp.save(); scheduleWidgetsAndNotif(); renderTab(TAB_SET_UNITS, false); } catch (Exception ignored) {}
                }));
        body.addView(strideCard);
        return outer;
    }

    // Sub-screen 4b: Vibration & Haptics (Single dedicated place!)
    private View buildVibrationSettingsView() {
        int accent = accentColor();
        int onAccent = onAccentColor();
        int card = cardColor();
        int fg = textPrimary();
        int muted = textMuted();
        int pillBg = pillBgColor();

        LinearLayout outer = makeSubScreenOuter(sp.tr("VIBRATION & HAPTICS", "वाइब्रेशन और हैप्टिक्स"), TAB_SETTINGS);
        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(UIHelper.dp(this, 16), UIHelper.dp(this, 6), UIHelper.dp(this, 16), UIHelper.dp(this, 40));
        scroll.addView(body);
        outer.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout strengthCard = makeSettingsCard(card);
        strengthCard.setLayoutParams(UIHelper.llMatchWrapMargin(this, 0, 0, 0, 14));
        LinearLayout sHead = new LinearLayout(this);
        sHead.setOrientation(LinearLayout.HORIZONTAL);
        sHead.setGravity(Gravity.CENTER_VERTICAL);
        TextView sLbl = makeSmallCaps(sp.tr("VIBRATION STRENGTH", "वाइब्रेशन तीव्रता"), muted);
        sLbl.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView sCur = UIHelper.label(this, sp.getHapticLevel().toUpperCase(Locale.US), 12f, accent, Fonts.bold());
        sHead.addView(sLbl);
        sHead.addView(sCur);
        strengthCard.addView(sHead);

        TextView sDesc = UIHelper.label(this,
                sp.tr("Choose tap feedback intensity or turn vibration completely off.",
                        "टैप वाइब्रेशन की तीव्रता चुनें या पूरी तरह बंद करें।"),
                12.5f, muted, Fonts.regular());
        sDesc.setPadding(0, UIHelper.dp(this, 6), 0, UIHelper.dp(this, 6));
        strengthCard.addView(sDesc);

        final String[] vLabels = {"OFF", "LIGHT", "MEDIUM", "STRONG"};
        final String[] vVals = {"off", "light", "medium", "strong"};
        final TextView[] vBtns = new TextView[4];
        LinearLayout vRow = new LinearLayout(this);
        vRow.setOrientation(LinearLayout.HORIZONTAL);
        vRow.setPadding(0, UIHelper.dp(this, 8), 0, UIHelper.dp(this, 16));
        String curVib = sp.getHapticLevel();
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            final String lv = vVals[i];
            boolean on = lv.equalsIgnoreCase(curVib);
            TextView btn = UIHelper.label(this, vLabels[i], 11.5f, on ? onAccent : muted, Fonts.medium());
            btn.setGravity(Gravity.CENTER);
            btn.setSingleLine(true);
            btn.setPadding(UIHelper.dp(this, 6), UIHelper.dp(this, 12), UIHelper.dp(this, 6), UIHelper.dp(this, 12));
            btn.setBackground(UIHelper.roundRect(on ? accent : pillBg, UIHelper.dp(this, 12)));
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (i < 3) blp.rightMargin = UIHelper.dp(this, 8);
            btn.setLayoutParams(blp);
            btn.setOnClickListener(view -> {
                sp.setHapticLevel(lv);
                sCur.setText(lv.toUpperCase(Locale.US));
                for (int j = 0; j < 4; j++) {
                    boolean active = j == idx;
                    vBtns[j].setTextColor(active ? onAccent : muted);
                    vBtns[j].setBackground(UIHelper.roundRect(active ? accent : pillBg, UIHelper.dp(this, 12)));
                }
                if (!"off".equals(lv)) tapHaptic(view);
            });
            vBtns[i] = btn;
            vRow.addView(btn);
        }
        strengthCard.addView(vRow);
        addRowDivider(strengthCard);

        LinearLayout goalVibRow = makeSwitchRow(sp.tr("GOAL COMPLETE VIBRATION", "लक्ष्य पूरा होने पर वाइब्रेशन"),
                sp.tr("Double pulse vibration when you hit your daily step target.", "दैनिक लक्ष्य पूरा होने पर डबल वाइब्रेशन।"),
                sp.isGoalHapticEnabled(), accent, pillBg, fg, muted, checked -> sp.setGoalHapticEnabled(checked));
        goalVibRow.setPadding(0, UIHelper.dp(this, 14), 0, 0);
        strengthCard.addView(goalVibRow);
        body.addView(strengthCard);

        LinearLayout testCard = makeSettingsCard(card);
        testCard.addView(makeSmallCaps(sp.tr("TEST FEEDBACK", "वाइब्रेशन टेस्ट"), muted));
        LinearLayout testRow = new LinearLayout(this);
        testRow.setOrientation(LinearLayout.HORIZONTAL);
        testRow.setPadding(0, UIHelper.dp(this, 10), 0, 0);
        testRow.addView(makeOutlineBtn(sp.tr("TEST TAP", "टैप टेस्ट"), fg, pillBg, true, () -> tapHaptic(outer)));
        testRow.addView(makeOutlineBtn(sp.tr("TEST GOAL PULSE", "गोल पल्स टेस्ट"), fg, pillBg, false, this::goalHaptic));
        testCard.addView(testRow);
        body.addView(testCard);
        return outer;
    }

    // Sub-screen 4c: Notifications (Single dedicated place — Live Alerts toggled in Phone OS Settings!)
    private View buildNotificationsSettingsView() {
        int accent = accentColor();
        int card = cardColor();
        int fg = textPrimary();
        int muted = textMuted();
        int pillBg = pillBgColor();

        LinearLayout outer = makeSubScreenOuter(sp.tr("NOTIFICATIONS", "नोटिफिकेशन"), TAB_SETTINGS);
        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(UIHelper.dp(this, 16), UIHelper.dp(this, 6), UIHelper.dp(this, 16), UIHelper.dp(this, 40));
        scroll.addView(body);
        outer.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout nCard = makeSettingsCard(card);
        nCard.setLayoutParams(UIHelper.llMatchWrapMargin(this, 0, 0, 0, 14));
        nCard.addView(makeSwitchRow(sp.tr("ONGOING STEP NOTIFICATION", "स्टेटस बार स्टेप काउंटर"),
                sp.tr("Silently displays your shoe icon and live step count in notifications & supported Live Alerts.",
                        "नोटिफिकेशन और लाइव अलर्ट में शू आइकन और स्टेप काउंट दिखाता है।"),
                sp.settings().optBoolean("notifOngoing", false), accent, pillBg, fg, muted, checked -> {
                    try { sp.settings().put("notifOngoing", checked); sp.save(); } catch (Exception ignored) {}
                    if (checked && Build.VERSION.SDK_INT >= 33 && !NotificationHelper.canNotify(this)) {
                        requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIF);
                    }
                    scheduleWidgetsAndNotif();
                }));
        addRowDivider(nCard);
        LinearLayout goalNotif = makeSwitchRow(sp.tr("GOAL COMPLETE ALERT", "लक्ष्य पूरा अलर्ट"),
                sp.tr("Send a celebration notification when you hit your daily goal.", "दैनिक लक्ष्य पूरा होने पर बधाई नोटिफिकेशन भेजें।"),
                sp.settings().optBoolean("notifGoal", true), accent, pillBg, fg, muted, checked -> {
                    try { sp.settings().put("notifGoal", checked); sp.save(); } catch (Exception ignored) {}
                });
        goalNotif.setPadding(0, UIHelper.dp(this, 14), 0, 0);
        nCard.addView(goalNotif);
        body.addView(nCard);

        LinearLayout sysCard = makeSettingsCard(card);
        sysCard.addView(makeSmallCaps(sp.tr("SYSTEM LIVE ALERTS", "फ़ोन लाइव अलर्ट सेटिंग"), muted));
        TextView sysDesc = UIHelper.label(this,
                sp.tr("Enable 'Live Alerts' / 'Live Updates' inside your phone's notification settings for Strivo (shoe icon left · steps right).\n\n"
                                + "• ColorOS / OxygenOS / Realme UI: Turn on Live Alerts (supported natively).\n"
                                + "• Android 16 (Pixel / AOSP): Uses native ProgressStyle Live Updates.\n"
                                + "• Samsung One UI 7 / 8: Now Bar / Ongoing Activity metadata included.\n"
                                + "• OriginOS / HyperOS / MagicOS: Supported on Android 16+ Live Updates builds; older OS versions restrict dynamic islands to OEM-allowlisted apps.",
                        "Strivo के लिए फ़ोन की Notification सेटिंग में 'Live Alerts' ऑन करें (बाएँ शू · दाएँ स्टेप्स)।\n\n"
                                + "• ColorOS / OxygenOS / Realme UI: नेटिव Live Alerts सपोर्टेड।\n"
                                + "• Android 16 (Pixel / AOSP): नेटिव ProgressStyle Live Updates।\n"
                                + "• Samsung One UI 7 / 8: Now Bar / Ongoing Activity सपोर्ट।\n"
                                + "• OriginOS / HyperOS / MagicOS: Android 16+ पर सपोर्टेड; पुराने वर्जन में OEM allowlist सीमा होती है।"),
                12f, muted, Fonts.regular());
        sysDesc.setPadding(0, UIHelper.dp(this, 6), 0, UIHelper.dp(this, 14));
        sysDesc.setLineSpacing(UIHelper.dp(this, 3), 1f);
        sysCard.addView(sysDesc);
        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        btnRow.addView(makeOutlineBtn(sp.tr("OPEN PHONE NOTIFICATION SETTINGS", "फ़ोन नोटिफिकेशन सेटिंग खोलें"), fg, pillBg, false, () -> {
            try {
                Intent i = new Intent();
                if (Build.VERSION.SDK_INT >= 26) {
                    i.setAction(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
                    i.putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
                } else {
                    i.setAction(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                    i.setData(Uri.parse("package:" + getPackageName()));
                }
                startActivity(i);
            } catch (Exception ignored) {}
        }));
        sysCard.addView(btnRow);
        body.addView(sysCard);
        return outer;
    }

    // Sub-screen 5: Motion & Battery
    private View buildMotionSettingsView() {
        int accent = accentColor();
        int onAccent = onAccentColor();
        int card = cardColor();
        int fg = textPrimary();
        int muted = textMuted();
        int pillBg = pillBgColor();

        LinearLayout outer = makeSubScreenOuter(sp.tr("MOTION & BATTERY", "सेंसर और बैटरी"), TAB_SETTINGS);
        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(UIHelper.dp(this, 16), UIHelper.dp(this, 6), UIHelper.dp(this, 16), UIHelper.dp(this, 40));
        scroll.addView(body);
        outer.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout calCard = makeSettingsCard(card);
        calCard.setLayoutParams(UIHelper.llMatchWrapMargin(this, 0, 0, 0, 14));
        calCard.addView(makeSmallCaps("VEHICLE ACCURACY SENSITIVITY", muted));
        TextView calDesc = UIHelper.label(this,
                "Off disables vehicle filtering. Low sensitivity counts more active steps. High sensitivity filters more vehicle movements.",
                12.5f, muted, Fonts.regular());
        calDesc.setPadding(0, UIHelper.dp(this, 6), 0, UIHelper.dp(this, 10));
        calCard.addView(calDesc);
        LinearLayout filterRow = makePillGroup(new String[]{"OFF", "LOW", "MEDIUM", "HIGH"},
                new String[]{"off", "low", "medium", "high"},
                sp.settings().optString("vehicleFilter", "high"), accent, onAccent, pillBg, muted, val -> {
                    try { sp.settings().put("vehicleFilter", val); sp.save(); renderTab(TAB_SET_MOTION, false); } catch (Exception ignored) {}
                });
        filterRow.setPadding(0, UIHelper.dp(this, 6), 0, UIHelper.dp(this, 16));
        calCard.addView(filterRow);
        addRowDivider(calCard);
        LinearLayout bgSw = makeSwitchRow("BACKGROUND SERVICE", "Keep counting steps reliably when screen is off.",
                sp.settings().optBoolean("bgService", true), accent, pillBg, fg, muted, checked -> {
                    try { sp.settings().put("bgService", checked); sp.save(); } catch (Exception ignored) {}
                    if (checked) ensureTrackingActive();
                    else StepCounterService.stop(this);
                });
        bgSw.setPadding(0, UIHelper.dp(this, 14), 0, 0);
        calCard.addView(bgSw);
        body.addView(calCard);

        LinearLayout diagCard = makeSettingsCard(card);
        diagCard.addView(makeSmallCaps("AGGRESSIVE BATTERY SAVING", fg));
        TextView dIntro = UIHelper.label(this,
                "Android manufacturers frequently shut down background pedometers. Follow these steps for your device to ensure continuous tracking:",
                12.5f, muted, Fonts.regular());
        dIntro.setPadding(0, UIHelper.dp(this, 6), 0, UIHelper.dp(this, 12));
        diagCard.addView(dIntro);
        addDiagItem(diagCard, "Google Pixel", "Settings > Apps > Strivo > Battery > Select 'Unrestricted'.", fg, muted);
        addDiagItem(diagCard, "Samsung", "Settings > Battery > Background usage limits > Ensure Strivo is not sleeping.", fg, muted);
        addDiagItem(diagCard, "Xiaomi / Redmi", "App Info > Battery Saver > Select 'No restrictions'.", fg, muted);
        addDiagItem(diagCard, "OnePlus", "Settings > Apps > App management > Strivo > Battery > 'Allow background activity'.", fg, muted);

        LinearLayout batRow = new LinearLayout(this);
        batRow.setOrientation(LinearLayout.HORIZONTAL);
        batRow.setPadding(0, UIHelper.dp(this, 12), 0, 0);
        batRow.addView(makeOutlineBtn("OPEN APP BATTERY SETTINGS", fg, pillBg, false, () -> {
            try {
                Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                i.setData(Uri.parse("package:" + getPackageName()));
                startActivity(i);
            } catch (Exception ignored) {}
        }));
        diagCard.addView(batRow);
        body.addView(diagCard);
        return outer;
    }

    // Sub-screen 6: Health Connect
    private View buildHealthSettingsView() {
        int accent = accentColor();
        int card = cardColor();
        int fg = textPrimary();
        int muted = textMuted();
        int pillBg = pillBgColor();

        LinearLayout outer = makeSubScreenOuter("HEALTH CONNECT", TAB_SETTINGS);
        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(UIHelper.dp(this, 16), UIHelper.dp(this, 6), UIHelper.dp(this, 16), UIHelper.dp(this, 40));
        scroll.addView(body);
        outer.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout hcCard = makeSettingsCard(card);
        hcCard.addView(makeSwitchRow("SYNC TO HEALTH CONNECT",
                "AOSP Native sync (Android 14+). Requires no Google Play Services.",
                sp.settings().optBoolean("hcSyncSteps", false), accent, pillBg, fg, muted, checked -> {
                    try { sp.settings().put("hcSyncSteps", checked); sp.save(); } catch (Exception ignored) {}
                    if (checked && !HealthConnectHelper.hasStepPermissions(this)) {
                        HealthConnectHelper.requestPermissions(this, REQ_HC);
                    }
                }));
        addRowDivider(hcCard);
        LinearLayout calSw = makeSwitchRow("SYNC CALORIES",
                "Sync burned calories to Health Connect.",
                sp.settings().optBoolean("hcSyncCalories", false), accent, pillBg, fg, muted, checked -> {
                    try { sp.settings().put("hcSyncCalories", checked); sp.save(); } catch (Exception ignored) {}
                    if (checked && !HealthConnectHelper.hasCaloriePermission(this)) {
                        HealthConnectHelper.requestPermissions(this, REQ_HC);
                    }
                });
        calSw.setPadding(0, UIHelper.dp(this, 12), 0, UIHelper.dp(this, 6));
        hcCard.addView(calSw);

        LinearLayout hcBtns = new LinearLayout(this);
        hcBtns.setOrientation(LinearLayout.HORIZONTAL);
        hcBtns.setPadding(0, UIHelper.dp(this, 10), 0, 0);
        hcBtns.addView(makeOutlineBtn("SYNC NOW", fg, pillBg, true, () -> {
            int today = sp.getStepsForDay(StridePrefs.todayKey());
            HealthConnectHelper.syncToday(this, StridePrefs.todayKey(), today,
                    sp.calcCalories(today), sp.settings().optBoolean("hcSyncCalories", false),
                    (ok, message, v) -> runOnUiThread(() -> Toast.makeText(this, message, Toast.LENGTH_SHORT).show()));
        }));
        hcBtns.addView(makeOutlineBtn("MANAGE", fg, pillBg, false, () -> HealthConnectHelper.openSettings(this)));
        hcCard.addView(hcBtns);
        body.addView(hcCard);
        return outer;
    }

    // Sub-screen 7: Backup & Restore
    private View buildBackupSettingsView() {
        int accent = accentColor();
        int card = cardColor();
        int fg = textPrimary();
        int muted = textMuted();
        int pillBg = pillBgColor();

        LinearLayout outer = makeSubScreenOuter(sp.tr("BACKUP & RESTORE", "बैकअप और रीस्टोर"), TAB_SETTINGS);
        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(UIHelper.dp(this, 16), UIHelper.dp(this, 6), UIHelper.dp(this, 16), UIHelper.dp(this, 40));
        scroll.addView(body);
        outer.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout bkCard = makeSettingsCard(card);
        bkCard.addView(makeSwitchRow("DAILY AUTO BACKUP",
                "Automatically save backup to device storage once per day.",
                sp.settings().optBoolean("autoBackup", false), accent, pillBg, fg, muted, checked -> {
                    try { sp.settings().put("autoBackup", checked); sp.save(); } catch (Exception ignored) {}
                }));

        LinearLayout dirBox = new LinearLayout(this);
        dirBox.setOrientation(LinearLayout.HORIZONTAL);
        dirBox.setGravity(Gravity.CENTER_VERTICAL);
        dirBox.setPadding(UIHelper.dp(this, 14), UIHelper.dp(this, 12), UIHelper.dp(this, 14), UIHelper.dp(this, 12));
        dirBox.setBackground(UIHelper.roundRect(pillBg, UIHelper.dp(this, 14)));
        dirBox.setLayoutParams(UIHelper.llMatchWrapMargin(this, 0, 12, 0, 16));
        LinearLayout dirTxtCol = new LinearLayout(this);
        dirTxtCol.setOrientation(LinearLayout.VERTICAL);
        dirTxtCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        dirTxtCol.addView(makeSmallCaps("BACKUP DIRECTORY", muted));
        String dName = sp.settings().optString("backupDirName", "");
        dirTxtCol.addView(UIHelper.label(this, dName.isEmpty() ? "Select folder..." : dName, 14f, fg, Fonts.regular()));
        View foldIco = new View(this);
        foldIco.setBackground(Icons.of(Icons.Kind.FOLDER, accent, UIHelper.dp(this, 22)));
        dirBox.addView(dirTxtCol);
        dirBox.addView(foldIco, new LinearLayout.LayoutParams(UIHelper.dp(this, 22), UIHelper.dp(this, 22)));
        dirBox.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
            startActivityForResult(i, REQ_PICK_DIR);
        });
        bkCard.addView(dirBox);

        bkCard.addView(makeSmallCaps("MANUAL BACKUP", muted));
        TextView mbDesc = UIHelper.label(this,
                "Export your full step history, records, and settings to JSON/CSV, or restore anytime. Local DB: " + sp.getDbSummary(),
                12.5f, muted, Fonts.regular());
        mbDesc.setPadding(0, UIHelper.dp(this, 6), 0, UIHelper.dp(this, 14));
        bkCard.addView(mbDesc);

        LinearLayout mbRow = new LinearLayout(this);
        mbRow.setOrientation(LinearLayout.HORIZONTAL);
        mbRow.addView(makeOutlineBtn("EXPORT JSON", fg, pillBg, true, () -> {
            Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("application/json");
            i.putExtra(Intent.EXTRA_TITLE, "strivo-backup-" + StridePrefs.todayKey() + ".json");
            startActivityForResult(i, REQ_EXPORT_JSON);
        }));
        mbRow.addView(makeOutlineBtn("IMPORT JSON", fg, pillBg, false, () -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("application/json");
            startActivityForResult(i, REQ_IMPORT_JSON);
        }));
        bkCard.addView(mbRow);

        LinearLayout csvRow = new LinearLayout(this);
        csvRow.setOrientation(LinearLayout.HORIZONTAL);
        csvRow.setPadding(0, UIHelper.dp(this, 10), 0, 0);
        csvRow.addView(makeOutlineBtn("EXPORT CSV", fg, pillBg, false, () -> {
            Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("text/csv");
            i.putExtra(Intent.EXTRA_TITLE, "strivo-steps-" + StridePrefs.todayKey() + ".csv");
            startActivityForResult(i, REQ_EXPORT_CSV);
        }));
        bkCard.addView(csvRow);
        body.addView(bkCard);
        return outer;
    }

    // Sub-screen 8: Widgets & Tools (All 5 Widgets!)
    private View buildToolsSettingsView() {
        int card = cardColor();
        int fg = textPrimary();
        int muted = textMuted();
        int pillBg = pillBgColor();

        LinearLayout outer = makeSubScreenOuter(sp.tr("WIDGETS & TOOLS", "विजेट और टूल्स"), TAB_SETTINGS);
        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(UIHelper.dp(this, 16), UIHelper.dp(this, 6), UIHelper.dp(this, 16), UIHelper.dp(this, 40));
        scroll.addView(body);
        outer.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout wCard = makeSettingsCard(card);
        wCard.setLayoutParams(UIHelper.llMatchWrapMargin(this, 0, 0, 0, 14));
        wCard.addView(makeSmallCaps("HOME SCREEN WIDGETS (5 STYLES)", muted));
        TextView wNote = UIHelper.label(this,
                sp.tr("Tap to pin directly, or long-press your home screen → Widgets → Strivo.",
                        "विजेट जोड़ने के लिए टैप करें या होम स्क्रीन पर लॉन्ग-प्रेस करें।"),
                12f, muted, Fonts.regular());
        wNote.setPadding(0, UIHelper.dp(this, 4), 0, UIHelper.dp(this, 10));
        wCard.addView(wNote);

        LinearLayout wRow1 = new LinearLayout(this);
        wRow1.setOrientation(LinearLayout.HORIZONTAL);
        wRow1.addView(makeOutlineBtn("2×2 FILL CARD", fg, pillBg, true, () -> pinWidget(StrideWidgetProvider.class)));
        wRow1.addView(makeOutlineBtn("4×2 STATS", fg, pillBg, false, () -> pinWidget(StrideWideWidgetProvider.class)));
        wCard.addView(wRow1);

        LinearLayout wRow2 = new LinearLayout(this);
        wRow2.setOrientation(LinearLayout.HORIZONTAL);
        wRow2.setPadding(0, UIHelper.dp(this, 10), 0, 0);
        wRow2.addView(makeOutlineBtn("2×2 RING ARC", fg, pillBg, true, () -> pinWidget(StrideRingWidgetProvider.class)));
        wRow2.addView(makeOutlineBtn("4×1 PILL BAR", fg, pillBg, false, () -> pinWidget(StridePillWidgetProvider.class)));
        wCard.addView(wRow2);

        LinearLayout wRow3 = new LinearLayout(this);
        wRow3.setOrientation(LinearLayout.HORIZONTAL);
        wRow3.setPadding(0, UIHelper.dp(this, 10), 0, 0);
        wRow3.addView(makeOutlineBtn("4×2 STREAK & 7-DAY CHART", fg, pillBg, false, () -> pinWidget(StrideStreakWidgetProvider.class)));
        wCard.addView(wRow3);
        body.addView(wCard);

        LinearLayout tCard = makeSettingsCard(card);
        tCard.addView(makeSmallCaps(sp.tr("DATA & TEST TOOLS", "डेटा और टेस्ट टूल्स"), muted));
        LinearLayout qaRow = new LinearLayout(this);
        qaRow.setOrientation(LinearLayout.HORIZONTAL);
        qaRow.setPadding(0, UIHelper.dp(this, 10), 0, 0);
        qaRow.addView(makeOutlineBtn(sp.tr("QUICK ACTIONS", "क्विक एक्शन"), fg, pillBg, true, this::showQuickActionsDialog));
        qaRow.addView(makeOutlineBtn(sp.tr("LOAD SAMPLE", "सैंपल डेटा"), fg, pillBg, false, this::showLoadSampleDialog));
        tCard.addView(qaRow);

        LinearLayout rRow = new LinearLayout(this);
        rRow.setOrientation(LinearLayout.HORIZONTAL);
        rRow.setPadding(0, UIHelper.dp(this, 10), 0, 0);
        rRow.addView(makeOutlineBtn(sp.tr("RESET TODAY", "आज रीसेट करें"), 0xFFF59E0B, pillBg, true, this::confirmResetToday));
        rRow.addView(makeOutlineBtn(sp.tr("RESET ALL", "सब रीसेट करें"), 0xFFEF4444, pillBg, false, () -> showThemedConfirmDialog(
                sp.tr("Reset all data?", "सारा डेटा रीसेट करें?"),
                sp.tr("This permanently deletes all step history on this phone.", "यह आपके फ़ोन से सारा स्टेप इतिहास हमेशा के लिए हटा देगा।"),
                sp.tr("Cancel", "रद्द करें"),
                sp.tr("Reset All", "सब रीसेट करें"),
                0xFFEF4444,
                () -> {
                    sp.resetAll();
                    scheduleWidgetsAndNotif();
                    renderTab(TAB_SET_TOOLS, false);
                })));
        tCard.addView(rRow);
        body.addView(tCard);
        return outer;
    }

    private void confirmResetToday() {
        int todaySteps = sp.getStepsForDay(StridePrefs.todayKey());
        NumberFormat nf = NumberFormat.getIntegerInstance(Locale.getDefault());
        String msg = sp.tr("This will permanently reset today's count to 0 steps.", "यह आज के कदम हमेशा के लिए 0 कर देगा।")
                + "\n\n" + sp.tr("Today: ", "आज: ") + nf.format(todaySteps) + " " + sp.tr("steps", "कदम");
        showThemedConfirmDialog(
                sp.tr("Reset today's steps?", "आज के कदम रीसेट करें?"),
                msg,
                sp.tr("Cancel", "रद्द करें"),
                sp.tr("Reset Today", "आज रीसेट करें"),
                0xFFF59E0B,
                () -> {
                    sp.resetToday();
                    scheduleWidgetsAndNotif();
                    refreshCurrentView();
                });
    }

    // Sub-screen 9: About & Multi-Platform Share (@RachitSharma029 + DP)
    private View buildAboutSettingsView() {
        int accent = accentColor();
        int onAccent = onAccentColor();
        int card = cardColor();
        int fg = textPrimary();
        int muted = textMuted();
        int pillBg = pillBgColor();

        LinearLayout outer = makeSubScreenOuter(sp.tr("ABOUT", "परिचय"), TAB_SETTINGS);
        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(UIHelper.dp(this, 16), UIHelper.dp(this, 6), UIHelper.dp(this, 16), UIHelper.dp(this, 44));
        scroll.addView(body);
        outer.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // Hero Brand Card (Red matching launcher icon!)
        LinearLayout heroCard = makeSettingsCard(card);
        heroCard.setGravity(Gravity.CENTER_HORIZONTAL);
        heroCard.setLayoutParams(UIHelper.llMatchWrapMargin(this, 0, 0, 0, 14));

        FrameLayout logoBox = new FrameLayout(this);
        int lsz = UIHelper.dp(this, 74);
        logoBox.setBackground(UIHelper.roundRect(accent, UIHelper.dp(this, 22)));
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(lsz, lsz);
        llp.bottomMargin = UIHelper.dp(this, 14);
        View fp = new View(this);
        fp.setBackground(Icons.of(Icons.Kind.FOOTPRINT, StridePrefs.isColorLight(accent) ? 0xFF0A0A0A : 0xFFFFFFFF, UIHelper.dp(this, 46)));
        logoBox.addView(fp, new FrameLayout.LayoutParams(UIHelper.dp(this, 46), UIHelper.dp(this, 46), Gravity.CENTER));
        heroCard.addView(logoBox, llp);

        TextView appNm = UIHelper.label(this, "Strivo", 26f, fg, Fonts.bold());
        appNm.setGravity(Gravity.CENTER);
        heroCard.addView(appNm);

        TextView ver = UIHelper.label(this, APP_VERSION_LABEL, 13f, muted, Fonts.medium());
        ver.setGravity(Gravity.CENTER);
        ver.setPadding(0, UIHelper.dp(this, 2), 0, UIHelper.dp(this, 10));
        heroCard.addView(ver);

        TextView tag = UIHelper.label(this,
                sp.tr("Minimal, 100% offline Android step counter.\nZero ads · Zero tracking · Zero internet.",
                        "मिनिमल, 100% ऑफ़लाइन Android स्टेप काउंटर।\nबिना विज्ञापन · बिना ट्रैकिंग · बिना इंटरनेट।"),
                12.5f, muted, Fonts.regular());
        tag.setGravity(Gravity.CENTER);
        heroCard.addView(tag);
        body.addView(heroCard);

        // Developer Card (@RachitSharma029 + black web DP!)
        LinearLayout devCard = makeSettingsCard(card);
        devCard.setLayoutParams(UIHelper.llMatchWrapMargin(this, 0, 0, 0, 14));
        devCard.addView(makeSmallCaps(sp.tr("DEVELOPER", "डेवलपर"), muted));

        LinearLayout devRow = new LinearLayout(this);
        devRow.setOrientation(LinearLayout.HORIZONTAL);
        devRow.setGravity(Gravity.CENTER_VERTICAL);
        devRow.setPadding(0, UIHelper.dp(this, 12), 0, UIHelper.dp(this, 4));

        FrameLayout avatar = new FrameLayout(this);
        int asz = UIHelper.dp(this, 56);
        avatar.setBackground(UIHelper.circle(0xFF000000, accent, UIHelper.dp(this, 2)));
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(asz, asz);
        alp.rightMargin = UIHelper.dp(this, 14);
        android.widget.ImageView dpImg = new android.widget.ImageView(this);
        android.graphics.Bitmap rawDp = android.graphics.BitmapFactory.decodeResource(getResources(), R.drawable.dev_dp);
        if (rawDp != null) {
            dpImg.setImageBitmap(makeCircularBitmap(rawDp));
            dpImg.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
            int padPx = UIHelper.dp(this, 2);
            FrameLayout.LayoutParams ilp = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            ilp.setMargins(padPx, padPx, padPx, padPx);
            avatar.addView(dpImg, ilp);
        } else {
            TextView avTxt = UIHelper.label(this, "RS", 16f, onAccent, Fonts.bold());
            avatar.addView(avTxt, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        }
        devRow.addView(avatar, alp);

        LinearLayout devInfo = new LinearLayout(this);
        devInfo.setOrientation(LinearLayout.VERTICAL);
        devInfo.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        devInfo.addView(UIHelper.label(this, DEV_HANDLE, 18f, fg, Fonts.bold()));
        devInfo.addView(UIHelper.label(this, sp.tr("Creator & Maintainer · GitHub & Instagram", "निर्माता और मेंटेनर · GitHub और Instagram"), 12f, muted, Fonts.regular()));
        devRow.addView(devInfo);

        FrameLayout copyDevBtn = new FrameLayout(this);
        copyDevBtn.setBackground(UIHelper.roundRect(pillBg, UIHelper.dp(this, 10)));
        copyDevBtn.setLayoutParams(new LinearLayout.LayoutParams(UIHelper.dp(this, 38), UIHelper.dp(this, 38)));
        View cpIco = new View(this);
        cpIco.setBackground(Icons.of(Icons.Kind.COPY, fg, UIHelper.dp(this, 18)));
        copyDevBtn.addView(cpIco, new FrameLayout.LayoutParams(UIHelper.dp(this, 18), UIHelper.dp(this, 18), Gravity.CENTER));
        copyDevBtn.setOnClickListener(v -> { tapHaptic(v); copyToClipboard("Developer", DEV_HANDLE); });
        devRow.addView(copyDevBtn);
        devCard.addView(devRow);

        LinearLayout devBtns = new LinearLayout(this);
        devBtns.setOrientation(LinearLayout.HORIZONTAL);
        devBtns.setPadding(0, UIHelper.dp(this, 12), 0, 0);
        devBtns.addView(makeOutlineBtn(sp.tr("GITHUB REPO", "GITHUB रिपो"), fg, pillBg, true, () -> openUrl(REPO_URL)));
        devBtns.addView(makeOutlineBtn(sp.tr("PRIVACY INFO", "प्राइवेसी जानकारी"), fg, pillBg, false, this::showPrivacyDialog));
        devCard.addView(devBtns);

        // Developer Instagram profile button
        LinearLayout igRowBtn = new LinearLayout(this);
        igRowBtn.setOrientation(LinearLayout.HORIZONTAL);
        igRowBtn.setGravity(Gravity.CENTER_VERTICAL);
        igRowBtn.setPadding(UIHelper.dp(this, 14), UIHelper.dp(this, 11), UIHelper.dp(this, 14), UIHelper.dp(this, 11));
        igRowBtn.setBackground(UIHelper.roundRect(pillBg, UIHelper.dp(this, 12)));
        LinearLayout.LayoutParams igBtnLp = UIHelper.llMatchWrapMargin(this, 0, 10, 0, 0);
        View igDevIco = new View(this);
        int igSz = UIHelper.dp(this, 19);
        igDevIco.setBackground(Icons.of(Icons.Kind.INSTAGRAM, 0xFFE1306C, igSz));
        LinearLayout.LayoutParams igIcoLp = new LinearLayout.LayoutParams(igSz, igSz);
        igIcoLp.rightMargin = UIHelper.dp(this, 10);
        igRowBtn.addView(igDevIco, igIcoLp);
        LinearLayout igTxtCol = new LinearLayout(this);
        igTxtCol.setOrientation(LinearLayout.VERTICAL);
        igTxtCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        igTxtCol.addView(UIHelper.label(this, sp.tr("Follow on Instagram", "Instagram पर फ़ॉलो करें"), 13f, fg, Fonts.bold()));
        igTxtCol.addView(UIHelper.label(this, "@rachitsharma029", 11.5f, muted, Fonts.regular()));
        igRowBtn.addView(igTxtCol);
        View igExt = new View(this);
        int igExSz = UIHelper.dp(this, 17);
        igExt.setBackground(Icons.of(Icons.Kind.EXTERNAL_LINK, muted, igExSz));
        igRowBtn.addView(igExt, new LinearLayout.LayoutParams(igExSz, igExSz));
        igRowBtn.setClickable(true);
        attachPressAnim(igRowBtn);
        igRowBtn.setOnClickListener(v -> { tapHaptic(v); openInstagramProfile(); });
        devCard.addView(igRowBtn, igBtnLp);
        body.addView(devCard);

        // Two rounded action boxes below GitHub Repo & Privacy Info: Check for updates & What's new
        LinearLayout updBox = makeSettingsCard(card);
        updBox.setOrientation(LinearLayout.HORIZONTAL);
        updBox.setGravity(Gravity.CENTER_VERTICAL);
        updBox.setPadding(UIHelper.dp(this, 18), UIHelper.dp(this, 16), UIHelper.dp(this, 18), UIHelper.dp(this, 16));
        updBox.setLayoutParams(UIHelper.llMatchWrapMargin(this, 0, 0, 0, 10));
        View updIco = new View(this);
        int uiSz = UIHelper.dp(this, 24);
        updIco.setBackground(Icons.of(Icons.Kind.PHONE_UPDATE, accent, uiSz));
        LinearLayout.LayoutParams uLp = new LinearLayout.LayoutParams(uiSz, uiSz);
        uLp.rightMargin = UIHelper.dp(this, 16);
        updBox.addView(updIco, uLp);
        LinearLayout updTxt = new LinearLayout(this);
        updTxt.setOrientation(LinearLayout.VERTICAL);
        updTxt.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        updTxt.addView(UIHelper.label(this, sp.tr("Check for updates", "अपडेट जांचें"), 16f, fg, Fonts.bold()));
        TextView updSub = UIHelper.label(this, sp.tr("Tap to check via GitHub Releases", "GitHub Releases पर अपडेट देखें"), 12.5f, muted, Fonts.regular());
        updSub.setPadding(0, UIHelper.dp(this, 2), 0, 0);
        updTxt.addView(updSub);
        updBox.addView(updTxt);
        View extIco = new View(this);
        int exSz = UIHelper.dp(this, 20);
        extIco.setBackground(Icons.of(Icons.Kind.EXTERNAL_LINK, muted, exSz));
        LinearLayout.LayoutParams exLp = new LinearLayout.LayoutParams(exSz, exSz);
        exLp.leftMargin = UIHelper.dp(this, 10);
        updBox.addView(extIco, exLp);
        updBox.setClickable(true);
        attachPressAnim(updBox);
        updBox.setOnClickListener(v -> { tapHaptic(v); openUrl(REPO_URL + "/releases"); });
        body.addView(updBox);

        LinearLayout newBox = makeSettingsCard(card);
        newBox.setOrientation(LinearLayout.HORIZONTAL);
        newBox.setGravity(Gravity.CENTER_VERTICAL);
        newBox.setPadding(UIHelper.dp(this, 18), UIHelper.dp(this, 16), UIHelper.dp(this, 18), UIHelper.dp(this, 16));
        newBox.setLayoutParams(UIHelper.llMatchWrapMargin(this, 0, 0, 0, 14));
        View newIco = new View(this);
        newIco.setBackground(Icons.of(Icons.Kind.NEW_BADGE, accent, uiSz));
        LinearLayout.LayoutParams nLp = new LinearLayout.LayoutParams(uiSz, uiSz);
        nLp.rightMargin = UIHelper.dp(this, 16);
        newBox.addView(newIco, nLp);
        LinearLayout newTxt = new LinearLayout(this);
        newTxt.setOrientation(LinearLayout.VERTICAL);
        newTxt.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        newTxt.addView(UIHelper.label(this, sp.tr("What's new", "नए बदलाव"), 16f, fg, Fonts.bold()));
        TextView newSub = UIHelper.label(this, sp.tr("See what changed in recent releases", "हाल के रिलीज़ के बदलाव देखें"), 12.5f, muted, Fonts.regular());
        newSub.setPadding(0, UIHelper.dp(this, 2), 0, 0);
        newTxt.addView(newSub);
        newBox.addView(newTxt);
        newBox.setClickable(true);
        attachPressAnim(newBox);
        newBox.setOnClickListener(v -> { tapHaptic(v); showWhatsNewDialog(); });
        body.addView(newBox);

        // Support Developer Card (Buy Me A Chai — zero INTERNET permission, opens browser externally)
        LinearLayout supCard = makeSettingsCard(card);
        supCard.setLayoutParams(UIHelper.llMatchWrapMargin(this, 0, 0, 0, 14));
        supCard.addView(makeSmallCaps(sp.tr("SUPPORT DEVELOPER", "डेवलपर को सपोर्ट करें"), muted));
        TextView supDesc = UIHelper.label(this,
                sp.tr("Enjoying Strivo? Support free, offline development.", "Strivo पसंद आया? बिना विज्ञापन के मुफ़्त विकास में सपोर्ट करें।"),
                12.5f, muted, Fonts.regular());
        supDesc.setPadding(0, UIHelper.dp(this, 4), 0, UIHelper.dp(this, 12));
        supCard.addView(supDesc);

        LinearLayout chaiBtn = new LinearLayout(this);
        chaiBtn.setOrientation(LinearLayout.HORIZONTAL);
        chaiBtn.setGravity(Gravity.CENTER_VERTICAL);
        chaiBtn.setPadding(UIHelper.dp(this, 16), UIHelper.dp(this, 13), UIHelper.dp(this, 16), UIHelper.dp(this, 13));
        chaiBtn.setBackground(UIHelper.roundRect(0xFFFFDD00, UIHelper.dp(this, 14)));
        int chaiInk = 0xFF1A1400;
        View chaiIco = new View(this);
        int ciSz = UIHelper.dp(this, 22);
        chaiIco.setBackground(Icons.of(Icons.Kind.CHAI_CUP, chaiInk, ciSz));
        LinearLayout.LayoutParams ciLp = new LinearLayout.LayoutParams(ciSz, ciSz);
        ciLp.rightMargin = UIHelper.dp(this, 12);
        chaiBtn.addView(chaiIco, ciLp);
        TextView chaiTxt = UIHelper.label(this, "Buy Me A Chai", 15f, chaiInk, Fonts.bold());
        chaiTxt.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        chaiBtn.addView(chaiTxt);
        View chaiExt = new View(this);
        int ceSz = UIHelper.dp(this, 18);
        chaiExt.setBackground(Icons.of(Icons.Kind.EXTERNAL_LINK, chaiInk, ceSz));
        chaiBtn.addView(chaiExt, new LinearLayout.LayoutParams(ceSz, ceSz));
        chaiBtn.setClickable(true);
        attachPressAnim(chaiBtn);
        chaiBtn.setOnClickListener(v -> { tapHaptic(v); openUrl(SUPPORT_CHAI_URL); });
        supCard.addView(chaiBtn);
        body.addView(supCard);

        // Multi-Platform Share Card (Instagram, Facebook, X, Telegram + System Share + Copy Link)
        LinearLayout shareCard = makeSettingsCard(card);
        shareCard.setLayoutParams(UIHelper.llMatchWrapMargin(this, 0, 0, 0, 14));
        shareCard.addView(makeSmallCaps(sp.tr("SHARE STRIVO", "STRIVO शेयर करें"), muted));
        TextView shDesc = UIHelper.label(this,
                sp.tr("Share Strivo with friends on your favorite platform:", "अपने पसंदीदा प्लेटफॉर्म पर दोस्तों के साथ Strivo शेयर करें:"),
                12.5f, muted, Fonts.regular());
        shDesc.setPadding(0, UIHelper.dp(this, 4), 0, UIHelper.dp(this, 14));
        shareCard.addView(shDesc);

        String shareMsg = "Check out Strivo — a minimal, 100% offline Android step counter by " + DEV_HANDLE + "! " + REPO_URL;

        LinearLayout row1 = new LinearLayout(this);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        row1.setLayoutParams(UIHelper.llMatchWrapMargin(this, 0, 0, 0, 10));
        row1.addView(makeSocialBtn(Icons.Kind.INSTAGRAM, "Instagram", 0xFFE1306C, true,
                () -> shareToPlatform("instagram", shareMsg)));
        row1.addView(makeSocialBtn(Icons.Kind.FACEBOOK, "Facebook", 0xFF1877F2, false,
                () -> shareToPlatform("facebook", shareMsg)));

        LinearLayout row2 = new LinearLayout(this);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        row2.setLayoutParams(UIHelper.llMatchWrapMargin(this, 0, 0, 0, 12));
        row2.addView(makeSocialBtn(Icons.Kind.X_LOGO, "X (Twitter)", isDarkTheme() ? 0xFF27272A : 0xFF111827, true,
                () -> shareToPlatform("x", shareMsg)));
        row2.addView(makeSocialBtn(Icons.Kind.TELEGRAM, "Telegram", 0xFF229ED9, false,
                () -> shareToPlatform("telegram", shareMsg)));

        shareCard.addView(row1);
        shareCard.addView(row2);

        LinearLayout row3 = new LinearLayout(this);
        row3.setOrientation(LinearLayout.HORIZONTAL);
        row3.addView(makeOutlineBtn(sp.tr("MORE APPS", "अन्य ऐप्स"), fg, pillBg, true, () -> shareViaChooser(shareMsg)));
        row3.addView(makeOutlineBtn(sp.tr("COPY LINK", "लिंक कॉपी"), fg, pillBg, false, () -> copyToClipboard("Strivo App", REPO_URL)));
        shareCard.addView(row3);

        // Quick Share Today's Steps button
        NumberFormat nf = NumberFormat.getIntegerInstance(Locale.getDefault());
        int today = sp.getStepsForDay(StridePrefs.todayKey());
        int streak = sp.getCurrentStreak();
        TextView shareStatsBtn = UIHelper.label(this, sp.tr("SHARE MY STEPS TODAY", "आज के कदम शेयर करें"), 12.5f, onAccent, Fonts.bold());
        shareStatsBtn.setGravity(Gravity.CENTER);
        shareStatsBtn.setLetterSpacing(0.08f);
        shareStatsBtn.setPadding(UIHelper.dp(this, 12), UIHelper.dp(this, 13), UIHelper.dp(this, 12), UIHelper.dp(this, 13));
        shareStatsBtn.setBackground(UIHelper.roundRect(accent, UIHelper.dp(this, 12)));
        LinearLayout.LayoutParams sblp = UIHelper.llMatchWrapMargin(this, 0, 12, 0, 0);
        shareStatsBtn.setOnClickListener(v -> {
            tapHaptic(v);
            String progressMsg = "I walked " + nf.format(today) + " steps (" + sp.formatDistance(today) + ", "
                    + sp.calcCalories(today) + " kcal) today with Strivo! "
                    + (streak > 0 ? "Current streak: " + streak + " days. " : "")
                    + "Built by " + DEV_HANDLE + " · " + REPO_URL;
            shareViaChooser(progressMsg);
        });
        shareCard.addView(shareStatsBtn, sblp);
        body.addView(shareCard);

        // Privacy Badge Card
        LinearLayout pCard = makeSettingsCard(card);
        LinearLayout pRow = new LinearLayout(this);
        pRow.setOrientation(LinearLayout.HORIZONTAL);
        pRow.setGravity(Gravity.CENTER_VERTICAL);
        View shIco = new View(this);
        shIco.setBackground(Icons.of(Icons.Kind.SHIELD, 0xFF22C55E, UIHelper.dp(this, 22)));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(UIHelper.dp(this, 22), UIHelper.dp(this, 22));
        slp.rightMargin = UIHelper.dp(this, 12);
        pRow.addView(shIco, slp);
        LinearLayout pTxt = new LinearLayout(this);
        pTxt.setOrientation(LinearLayout.VERTICAL);
        pTxt.addView(UIHelper.label(this, sp.tr("Privacy First · Open Source", "गोपनीयता सर्वोपरि · ओपन सोर्स"), 13.5f, fg, Fonts.medium()));
        pTxt.addView(UIHelper.label(this, "No INTERNET permission · Local SQLite DB · GNU GPLv3 icon attribution", 11.5f, muted, Fonts.regular()));
        pRow.addView(pTxt);
        pCard.addView(pRow);
        body.addView(pCard);

        return outer;
    }

    private LinearLayout makeSocialBtn(Icons.Kind icon, String label, int bgCol, boolean rightGap, Runnable onClick) {
        LinearLayout btn = new LinearLayout(this);
        btn.setOrientation(LinearLayout.HORIZONTAL);
        btn.setGravity(Gravity.CENTER);
        btn.setPadding(UIHelper.dp(this, 10), UIHelper.dp(this, 13), UIHelper.dp(this, 10), UIHelper.dp(this, 13));
        btn.setBackground(UIHelper.roundRect(bgCol, UIHelper.dp(this, 13)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        if (rightGap) lp.rightMargin = UIHelper.dp(this, 10);
        btn.setLayoutParams(lp);

        View iv = new View(this);
        int isz = UIHelper.dp(this, 18);
        iv.setBackground(Icons.of(icon, 0xFFFFFFFF, isz));
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(isz, isz);
        ilp.rightMargin = UIHelper.dp(this, 8);
        btn.addView(iv, ilp);

        TextView tv = UIHelper.label(this, label, 13f, 0xFFFFFFFF, Fonts.medium());
        tv.setSingleLine(true);
        btn.addView(tv);

        btn.setClickable(true);
        attachPressAnim(btn);
        btn.setOnClickListener(v -> { tapHaptic(v); onClick.run(); });
        return btn;
    }

    private void openInstagramProfile() {
        try {
            Intent ig = new Intent(Intent.ACTION_VIEW, Uri.parse(DEV_INSTAGRAM_URL));
            ig.setPackage("com.instagram.android");
            startActivity(ig);
            return;
        } catch (Exception ignored) {
        }
        openUrl(DEV_INSTAGRAM_URL);
    }

    private void shareToPlatform(String platform, String message) {
        String pkg = null;
        String fallbackUrl = null;
        if ("instagram".equals(platform)) {
            pkg = "com.instagram.android";
            fallbackUrl = "https://www.instagram.com/";
        } else if ("facebook".equals(platform)) {
            pkg = "com.facebook.katana";
            fallbackUrl = "https://www.facebook.com/sharer/sharer.php?u=" + Uri.encode(REPO_URL);
        } else if ("x".equals(platform)) {
            pkg = "com.twitter.android";
            fallbackUrl = "https://twitter.com/intent/tweet?text=" + Uri.encode(message);
        } else if ("telegram".equals(platform)) {
            pkg = "org.telegram.messenger";
            fallbackUrl = "https://t.me/share/url?url=" + Uri.encode(REPO_URL) + "&text=" + Uri.encode("Check out Strivo — offline step counter by " + DEV_HANDLE + "!");
        }

        // Try direct native app share intent first
        if (pkg != null) {
            try {
                Intent i = new Intent(Intent.ACTION_SEND);
                i.setType("text/plain");
                i.putExtra(Intent.EXTRA_TEXT, message);
                i.setPackage(pkg);
                startActivity(i);
                return;
            } catch (Exception ignored) {
                // App not installed or package doesn't accept plain text ACTION_SEND
            }
        }
        // Fallback: copy message & open web share URL or chooser
        copyToClipboard("Strivo Share", message);
        if ("instagram".equals(platform)) {
            Toast.makeText(this, "Share text copied! Paste on Instagram.", Toast.LENGTH_LONG).show();
            try {
                Intent launch = getPackageManager().getLaunchIntentForPackage("com.instagram.android");
                if (launch != null) { startActivity(launch); return; }
            } catch (Exception ignored) {}
            shareViaChooser(message);
        } else if (fallbackUrl != null) {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(fallbackUrl)));
            } catch (Exception e) {
                shareViaChooser(message);
            }
        } else {
            shareViaChooser(message);
        }
    }

    private void shareViaChooser(String text) {
        try {
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("text/plain");
            send.putExtra(Intent.EXTRA_SUBJECT, "Strivo");
            send.putExtra(Intent.EXTRA_TEXT, text);
            startActivity(Intent.createChooser(send, "Share Strivo"));
        } catch (Exception e) {
            copyToClipboard("Strivo Share", text);
        }
    }

    private void copyToClipboard(String label, String text) {
        try {
            android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(android.content.ClipData.newPlainText(label, text));
            }
        } catch (Exception ignored) {}
    }

    private void openUrl(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception e) {
            copyToClipboard("Link", url);
        }
    }

    private android.graphics.Bitmap makeCircularBitmap(android.graphics.Bitmap src) {
        int size = Math.min(src.getWidth(), src.getHeight());
        android.graphics.Bitmap out = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888);
        android.graphics.Canvas c = new android.graphics.Canvas(out);
        android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        android.graphics.BitmapShader shader = new android.graphics.BitmapShader(
                android.graphics.Bitmap.createScaledBitmap(src, size, size, true),
                android.graphics.Shader.TileMode.CLAMP, android.graphics.Shader.TileMode.CLAMP);
        p.setShader(shader);
        float r = size / 2f;
        c.drawCircle(r, r, r, p);
        return out;
    }

    private AlertDialog createRoundedDialog(LinearLayout panel) {
        AlertDialog dialog = new AlertDialog.Builder(this).setView(panel).create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
            dialog.getWindow().setDimAmount(0.72f);
        }
        dialog.setOnShowListener(d -> {
            panel.setScaleX(0.93f);
            panel.setScaleY(0.93f);
            panel.setAlpha(0f);
            panel.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .alpha(1f)
                    .setDuration(210L)
                    .setInterpolator(smoothCurve)
                    .start();
        });
        return dialog;
    }

    private LinearLayout makeDialogPanel() {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(UIHelper.dp(this, 22), UIHelper.dp(this, 22), UIHelper.dp(this, 22), UIHelper.dp(this, 18));
        panel.setBackground(UIHelper.roundRectStroke(dialogBgColor(), UIHelper.dp(this, 26), dialogBorderColor(), UIHelper.dp(this, 1)));
        return panel;
    }

    private void showThemedConfirmDialog(String title, String message, String cancelText, String confirmText,
                                         int confirmBg, Runnable onConfirm) {
        int fg = textPrimary();
        int muted = textMuted();
        int pillBg = pillBgColor();
        LinearLayout panel = makeDialogPanel();

        LinearLayout hdr = new LinearLayout(this);
        hdr.setOrientation(LinearLayout.HORIZONTAL);
        hdr.setGravity(Gravity.CENTER_VERTICAL);
        View warnIco = new View(this);
        int wsz = UIHelper.dp(this, 24);
        warnIco.setBackground(Icons.of(Icons.Kind.NEW_BADGE, confirmBg, wsz));
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(wsz, wsz);
        wlp.rightMargin = UIHelper.dp(this, 10);
        hdr.addView(warnIco, wlp);

        TextView t = UIHelper.label(this, title, 19f, fg, Fonts.bold());
        t.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        hdr.addView(t);
        panel.addView(hdr);

        TextView m = UIHelper.label(this, message, 14f, muted, Fonts.regular());
        m.setPadding(0, UIHelper.dp(this, 12), 0, UIHelper.dp(this, 20));
        m.setLineSpacing(UIHelper.dp(this, 3), 1f);
        panel.addView(m);

        LinearLayout btns = new LinearLayout(this);
        btns.setOrientation(LinearLayout.HORIZONTAL);
        AlertDialog dialog = createRoundedDialog(panel);
        dialog.setCanceledOnTouchOutside(true);

        TextView cancelBtn = UIHelper.label(this, cancelText, 13.5f, fg, Fonts.medium());
        cancelBtn.setGravity(Gravity.CENTER);
        cancelBtn.setPadding(UIHelper.dp(this, 12), UIHelper.dp(this, 13), UIHelper.dp(this, 12), UIHelper.dp(this, 13));
        cancelBtn.setBackground(UIHelper.roundRect(pillBg, UIHelper.dp(this, 14)));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        clp.rightMargin = UIHelper.dp(this, 10);
        cancelBtn.setOnClickListener(v -> { tapHaptic(v); dialog.dismiss(); });
        btns.addView(cancelBtn, clp);

        int confirmFg = StridePrefs.isColorLight(confirmBg) ? 0xFF000000 : 0xFFFFFFFF;
        TextView okBtn = UIHelper.label(this, confirmText, 13.5f, confirmFg, Fonts.bold());
        okBtn.setGravity(Gravity.CENTER);
        okBtn.setPadding(UIHelper.dp(this, 12), UIHelper.dp(this, 13), UIHelper.dp(this, 12), UIHelper.dp(this, 13));
        okBtn.setBackground(UIHelper.roundRect(confirmBg, UIHelper.dp(this, 14)));
        LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        okBtn.setOnClickListener(v -> { tapHaptic(v); dialog.dismiss(); if (onConfirm != null) onConfirm.run(); });
        btns.addView(okBtn, olp);

        panel.addView(btns);
        dialog.show();
    }

    private void showThemedMessageDialog(String title, String message, String buttonText) {
        int fg = textPrimary();
        int muted = textMuted();
        int accent = accentColor();
        int onAccent = onAccentColor();
        LinearLayout panel = makeDialogPanel();

        TextView t = UIHelper.label(this, title, 19f, fg, Fonts.bold());
        panel.addView(t);

        TextView m = UIHelper.label(this, message, 14f, muted, Fonts.regular());
        m.setPadding(0, UIHelper.dp(this, 10), 0, UIHelper.dp(this, 20));
        m.setLineSpacing(UIHelper.dp(this, 4), 1f);
        panel.addView(m);

        AlertDialog dialog = createRoundedDialog(panel);
        TextView okBtn = UIHelper.label(this, buttonText, 13.5f, onAccent, Fonts.bold());
        okBtn.setGravity(Gravity.CENTER);
        okBtn.setPadding(UIHelper.dp(this, 14), UIHelper.dp(this, 13), UIHelper.dp(this, 14), UIHelper.dp(this, 13));
        okBtn.setBackground(UIHelper.roundRect(accent, UIHelper.dp(this, 14)));
        okBtn.setOnClickListener(v -> { tapHaptic(v); dialog.dismiss(); });
        panel.addView(okBtn, UIHelper.llMatchWrap());
        dialog.show();
    }

    private interface IntPickCb { void onPick(int index); }

    private void showThemedListDialog(String title, String[] items, IntPickCb cb) {
        showThemedListDialog(title, items, -1, cb);
    }

    private void showThemedListDialog(String title, String[] items, int selectedIdx, IntPickCb cb) {
        int fg = textPrimary();
        int accent = accentColor();
        int divCol = dialogBorderColor();
        LinearLayout panel = makeDialogPanel();

        TextView t = UIHelper.label(this, title, 19f, fg, Fonts.bold());
        t.setPadding(UIHelper.dp(this, 4), 0, UIHelper.dp(this, 4), UIHelper.dp(this, 10));
        panel.addView(t);

        final int maxListH = Math.round(getResources().getDisplayMetrics().heightPixels * 0.60f);
        ScrollView listScroll = new ScrollView(this) {
            @Override
            protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
                int capSpec = MeasureSpec.makeMeasureSpec(maxListH, MeasureSpec.AT_MOST);
                super.onMeasure(widthMeasureSpec, capSpec);
            }
        };
        listScroll.setVerticalScrollBarEnabled(true);
        listScroll.setScrollbarFadingEnabled(false);
        listScroll.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
        listScroll.setNestedScrollingEnabled(true);

        LinearLayout listBox = new LinearLayout(this);
        listBox.setOrientation(LinearLayout.VERTICAL);
        listScroll.addView(listBox, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        panel.addView(listScroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        AlertDialog dialog = createRoundedDialog(panel);
        View selectedRowRef = null;
        for (int i = 0; i < items.length; i++) {
            final int idx = i;
            boolean sel = i == selectedIdx;
            if (i > 0) {
                View sep = new View(this);
                sep.setBackgroundColor(divCol);
                listBox.addView(sep, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, UIHelper.dp(this, 1)));
            }
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
            row.setPadding(UIHelper.dp(this, 6), UIHelper.dp(this, 14), UIHelper.dp(this, 8), UIHelper.dp(this, 14));

            TextView label = UIHelper.label(this, items[i], 15f, sel ? accent : fg, sel ? Fonts.bold() : Fonts.regular());
            label.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
            label.setTextDirection(View.TEXT_DIRECTION_LTR);
            label.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            row.addView(label);

            if (sel) {
                View chk = new View(this);
                int csz = UIHelper.dp(this, 18);
                chk.setBackground(Icons.of(Icons.Kind.CHECK, accent, csz));
                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(csz, csz);
                clp.leftMargin = UIHelper.dp(this, 8);
                row.addView(chk, clp);
                selectedRowRef = row;
            }
            if (cb != null) {
                row.setClickable(true);
                row.setOnClickListener(v -> { tapHaptic(v); dialog.dismiss(); cb.onPick(idx); });
            }
            listBox.addView(row);
        }

        if (cb == null) {
            TextView close = UIHelper.label(this, sp.tr("Close", "बंद करें"), 13.5f, onAccentColor(), Fonts.bold());
            close.setGravity(Gravity.CENTER);
            close.setPadding(UIHelper.dp(this, 14), UIHelper.dp(this, 12), UIHelper.dp(this, 14), UIHelper.dp(this, 12));
            close.setBackground(UIHelper.roundRect(accent, UIHelper.dp(this, 14)));
            close.setOnClickListener(v -> { tapHaptic(v); dialog.dismiss(); });
            panel.addView(close, UIHelper.llMatchWrapMargin(this, 0, 12, 0, 0));
        }

        dialog.show();
        if (selectedRowRef != null && selectedIdx > 5) {
            final View targetRow = selectedRowRef;
            listScroll.post(() -> listScroll.scrollTo(0, Math.max(0, targetRow.getTop() - UIHelper.dp(this, 48))));
        }
    }

    private void showLoadSampleDialog() {
        String[] items = {
                sp.tr("Last 7 Days Sample", "पिछले 7 दिन का सैंपल"),
                sp.tr("Full 1 Year (365 Days) Sample", "पूरे 1 साल (365 दिन) का सैंपल")
        };
        showThemedListDialog(sp.tr("Load Sample History", "सैंपल डेटा लोड करें"), items, w -> {
            if (w == 0) sp.loadSampleData();
            else sp.loadYearSampleData();
            scheduleWidgetsAndNotif();
        });
    }

    private void initProfileDraft() {
        draftName = sp.getProfileName();
        draftUser = sp.getProfileUsername();
        draftBio = sp.getProfileBio();
        draftCity = sp.getProfileCity();
        draftGender = sp.getProfileGender();
        int a = sp.getProfileAge();
        draftAgeStr = a > 0 ? String.valueOf(a) : "";
        int wtKg = sp.getWeightKg();
        int shownWt = sp.isImperial() ? Math.round(wtKg * 2.20462f) : wtKg;
        draftWtStr = String.valueOf(shownWt);
        draftHtStr = String.valueOf(sp.getProfileHeightCm());
        draftTick = sp.getTickBadge();
        draftBannerStyle = sp.getBannerStyle();
        draftHasDp = sp.hasProfileDp() && new File(getFilesDir(), "profile_dp.jpg").exists();
        draftHasBanner = sp.hasProfileBanner() && new File(getFilesDir(), "profile_banner.jpg").exists();
        draftDpDirty = false;
        draftBannerDirty = false;
        new File(getFilesDir(), "profile_dp_draft.jpg").delete();
        new File(getFilesDir(), "profile_banner_draft.jpg").delete();
        draftInit = true;
    }

    private void discardProfileDraft() {
        draftDpDirty = false;
        draftBannerDirty = false;
        draftInit = false;
        profileEditMode = false;
        new File(getFilesDir(), "profile_dp_draft.jpg").delete();
        new File(getFilesDir(), "profile_banner_draft.jpg").delete();
    }

    private boolean copyFileBytes(File src, File dst) {
        try (InputStream in = new java.io.FileInputStream(src);
             OutputStream out = new FileOutputStream(dst)) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            out.flush();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private void addSimpleTextWatcher(EditText et, StrCb onChange) {
        et.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) {}
            @Override public void onTextChanged(CharSequence s, int st, int b, int c) {}
            @Override public void afterTextChanged(android.text.Editable s) {
                onChange.onPick(s != null ? s.toString() : "");
            }
        });
    }

    // Sub-screen 10: Personal Profile (DP, Banner, Name + Blue/Silver/Gold Tick, Age, Weight, Height, Bio, City, BMI)
    private View buildProfileSettingsView() {
        if (profileEditMode && !draftInit) {
            initProfileDraft();
        }
        int accent = accentColor();
        int onAccent = onAccentColor();
        int card = cardColor();
        int innerBg = innerCardColor();
        int fg = textPrimary();
        int muted = textMuted();
        int pillBg = pillBgColor();
        NumberFormat nf = NumberFormat.getIntegerInstance(Locale.getDefault());

        LinearLayout outer = makeSubScreenOuter(
                profileEditMode ? sp.tr("EDIT PROFILE", "प्रोफ़ाइल संपादित करें") : sp.tr("PROFILE", "प्रोफ़ाइल"),
                TAB_SETTINGS);
        if (profileEditMode && outer.getChildCount() > 0 && outer.getChildAt(0) instanceof ViewGroup) {
            ViewGroup hdr = (ViewGroup) outer.getChildAt(0);
            if (hdr.getChildCount() > 0) {
                hdr.getChildAt(0).setOnClickListener(v -> {
                    tapHaptic(v);
                    hideKeyboard(windowRoot);
                    discardProfileDraft();
                    renderTab(TAB_SET_PROFILE, false);
                });
            }
        }
        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(UIHelper.dp(this, 16), UIHelper.dp(this, 6), UIHelper.dp(this, 16), UIHelper.dp(this, 44));
        scroll.addView(body);
        outer.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        final String pName = profileEditMode ? draftName : sp.getProfileName();
        final String pUser = profileEditMode ? draftUser : sp.getProfileUsername();
        final String pBio = profileEditMode ? draftBio : sp.getProfileBio();
        final String pCity = profileEditMode ? draftCity : sp.getProfileCity();
        final String pGender = profileEditMode ? draftGender : sp.getProfileGender();
        final String tick = profileEditMode ? draftTick : sp.getTickBadge();
        final String bStyle = profileEditMode ? draftBannerStyle : sp.getBannerStyle();
        final boolean showBannerPhoto = profileEditMode
                ? ("image".equals(bStyle) && draftHasBanner)
                : ("image".equals(bStyle) && sp.hasProfileBanner());
        final File bannerFile = (profileEditMode && draftBannerDirty)
                ? new File(getFilesDir(), "profile_banner_draft.jpg")
                : new File(getFilesDir(), "profile_banner.jpg");

        // ── Hero Profile Preview Card (Banner + Overlapping Circular DP + Name + Verified Tick) ──
        LinearLayout heroCard = new LinearLayout(this);
        heroCard.setOrientation(LinearLayout.VERTICAL);
        heroCard.setBackground(UIHelper.roundRect(card, UIHelper.dp(this, 24)));
        heroCard.setClipChildren(true);
        heroCard.setClipToOutline(true);
        heroCard.setLayoutParams(UIHelper.llMatchWrapMargin(this, 0, 0, 0, 14));

        FrameLayout bannerWrap = new FrameLayout(this);
        int bannerH = UIHelper.dp(this, 148);
        bannerWrap.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, bannerH));

        final ImageView bannerImg = new ImageView(this);
        bannerImg.setScaleType(ImageView.ScaleType.CENTER_CROP);
        if (showBannerPhoto && bannerFile.exists()) {
            Bitmap bBmp = BitmapFactory.decodeFile(bannerFile.getAbsolutePath());
            if (bBmp != null) bannerImg.setImageBitmap(bBmp);
            else bannerImg.setBackground(buildProfileBannerDrawable("accent", accent));
        } else {
            bannerImg.setBackground(buildProfileBannerDrawable("image".equals(bStyle) ? "accent" : bStyle, accent));
        }
        bannerWrap.addView(bannerImg, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        if (profileEditMode) {
            LinearLayout banBtn = new LinearLayout(this);
            banBtn.setOrientation(LinearLayout.HORIZONTAL);
            banBtn.setGravity(Gravity.CENTER_VERTICAL);
            banBtn.setPadding(UIHelper.dp(this, 11), UIHelper.dp(this, 7), UIHelper.dp(this, 11), UIHelper.dp(this, 7));
            banBtn.setBackground(UIHelper.roundRect(0xAA000000, UIHelper.dp(this, 20)));
            View bCam = new View(this);
            bCam.setBackground(Icons.of(Icons.Kind.IMAGE, 0xFFFFFFFF, UIHelper.dp(this, 15)));
            LinearLayout.LayoutParams bclp = new LinearLayout.LayoutParams(UIHelper.dp(this, 15), UIHelper.dp(this, 15));
            bclp.rightMargin = UIHelper.dp(this, 6);
            banBtn.addView(bCam, bclp);
            banBtn.addView(UIHelper.label(this, sp.tr("Banner", "बैनर"), 11.5f, 0xFFFFFFFF, Fonts.medium()));
            FrameLayout.LayoutParams bblp = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.END);
            bblp.setMargins(0, UIHelper.dp(this, 12), UIHelper.dp(this, 12), 0);
            attachPressAnim(banBtn);
            banBtn.setOnClickListener(v -> { tapHaptic(v); pickImageFromGallery(REQ_PICK_BANNER); });
            bannerWrap.addView(banBtn, bblp);
        }

        heroCard.addView(bannerWrap);

        FrameLayout dpOverlapWrap = new FrameLayout(this);
        dpOverlapWrap.setLayoutParams(UIHelper.llMatchWrap());
        dpOverlapWrap.setPadding(UIHelper.dp(this, 18), 0, UIHelper.dp(this, 18), UIHelper.dp(this, 18));

        LinearLayout infoCol = new LinearLayout(this);
        infoCol.setOrientation(LinearLayout.VERTICAL);
        infoCol.setPadding(0, UIHelper.dp(this, 48), 0, 0);

        LinearLayout nameRow = new LinearLayout(this);
        nameRow.setOrientation(LinearLayout.HORIZONTAL);
        nameRow.setGravity(Gravity.CENTER_VERTICAL);
        final TextView nameTv = UIHelper.label(this, pName.isEmpty() ? sp.tr("Your Name", "आपका नाम") : pName, 21f, fg, Fonts.bold());
        nameTv.setSingleLine(true);
        nameTv.setEllipsize(android.text.TextUtils.TruncateAt.END);
        nameRow.addView(nameTv);
        final View heroTick = new View(this);
        int htsz = UIHelper.dp(this, 21);
        LinearLayout.LayoutParams htlp = new LinearLayout.LayoutParams(htsz, htsz);
        htlp.leftMargin = UIHelper.dp(this, 7);
        if ("blue".equals(tick) || "silver".equals(tick) || "gold".equals(tick)) {
            heroTick.setBackground(Icons.verifiedBadge(tick, htsz));
            heroTick.setVisibility(View.VISIBLE);
        } else {
            heroTick.setVisibility(View.GONE);
        }
        nameRow.addView(heroTick, htlp);
        infoCol.addView(nameRow);

        final TextView userTv = UIHelper.label(this, "", 13f, accent, Fonts.medium());
        userTv.setPadding(0, UIHelper.dp(this, 2), 0, 0);
        infoCol.addView(userTv);

        final TextView bioTv = UIHelper.label(this, "", 13f, muted, Fonts.regular());
        bioTv.setPadding(0, UIHelper.dp(this, 6), 0, 0);
        infoCol.addView(bioTv);

        int age = profileEditMode ? parseSafeInt(draftAgeStr, 0) : sp.getProfileAge();
        int wtKg = sp.getWeightKg();
        int htCm = profileEditMode ? parseSafeInt(draftHtStr, sp.getProfileHeightCm()) : sp.getProfileHeightCm();
        if (profileEditMode) {
            int parsedWt = parseSafeInt(draftWtStr, sp.isImperial() ? Math.round(wtKg * 2.20462f) : wtKg);
            int converted = sp.isImperial() ? Math.round(parsedWt / 2.20462f) : parsedWt;
            if (converted >= 20 && converted <= 300) wtKg = converted;
            if (htCm < 100 || htCm > 250) htCm = sp.getProfileHeightCm();
            if (age < 0 || age > 120) age = 0;
        }
        float bmi = (htCm > 0) ? (wtKg / ((htCm / 100f) * (htCm / 100f))) : 0f;
        String wtStr = sp.isImperial() ? Math.round(wtKg * 2.20462f) + " lb" : wtKg + " kg";

        LinearLayout chipRow = new LinearLayout(this);
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        chipRow.setLayoutParams(UIHelper.llMatchWrapMargin(this, 0, 12, 0, 0));
        LinearLayout ageChip = makeProfileStatChip(age > 0 ? (age + " yrs") : "—", sp.tr("AGE", "उम्र"), innerBg, fg, muted, true);
        LinearLayout wtChip = makeProfileStatChip(wtStr, sp.tr("WEIGHT", "वजन"), innerBg, fg, muted, true);
        LinearLayout htChip = makeProfileStatChip(htCm + " cm", sp.tr("HEIGHT", "लंबाई"), innerBg, fg, muted, true);
        LinearLayout bmiChip = makeProfileStatChip(String.format(Locale.US, "%.1f", bmi), "BMI", innerBg, accent, muted, false);
        chipRow.addView(ageChip);
        chipRow.addView(wtChip);
        chipRow.addView(htChip);
        chipRow.addView(bmiChip);
        infoCol.addView(chipRow);

        final TextView ageChipVal = (TextView) ageChip.getChildAt(0);
        final TextView wtChipVal = (TextView) wtChip.getChildAt(0);
        final TextView htChipVal = (TextView) htChip.getChildAt(0);
        final TextView bmiChipVal = (TextView) bmiChip.getChildAt(0);

        final Runnable syncHeroPreview = () -> {
            String n = profileEditMode ? draftName.trim() : sp.getProfileName();
            String u = profileEditMode ? draftUser.trim() : sp.getProfileUsername();
            String c = profileEditMode ? draftCity.trim() : sp.getProfileCity();
            String b = profileEditMode ? draftBio.trim() : sp.getProfileBio();
            nameTv.setText(n.isEmpty() ? sp.tr("Your Name", "आपका नाम") : n);
            StringBuilder subLine = new StringBuilder();
            if (!u.isEmpty()) subLine.append(u.startsWith("@") ? u : "@" + u);
            if (!c.isEmpty()) {
                if (subLine.length() > 0) subLine.append("  ·  ");
                subLine.append(c);
            }
            if (subLine.length() > 0) {
                userTv.setText(subLine.toString());
                userTv.setVisibility(View.VISIBLE);
            } else {
                userTv.setVisibility(View.GONE);
            }
            if (!b.isEmpty()) {
                bioTv.setText(b);
                bioTv.setVisibility(View.VISIBLE);
            } else {
                bioTv.setVisibility(View.GONE);
            }
            if (profileEditMode) {
                int da = parseSafeInt(draftAgeStr, 0);
                ageChipVal.setText(da > 0 && da <= 120 ? (da + " yrs") : "—");
                int curWtKg = sp.getWeightKg();
                int dw = parseSafeInt(draftWtStr, sp.isImperial() ? Math.round(curWtKg * 2.20462f) : curWtKg);
                int dwKg = sp.isImperial() ? Math.round(dw / 2.20462f) : dw;
                boolean validW = dwKg >= 20 && dwKg <= 300;
                wtChipVal.setText(validW ? (sp.isImperial() ? dw + " lb" : dwKg + " kg") : "—");
                int dh = parseSafeInt(draftHtStr, sp.getProfileHeightCm());
                boolean validH = dh >= 100 && dh <= 250;
                htChipVal.setText(validH ? (dh + " cm") : "—");
                if (validW && validH) {
                    bmiChipVal.setText(String.format(Locale.US, "%.1f", dwKg / ((dh / 100f) * (dh / 100f))));
                } else {
                    bmiChipVal.setText("—");
                }
            }
        };
        syncHeroPreview.run();

        dpOverlapWrap.addView(infoCol, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        heroCard.addView(dpOverlapWrap);

        FrameLayout heroStack = new FrameLayout(this);
        heroStack.setLayoutParams(UIHelper.llMatchWrapMargin(this, 0, 0, 0, 14));
        heroCard.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        heroStack.addView(heroCard);

        final int dpSize = UIHelper.dp(this, 82);
        final int innerDpSize = dpSize - UIHelper.dp(this, 8);
        final FrameLayout dpContainer = new FrameLayout(this);
        dpContainer.setBackground(UIHelper.circle(card, card, UIHelper.dp(this, 4)));
        dpContainer.setPadding(UIHelper.dp(this, 4), UIHelper.dp(this, 4), UIHelper.dp(this, 4), UIHelper.dp(this, 4));
        dpContainer.addView(buildProfileAvatarView(innerDpSize, accent, onAccent, profileEditMode),
                new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        final Runnable refreshDraftAvatar = () -> {
            dpContainer.removeAllViews();
            dpContainer.addView(buildProfileAvatarView(innerDpSize, accent, onAccent, true),
                    new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            if (profileEditMode) {
                FrameLayout camBadge = new FrameLayout(this);
                int cbsz = UIHelper.dp(this, 26);
                camBadge.setBackground(UIHelper.circle(accent, card, UIHelper.dp(this, 2)));
                View cIco = new View(this);
                cIco.setBackground(Icons.of(Icons.Kind.CAMERA, onAccent, UIHelper.dp(this, 13)));
                camBadge.addView(cIco, new FrameLayout.LayoutParams(UIHelper.dp(this, 13), UIHelper.dp(this, 13), Gravity.CENTER));
                dpContainer.addView(camBadge, new FrameLayout.LayoutParams(cbsz, cbsz, Gravity.BOTTOM | Gravity.END));
            }
        };

        if (profileEditMode) {
            FrameLayout camBadge = new FrameLayout(this);
            int cbsz = UIHelper.dp(this, 26);
            camBadge.setBackground(UIHelper.circle(accent, card, UIHelper.dp(this, 2)));
            View cIco = new View(this);
            cIco.setBackground(Icons.of(Icons.Kind.CAMERA, onAccent, UIHelper.dp(this, 13)));
            camBadge.addView(cIco, new FrameLayout.LayoutParams(UIHelper.dp(this, 13), UIHelper.dp(this, 13), Gravity.CENTER));
            dpContainer.addView(camBadge, new FrameLayout.LayoutParams(cbsz, cbsz, Gravity.BOTTOM | Gravity.END));
            dpContainer.setOnClickListener(v -> { tapHaptic(v); pickImageFromGallery(REQ_PICK_DP); });
        }

        FrameLayout.LayoutParams dplp = new FrameLayout.LayoutParams(dpSize, dpSize, Gravity.TOP | Gravity.START);
        dplp.setMargins(UIHelper.dp(this, 16), bannerH - dpSize / 2, 0, 0);
        heroStack.addView(dpContainer, dplp);
        body.addView(heroStack);

        if (!profileEditMode) {
            LinearLayout editBtn = new LinearLayout(this);
            editBtn.setOrientation(LinearLayout.HORIZONTAL);
            editBtn.setGravity(Gravity.CENTER);
            editBtn.setPadding(UIHelper.dp(this, 18), UIHelper.dp(this, 13), UIHelper.dp(this, 18), UIHelper.dp(this, 13));
            editBtn.setBackground(UIHelper.roundRect(accent, UIHelper.dp(this, 16)));
            editBtn.setLayoutParams(UIHelper.llMatchWrapMargin(this, 0, 0, 0, 14));
            View edIco = new View(this);
            int esz = UIHelper.dp(this, 16);
            edIco.setBackground(Icons.of(Icons.Kind.EDIT, onAccent, esz));
            LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(esz, esz);
            elp.rightMargin = UIHelper.dp(this, 8);
            editBtn.addView(edIco, elp);
            TextView edTxt = UIHelper.label(this, sp.tr("EDIT PROFILE", "प्रोफ़ाइल संपादित करें"), 13.5f, onAccent, Fonts.bold());
            edTxt.setLetterSpacing(0.08f);
            editBtn.addView(edTxt);
            attachPressAnim(editBtn);
            editBtn.setOnClickListener(v -> {
                tapHaptic(v);
                initProfileDraft();
                profileEditMode = true;
                renderTab(TAB_SET_PROFILE, false);
            });
            body.addView(editBtn);
        }

        if (profileEditMode) {
        int selTickBg = Color.argb(34, Color.red(accent), Color.green(accent), Color.blue(accent));

        // ── Verified Tick Badge Picker (Draft only until Save!) ──
        LinearLayout tickCard = makeSettingsCard(card);
        tickCard.setLayoutParams(UIHelper.llMatchWrapMargin(this, 0, 0, 0, 14));
        tickCard.addView(makeSmallCaps(sp.tr("VERIFIED TICK BADGE", "वेरिफाइड टिक बैज"), muted));
        TextView tDesc = UIHelper.label(this,
                sp.tr("Show a verified tick next to your name.", "अपने नाम के बगल में टिक दिखाएं।"),
                12f, muted, Fonts.regular());
        tDesc.setPadding(0, UIHelper.dp(this, 4), 0, UIHelper.dp(this, 10));
        tickCard.addView(tDesc);

        final String[] tickIds = {"none", "blue", "silver", "gold"};
        final String[] tickLbls = {"None", "Blue", "Silver", "Gold"};
        final LinearLayout[] tickTiles = new LinearLayout[4];
        final TextView[] tickTexts = new TextView[4];
        LinearLayout tickRow = new LinearLayout(this);
        tickRow.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            final String id = tickIds[i];
            boolean on = id.equals(draftTick);
            LinearLayout tTile = new LinearLayout(this);
            tTile.setOrientation(LinearLayout.VERTICAL);
            tTile.setGravity(Gravity.CENTER);
            tTile.setPadding(UIHelper.dp(this, 4), UIHelper.dp(this, 10), UIHelper.dp(this, 4), UIHelper.dp(this, 10));
            tTile.setBackground(UIHelper.roundRectStroke(on ? selTickBg : innerBg, UIHelper.dp(this, 14),
                    on ? accent : dialogBorderColor(), UIHelper.dp(this, on ? 2 : 1)));
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (i < 3) tlp.rightMargin = UIHelper.dp(this, 8);
            tTile.setLayoutParams(tlp);

            View preview = new View(this);
            int psz = UIHelper.dp(this, 22);
            if ("none".equals(id)) {
                preview.setBackground(UIHelper.circle(Color.TRANSPARENT, muted, UIHelper.dp(this, 2)));
            } else {
                preview.setBackground(Icons.verifiedBadge(id, psz));
            }
            LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(psz, psz);
            plp.bottomMargin = UIHelper.dp(this, 5);
            tTile.addView(preview, plp);
            TextView tl = UIHelper.label(this, tickLbls[i], 11.5f, on ? accent : fg, on ? Fonts.bold() : Fonts.medium());
            tTile.addView(tl);
            tickTiles[i] = tTile;
            tickTexts[i] = tl;
            attachPressAnim(tTile);

            tTile.setOnClickListener(v -> {
                tapHaptic(v);
                draftTick = id;
                for (int j = 0; j < 4; j++) {
                    boolean sel = j == idx;
                    tickTiles[j].setBackground(UIHelper.roundRectStroke(sel ? selTickBg : innerBg, UIHelper.dp(this, 14),
                            sel ? accent : dialogBorderColor(), UIHelper.dp(this, sel ? 2 : 1)));
                    tickTexts[j].setTextColor(sel ? accent : fg);
                    tickTexts[j].setTypeface(sel ? Fonts.bold() : Fonts.medium());
                }
                if ("none".equals(id)) {
                    heroTick.setVisibility(View.GONE);
                } else {
                    heroTick.setBackground(Icons.verifiedBadge(id, htsz));
                    heroTick.setVisibility(View.VISIBLE);
                }
            });
            tickRow.addView(tTile);
        }
        tickCard.addView(tickRow);
        body.addView(tickCard);

        // ── Banner Style Presets + Photo Controls Card (Draft only until Save!) ──
        LinearLayout banCard = makeSettingsCard(card);
        banCard.setLayoutParams(UIHelper.llMatchWrapMargin(this, 0, 0, 0, 14));
        banCard.addView(makeSmallCaps(sp.tr("BANNER & DP PHOTOS", "बैनर और DP फ़ोटो"), muted));
        LinearLayout photoBtns = new LinearLayout(this);
        photoBtns.setOrientation(LinearLayout.HORIZONTAL);
        photoBtns.setPadding(0, UIHelper.dp(this, 10), 0, UIHelper.dp(this, 12));
        photoBtns.addView(makeOutlineBtn(sp.tr("PICK DP", "DP चुनें"), fg, pillBg, true, () -> pickImageFromGallery(REQ_PICK_DP)));
        photoBtns.addView(makeOutlineBtn(sp.tr("PICK BANNER", "बैनर चुनें"), fg, pillBg, false, () -> pickImageFromGallery(REQ_PICK_BANNER)));
        banCard.addView(photoBtns);

        banCard.addView(makeSmallCaps(sp.tr("BANNER PRESETS", "बैनर थीम्स"), muted));
        final String[] presetLabels = {"ACCENT", "NIGHT", "SUNSET", "AURORA", "DARK"};
        final String[] presetVals = {"accent", "midnight", "sunset", "aurora", "obsidian"};
        final LinearLayout[] presetRowRef = new LinearLayout[1];
        final TextView[] removeDpRef = new TextView[1];
        final TextView[] removeBannerRef = new TextView[1];

        final Runnable syncRemoveButtons = () -> {
            if (removeDpRef[0] != null) {
                boolean canRemDp = draftHasDp;
                removeDpRef[0].setEnabled(canRemDp);
                removeDpRef[0].setAlpha(canRemDp ? 1f : 0.40f);
                removeDpRef[0].setTextColor(canRemDp ? 0xFFEF4444 : muted);
            }
            if (removeBannerRef[0] != null) {
                boolean canRemBan = draftHasBanner || !"accent".equals(draftBannerStyle);
                removeBannerRef[0].setEnabled(canRemBan);
                removeBannerRef[0].setAlpha(canRemBan ? 1f : 0.40f);
                removeBannerRef[0].setTextColor(canRemBan ? 0xFFEF4444 : muted);
            }
        };

        LinearLayout presetRow = makePillGroup(
                presetLabels, presetVals, draftBannerStyle, accent, onAccent, pillBg, muted, val -> {
                    draftBannerStyle = val;
                    bannerImg.setImageDrawable(null);
                    bannerImg.setBackground(buildProfileBannerDrawable(val, accent));
                    syncRemoveButtons.run();
                });
        presetRowRef[0] = presetRow;
        presetRow.setPadding(0, UIHelper.dp(this, 8), 0, UIHelper.dp(this, 4));
        banCard.addView(presetRow);

        // Always-visible Remove DP & Remove Banner buttons (apply on Save!)
        LinearLayout remRow = new LinearLayout(this);
        remRow.setOrientation(LinearLayout.HORIZONTAL);
        remRow.setPadding(0, UIHelper.dp(this, 10), 0, 0);
        TextView remDpBtn = makeOutlineBtn(sp.tr("REMOVE DP", "DP हटाएं"), 0xFFEF4444, pillBg, true, () -> {
            new File(getFilesDir(), "profile_dp_draft.jpg").delete();
            draftHasDp = false;
            draftDpDirty = true;
            refreshDraftAvatar.run();
            syncRemoveButtons.run();
        });
        TextView remBanBtn = makeOutlineBtn(sp.tr("REMOVE BANNER", "बैनर हटाएं"), 0xFFEF4444, pillBg, false, () -> {
            new File(getFilesDir(), "profile_banner_draft.jpg").delete();
            draftHasBanner = false;
            draftBannerDirty = true;
            draftBannerStyle = "accent";
            bannerImg.setImageDrawable(null);
            bannerImg.setBackground(buildProfileBannerDrawable("accent", accent));
            // Sync preset pill selection back to ACCENT immediately
            LinearLayout pr = presetRowRef[0];
            for (int j = 0; j < pr.getChildCount(); j++) {
                View child = pr.getChildAt(j);
                if (child instanceof TextView) {
                    boolean sel = j == 0;
                    child.setBackground(UIHelper.roundRect(sel ? accent : pillBg, UIHelper.dp(this, 12)));
                    ((TextView) child).setTextColor(sel ? onAccent : muted);
                    ((TextView) child).setTypeface(sel ? Fonts.bold() : Fonts.medium());
                }
            }
            syncRemoveButtons.run();
        });
        removeDpRef[0] = remDpBtn;
        removeBannerRef[0] = remBanBtn;
        remRow.addView(remDpBtn);
        remRow.addView(remBanBtn);
        banCard.addView(remRow);
        syncRemoveButtons.run();
        body.addView(banCard);

        // ── Editable Personal Info Card (Draft only until Save!) ──
        LinearLayout formCard = makeSettingsCard(card);
        formCard.setLayoutParams(UIHelper.llMatchWrapMargin(this, 0, 0, 0, 14));
        formCard.addView(makeSmallCaps(sp.tr("PERSONAL DETAILS", "व्यक्तिगत जानकारी"), muted));

        EditText etName = addClearableProfileField(formCard, sp.tr("Display Name", "नाम"), draftName, "e.g. Rachit Sharma",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS, fg, muted, pillBg,
                val -> { draftName = val; syncHeroPreview.run(); });
        EditText etUser = addClearableProfileField(formCard, sp.tr("Username / Handle", "यूज़रनेम"), draftUser, "e.g. @RachitSharma029",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS, fg, muted, pillBg,
                val -> { draftUser = val; syncHeroPreview.run(); });
        EditText etBio = addClearableProfileField(formCard, sp.tr("Bio / Tagline", "बायो / टैगलाइन"), draftBio, "e.g. Daily walker · 10K club",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES, fg, muted, pillBg,
                val -> { draftBio = val; syncHeroPreview.run(); });
        EditText etCity = addClearableProfileField(formCard, sp.tr("City / Country", "शहर / देश"), draftCity, "e.g. India",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS, fg, muted, pillBg,
                val -> { draftCity = val; syncHeroPreview.run(); });

        LinearLayout numRow = new LinearLayout(this);
        numRow.setOrientation(LinearLayout.HORIZONTAL);
        numRow.setPadding(0, UIHelper.dp(this, 10), 0, 0);

        LinearLayout ageCol = new LinearLayout(this);
        ageCol.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams col1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        col1.rightMargin = UIHelper.dp(this, 8);
        ageCol.addView(UIHelper.label(this, sp.tr("Age", "उम्र"), 11.5f, muted, Fonts.medium()));
        EditText etAge = makeProfileEdit(draftAgeStr, "yrs", InputType.TYPE_CLASS_NUMBER, fg, muted, pillBg);
        addSimpleTextWatcher(etAge, val -> { draftAgeStr = val; syncHeroPreview.run(); });
        ageCol.addView(etAge, UIHelper.llMatchWrapMargin(this, 0, 5, 0, 0));

        LinearLayout wtCol = new LinearLayout(this);
        wtCol.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams col2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        col2.rightMargin = UIHelper.dp(this, 8);
        String wtLbl = sp.isImperial() ? sp.tr("Weight (lb)", "वजन (lb)") : sp.tr("Weight (kg)", "वजन (kg)");
        wtCol.addView(UIHelper.label(this, wtLbl, 11.5f, muted, Fonts.medium()));
        EditText etWt = makeProfileEdit(draftWtStr, sp.isImperial() ? "lb" : "kg", InputType.TYPE_CLASS_NUMBER, fg, muted, pillBg);
        addSimpleTextWatcher(etWt, val -> { draftWtStr = val; syncHeroPreview.run(); });
        wtCol.addView(etWt, UIHelper.llMatchWrapMargin(this, 0, 5, 0, 0));

        LinearLayout htCol = new LinearLayout(this);
        htCol.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams col3 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        htCol.addView(UIHelper.label(this, sp.tr("Height (cm)", "लंबाई (cm)"), 11.5f, muted, Fonts.medium()));
        EditText etHt = makeProfileEdit(draftHtStr, "cm", InputType.TYPE_CLASS_NUMBER, fg, muted, pillBg);
        addSimpleTextWatcher(etHt, val -> { draftHtStr = val; syncHeroPreview.run(); });
        htCol.addView(etHt, UIHelper.llMatchWrapMargin(this, 0, 5, 0, 0));

        numRow.addView(ageCol, col1);
        numRow.addView(wtCol, col2);
        numRow.addView(htCol, col3);
        formCard.addView(numRow);

        formCard.addView(makeSmallCapsTop(sp.tr("GENDER", "लिंग"), muted, 14));
        formCard.addView(makePillGroup(
                new String[]{"MALE", "FEMALE", "OTHER", "HIDE"},
                new String[]{"male", "female", "other", ""},
                draftGender, accent, onAccent, pillBg, muted, val -> draftGender = val));

        TextView savedNote = UIHelper.label(this, "", 12f, accent, Fonts.medium());
        savedNote.setGravity(Gravity.CENTER);
        savedNote.setPadding(0, UIHelper.dp(this, 10), 0, 0);
        savedNote.setVisibility(View.GONE);

        TextView unsavedHint = UIHelper.label(this,
                sp.tr("Changes apply only after you tap Save.", "बदलाव सेव करने के बाद ही लागू होंगे।"),
                11.5f, muted, Fonts.regular());
        unsavedHint.setGravity(Gravity.CENTER);
        unsavedHint.setPadding(0, UIHelper.dp(this, 12), 0, 0);
        formCard.addView(unsavedHint);

        TextView saveBtn = UIHelper.label(this, sp.tr("SAVE PROFILE", "प्रोफ़ाइल सेव करें"), 13.5f, onAccent, Fonts.bold());
        saveBtn.setGravity(Gravity.CENTER);
        saveBtn.setLetterSpacing(0.08f);
        saveBtn.setPadding(0, UIHelper.dp(this, 14), 0, UIHelper.dp(this, 14));
        saveBtn.setBackground(UIHelper.roundRect(accent, UIHelper.dp(this, 14)));
        attachPressAnim(saveBtn);
        saveBtn.setOnClickListener(v -> {
            tapHaptic(v);
            hideKeyboard(windowRoot);
            try {
                org.json.JSONObject pf = sp.profile();
                pf.put("name", etName.getText().toString().trim());
                pf.put("username", etUser.getText().toString().trim());
                pf.put("bio", etBio.getText().toString().trim());
                pf.put("city", etCity.getText().toString().trim());
                pf.put("gender", draftGender);
                pf.put("tickBadge", draftTick);
                pf.put("bannerStyle", draftBannerStyle);

                String rawAge = etAge.getText().toString().trim();
                int a = rawAge.isEmpty() ? 0 : parseSafeInt(rawAge, 0);
                if (a >= 0 && a <= 120) pf.put("age", a);

                int h = parseSafeInt(etHt.getText().toString(), sp.getProfileHeightCm());
                if (h >= 100 && h <= 250) pf.put("heightCm", h);

                int curWtKg = sp.getWeightKg();
                int defWt = sp.isImperial() ? Math.round(curWtKg * 2.20462f) : curWtKg;
                int w = parseSafeInt(etWt.getText().toString(), defWt);
                int wKg = sp.isImperial() ? Math.round(w / 2.20462f) : w;
                if (wKg >= 20 && wKg <= 300) sp.settings().put("weightKg", wKg);

                File realDp = new File(getFilesDir(), "profile_dp.jpg");
                File tmpDp = new File(getFilesDir(), "profile_dp_draft.jpg");
                if (draftDpDirty) {
                    if (draftHasDp && tmpDp.exists() && copyFileBytes(tmpDp, realDp)) {
                        pf.put("hasDp", true);
                    } else {
                        realDp.delete();
                        pf.put("hasDp", false);
                    }
                } else {
                    pf.put("hasDp", draftHasDp && realDp.exists());
                }

                File realBan = new File(getFilesDir(), "profile_banner.jpg");
                File tmpBan = new File(getFilesDir(), "profile_banner_draft.jpg");
                if (draftBannerDirty) {
                    if (draftHasBanner && tmpBan.exists() && copyFileBytes(tmpBan, realBan)) {
                        pf.put("hasBanner", true);
                    } else {
                        realBan.delete();
                        pf.put("hasBanner", false);
                        if ("image".equals(draftBannerStyle)) pf.put("bannerStyle", "accent");
                    }
                } else {
                    pf.put("hasBanner", draftHasBanner && realBan.exists());
                }

                sp.save();
                scheduleWidgetsAndNotif();
                discardProfileDraft();
                Toast.makeText(this, sp.tr("Profile saved", "प्रोफ़ाइल सेव हो गई"), Toast.LENGTH_SHORT).show();
                renderTab(TAB_SET_PROFILE, false);
            } catch (Exception ignored) {
                savedNote.setText("Could not save profile");
                savedNote.setVisibility(View.VISIBLE);
            }
        });
        LinearLayout actionRow = new LinearLayout(this);
        actionRow.setOrientation(LinearLayout.HORIZONTAL);
        actionRow.setLayoutParams(UIHelper.llMatchWrapMargin(this, 0, 12, 0, 0));
        TextView cancelBtn = makeOutlineBtn(sp.tr("CANCEL", "रद्द करें"), fg, pillBg, true, () -> {
            hideKeyboard(windowRoot);
            discardProfileDraft();
            renderTab(TAB_SET_PROFILE, false);
        });
        saveBtn.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.4f));
        actionRow.addView(cancelBtn);
        actionRow.addView(saveBtn);
        formCard.addView(actionRow);
        formCard.addView(savedNote);
        body.addView(formCard);
        }

        // ── Live Fitness Summary Snapshot on Profile ──
        LinearLayout snapCard = makeSettingsCard(card);
        snapCard.addView(makeSmallCaps(sp.tr("MY STATS SNAPSHOT", "मेरी स्टैट्स झलक"), muted));
        String[] best = sp.getBestDayAndDate();
        int life = sp.getLifetimeSteps();
        int bestDay = Integer.parseInt(best[0]);
        int curStr = sp.getCurrentStreak();
        int todaySt = sp.getStepsForDay(StridePrefs.todayKey());

        LinearLayout sRow1 = new LinearLayout(this);
        sRow1.setOrientation(LinearLayout.HORIZONTAL);
        sRow1.setLayoutParams(UIHelper.llMatchWrapMargin(this, 0, 12, 0, 10));
        sRow1.addView(makeRecordTile(Icons.Kind.FOOTPRINT, accent, nf.format(todaySt), sp.tr("TODAY", "आज"), "", true));
        sRow1.addView(makeRecordTile(Icons.Kind.FLAME, 0xFFFF7A00, curStr + (curStr == 1 ? " DAY" : " DAYS"), sp.tr("STREAK", "स्ट्रीक"), "", false));
        LinearLayout sRow2 = new LinearLayout(this);
        sRow2.setOrientation(LinearLayout.HORIZONTAL);
        sRow2.addView(makeRecordTile(Icons.Kind.TROPHY, 0xFFF5B700, nf.format(bestDay), sp.tr("BEST DAY", "सर्वश्रेष्ठ दिन"), "", true));
        sRow2.addView(makeRecordTile(Icons.Kind.TREND, 0xFF2F80ED, nf.format(life), sp.tr("LIFETIME", "कुल कदम"), "", false));
        snapCard.addView(sRow1);
        snapCard.addView(sRow2);
        body.addView(snapCard);

        return outer;
    }

    private EditText addClearableProfileField(LinearLayout parent, String label, String val, String hint,
                                              int inputType, int fg, int muted, int bg, StrCb onChange) {
        TextView lbl = UIHelper.label(this, label, 11.5f, muted, Fonts.medium());
        lbl.setPadding(0, UIHelper.dp(this, 10), 0, UIHelper.dp(this, 5));
        parent.addView(lbl);

        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.HORIZONTAL);
        wrap.setGravity(Gravity.CENTER_VERTICAL);
        wrap.setBackground(UIHelper.roundRect(bg, UIHelper.dp(this, 12)));

        EditText et = new EditText(this);
        et.setText(val);
        et.setHint(hint);
        et.setTextColor(fg);
        et.setHintTextColor(Color.argb(120, Color.red(muted), Color.green(muted), Color.blue(muted)));
        et.setTextSize(14f);
        et.setTypeface(Fonts.regular());
        et.setSingleLine(true);
        et.setInputType(inputType);
        et.setBackground(null);
        et.setPadding(UIHelper.dp(this, 13), UIHelper.dp(this, 11), UIHelper.dp(this, 4), UIHelper.dp(this, 11));
        wrap.addView(et, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        final TextView clearBtn = UIHelper.label(this, "✕", 12.5f, muted, Fonts.bold());
        clearBtn.setGravity(Gravity.CENTER);
        clearBtn.setPadding(UIHelper.dp(this, 10), UIHelper.dp(this, 8), UIHelper.dp(this, 12), UIHelper.dp(this, 8));
        clearBtn.setVisibility(val != null && !val.isEmpty() ? View.VISIBLE : View.GONE);
        clearBtn.setOnClickListener(v -> {
            tapHaptic(v);
            et.setText("");
        });
        wrap.addView(clearBtn);

        addSimpleTextWatcher(et, s -> {
            clearBtn.setVisibility(s.isEmpty() ? View.GONE : View.VISIBLE);
            onChange.onPick(s);
        });
        parent.addView(wrap, UIHelper.llMatchWrap());
        return et;
    }

    private EditText makeProfileEdit(String val, String hint, int inputType, int fg, int muted, int bg) {
        EditText et = new EditText(this);
        et.setText(val);
        et.setHint(hint);
        et.setTextColor(fg);
        et.setHintTextColor(Color.argb(120, Color.red(muted), Color.green(muted), Color.blue(muted)));
        et.setTextSize(14f);
        et.setTypeface(Fonts.regular());
        et.setSingleLine(true);
        et.setInputType(inputType);
        et.setPadding(UIHelper.dp(this, 13), UIHelper.dp(this, 11), UIHelper.dp(this, 13), UIHelper.dp(this, 11));
        et.setBackground(UIHelper.roundRect(bg, UIHelper.dp(this, 12)));
        return et;
    }

    private LinearLayout makeProfileStatChip(String value, String label, int bg, int fg, int muted, boolean rightGap) {
        LinearLayout chip = new LinearLayout(this);
        chip.setOrientation(LinearLayout.VERTICAL);
        chip.setGravity(Gravity.CENTER);
        chip.setPadding(UIHelper.dp(this, 6), UIHelper.dp(this, 9), UIHelper.dp(this, 6), UIHelper.dp(this, 9));
        chip.setBackground(UIHelper.roundRect(bg, UIHelper.dp(this, 12)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        if (rightGap) lp.rightMargin = UIHelper.dp(this, 7);
        chip.setLayoutParams(lp);
        TextView vt = UIHelper.label(this, value, 13.5f, fg, Fonts.bold());
        vt.setSingleLine(true);
        TextView lt = UIHelper.label(this, label, 9.5f, muted, Fonts.medium());
        lt.setLetterSpacing(0.06f);
        chip.addView(vt);
        chip.addView(lt);
        return chip;
    }

    private FrameLayout buildProfileAvatarView(int sizePx, int accent, int onAccent) {
        return buildProfileAvatarView(sizePx, accent, onAccent, false);
    }

    private FrameLayout buildProfileAvatarView(int sizePx, int accent, int onAccent, boolean useDraft) {
        FrameLayout wrap = new FrameLayout(this);
        wrap.setBackground(UIHelper.circle(accent, 0, 0));
        boolean showDp = useDraft ? draftHasDp : sp.hasProfileDp();
        File dpFile = (useDraft && draftDpDirty)
                ? new File(getFilesDir(), "profile_dp_draft.jpg")
                : new File(getFilesDir(), "profile_dp.jpg");
        if (showDp && dpFile.exists()) {
            Bitmap bmp = BitmapFactory.decodeFile(dpFile.getAbsolutePath());
            if (bmp != null) {
                ImageView iv = new ImageView(this);
                iv.setImageBitmap(createCircularBitmap(bmp));
                iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                wrap.addView(iv, new FrameLayout.LayoutParams(sizePx, sizePx, Gravity.CENTER));
                return wrap;
            }
        }
        String name = useDraft ? draftName : sp.getProfileName();
        if (!name.isEmpty()) {
            String[] parts = name.trim().split("\\s+");
            String initials = parts[0].substring(0, 1).toUpperCase(Locale.US);
            if (parts.length > 1 && !parts[1].isEmpty()) initials += parts[1].substring(0, 1).toUpperCase(Locale.US);
            TextView tv = UIHelper.label(this, initials, sizePx / getResources().getDisplayMetrics().density * 0.36f, onAccent, Fonts.bold());
            tv.setGravity(Gravity.CENTER);
            wrap.addView(tv, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER));
        } else {
            View ico = new View(this);
            int isz = Math.round(sizePx * 0.50f);
            ico.setBackground(Icons.of(Icons.Kind.USER, onAccent, isz));
            wrap.addView(ico, new FrameLayout.LayoutParams(isz, isz, Gravity.CENTER));
        }
        return wrap;
    }

    private GradientDrawable buildProfileBannerDrawable(String style, int accent) {
        int[] colors;
        if ("midnight".equals(style)) {
            colors = new int[]{0xFF0A1633, 0xFF1D4ED8, 0xFF050C1B};
        } else if ("sunset".equals(style)) {
            colors = new int[]{0xFF7C2D12, 0xFFEA580C, 0xFFBE185D};
        } else if ("aurora".equals(style)) {
            colors = new int[]{0xFF064E3B, 0xFF0D9488, 0xFF4F46E5};
        } else if ("obsidian".equals(style)) {
            colors = new int[]{0xFF18181B, 0xFF27272A, 0xFF09090B};
        } else {
            int dark = Color.rgb(Color.red(accent) / 4, Color.green(accent) / 4, Color.blue(accent) / 4);
            colors = new int[]{accent, dark, 0xFF0A0A0C};
        }
        GradientDrawable gd = new GradientDrawable(GradientDrawable.Orientation.TL_BR, colors);
        return gd;
    }

    private void pickImageFromGallery(int reqCode) {
        try {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("image/*");
            startActivityForResult(intent, reqCode);
        } catch (Exception e) {
            try {
                Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
                intent.setType("image/*");
                startActivityForResult(intent, reqCode);
            } catch (Exception ignored) {}
        }
    }

    private boolean savePickedImage(Uri uri, String fileName, int maxDim, boolean squareCrop) {
        try (InputStream is = getContentResolver().openInputStream(uri)) {
            if (is == null) return false;
            Bitmap orig = BitmapFactory.decodeStream(is);
            if (orig == null) return false;
            Bitmap processed = orig;
            if (squareCrop) {
                int side = Math.min(orig.getWidth(), orig.getHeight());
                int x = (orig.getWidth() - side) / 2;
                int y = (orig.getHeight() - side) / 2;
                processed = Bitmap.createBitmap(orig, x, y, side, side);
            }
            int w = processed.getWidth();
            int h = processed.getHeight();
            if (w > maxDim || h > maxDim) {
                float scale = maxDim / (float) Math.max(w, h);
                processed = Bitmap.createScaledBitmap(processed,
                        Math.max(1, Math.round(w * scale)),
                        Math.max(1, Math.round(h * scale)), true);
            }
            File outFile = new File(getFilesDir(), fileName);
            try (FileOutputStream fos = new FileOutputStream(outFile)) {
                processed.compress(Bitmap.CompressFormat.JPEG, 90, fos);
                fos.flush();
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private Bitmap createCircularBitmap(Bitmap src) {
        int size = Math.min(src.getWidth(), src.getHeight());
        Bitmap out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        c.drawCircle(size / 2f, size / 2f, size / 2f, p);
        p.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_IN));
        int x = (src.getWidth() - size) / 2;
        int y = (src.getHeight() - size) / 2;
        c.drawBitmap(src, new Rect(x, y, x + size, y + size), new Rect(0, 0, size, size), p);
        return out;
    }

    private int parseSafeInt(String s, int fallback) {
        try {
            if (s == null || s.trim().isEmpty()) return fallback;
            return Integer.parseInt(s.trim());
        } catch (Exception e) {
            return fallback;
        }
    }

    private LinearLayout makeSettingsCard(int bg) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(UIHelper.dp(this, 18), UIHelper.dp(this, 18), UIHelper.dp(this, 18), UIHelper.dp(this, 18));
        c.setBackground(UIHelper.roundRect(bg, UIHelper.dp(this, 22)));
        c.setLayoutParams(UIHelper.llMatchWrap());
        return c;
    }

    private TextView makeSmallCaps(String text, int color) {
        TextView tv = UIHelper.label(this, text, 11.5f, color, Fonts.regular());
        tv.setLetterSpacing(0.08f);
        return tv;
    }

    private TextView makeSmallCapsTop(String text, int color, int topDp) {
        TextView tv = makeSmallCaps(text, color);
        tv.setPadding(0, UIHelper.dp(this, topDp), 0, 0);
        return tv;
    }

    private interface StrCb { void onPick(String value); }

    private LinearLayout makePillGroup(String[] labels, String[] values, String active,
                                       int accent, int onAccent, int offBg, int muted, StrCb cb) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, UIHelper.dp(this, 10), 0, 0);
        boolean compact = labels.length >= 5;
        float textSp = compact ? 10.5f : 12f;
        int padH = UIHelper.dp(this, compact ? 4 : 8);
        int gap = UIHelper.dp(this, compact ? 5 : 8);
        final TextView[] pills = new TextView[labels.length];
        for (int i = 0; i < labels.length; i++) {
            final int idx = i;
            final String v = values[i];
            boolean on = v.equalsIgnoreCase(active);
            TextView btn = UIHelper.label(this, labels[i], textSp, on ? onAccent : muted, on ? Fonts.bold() : Fonts.medium());
            btn.setGravity(Gravity.CENTER);
            btn.setSingleLine(true);
            btn.setEllipsize(android.text.TextUtils.TruncateAt.END);
            btn.setLetterSpacing(compact ? 0.02f : 0.06f);
            btn.setPadding(padH, UIHelper.dp(this, 12), padH, UIHelper.dp(this, 12));
            btn.setBackground(UIHelper.roundRect(on ? accent : offBg, UIHelper.dp(this, 12)));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (i < labels.length - 1) lp.rightMargin = gap;
            btn.setLayoutParams(lp);
            pills[i] = btn;
            attachPressAnim(btn);
            btn.setOnClickListener(view -> {
                tapHaptic(view);
                for (int j = 0; j < pills.length; j++) {
                    boolean sel = j == idx;
                    pills[j].setBackground(UIHelper.roundRect(sel ? accent : offBg, UIHelper.dp(this, 12)));
                    pills[j].setTextColor(sel ? onAccent : muted);
                    pills[j].setTypeface(sel ? Fonts.bold() : Fonts.medium());
                }
                cb.onPick(v);
            });
            row.addView(btn);
        }
        return row;
    }

    private LinearLayout makeSwitchRow(String title, String desc, boolean checked,
                                       int accent, int offBg, int fg, int muted,
                                       UIHelper.PillSwitch.OnToggle cb) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, 0, 0, UIHelper.dp(this, 8));

        LinearLayout textCol = new LinearLayout(this);
        textCol.setOrientation(LinearLayout.VERTICAL);
        textCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        textCol.setPadding(0, 0, UIHelper.dp(this, 14), 0);
        TextView t = UIHelper.label(this, title, 13f, fg, Fonts.regular());
        t.setLetterSpacing(0.05f);
        textCol.addView(t);
        TextView d = UIHelper.label(this, desc, 12f, muted, Fonts.regular());
        d.setPadding(0, UIHelper.dp(this, 3), 0, 0);
        textCol.addView(d);

        UIHelper.PillSwitch sw = new UIHelper.PillSwitch(this);
        sw.configure(checked, accent, offBg, c -> { tapHaptic(sw); cb.onChange(c); });
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(UIHelper.dp(this, 56), UIHelper.dp(this, 32));
        row.addView(textCol);
        row.addView(sw, slp);
        return row;
    }

    private TextView makeOutlineBtn(String text, int fg, int strokeBg, boolean rightGap, Runnable onClick) {
        TextView btn = UIHelper.label(this, text, 12.5f, fg, Fonts.medium());
        btn.setGravity(Gravity.CENTER);
        btn.setLetterSpacing(0.08f);
        btn.setPadding(UIHelper.dp(this, 10), UIHelper.dp(this, 13), UIHelper.dp(this, 10), UIHelper.dp(this, 13));
        btn.setBackground(UIHelper.roundRectStroke(Color.TRANSPARENT, UIHelper.dp(this, 12), strokeBg, UIHelper.dp(this, 1)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        if (rightGap) lp.rightMargin = UIHelper.dp(this, 10);
        btn.setLayoutParams(lp);
        attachPressAnim(btn);
        btn.setOnClickListener(v -> { tapHaptic(v); onClick.run(); });
        return btn;
    }

    private void addDiagItem(LinearLayout parent, String oem, String steps, int fg, int muted) {
        TextView t = UIHelper.label(this, oem, 13.5f, fg, Fonts.medium());
        t.setPadding(0, UIHelper.dp(this, 8), 0, UIHelper.dp(this, 2));
        parent.addView(t);
        parent.addView(UIHelper.label(this, steps, 12f, muted, Fonts.regular()));
    }

    private void hideKeyboard(View v) {
        try {
            android.view.inputmethod.InputMethodManager imm =
                    (android.view.inputmethod.InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null && v != null) imm.hideSoftInputFromWindow(v.getWindowToken(), 0);
        } catch (Exception ignored) {}
    }

    private View buildGoalView() {
        boolean dark = isDarkTheme();
        int bg = bgColor();
        int fg = textPrimary();
        int muted = textMuted();
        int btnBg = dark ? 0xFFFFFFFF : 0xFF000000;
        int btnFg = dark ? 0xFF000000 : 0xFFFFFFFF;

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(bg);
        root.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout center = new LinearLayout(this);
        center.setOrientation(LinearLayout.VERTICAL);
        center.setGravity(Gravity.CENTER);
        center.setPadding(UIHelper.dp(this, 24), UIHelper.dp(this, 24), UIHelper.dp(this, 24), UIHelper.dp(this, 24));
        center.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        TextView label = UIHelper.label(this, sp.tr("Daily Goal", "दैनिक लक्ष्य"), 19f, muted, Fonts.regular());
        label.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        llp.bottomMargin = UIHelper.dp(this, 16);
        center.addView(label, llp);

        EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(6)});
        input.setText(String.valueOf(sp.getGoal()));
        input.setSelection(input.getText().length());
        input.setTextSize(62f);
        input.setTextColor(fg);
        input.setHintTextColor(muted);
        input.setTypeface(Fonts.usesBoldWeight() ? Fonts.medium() : Fonts.regular());
        input.setFontFeatureSettings("tnum");
        input.setGravity(Gravity.CENTER);
        input.setSingleLine(true);
        input.setBackgroundColor(Color.TRANSPARENT);
        input.setIncludeFontPadding(false);
        input.setPadding(UIHelper.dp(this, 12), UIHelper.dp(this, 8), UIHelper.dp(this, 12), UIHelper.dp(this, 8));
        input.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
        center.addView(input, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(center);

        TextView saveBtn = UIHelper.label(this, sp.tr("Update goal", "लक्ष्य अपडेट करें"), 16f, btnFg, Fonts.medium());
        saveBtn.setGravity(Gravity.CENTER);
        saveBtn.setBackground(UIHelper.roundRect(btnBg, UIHelper.dp(this, 18)));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, UIHelper.dp(this, 58));
        blp.setMargins(UIHelper.dp(this, 20), UIHelper.dp(this, 8), UIHelper.dp(this, 20), UIHelper.dp(this, 22));
        Runnable doSave = () -> {
            hideKeyboard(input);
            try {
                String raw = input.getText().toString().trim();
                if (!raw.isEmpty()) {
                    int g = Integer.parseInt(raw);
                    sp.setGoal(g);
                    syncWidgetsAndNotif();
                }
            } catch (Exception ignored) {}
            renderTab(goalReturnTab, false);
        };
        saveBtn.setOnClickListener(v -> { tapHaptic(v); doSave.run(); });
        input.setOnEditorActionListener((tv, actionId, event) -> {
            if (actionId == android.view.inputmethod.EditorInfo.IME_ACTION_DONE) {
                doSave.run();
                return true;
            }
            return false;
        });
        root.addView(saveBtn, blp);

        return root;
    }

    private void showGoalDialog() {
        if (activeTab != TAB_GOAL) {
            goalReturnTab = activeTab;
        }
        renderTab(TAB_GOAL, false);
    }

    private void showQuickActionsDialog() {
        String simLbl = simRunning ? "Stop Walk Simulator" : "Start Walk Simulator";
        String[] options = new String[]{
                "+10 Steps",
                "+100 Steps",
                "+500 Steps",
                "+1,000 Steps",
                "Complete Goal (Fill Screen!)",
                simLbl,
                "Set Daily Goal…",
                "Reset Today to 0"
        };
        int accent = accentColor();
        int fg = textPrimary();
        int divCol = dialogBorderColor();

        LinearLayout panel = makeDialogPanel();

        TextView title = UIHelper.label(this, "Quick Actions", 19f, fg, Fonts.bold());
        title.setPadding(UIHelper.dp(this, 4), 0, UIHelper.dp(this, 4), UIHelper.dp(this, 10));
        panel.addView(title);

        AlertDialog dialog = createRoundedDialog(panel);
        for (int i = 0; i < options.length; i++) {
            final int which = i;
            if (i > 0) {
                View sep = new View(this);
                sep.setBackgroundColor(divCol);
                panel.addView(sep, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, UIHelper.dp(this, 1)));
            }
            int color = (i == 4) ? accent : (i == 7 ? 0xFFEF4444 : fg);
            TextView row = UIHelper.label(this, options[i], 15.5f, color, i == 4 ? Fonts.medium() : Fonts.regular());
            row.setPadding(UIHelper.dp(this, 6), UIHelper.dp(this, 13), UIHelper.dp(this, 6), UIHelper.dp(this, 13));
            row.setOnClickListener(v -> {
                tapHaptic(v);
                dialog.dismiss();
                if (which == 0) onNewSteps(10, false, "Walk");
                else if (which == 1) onNewSteps(100, false, "Walk");
                else if (which == 2) onNewSteps(500, false, "Walk");
                else if (which == 3) onNewSteps(1000, false, "Walk");
                else if (which == 4) {
                    int need = Math.max(10, sp.getGoal() - sp.getStepsForDay(StridePrefs.todayKey()));
                    onNewSteps(need, false, "Goal walk");
                } else if (which == 5) {
                    toggleSimulator();
                } else if (which == 6) {
                    showGoalDialog();
                } else if (which == 7) {
                    confirmResetToday();
                }
            });
            panel.addView(row);
        }
        dialog.show();
    }

    private void showEditDayDialog(String dateKey) {
        int fg = textPrimary();
        int muted = textMuted();
        int pillBg = pillBgColor();
        int accent = accentColor();
        int onAccent = onAccentColor();

        LinearLayout panel = makeDialogPanel();
        TextView title = UIHelper.label(this, sp.tr("Edit ", "बदलें ") + StridePrefs.prettyDateWithYear(dateKey), 19f, fg, Fonts.bold());
        panel.addView(title);

        EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setText(String.valueOf(sp.getStepsForDay(dateKey)));
        input.setSelection(input.getText().length());
        input.setTextColor(fg);
        input.setHintTextColor(muted);
        input.setTextSize(22f);
        input.setTypeface(Fonts.bold());
        input.setSingleLine(true);
        input.setPadding(UIHelper.dp(this, 16), UIHelper.dp(this, 14), UIHelper.dp(this, 16), UIHelper.dp(this, 14));
        input.setBackground(UIHelper.roundRect(pillBg, UIHelper.dp(this, 14)));
        panel.addView(input, UIHelper.llMatchWrapMargin(this, 0, 14, 0, 18));

        AlertDialog dialog = createRoundedDialog(panel);
        LinearLayout btns = new LinearLayout(this);
        btns.setOrientation(LinearLayout.HORIZONTAL);

        TextView cancelBtn = UIHelper.label(this, sp.tr("Cancel", "रद्द करें"), 13.5f, fg, Fonts.medium());
        cancelBtn.setGravity(Gravity.CENTER);
        cancelBtn.setPadding(UIHelper.dp(this, 12), UIHelper.dp(this, 13), UIHelper.dp(this, 12), UIHelper.dp(this, 13));
        cancelBtn.setBackground(UIHelper.roundRect(pillBg, UIHelper.dp(this, 14)));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        clp.rightMargin = UIHelper.dp(this, 10);
        cancelBtn.setOnClickListener(v -> { tapHaptic(v); hideKeyboard(input); dialog.dismiss(); });
        btns.addView(cancelBtn, clp);

        TextView saveBtn = UIHelper.label(this, sp.tr("Save", "सेव"), 13.5f, onAccent, Fonts.bold());
        saveBtn.setGravity(Gravity.CENTER);
        saveBtn.setPadding(UIHelper.dp(this, 12), UIHelper.dp(this, 13), UIHelper.dp(this, 12), UIHelper.dp(this, 13));
        saveBtn.setBackground(UIHelper.roundRect(accent, UIHelper.dp(this, 14)));
        saveBtn.setOnClickListener(v -> {
            tapHaptic(v);
            hideKeyboard(input);
            try {
                sp.setStepsForDay(dateKey, Integer.parseInt(input.getText().toString().trim()));
                syncWidgetsAndNotif();
                refreshCurrentView();
            } catch (Exception ignored) {}
            dialog.dismiss();
        });
        btns.addView(saveBtn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        panel.addView(btns);
        dialog.show();
    }

    private void showLanguageDialog() {
        String[] labels = {
                "System default",
                "English",
                "हिन्दी (Hindi)",
                "Español (Spanish)",
                "Français (French)",
                "Deutsch (German)",
                "Português (Portuguese)",
                "العربية (Arabic)",
                "Русский (Russian)",
                "中文 (Chinese)",
                "বাংলা (Bengali)",
                "اردو (Urdu)",
                "Bahasa Indonesia",
                "日本語 (Japanese)",
                "한국어 (Korean)",
                "Türkçe (Turkish)",
                "Italiano (Italian)"
        };
        String[] codes = {"system", "en", "hi", "es", "fr", "de", "pt", "ar", "ru",
                "zh", "bn", "ur", "id", "ja", "ko", "tr", "it"};
        String cur = sp.getLanguage();
        int selIdx = 0;
        for (int i = 0; i < codes.length; i++) {
            if (codes[i].equals(cur)) { selIdx = i; break; }
        }
        showThemedListDialog(sp.tr("Language", "भाषा"), labels, selIdx, w -> {
            sp.setLanguage(codes[w]);
            renderTab(TAB_SET_APPEARANCE, false);
        });
    }

    private void showBadgesDialog() {
        int life = sp.getLifetimeSteps();
        int bestDay = Integer.parseInt(sp.getBestDayAndDate()[0]);
        int bestStreak = sp.getBestStreak();
        double km = sp.calcMeters(life) / 1000.0;
        String[] items = {
                (life >= 100 ? "✓ " : "○ ") + "First Steps (100+ total)",
                (bestDay >= 2500 ? "✓ " : "○ ") + "Warm-Up (2.5K day)",
                (bestDay >= 5000 ? "✓ " : "○ ") + "5K Challenge",
                (bestDay >= 10000 ? "✓ " : "○ ") + "10K Classic Club",
                (bestDay >= 15000 ? "✓ " : "○ ") + "15K Endurance Hero",
                (bestDay >= 20000 ? "✓ " : "○ ") + "20K Legend",
                (bestStreak >= 3 ? "✓ " : "○ ") + "3-Day Streak",
                (bestStreak >= 7 ? "✓ " : "○ ") + "7-Day Warrior",
                (bestStreak >= 30 ? "✓ " : "○ ") + "30-Day Master",
                (km >= 42.2 ? "✓ " : "○ ") + "Marathon Distance (42.2 km)",
                (life >= 100000 ? "✓ " : "○ ") + "100K Lifetime Club",
                (life >= 1000000 ? "✓ " : "○ ") + "1M Steps Club"
        };
        showThemedListDialog("Achievement Badges", items, null);
    }

    private void showPrivacyDialog() {
        showThemedMessageDialog(
                "Privacy & Health Connect",
                "• No account, no ads, zero INTERNET permission.\n"
                        + "• Zero GPS or location access required.\n"
                        + "• All steps stay in local SQLite (strivo.db).\n"
                        + "• Health Connect only reads/writes steps & calories when you enable it.",
                "GOT IT");
    }

    private void showWhatsNewDialog() {
        int fg = textPrimary();
        int muted = textMuted();
        int accent = accentColor();
        int onAccent = onAccentColor();
        int pillBg = pillBgColor();
        int innerBg = innerCardColor();

        LinearLayout panel = makeDialogPanel();
        TextView title = UIHelper.label(this, sp.tr("What's new", "नए बदलाव"), 20f, fg, Fonts.bold());
        title.setPadding(UIHelper.dp(this, 2), 0, UIHelper.dp(this, 2), UIHelper.dp(this, 10));
        panel.addView(title);

        final int maxH = Math.round(getResources().getDisplayMetrics().heightPixels * 0.56f);
        ScrollView sv = new ScrollView(this) {
            @Override
            protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
                super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(maxH, MeasureSpec.AT_MOST));
            }
        };
        sv.setVerticalScrollBarEnabled(true);
        sv.setScrollbarFadingEnabled(false);

        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);

        String[][] releases = {
                {
                        "v1.0.2", "Latest",
                        "• Official package ID changed permanently to com.strivo.stepcounter (strivo.db, strivo_prefs & channels).\n"
                                + "• Export JSON backup from the old app before uninstalling, then import it in Strivo."
                },
                {
                        "v1.0.1", "Release",
                        "• Full Strivo rebrand across launcher, widgets, notifications, backups & all 16 languages.\n"
                                + "• Includes full Edit Profile draft mode, selection highlights, Remove DP/Banner & clear buttons."
                },
                {
                        "v1.0.0", "Release",
                        "• Welcome to Strivo — clean, offline step counter for Android.\n"
                                + "• Improved Edit Profile: draft mode, instant selection highlights & Remove DP/Banner.\n"
                                + "• 3 home screen styles, 3 themes & 12 borderless app icons with hex matching.\n"
                                + "• 18 offline fonts & full-UI support across 16 languages.\n"
                                + "• 1-year calendar heatmap, 7-day history, strict hourly stats & 5 home widgets.\n"
                                + "• Smooth page transitions, Live Alerts support & AMOLED dialogs.\n"
                                + "• Zero internet permission, zero ads, and Buy Me A Chai support in About."
                }
        };

        for (int i = 0; i < releases.length; i++) {
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(UIHelper.dp(this, 14), UIHelper.dp(this, 12), UIHelper.dp(this, 14), UIHelper.dp(this, 12));
            card.setBackground(UIHelper.roundRectStroke(innerBg, UIHelper.dp(this, 16), dialogBorderColor(), UIHelper.dp(this, 1)));
            if (i < releases.length - 1) {
                card.setLayoutParams(UIHelper.llMatchWrapMargin(this, 0, 0, 0, 10));
            }
            LinearLayout hdr = new LinearLayout(this);
            hdr.setOrientation(LinearLayout.HORIZONTAL);
            hdr.setGravity(Gravity.CENTER_VERTICAL);
            TextView ver = UIHelper.label(this, releases[i][0], 15f, i == 0 ? accent : fg, Fonts.bold());
            hdr.addView(ver);
            TextView badge = UIHelper.label(this, releases[i][1], 10.5f, i == 0 ? onAccent : muted, Fonts.bold());
            badge.setPadding(UIHelper.dp(this, 8), UIHelper.dp(this, 3), UIHelper.dp(this, 8), UIHelper.dp(this, 3));
            badge.setBackground(UIHelper.roundRect(i == 0 ? accent : pillBg, UIHelper.dp(this, 8)));
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            blp.leftMargin = UIHelper.dp(this, 8);
            hdr.addView(badge, blp);
            card.addView(hdr);

            TextView notes = UIHelper.label(this, releases[i][2], 12.5f, muted, Fonts.regular());
            notes.setLineSpacing(UIHelper.dp(this, 3), 1f);
            notes.setPadding(0, UIHelper.dp(this, 8), 0, 0);
            card.addView(notes);
            list.addView(card);
        }
        sv.addView(list);
        panel.addView(sv, UIHelper.llMatchWrapMargin(this, 0, 0, 0, 14));

        AlertDialog dialog = createRoundedDialog(panel);
        LinearLayout btns = new LinearLayout(this);
        btns.setOrientation(LinearLayout.HORIZONTAL);
        TextView relBtn = UIHelper.label(this, sp.tr("OPEN RELEASES", "रिलीज़ खोलें"), 12.5f, fg, Fonts.bold());
        relBtn.setGravity(Gravity.CENTER);
        relBtn.setPadding(UIHelper.dp(this, 10), UIHelper.dp(this, 12), UIHelper.dp(this, 10), UIHelper.dp(this, 12));
        relBtn.setBackground(UIHelper.roundRect(pillBg, UIHelper.dp(this, 12)));
        relBtn.setOnClickListener(v -> { tapHaptic(v); dialog.dismiss(); openUrl(REPO_URL + "/releases"); });
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        rlp.rightMargin = UIHelper.dp(this, 8);
        btns.addView(relBtn, rlp);

        TextView closeBtn = UIHelper.label(this, sp.tr("Close", "बंद करें"), 12.5f, onAccent, Fonts.bold());
        closeBtn.setGravity(Gravity.CENTER);
        closeBtn.setPadding(UIHelper.dp(this, 10), UIHelper.dp(this, 12), UIHelper.dp(this, 10), UIHelper.dp(this, 12));
        closeBtn.setBackground(UIHelper.roundRect(accent, UIHelper.dp(this, 12)));
        closeBtn.setOnClickListener(v -> { tapHaptic(v); dialog.dismiss(); });
        btns.addView(closeBtn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        panel.addView(btns);
        dialog.show();
    }

    private void toggleSimulator() {
        simRunning = !simRunning;
        if (simRunning) {
            mainHandler.post(simRunnable);
        } else {
            mainHandler.removeCallbacks(simRunnable);
        }
    }

    private void onNewSteps(int delta, boolean isRun, String label) {
        boolean goalJustMet = sp.addSteps(StridePrefs.todayKey(), delta, isRun, label);
        syncWidgetsAndNotif();
        if (goalJustMet) {
            goalHaptic();
            if (sp.settings().optBoolean("notifGoal", true)) {
                NotificationHelper.showGoalAlert(this, sp.getGoal());
            }
        }
        if (sp.settings().optBoolean("hcSyncSteps", false) && HealthConnectHelper.hasStepPermissions(this)) {
            int today = sp.getStepsForDay(StridePrefs.todayKey());
            HealthConnectHelper.syncToday(this, StridePrefs.todayKey(), today,
                    sp.calcCalories(today), sp.settings().optBoolean("hcSyncCalories", false),
                    (ok, msg, v) -> {});
        }
        refreshCurrentView();
    }

    private void syncWidgetsAndNotif() {
        int today = sp.getStepsForDay(StridePrefs.todayKey());
        int goal = sp.getGoal();
        String dist = sp.formatDistance(today);
        int cal = sp.calcCalories(today);
        int dur = sp.calcActiveMinutes(today);
        sysPrefs.edit().putString(StrideWidgetProvider.KEY_WIDGET_ACCENT, sp.getAccentHex()).apply();
        StrideWidgetProvider.updateAllWidgets(this, today, goal, dist, cal, dur);
        if (sp.settings().optBoolean("notifOngoing", false) || StepCounterService.isRunning) {
            NotificationHelper.updateOngoing(this, today, goal, "detailed", dist, cal);
        } else {
            NotificationHelper.cancelOngoing(this);
        }
    }

    private void maybeRunDailyAutoBackup() {
        if (!sp.settings().optBoolean("autoBackup", false)) return;
        String dirUriStr = sp.settings().optString("backupDirUri", "");
        if (dirUriStr.isEmpty()) return;
        String today = StridePrefs.todayKey();
        if (today.equals(sp.settings().optString("lastAutoBackupDate", ""))) return;

        final String payload = sp.exportJson();
        final Uri treeUri = Uri.parse(dirUriStr);
        final String fileName = "strivo-backup-" + today + ".json";
        new Thread(() -> {
            try {
                Uri parentDoc = DocumentsContract.buildDocumentUriUsingTree(
                        treeUri, DocumentsContract.getTreeDocumentId(treeUri));
                Uri docUri = DocumentsContract.createDocument(
                        getContentResolver(), parentDoc, "application/json", fileName);
                if (docUri != null) {
                    try (OutputStream os = getContentResolver().openOutputStream(docUri)) {
                        if (os != null) {
                            os.write(payload.getBytes("UTF-8"));
                            os.flush();
                        }
                    }
                    runOnUiThread(() -> {
                        try {
                            sp.settings().put("lastAutoBackupDate", today);
                            sp.save();
                        } catch (Exception ignored) {}
                    });
                }
            } catch (Exception ignored) {
                // Keep app silent if user revoked SAF folder permission
            }
        }).start();
    }

    private void pinWidget(Class<?> cls) {
        if (Build.VERSION.SDK_INT >= 26) {
            AppWidgetManager awm = getSystemService(AppWidgetManager.class);
            if (awm != null && awm.isRequestPinAppWidgetSupported()) {
                awm.requestPinAppWidget(new ComponentName(this, cls), null, null);
                return;
            }
        }
        showThemedMessageDialog(sp.tr("Add Widget", "विजेट जोड़ें"),
                sp.tr("Long-press your home screen, tap Widgets, then select any Strivo widget.",
                        "अपनी होम स्क्रीन को दबाए रखें, Widgets पर टैप करें और Strivo विजेट चुनें।"),
                "GOT IT");
    }

    private void tapHaptic(View v) {
        String level = sp.getHapticLevel();
        if ("off".equals(level)) return;
        int ms = "light".equals(level) ? 14 : "strong".equals(level) ? 42 : 24;
        int amp = "light".equals(level) ? 75 : "strong".equals(level) ? 255 : 155;
        try {
            Vibrator vib = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            if (vib != null && vib.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= 26) {
                    vib.vibrate(VibrationEffect.createOneShot(ms, amp));
                } else {
                    vib.vibrate(ms);
                }
                return;
            }
        } catch (Exception ignored) {}
        if (v != null) {
            int flag = "light".equals(level) ? HapticFeedbackConstants.CLOCK_TICK
                    : "strong".equals(level) ? HapticFeedbackConstants.LONG_PRESS
                    : HapticFeedbackConstants.KEYBOARD_TAP;
            v.performHapticFeedback(flag);
        }
    }

    private void goalHaptic() {
        if (!sp.isGoalHapticEnabled()) return;
        try {
            Vibrator vib = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            if (vib != null && vib.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= 26) {
                    long[] timings = {0, 55, 65, 95};
                    int[] amps = {0, 200, 0, 255};
                    vib.vibrate(VibrationEffect.createWaveform(timings, amps, -1));
                } else {
                    vib.vibrate(new long[]{0, 55, 65, 95}, -1);
                }
                return;
            }
        } catch (Exception ignored) {}
        if (windowRoot != null) windowRoot.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
    }

    private boolean hasActivityPerm() {
        if (Build.VERSION.SDK_INT >= 29) {
            return checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED;
        }
        return true;
    }

    private void ensureTrackingActive() {
        if (sensorManager == null) return;
        sysPrefs.edit().putBoolean(KEY_TRACKING_ENABLED, true).apply();
        if (sp.settings().optBoolean("bgService", true) && hasActivityPerm()) {
            StepCounterService.start(this);
            if (isFgSensorRegistered) {
                sensorManager.unregisterListener(this);
                isFgSensorRegistered = false;
            }
            return;
        }
        if (!isFgSensorRegistered) {
            if (stepCounterSensor != null && hasActivityPerm()) {
                isFgSensorRegistered = sensorManager.registerListener(this, stepCounterSensor, SensorManager.SENSOR_DELAY_UI);
            } else if (accelerometerSensor != null) {
                isFgSensorRegistered = sensorManager.registerListener(this, accelerometerSensor, SensorManager.SENSOR_DELAY_GAME);
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        enableHighRefreshRate();
        if (!receiverRegistered) {
            IntentFilter f = new IntentFilter(StepCounterService.ACTION_STEPS_UPDATED);
            if (Build.VERSION.SDK_INT >= 33) registerReceiver(bgReceiver, f, Context.RECEIVER_NOT_EXPORTED);
            else registerReceiver(bgReceiver, f);
            receiverRegistered = true;
        }
        sp.reload();
        Fonts.setStyle(sp.getFontStyle());
        if (hasActivityPerm()) ensureTrackingActive();
        if (waveView != null) waveView.setAnimating(activeTab == TAB_TODAY);
        refreshCurrentView();
        scheduleWidgetsAndNotif();
        maybeRunDailyAutoBackup();
    }

    @Override
    protected void onPause() {
        super.onPause();
        finishActiveTransition();
        if (receiverRegistered) {
            try { unregisterReceiver(bgReceiver); } catch (Exception ignored) {}
            receiverRegistered = false;
        }
        if (sensorManager != null && isFgSensorRegistered) {
            sensorManager.unregisterListener(this);
            isFgSensorRegistered = false;
        }
        if (waveView != null) waveView.setAnimating(false);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        mainHandler.removeCallbacks(simRunnable);
        mainHandler.removeCallbacks(widgetSyncRunnable);
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        if ("system".equals(sp.getThemeMode())) {
            renderTab(activeTab, false);
        } else {
            updateSystemBars();
        }
    }

    @SuppressWarnings("deprecation")
    @Override
    public void onBackPressed() {
        if (activeTab == TAB_GOAL) { hideKeyboard(windowRoot); renderTab(goalReturnTab, false); return; }
        if (activeTab == TAB_HISTORY) { renderTab(TAB_STATS, false); return; }
        if (activeTab == TAB_SET_FONTS) {
            hideKeyboard(windowRoot);
            renderTab(TAB_SET_APPEARANCE, false);
            return;
        }
        if (activeTab == TAB_SET_PROFILE && profileEditMode) {
            hideKeyboard(windowRoot);
            discardProfileDraft();
            renderTab(TAB_SET_PROFILE, false);
            return;
        }
        if (activeTab >= TAB_SET_APPEARANCE && activeTab <= TAB_SET_NOTIFS) {
            hideKeyboard(windowRoot);
            renderTab(TAB_SETTINGS, false);
            return;
        }
        if (activeTab == TAB_SETTINGS || activeTab == TAB_STATS) { renderTab(TAB_TODAY, false); return; }
        super.onBackPressed();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_ACTIVITY_REC) {
            ensureTrackingActive();
        } else if (requestCode == REQ_NOTIF) {
            scheduleWidgetsAndNotif();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        try {
            if (requestCode == REQ_PICK_DP) {
                if (savePickedImage(uri, "profile_dp_draft.jpg", 512, true)) {
                    draftHasDp = true;
                    draftDpDirty = true;
                    renderTab(TAB_SET_PROFILE, false);
                }
            } else if (requestCode == REQ_PICK_BANNER) {
                if (savePickedImage(uri, "profile_banner_draft.jpg", 1280, false)) {
                    draftHasBanner = true;
                    draftBannerDirty = true;
                    draftBannerStyle = "image";
                    renderTab(TAB_SET_PROFILE, false);
                }
            } else if (requestCode == REQ_EXPORT_JSON) {
                try (OutputStream os = getContentResolver().openOutputStream(uri)) {
                    if (os != null) os.write(sp.exportJson().getBytes("UTF-8"));
                }
            } else if (requestCode == REQ_EXPORT_CSV) {
                try (OutputStream os = getContentResolver().openOutputStream(uri)) {
                    if (os != null) os.write(sp.exportCsv().getBytes("UTF-8"));
                }
            } else if (requestCode == REQ_IMPORT_JSON) {
                StringBuilder sb = new StringBuilder();
                try (InputStream is = getContentResolver().openInputStream(uri);
                     BufferedReader br = new BufferedReader(new InputStreamReader(is, "UTF-8"))) {
                    String line;
                    while ((line = br.readLine()) != null) sb.append(line).append('\n');
                }
                boolean ok = sp.importJson(sb.toString());
                if (!ok) Toast.makeText(this, "Invalid backup file", Toast.LENGTH_SHORT).show();
                scheduleWidgetsAndNotif();
                renderTab(activeTab, false);
            } else if (requestCode == REQ_PICK_DIR) {
                try {
                    getContentResolver().takePersistableUriPermission(uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
                } catch (Exception ignored) {}
                String name = uri.getLastPathSegment();
                if (name != null && name.contains(":")) name = name.substring(name.indexOf(':') + 1);
                sp.settings().put("backupDirUri", uri.toString());
                sp.settings().put("backupDirName", name != null && !name.isEmpty() ? name : "Selected folder");
                sp.save();
                renderTab(TAB_SETTINGS, false);
            }
        } catch (Exception e) {
            Toast.makeText(this, "File error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (StepCounterService.isRunning || event == null || event.sensor == null) return;
        long now = System.currentTimeMillis();
        if (event.sensor.getType() == Sensor.TYPE_STEP_COUNTER) {
            long totalSinceBoot = (long) event.values[0];
            long delta = StepCounterService.consumeHardwareDelta(sysPrefs, totalSinceBoot, now);
            if (delta <= 0) return;
            boolean isRun = false;
            if (lastStepEventMs > 0) {
                long dt = Math.max(1L, now - lastStepEventMs);
                double spm = (delta * 60000.0) / dt;
                isRun = spm >= 142.0 && spm < 235.0;
            }
            lastStepEventMs = now;
            int adjusted = StepCounterService.applyCalibration(sysPrefs, sp, (int) delta);
            if (adjusted > 0) {
                onNewSteps(adjusted, isRun, isRun ? "Run" : "Walk");
            }
        } else if (event.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
            float x = event.values[0], y = event.values[1], z = event.values[2];
            float mag = (float) Math.sqrt(x * x + y * y + z * z);
            accelGravity = accelGravity * 0.92f + mag * 0.08f;
            float linear = mag - accelGravity;
            accelDynamicSmooth = accelDynamicSmooth * 0.65f + linear * 0.35f;

            String filter = sp.settings().optString("vehicleFilter", "high");
            float th = "off".equals(filter) ? 1.15f : "low".equals(filter) ? 1.55f : "medium".equals(filter) ? 2.10f : 2.65f;
            float valley = th * 0.35f;

            if (!accelAbove && accelDynamicSmooth >= th) {
                long dt = now - lastAccelStepTime;
                if (dt > 1400L) {
                    pendingConfirmSteps = 1;
                    lastAccelStepTime = now;
                    accelAbove = true;
                } else if (dt >= 300L) {
                    accelAbove = true;
                    boolean isRun = dt < 415L;
                    lastAccelStepTime = now;
                    if (pendingConfirmSteps < 3) {
                        pendingConfirmSteps++;
                        if (pendingConfirmSteps == 3) {
                            int adjusted = StepCounterService.applyCalibration(sysPrefs, sp, 3);
                            if (adjusted > 0) onNewSteps(adjusted, isRun, isRun ? "Run" : "Walk");
                        }
                    } else {
                        int adjusted = StepCounterService.applyCalibration(sysPrefs, sp, 1);
                        if (adjusted > 0) onNewSteps(adjusted, isRun, isRun ? "Run" : "Walk");
                    }
                }
            } else if (accelAbove && accelDynamicSmooth <= valley) {
                accelAbove = false;
            }
        }
    }

    @Override public void onAccuracyChanged(Sensor sensor, int accuracy) {}
}

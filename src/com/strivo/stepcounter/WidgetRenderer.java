package com.strivo.stepcounter;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import java.text.NumberFormat;
import java.util.Locale;

public class WidgetRenderer {

    private static boolean isDark(Context ctx, StridePrefs sp) {
        String mode = sp.getThemeMode();
        if ("light".equals(mode)) return false;
        if ("system".equals(mode)) {
            return (ctx.getResources().getConfiguration().uiMode
                    & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        }
        return true; // dark (AMOLED default)
    }

    // Returns {bg, fg, muted, border, track}
    private static int[] themePalette(Context ctx, StridePrefs sp) {
        boolean dark = isDark(ctx, sp);
        if (dark) {
            return new int[]{0xFF000000, 0xFFFFFFFF, 0xFF8A8A8E, 0xFF27272A, 0xFF242428};
        }
        return new int[]{0xFFFFFFFF, 0xFF09090B, 0xFF6B7280, 0xFFE4E4E7, 0xFFE4E4E7};
    }

    private static float computeScale(Context ctx, float wDp, float hDp) {
        float density = Math.max(2f, Math.min(3f, ctx.getResources().getDisplayMetrics().density));
        float maxSide = 900f;
        float sx = maxSide / Math.max(1f, wDp);
        float sy = maxSide / Math.max(1f, hDp);
        return Math.max(1.5f, Math.min(density, Math.min(sx, sy)));
    }

    /** Shrinks paint textSize until text fits within maxWidth (never below minPx). */
    private static void fitText(Paint paint, String text, float startPx, float minPx, float maxWidth) {
        float sz = startPx;
        paint.setTextSize(sz);
        if (maxWidth <= 0f || text == null || text.isEmpty()) return;
        float w = paint.measureText(text);
        if (w > maxWidth) {
            float scaled = sz * (maxWidth / w);
            paint.setTextSize(Math.max(minPx, scaled));
        }
    }

    /** Vertical baseline to center text vertically around centerY. */
    private static float centerBaseline(Paint paint, float centerY) {
        return centerY - (paint.ascent() + paint.descent()) / 2f;
    }

    private static String stepsUnit(int steps) {
        return steps == 1 ? " step" : " steps";
    }

    // 1. Stride 2x2 Fill Widget
    public static Bitmap renderSquare(Context ctx, int widthDp, int heightDp) {
        Fonts.init(ctx);
        Icons.init(ctx);
        StridePrefs sp = new StridePrefs(ctx);
        sp.reload();
        Fonts.setStyle(sp.getFontStyle());

        float wDp = Math.max(110f, Math.min(360f, widthDp > 0 ? widthDp : 164f));
        float hDp = Math.max(110f, Math.min(360f, heightDp > 0 ? heightDp : 164f));
        float s = computeScale(ctx, wDp, hDp);
        int w = Math.round(wDp * s);
        int h = Math.round(hDp * s);

        int[] pal = themePalette(ctx, sp);
        int bg = pal[0], fg = pal[1], muted = pal[2], border = pal[3];
        int accent = sp.getAccentColor();
        int onAccent = StridePrefs.isColorLight(accent) ? 0xFF000000 : 0xFFFFFFFF;
        int onAccentMuted = Color.argb(195, Color.red(onAccent), Color.green(onAccent), Color.blue(onAccent));

        int steps = sp.getStepsForDay(StridePrefs.todayKey());
        int goal = sp.getGoal();
        int rem = Math.max(0, goal - steps);
        float frac = goal > 0 ? Math.min(1f, steps / (float) goal) : 0f;
        boolean fullFill = frac >= 0.999f;

        float radius = 24f * s;
        float minBar = 4f * s;
        float fillH = fullFill ? h : (frac <= 0.008f ? minBar : Math.max(minBar, h * frac));
        float fillTopY = h - fillH;

        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);

        Path clip = new Path();
        RectF bounds = new RectF(0, 0, w, h);
        clip.addRoundRect(bounds, radius, radius, Path.Direction.CW);
        c.save();
        c.clipPath(clip);

        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(bg);
        c.drawRect(bounds, p);

        p.setColor(accent);
        c.drawRect(0, fillTopY, w, h, p);

        if (!fullFill) {
            c.save();
            c.clipRect(0, 0, w, fillTopY);
            drawSquareContent(c, w, h, s, sp, steps, goal, rem, fg, muted);
            c.restore();
        }

        c.save();
        c.clipRect(0, fillTopY, w, h);
        drawSquareContent(c, w, h, s, sp, steps, goal, rem, onAccent, onAccentMuted);
        c.restore();

        c.restore();

        if (!fullFill) {
            Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
            stroke.setStyle(Paint.Style.STROKE);
            stroke.setStrokeWidth(1.2f * s);
            stroke.setColor(border);
            float half = 0.6f * s;
            c.drawRoundRect(new RectF(half, half, w - half, h - half), radius, radius, stroke);
        }
        return bmp;
    }

    private static void drawSquareContent(Canvas c, int w, int h, float s, StridePrefs sp,
                                          int steps, int goal, int rem, int primary, int muted) {
        NumberFormat nf = NumberFormat.getIntegerInstance(Locale.getDefault());
        boolean iosBold = Fonts.usesBoldWeight();
        float pad = Math.min(w, h) * 0.10f;
        float topY = pad;
        float halfAvail = (w - pad * 2f - 10f * s) / 2f;

        Paint lbl = new Paint(Paint.ANTI_ALIAS_FLAG);
        lbl.setTypeface(Fonts.medium());
        lbl.setColor(muted);
        lbl.setTextSize(8.2f * s);
        lbl.setLetterSpacing(0.08f);

        Paint valL = new Paint(Paint.ANTI_ALIAS_FLAG);
        valL.setTypeface(iosBold ? Fonts.bold() : Fonts.regular());
        valL.setColor(primary);
        valL.setFontFeatureSettings("tnum");
        valL.setTextAlign(Paint.Align.LEFT);
        String goalStr = nf.format(goal);
        fitText(valL, goalStr, 12.5f * s, 9f * s, halfAvail);

        Paint valR = new Paint(Paint.ANTI_ALIAS_FLAG);
        valR.setTypeface(iosBold ? Fonts.bold() : Fonts.regular());
        valR.setColor(primary);
        valR.setFontFeatureSettings("tnum");
        valR.setTextAlign(Paint.Align.RIGHT);
        String remStr = rem == 0 ? "✓" : nf.format(rem);
        fitText(valR, remStr, 12.5f * s, 9f * s, halfAvail);

        float valSize = Math.min(valL.getTextSize(), valR.getTextSize());
        valL.setTextSize(valSize);
        valR.setTextSize(valSize);

        float lblBase = topY - lbl.ascent();
        float valBase = lblBase + 2.5f * s - valL.ascent();
        lbl.setTextAlign(Paint.Align.LEFT);
        c.drawText(sp.tr("GOAL", "लक्ष्य"), pad, lblBase, lbl);
        c.drawText(goalStr, pad, valBase, valL);

        lbl.setTextAlign(Paint.Align.RIGHT);
        c.drawText(rem == 0 ? sp.tr("DONE", "पूर्ण") : sp.tr("LEFT", "शेष"), w - pad, lblBase, lbl);
        c.drawText(remStr, w - pad, valBase, valR);

        // Center hero numeral (compact & balanced so it never crowds top/bottom labels)
        String heroStr = nf.format(steps);
        Paint hero = new Paint(Paint.ANTI_ALIAS_FLAG);
        hero.setTypeface(Fonts.hero());
        hero.setColor(primary);
        hero.setTextAlign(Paint.Align.CENTER);
        hero.setFontFeatureSettings("tnum");
        float maxHeroW = w - pad * 2.2f;
        float heroSp = Math.min(34f, Math.min(w, h) / s * 0.21f);
        fitText(hero, heroStr, heroSp * s, 16f * s, maxHeroW);

        Paint sub = new Paint(Paint.ANTI_ALIAS_FLAG);
        sub.setTypeface(iosBold ? Fonts.medium() : Fonts.regular());
        sub.setColor(primary);
        sub.setTextAlign(Paint.Align.CENTER);
        String subTxt = steps >= goal ? sp.tr("Goal Complete!", "लक्ष्य पूरा!") : sp.tr("Daily Steps", "दैनिक कदम");
        fitText(sub, subTxt, 10.5f * s, 8f * s, maxHeroW);

        float bodyTop = valBase + 8f * s;
        float footLineY = h - pad;
        float bodyBot = footLineY - 16f * s;
        float heroBlockH = (-hero.ascent()) + 4f * s + (-sub.ascent());
        float heroBase = (bodyTop + bodyBot) / 2f - heroBlockH / 2f - hero.ascent();
        c.drawText(heroStr, w / 2f, heroBase, hero);
        c.drawText(subTxt, w / 2f, heroBase + 4f * s - sub.ascent(), sub);

        // Bottom compact single-line metric summary
        Paint foot = new Paint(Paint.ANTI_ALIAS_FLAG);
        foot.setTypeface(Fonts.regular());
        foot.setColor(muted);
        foot.setTextAlign(Paint.Align.CENTER);
        foot.setFontFeatureSettings("tnum");
        float maxFootW = w - pad * 1.8f;
        String footTxt = sp.formatDistance(steps) + " · " + sp.calcCalories(steps) + " kcal · " + sp.formatActive(steps);
        foot.setTextSize(8.8f * s);
        if (foot.measureText(footTxt) > maxFootW) {
            footTxt = sp.formatDistance(steps) + " · " + sp.calcCalories(steps) + " kcal";
        }
        fitText(foot, footTxt, 8.8f * s, 7.2f * s, maxFootW);
        c.drawText(footTxt, w / 2f, footLineY, foot);
    }

    // 2. Stride Stats (4x2 Wide Fill Widget)
    public static Bitmap renderWide(Context ctx, int widthDp, int heightDp) {
        Fonts.init(ctx);
        Icons.init(ctx);
        StridePrefs sp = new StridePrefs(ctx);
        sp.reload();
        Fonts.setStyle(sp.getFontStyle());

        float wDp = Math.max(220f, Math.min(520f, widthDp > 0 ? widthDp : 328f));
        float hDp = Math.max(104f, Math.min(260f, heightDp > 0 ? heightDp : 148f));
        float s = computeScale(ctx, wDp, hDp);
        int w = Math.round(wDp * s);
        int h = Math.round(hDp * s);

        boolean dark = isDark(ctx, sp);
        int bg = dark ? 0xFF000000 : 0xFFFFFFFF;
        int fg = dark ? 0xFFFFFFFF : 0xFF09090B;
        int muted = dark ? 0xFF8A8A8E : 0xFF6B7280;
        int border = dark ? 0xFF27272A : 0xFFE4E4E7;
        int accent = sp.getAccentColor();
        int onAccent = StridePrefs.isColorLight(accent) ? 0xFF000000 : 0xFFFFFFFF;
        int onAccentMuted = Color.argb(195, Color.red(onAccent), Color.green(onAccent), Color.blue(onAccent));

        int steps = sp.getStepsForDay(StridePrefs.todayKey());
        int goal = sp.getGoal();
        int rem = Math.max(0, goal - steps);
        float frac = goal > 0 ? Math.min(1f, steps / (float) goal) : 0f;
        boolean fullFill = frac >= 0.999f;

        float radius = 24f * s;
        float minBar = 4f * s;
        float fillH = fullFill ? h : (frac <= 0.008f ? minBar : Math.max(minBar, h * frac));
        float fillTopY = h - fillH;

        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);

        Path clip = new Path();
        RectF bounds = new RectF(0, 0, w, h);
        clip.addRoundRect(bounds, radius, radius, Path.Direction.CW);
        c.save();
        c.clipPath(clip);

        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(bg);
        c.drawRect(bounds, p);

        p.setColor(accent);
        c.drawRect(0, fillTopY, w, h, p);

        if (!fullFill) {
            c.save();
            c.clipRect(0, 0, w, fillTopY);
            drawWideContent(c, w, h, s, sp, steps, goal, rem, fg, muted);
            c.restore();
        }

        c.save();
        c.clipRect(0, fillTopY, w, h);
        drawWideContent(c, w, h, s, sp, steps, goal, rem, onAccent, onAccentMuted);
        c.restore();

        c.restore();

        if (!fullFill) {
            Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
            stroke.setStyle(Paint.Style.STROKE);
            stroke.setStrokeWidth(1.2f * s);
            stroke.setColor(border);
            float half = 0.6f * s;
            c.drawRoundRect(new RectF(half, half, w - half, h - half), radius, radius, stroke);
        }
        return bmp;
    }

    private static void drawWideContent(Canvas c, int w, int h, float s, StridePrefs sp,
                                        int steps, int goal, int rem, int primary, int muted) {
        NumberFormat nf = NumberFormat.getIntegerInstance(Locale.getDefault());
        boolean iosBold = Fonts.usesBoldWeight();
        float padX = 18f * s;
        float padY = Math.max(11f * s, h * 0.095f);

        // Top row: GOAL left, REMAINING right
        Paint lbl = new Paint(Paint.ANTI_ALIAS_FLAG);
        lbl.setTypeface(Fonts.medium());
        lbl.setColor(muted);
        lbl.setTextSize(8.5f * s);
        lbl.setLetterSpacing(0.08f);

        float halfTop = (w - padX * 2f - 14f * s) / 2f;
        Paint topVal = new Paint(Paint.ANTI_ALIAS_FLAG);
        topVal.setTypeface(iosBold ? Fonts.bold() : Fonts.regular());
        topVal.setColor(primary);
        topVal.setFontFeatureSettings("tnum");

        String gStr = nf.format(goal);
        String rStr = rem == 0 ? "✓" : nf.format(rem);
        fitText(topVal, gStr, 13.5f * s, 9.5f * s, halfTop);
        float tvSz = topVal.getTextSize();
        fitText(topVal, rStr, tvSz, 9.5f * s, halfTop);

        float lblBase = padY - lbl.ascent();
        float valBase = lblBase + 2.5f * s - topVal.ascent();

        lbl.setTextAlign(Paint.Align.LEFT);
        topVal.setTextAlign(Paint.Align.LEFT);
        c.drawText(sp.tr("GOAL", "लक्ष्य"), padX, lblBase, lbl);
        c.drawText(gStr, padX, valBase, topVal);

        lbl.setTextAlign(Paint.Align.RIGHT);
        topVal.setTextAlign(Paint.Align.RIGHT);
        c.drawText(rem == 0 ? sp.tr("GOAL MET", "लक्ष्य पूर्ण") : sp.tr("REMAINING", "शेष"), w - padX, lblBase, lbl);
        c.drawText(rStr, w - padX, valBase, topVal);

        // Main lower band with generous gutter between compact left hero and right 3 columns
        float bodyTop = valBase + 6f * s;
        float bodyBottom = h - padY;
        float bodyMidY = (bodyTop + bodyBottom) / 2f;

        float leftZoneW = Math.max(58f * s, w * 0.37f - padX);
        String heroStr = nf.format(steps);
        Paint hero = new Paint(Paint.ANTI_ALIAS_FLAG);
        hero.setTypeface(Fonts.hero());
        hero.setColor(primary);
        hero.setTextAlign(Paint.Align.LEFT);
        hero.setFontFeatureSettings("tnum");
        float heroSp = Math.min(32f, (bodyBottom - bodyTop) / s * 0.54f);
        fitText(hero, heroStr, heroSp * s, 14f * s, leftZoneW);

        Paint sub = new Paint(Paint.ANTI_ALIAS_FLAG);
        sub.setTypeface(iosBold ? Fonts.medium() : Fonts.regular());
        sub.setColor(muted);
        sub.setTextAlign(Paint.Align.LEFT);
        String subTxt = steps >= goal ? sp.tr("Goal Complete!", "लक्ष्य पूरा!") : sp.tr("Daily Steps", "दैनिक कदम");
        fitText(sub, subTxt, 10.5f * s, 8f * s, leftZoneW);

        float heroBlockH = (-hero.ascent()) + 4f * s + (-sub.ascent());
        float heroBase = bodyMidY - heroBlockH / 2f - hero.ascent();
        c.drawText(heroStr, padX, heroBase, hero);
        c.drawText(subTxt, padX, heroBase + 4f * s - sub.ascent(), sub);

        // Right 3 metric columns — auto-fit uniformly to 88% of colW so ZERO overlap!
        float rightStart = w * 0.42f;
        float rightEnd = w - padX;
        float colW = (rightEnd - rightStart) / 3f;
        float maxColTextW = Math.max(24f * s, colW * 0.88f);

        Icons.Kind[] kinds = {Icons.Kind.RULER, Icons.Kind.FLAME, Icons.Kind.STOPWATCH};
        String[] vals = {sp.formatDistance(steps), sp.calcCalories(steps) + " kcal", sp.formatActive(steps)};
        String[] names = {sp.tr("DISTANCE", "दूरी"), sp.tr("CALORIES", "कैलोरी"), sp.tr("ACTIVE", "सक्रिय")};

        int iconSz = Math.round(16f * s);
        Paint mVal = new Paint(Paint.ANTI_ALIAS_FLAG);
        mVal.setTypeface(iosBold ? Fonts.bold() : Fonts.regular());
        mVal.setColor(primary);
        mVal.setTextAlign(Paint.Align.CENTER);
        mVal.setFontFeatureSettings("tnum");

        float uniformValPx = 11.2f * s;
        for (int i = 0; i < 3; i++) {
            fitText(mVal, vals[i], uniformValPx, 7.6f * s, maxColTextW);
            uniformValPx = Math.min(uniformValPx, mVal.getTextSize());
        }
        mVal.setTextSize(uniformValPx);

        Paint mLbl = new Paint(Paint.ANTI_ALIAS_FLAG);
        mLbl.setTypeface(Fonts.regular());
        mLbl.setColor(muted);
        mLbl.setTextAlign(Paint.Align.CENTER);
        mLbl.setLetterSpacing(0.05f);
        float uniformLblPx = 7.8f * s;
        for (int i = 0; i < 3; i++) {
            fitText(mLbl, names[i], uniformLblPx, 6.6f * s, maxColTextW);
            uniformLblPx = Math.min(uniformLblPx, mLbl.getTextSize());
        }
        mLbl.setTextSize(uniformLblPx);

        float groupH = iconSz + 5f * s + (-mVal.ascent()) + 2.5f * s + (-mLbl.ascent());
        float topIconY = bodyMidY - groupH / 2f;

        for (int i = 0; i < 3; i++) {
            float cx = rightStart + colW * (i + 0.5f);
            Drawable d = Icons.of(kinds[i], primary, iconSz);
            int ix = Math.round(cx - iconSz / 2f);
            int iy = Math.round(topIconY);
            d.setBounds(ix, iy, ix + iconSz, iy + iconSz);
            d.draw(c);

            float mvBase = topIconY + iconSz + 5f * s - mVal.ascent();
            c.drawText(vals[i], cx, mvBase, mVal);
            c.drawText(names[i], cx, mvBase + 2.5f * s - mLbl.ascent(), mLbl);
        }
    }

    // 3. Stride Ring (2x2 glowing circular progress arc widget)
    public static Bitmap renderRing(Context ctx, int widthDp, int heightDp) {
        Fonts.init(ctx);
        Icons.init(ctx);
        StridePrefs sp = new StridePrefs(ctx);
        sp.reload();
        Fonts.setStyle(sp.getFontStyle());

        float wDp = Math.max(120f, Math.min(320f, widthDp > 0 ? widthDp : 164f));
        float hDp = Math.max(120f, Math.min(320f, heightDp > 0 ? heightDp : 164f));
        float s = computeScale(ctx, wDp, hDp);
        int w = Math.round(wDp * s);
        int h = Math.round(hDp * s);

        int[] pal = themePalette(ctx, sp);
        int bg = pal[0], fg = pal[1], muted = pal[2], border = pal[3], track = pal[4];
        int accent = sp.getAccentColor();
        int steps = sp.getStepsForDay(StridePrefs.todayKey());
        int goal = sp.getGoal();
        float frac = goal > 0 ? Math.min(1f, steps / (float) goal) : 0f;
        int pct = Math.min(100, Math.round(frac * 100f));
        NumberFormat nf = NumberFormat.getIntegerInstance(Locale.getDefault());

        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        float radius = 26f * s;
        RectF bounds = new RectF(0, 0, w, h);

        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(bg);
        c.drawRoundRect(bounds, radius, radius, p);

        Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(1.2f * s);
        stroke.setColor(border);
        float half = 0.6f * s;
        c.drawRoundRect(new RectF(half, half, w - half, h - half), radius, radius, stroke);

        // Glowing circular arc ring shifted slightly up so bottom distance label has generous room
        float minSide = Math.min(w, h);
        float ringSz = minSide * 0.74f;
        float sw = Math.max(6f * s, minSide * 0.056f);
        float rl = (w - ringSz) / 2f;
        float rt = (h - ringSz) / 2f - 4f * s;
        RectF oval = new RectF(rl, rt, rl + ringSz, rt + ringSz);
        float ringCx = w / 2f;
        float ringCy = rt + ringSz / 2f;

        Paint ringP = new Paint(Paint.ANTI_ALIAS_FLAG);
        ringP.setStyle(Paint.Style.STROKE);
        ringP.setStrokeCap(Paint.Cap.ROUND);
        ringP.setStrokeWidth(sw);
        ringP.setColor(track);
        c.drawArc(oval, 135f, 270f, false, ringP);

        float sweep = Math.max(frac > 0f ? 6f : 0f, 270f * frac);
        if (sweep > 0f) {
            ringP.setStrokeWidth(sw * 1.7f);
            ringP.setColor(Color.argb(65, Color.red(accent), Color.green(accent), Color.blue(accent)));
            c.drawArc(oval, 135f, sweep, false, ringP);
            ringP.setStrokeWidth(sw);
            ringP.setColor(accent);
            c.drawArc(oval, 135f, sweep, false, ringP);
        }

        // Inner content (icon + compact hero + subtitle) centered strictly inside inner ring hole
        float innerMaxW = ringSz * 0.62f;
        int fsz = Math.round(Math.min(20f * s, ringSz * 0.15f));

        String heroStr = nf.format(steps);
        Paint hero = new Paint(Paint.ANTI_ALIAS_FLAG);
        hero.setTypeface(Fonts.hero());
        hero.setColor(fg);
        hero.setTextAlign(Paint.Align.CENTER);
        hero.setFontFeatureSettings("tnum");
        fitText(hero, heroStr, 25f * s, 12f * s, innerMaxW);

        Paint sub = new Paint(Paint.ANTI_ALIAS_FLAG);
        sub.setTypeface(Fonts.medium());
        sub.setColor(muted);
        sub.setTextAlign(Paint.Align.CENTER);
        String subTxt = sp.tr("STEPS", "कदम") + " · " + pct + "%";
        fitText(sub, subTxt, 8.8f * s, 7.0f * s, innerMaxW);

        float gap1 = 4f * s;
        float gap2 = 4f * s;
        float blockH = fsz + gap1 + (-hero.ascent()) + gap2 + (-sub.ascent());
        float topY = ringCy - blockH / 2f;

        Drawable fp = Icons.of(Icons.Kind.FOOTPRINT, accent, fsz);
        int fx = Math.round(ringCx - fsz / 2f);
        int fy = Math.round(topY);
        fp.setBounds(fx, fy, fx + fsz, fy + fsz);
        fp.draw(c);

        float heroBase = topY + fsz + gap1 - hero.ascent();
        c.drawText(heroStr, ringCx, heroBase, hero);

        float subBase = heroBase + gap2 - sub.ascent();
        c.drawText(subTxt, ringCx, subBase, sub);

        Paint distP = new Paint(Paint.ANTI_ALIAS_FLAG);
        distP.setTypeface(Fonts.bold());
        distP.setColor(accent);
        distP.setTextAlign(Paint.Align.CENTER);
        String distTxt = sp.formatDistance(steps);
        fitText(distP, distTxt, 9.5f * s, 7.5f * s, w * 0.70f);
        c.drawText(distTxt, ringCx, h - 10f * s, distP);

        return bmp;
    }

    // 4. Stride Pill (4x1 compact horizontal bar widget — smaller numeral, zero overlap!)
    public static Bitmap renderPill(Context ctx, int widthDp, int heightDp) {
        Fonts.init(ctx);
        Icons.init(ctx);
        StridePrefs sp = new StridePrefs(ctx);
        sp.reload();
        Fonts.setStyle(sp.getFontStyle());

        float wDp = Math.max(220f, Math.min(520f, widthDp > 0 ? widthDp : 320f));
        float hDp = Math.max(54f, Math.min(92f, heightDp > 0 ? heightDp : 68f));
        float s = computeScale(ctx, wDp, hDp);
        int w = Math.round(wDp * s);
        int h = Math.round(hDp * s);

        int[] pal = themePalette(ctx, sp);
        int bg = pal[0], fg = pal[1], muted = pal[2], border = pal[3], track = pal[4];
        int accent = sp.getAccentColor();
        int steps = sp.getStepsForDay(StridePrefs.todayKey());
        int goal = sp.getGoal();
        float frac = goal > 0 ? Math.min(1f, steps / (float) goal) : 0f;
        int pct = Math.min(100, Math.round(frac * 100f));
        NumberFormat nf = NumberFormat.getIntegerInstance(Locale.getDefault());

        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        float radius = Math.min(h / 2f, 34f * s);
        RectF bounds = new RectF(0, 0, w, h);

        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(bg);
        c.drawRoundRect(bounds, radius, radius, p);

        Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(1.2f * s);
        stroke.setColor(border);
        float half = 0.6f * s;
        c.drawRoundRect(new RectF(half, half, w - half, h - half), radius, radius, stroke);

        // Left circular icon badge
        float padX = 14f * s;
        float badgeR = Math.min(h * 0.33f, 19f * s);
        float cx = padX + badgeR;
        float cy = h / 2f;
        p.setColor(accent);
        c.drawCircle(cx, cy, badgeR, p);
        int onAccent = StridePrefs.isColorLight(accent) ? 0xFF000000 : 0xFFFFFFFF;
        int isz = Math.round(badgeR * 1.12f);
        Drawable fp = Icons.of(Icons.Kind.FOOTPRINT, onAccent, isz);
        fp.setBounds(Math.round(cx - isz / 2f), Math.round(cy - isz / 2f), Math.round(cx + isz / 2f), Math.round(cy + isz / 2f));
        fp.draw(c);

        // Right text row with compact step numeral and guaranteed gutter
        float textX = cx + badgeR + 12f * s;
        float rightX = w - 18f * s;
        float availW = Math.max(80f * s, rightX - textX);
        float gutter = 12f * s;

        String stepTxt = nf.format(steps) + stepsUnit(steps);
        String metaFull = sp.formatDistance(steps) + " · " + sp.calcCalories(steps) + " kcal · " + pct + "%";
        String metaMid = sp.formatDistance(steps) + " · " + pct + "%";

        Paint stepP = new Paint(Paint.ANTI_ALIAS_FLAG);
        stepP.setTypeface(Fonts.bold());
        stepP.setColor(fg);
        stepP.setTextAlign(Paint.Align.LEFT);
        stepP.setFontFeatureSettings("tnum");
        stepP.setTextSize(14.5f * s);

        Paint metaP = new Paint(Paint.ANTI_ALIAS_FLAG);
        metaP.setTypeface(Fonts.medium());
        metaP.setColor(muted);
        metaP.setTextAlign(Paint.Align.RIGHT);
        metaP.setFontFeatureSettings("tnum");
        metaP.setTextSize(10f * s);

        String metaTxt = metaFull;
        if (stepP.measureText(stepTxt) + gutter + metaP.measureText(metaTxt) > availW) {
            metaTxt = metaMid;
        }
        if (stepP.measureText(stepTxt) + gutter + metaP.measureText(metaTxt) > availW) {
            float maxStepW = (availW - gutter) * 0.54f;
            float maxMetaW = (availW - gutter) * 0.46f;
            fitText(stepP, stepTxt, 14.5f * s, 9.5f * s, maxStepW);
            fitText(metaP, metaTxt, 10f * s, 7.6f * s, maxMetaW);
        }

        float textMidY = h * 0.41f;
        c.drawText(stepTxt, textX, centerBaseline(stepP, textMidY), stepP);
        c.drawText(metaTxt, rightX, centerBaseline(metaP, textMidY), metaP);

        // Horizontal progress track
        float barTop = h * 0.67f;
        float barH = Math.max(6f * s, 7f * s);
        float barR = barH / 2f;
        p.setColor(track);
        c.drawRoundRect(new RectF(textX, barTop, rightX, barTop + barH), barR, barR, p);
        if (frac > 0f) {
            float fillW = Math.max(barH, (rightX - textX) * frac);
            p.setColor(accent);
            c.drawRoundRect(new RectF(textX, barTop, textX + fillW, barTop + barH), barR, barR, p);
        }

        return bmp;
    }

    // 5. Stride Streak & 7-Day Thick Mini Bar Chart (4x2 widget)
    public static Bitmap renderStreakChart(Context ctx, int widthDp, int heightDp) {
        Fonts.init(ctx);
        Icons.init(ctx);
        StridePrefs sp = new StridePrefs(ctx);
        sp.reload();
        Fonts.setStyle(sp.getFontStyle());

        float wDp = Math.max(220f, Math.min(520f, widthDp > 0 ? widthDp : 328f));
        float hDp = Math.max(110f, Math.min(260f, heightDp > 0 ? heightDp : 148f));
        float s = computeScale(ctx, wDp, hDp);
        int w = Math.round(wDp * s);
        int h = Math.round(hDp * s);

        int[] pal = themePalette(ctx, sp);
        int bg = pal[0], fg = pal[1], muted = pal[2], border = pal[3], track = pal[4];
        int accent = sp.getAccentColor();
        int steps = sp.getStepsForDay(StridePrefs.todayKey());
        int goal = sp.getGoal();
        int streak = sp.getCurrentStreak();
        NumberFormat nf = NumberFormat.getIntegerInstance(Locale.getDefault());

        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        float radius = 24f * s;
        RectF bounds = new RectF(0, 0, w, h);

        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(bg);
        c.drawRoundRect(bounds, radius, radius, p);

        Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(1.2f * s);
        stroke.setColor(border);
        float half = 0.6f * s;
        c.drawRoundRect(new RectF(half, half, w - half, h - half), radius, radius, stroke);

        float padX = 18f * s;
        float padY = 14f * s;

        // Top row: Flame + Streak count (left) | compact Today steps (right)
        int fsz = Math.round(17f * s);
        float topMidY = padY + fsz / 2f;
        Drawable flame = Icons.of(Icons.Kind.FLAME, accent, fsz);
        flame.setBounds(Math.round(padX), Math.round(padY), Math.round(padX + fsz), Math.round(padY + fsz));
        flame.draw(c);

        String stTxt = streak + (streak == 1 ? " Day Streak" : " Days Streak");
        String todayTxt = nf.format(steps);
        float topStartX = padX + fsz + 6f * s;
        float topAvail = Math.max(80f * s, (w - padX) - topStartX);
        float topGutter = 12f * s;

        Paint stP = new Paint(Paint.ANTI_ALIAS_FLAG);
        stP.setTypeface(Fonts.bold());
        stP.setColor(fg);
        stP.setTextAlign(Paint.Align.LEFT);
        stP.setTextSize(13.5f * s);

        Paint todayP = new Paint(Paint.ANTI_ALIAS_FLAG);
        todayP.setTypeface(Fonts.bold());
        todayP.setColor(accent);
        todayP.setTextAlign(Paint.Align.RIGHT);
        todayP.setFontFeatureSettings("tnum");
        todayP.setTextSize(13f * s);

        if (stP.measureText(stTxt) + topGutter + todayP.measureText(todayTxt) > topAvail) {
            fitText(stP, stTxt, 13.5f * s, 9.5f * s, (topAvail - topGutter) * 0.62f);
            fitText(todayP, todayTxt, 13f * s, 9.5f * s, (topAvail - topGutter) * 0.38f);
        }
        c.drawText(stTxt, topStartX, centerBaseline(stP, topMidY), stP);
        c.drawText(todayTxt, w - padX, centerBaseline(todayP, topMidY), todayP);

        // 7-day thick rounded bar chart (lower 70% height)
        String todayKey = StridePrefs.todayKey();
        int[] vals = new int[7];
        String[] lbls = new String[7];
        int max = Math.max(goal, 100);
        for (int i = 0; i < 7; i++) {
            String k = StridePrefs.shiftKey(todayKey, i - 6);
            vals[i] = sp.getStepsForDay(k);
            lbls[i] = StridePrefs.dayLetter(k);
            if (vals[i] > max) max = vals[i];
        }

        float chartTop = padY + fsz + 14f * s;
        float labelH = 16f * s;
        float barAreaH = Math.max(24f * s, h - chartTop - labelH - padY);
        float slot = (w - padX * 2f) / 7f;
        float barW = Math.min(28f * s, slot * 0.68f);
        float br = 7f * s;
        int dimAccent = Color.argb(135, Color.red(accent), Color.green(accent), Color.blue(accent));

        Paint lblP = new Paint(Paint.ANTI_ALIAS_FLAG);
        lblP.setTypeface(Fonts.medium());
        lblP.setTextAlign(Paint.Align.CENTER);
        lblP.setTextSize(9.5f * s);

        for (int i = 0; i < 7; i++) {
            float cx = padX + i * slot + slot / 2f;
            float left = cx - barW / 2f;
            p.setColor(track);
            c.drawRoundRect(new RectF(left, chartTop, left + barW, chartTop + barAreaH), br, br, p);
            if (vals[i] > 0) {
                float fh = Math.max(8f * s, barAreaH * Math.min(1f, vals[i] / (float) max));
                p.setColor((i == 6 || vals[i] >= goal) ? accent : dimAccent);
                c.drawRoundRect(new RectF(left, chartTop + barAreaH - fh, left + barW, chartTop + barAreaH), br, br, p);
            }
            lblP.setColor(i == 6 ? accent : muted);
            c.drawText(lbls[i], cx, h - padY + 2f * s, lblP);
        }

        return bmp;
    }
}

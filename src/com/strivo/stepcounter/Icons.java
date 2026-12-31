package com.strivo.stepcounter;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.PorterDuffXfermode;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

public class Icons {
    private static Bitmap shoeBitmap;

    public static void init(Context ctx) {
        if (shoeBitmap == null && ctx != null) {
            try {
                shoeBitmap = BitmapFactory.decodeResource(ctx.getResources(), R.drawable.ic_shoe_mask);
            } catch (Exception ignored) {
            }
        }
    }

    public enum Kind {
        RULER, FLAME, STOPWATCH, WALK, RUN, GEAR, BACK,
        NIGHT, MORNING, AFTERNOON, EVENING,
        TROPHY, TREND, MAP, PALETTE, TARGET, SLIDERS,
        HEART, CLOUD, FOLDER, PHONE, CHECK, CHEVRON_DOWN, PLUS,
        HOME, BAR_CHART, CALENDAR, CHEVRON_RIGHT, SHARE, INFO, FONT, COPY,
        INSTAGRAM, FACEBOOK, X_LOGO, TELEGRAM, FOOTPRINT, REFRESH, EDIT, SHIELD,
        USER, VIBRATE, CAMERA, IMAGE, BELL, PHONE_UPDATE, EXTERNAL_LINK, NEW_BADGE, CHAI_CUP
    }

    public static Drawable of(Kind kind, int color, int sizePx) {
        IconDrawable d = new IconDrawable(kind, color, sizePx);
        d.setBounds(0, 0, sizePx, sizePx);
        return d;
    }

    /** Crisp scalloped verified tick badge ("blue", "silver", or "gold"). */
    public static Drawable verifiedBadge(String tier, int sizePx) {
        VerifiedBadgeDrawable d = new VerifiedBadgeDrawable(tier, sizePx);
        d.setBounds(0, 0, sizePx, sizePx);
        return d;
    }

    private static class VerifiedBadgeDrawable extends Drawable {
        private final String tier;
        private final int size;
        private final Paint badgePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint checkPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        VerifiedBadgeDrawable(String tier, int size) {
            this.tier = tier != null ? tier : "blue";
            this.size = size;
            badgePaint.setStyle(Paint.Style.FILL);
            checkPaint.setStyle(Paint.Style.STROKE);
            checkPaint.setStrokeCap(Paint.Cap.ROUND);
            checkPaint.setStrokeJoin(Paint.Join.ROUND);
        }

        @Override public int getIntrinsicWidth() { return size; }
        @Override public int getIntrinsicHeight() { return size; }

        @Override
        public void draw(Canvas c) {
            Rect b = getBounds();
            float s = Math.min(b.width(), b.height());
            c.save();
            c.translate(b.left, b.top);
            float cx = s / 2f;
            float cy = s / 2f;

            int bgCol;
            int fgCol;
            if ("silver".equals(tier)) {
                bgCol = 0xFFD1D5DB;
                fgCol = 0xFF111827;
            } else if ("gold".equals(tier)) {
                bgCol = 0xFFF5B700;
                fgCol = 0xFF111111;
            } else {
                bgCol = 0xFF1D9BF0;
                fgCol = 0xFFFFFFFF;
            }

            // 8-point scalloped seal matching Instagram / X verified tick
            Path seal = new Path();
            int pts = 16;
            float outerR = s * 0.48f;
            float innerR = s * 0.39f;
            for (int i = 0; i < pts; i++) {
                double ang = (Math.PI * 2.0 * i / pts) - Math.PI / 2.0;
                float r = (i % 2 == 0) ? outerR : innerR;
                float px = cx + (float) (Math.cos(ang) * r);
                float py = cy + (float) (Math.sin(ang) * r);
                if (i == 0) seal.moveTo(px, py);
                else {
                    double prevAng = (Math.PI * 2.0 * (i - 0.5) / pts) - Math.PI / 2.0;
                    float cr = (i % 2 == 0) ? outerR * 0.96f : outerR * 1.01f;
                    float cpx = cx + (float) (Math.cos(prevAng) * cr);
                    float cpy = cy + (float) (Math.sin(prevAng) * cr);
                    seal.quadTo(cpx, cpy, px, py);
                }
            }
            seal.close();
            badgePaint.setColor(bgCol);
            c.drawPath(seal, badgePaint);

            // Crisp checkmark inside
            checkPaint.setColor(fgCol);
            checkPaint.setStrokeWidth(Math.max(1.5f, s * 0.115f));
            Path ck = new Path();
            ck.moveTo(s * 0.31f, s * 0.51f);
            ck.lineTo(s * 0.45f, s * 0.65f);
            ck.lineTo(s * 0.70f, s * 0.37f);
            c.drawPath(ck, checkPaint);
            c.restore();
        }

        @Override public void setAlpha(int alpha) { badgePaint.setAlpha(alpha); checkPaint.setAlpha(alpha); }
        @Override public void setColorFilter(ColorFilter cf) { badgePaint.setColorFilter(cf); checkPaint.setColorFilter(cf); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    private static class IconDrawable extends Drawable {
        private final Kind kind;
        private final int size;
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint bmpPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);

        IconDrawable(Kind kind, int color, int size) {
            this.kind = kind;
            this.size = size;
            fill.setColor(color);
            fill.setStyle(Paint.Style.FILL);
            stroke.setColor(color);
            stroke.setStyle(Paint.Style.STROKE);
            stroke.setStrokeCap(Paint.Cap.ROUND);
            stroke.setStrokeJoin(Paint.Join.ROUND);
            bmpPaint.setColorFilter(new PorterDuffColorFilter(color, PorterDuff.Mode.SRC_IN));
        }

        @Override
        public int getIntrinsicWidth() { return size; }

        @Override
        public int getIntrinsicHeight() { return size; }

        @Override
        public void draw(Canvas c) {
            Rect b = getBounds();
            float s = Math.min(b.width(), b.height());
            c.save();
            c.translate(b.left, b.top);
            float u = s / 24f;
            stroke.setStrokeWidth(Math.max(1.5f, 2.0f * u));

            switch (kind) {
                case RULER: {
                    // Solid Material Rounded Straighten ruler with transparent top tick cutouts
                    Path body = new Path();
                    body.addRoundRect(new RectF(1.8f*u, 6.4f*u, 22.2f*u, 17.6f*u), 2.1f*u, 2.1f*u, Path.Direction.CW);
                    Path ticks = new Path();
                    float[] xs = {5.2f, 8.6f, 12.0f, 15.4f, 18.8f};
                    float[] hs = {5.8f, 3.8f, 5.8f, 3.8f, 5.8f};
                    for (int i = 0; i < xs.length; i++) {
                        ticks.addRect(new RectF((xs[i] - 0.85f)*u, 5.5f*u, (xs[i] + 0.85f)*u, (6.4f + hs[i])*u), Path.Direction.CW);
                    }
                    body.op(ticks, Path.Op.DIFFERENCE);
                    c.drawPath(body, fill);
                    break;
                }
                case FLAME: {
                    // Solid Material Rounded LocalFireDepartment flame with inner cutout droplet
                    Path outer = new Path();
                    outer.moveTo(12.2f*u, 2.2f*u);
                    outer.cubicTo(15.2f*u, 5.0f*u, 19.8f*u, 8.4f*u, 19.8f*u, 14.0f*u);
                    outer.cubicTo(19.8f*u, 18.5f*u, 16.3f*u, 21.8f*u, 12.0f*u, 21.8f*u);
                    outer.cubicTo(7.7f*u, 21.8f*u, 4.2f*u, 18.5f*u, 4.2f*u, 14.0f*u);
                    outer.cubicTo(4.2f*u, 11.4f*u, 5.4f*u, 8.9f*u, 7.2f*u, 7.0f*u);
                    outer.cubicTo(7.6f*u, 6.6f*u, 8.2f*u, 6.8f*u, 8.3f*u, 7.4f*u);
                    outer.cubicTo(8.5f*u, 8.6f*u, 9.2f*u, 9.5f*u, 9.9f*u, 9.8f*u);
                    outer.cubicTo(9.8f*u, 6.8f*u, 10.6f*u, 4.2f*u, 12.2f*u, 2.2f*u);
                    outer.close();

                    Path inner = new Path();
                    inner.moveTo(12.0f*u, 12.0f*u);
                    inner.cubicTo(13.8f*u, 13.4f*u, 15.0f*u, 15.0f*u, 15.0f*u, 16.8f*u);
                    inner.cubicTo(15.0f*u, 18.7f*u, 13.6f*u, 20.0f*u, 12.0f*u, 20.0f*u);
                    inner.cubicTo(10.4f*u, 20.0f*u, 9.0f*u, 18.7f*u, 9.0f*u, 16.8f*u);
                    inner.cubicTo(9.0f*u, 15.0f*u, 10.2f*u, 13.4f*u, 12.0f*u, 12.0f*u);
                    inner.close();

                    outer.op(inner, Path.Op.DIFFERENCE);
                    c.drawPath(outer, fill);
                    break;
                }
                case STOPWATCH: {
                    // Solid Material Rounded Timer with top bar, angled side crown, and transparent hand cutout
                    Path shape = new Path();
                    shape.addRoundRect(new RectF(8.6f*u, 1.8f*u, 15.4f*u, 4.0f*u), 1.1f*u, 1.1f*u, Path.Direction.CW);
                    shape.addRect(new RectF(10.9f*u, 3.6f*u, 13.1f*u, 6.2f*u), Path.Direction.CW);
                    shape.addCircle(12.0f*u, 13.8f*u, 8.0f*u, Path.Direction.CW);

                    // Angled side crown button fused cleanly into rim
                    c.save();
                    c.rotate(45f, 17.6f*u, 8.2f*u);
                    c.drawRoundRect(new RectF(16.2f*u, 6.2f*u, 19.0f*u, 9.6f*u), 0.9f*u, 0.9f*u, fill);
                    c.restore();

                    // Transparent cutout dial hand (center pointing straight up slightly thick)
                    Path hand = new Path();
                    hand.addRoundRect(new RectF(11.0f*u, 8.4f*u, 13.0f*u, 14.2f*u), 1.0f*u, 1.0f*u, Path.Direction.CW);
                    shape.op(hand, Path.Op.DIFFERENCE);
                    c.drawPath(shape, fill);
                    break;
                }
                case WALK: {
                    c.drawCircle(13*u, 4.5f*u, 2f*u, fill);
                    stroke.setStrokeWidth(2.1f*u);
                    c.drawLine(12.2f*u, 8*u, 10.8f*u, 14.5f*u, stroke);
                    c.drawLine(12*u, 9.2f*u, 8*u, 12.2f*u, stroke);
                    c.drawLine(12*u, 9.2f*u, 16.5f*u, 12*u, stroke);
                    c.drawLine(10.8f*u, 14.5f*u, 8*u, 20.5f*u, stroke);
                    c.drawLine(10.8f*u, 14.5f*u, 15*u, 20.5f*u, stroke);
                    break;
                }
                case RUN: {
                    c.drawCircle(15*u, 4.8f*u, 2f*u, fill);
                    stroke.setStrokeWidth(2.1f*u);
                    c.drawLine(13.5f*u, 8.2f*u, 10.5f*u, 14f*u, stroke);
                    c.drawLine(13*u, 9.2f*u, 8*u, 10.5f*u, stroke);
                    c.drawLine(13*u, 9.2f*u, 18.2f*u, 11.2f*u, stroke);
                    c.drawLine(10.5f*u, 14f*u, 6*u, 19.5f*u, stroke);
                    c.drawLine(10.5f*u, 14f*u, 15.5f*u, 16.5f*u, stroke);
                    c.drawLine(15.5f*u, 16.5f*u, 14.2f*u, 21f*u, stroke);
                    break;
                }
                case GEAR: {
                    Path gear = new Path();
                    gear.addCircle(12*u, 12*u, 7.6f*u, Path.Direction.CW);
                    android.graphics.Matrix m = new android.graphics.Matrix();
                    for (int i = 0; i < 8; i++) {
                        Path tooth = new Path();
                        tooth.addRoundRect(new RectF(10.0f*u, 2.2f*u, 14.0f*u, 6.2f*u), 1.0f*u, 1.0f*u, Path.Direction.CW);
                        m.setRotate(i * 45f, 12*u, 12*u);
                        tooth.transform(m);
                        gear.op(tooth, Path.Op.UNION);
                    }
                    Path hole = new Path();
                    hole.addCircle(12*u, 12*u, 3.6f*u, Path.Direction.CW);
                    gear.op(hole, Path.Op.DIFFERENCE);
                    c.drawPath(gear, fill);
                    break;
                }
                case BACK: {
                    stroke.setStrokeWidth(2.6f*u);
                    Path p = new Path();
                    p.moveTo(15.5f*u, 4.5f*u);
                    p.lineTo(8*u, 12*u);
                    p.lineTo(15.5f*u, 19.5f*u);
                    c.drawPath(p, stroke);
                    break;
                }
                case NIGHT: {
                    Path m = new Path();
                    m.addCircle(11.5f*u, 12.5f*u, 6.5f*u, Path.Direction.CW);
                    Path cut = new Path();
                    cut.addCircle(14.6f*u, 10.2f*u, 5.4f*u, Path.Direction.CW);
                    m.op(cut, Path.Op.DIFFERENCE);
                    c.drawPath(m, fill);
                    c.drawCircle(18*u, 6.5f*u, 1.3f*u, fill);
                    break;
                }
                case MORNING: {
                    c.drawCircle(12*u, 12*u, 4.2f*u, fill);
                    stroke.setStrokeWidth(1.8f*u);
                    for (int i = 0; i < 8; i++) {
                        double a = i * Math.PI / 4.0;
                        c.drawLine(
                                (float) (12 + Math.cos(a) * 6.4) * u, (float) (12 + Math.sin(a) * 6.4) * u,
                                (float) (12 + Math.cos(a) * 9.0) * u, (float) (12 + Math.sin(a) * 9.0) * u, stroke);
                    }
                    break;
                }
                case AFTERNOON: {
                    c.drawLine(3.5f*u, 16.5f*u, 20.5f*u, 16.5f*u, stroke);
                    RectF sun = new RectF(7*u, 10.5f*u, 17*u, 20.5f*u);
                    c.drawArc(sun, 180, 180, true, fill);
                    stroke.setStrokeWidth(1.8f*u);
                    c.drawLine(12*u, 5*u, 12*u, 8*u, stroke);
                    c.drawLine(6.5f*u, 7.5f*u, 8.2f*u, 9.5f*u, stroke);
                    c.drawLine(17.5f*u, 7.5f*u, 15.8f*u, 9.5f*u, stroke);
                    break;
                }
                case EVENING: {
                    Path m = new Path();
                    m.addCircle(12*u, 12*u, 6.8f*u, Path.Direction.CW);
                    Path cut = new Path();
                    cut.addCircle(15.5f*u, 9.6f*u, 5.6f*u, Path.Direction.CW);
                    m.op(cut, Path.Op.DIFFERENCE);
                    c.drawPath(m, fill);
                    break;
                }
                case TROPHY: {
                    Path cup = new Path();
                    cup.moveTo(7*u, 4*u); cup.lineTo(17*u, 4*u);
                    cup.cubicTo(17*u, 11*u, 15*u, 14*u, 12*u, 14*u);
                    cup.cubicTo(9*u, 14*u, 7*u, 11*u, 7*u, 4*u);
                    cup.close();
                    c.drawPath(cup, fill);
                    c.drawRect(10.8f*u, 14*u, 13.2f*u, 18.2f*u, fill);
                    c.drawRoundRect(new RectF(7.5f*u, 18*u, 16.5f*u, 20.5f*u), 1*u, 1*u, fill);
                    stroke.setStrokeWidth(1.8f*u);
                    c.drawArc(new RectF(4.2f*u, 5.5f*u, 8.8f*u, 11*u), 90, 180, false, stroke);
                    c.drawArc(new RectF(15.2f*u, 5.5f*u, 19.8f*u, 11*u), 270, 180, false, stroke);
                    break;
                }
                case TREND: {
                    stroke.setStrokeWidth(2.4f*u);
                    Path p = new Path();
                    p.moveTo(3.5f*u, 17*u); p.lineTo(9*u, 11.5f*u); p.lineTo(13.5f*u, 15.5f*u); p.lineTo(20.5f*u, 7*u);
                    c.drawPath(p, stroke);
                    Path p2 = new Path();
                    p2.moveTo(15.5f*u, 7*u); p2.lineTo(20.5f*u, 7*u); p2.lineTo(20.5f*u, 12*u);
                    c.drawPath(p2, stroke);
                    break;
                }
                case MAP: {
                    Path p1 = new Path();
                    p1.moveTo(3.5f*u, 6.5f*u); p1.lineTo(9*u, 4.5f*u); p1.lineTo(9*u, 17.5f*u); p1.lineTo(3.5f*u, 19.5f*u); p1.close();
                    Path p2 = new Path();
                    p2.moveTo(9.5f*u, 4.5f*u); p2.lineTo(14.5f*u, 6.5f*u); p2.lineTo(14.5f*u, 19.5f*u); p2.lineTo(9.5f*u, 17.5f*u); p2.close();
                    Path p3 = new Path();
                    p3.moveTo(15*u, 6.5f*u); p3.lineTo(20.5f*u, 4.5f*u); p3.lineTo(20.5f*u, 17.5f*u); p3.lineTo(15*u, 19.5f*u); p3.close();
                    c.drawPath(p1, fill); c.drawPath(p2, fill); c.drawPath(p3, fill);
                    break;
                }
                case PALETTE: {
                    stroke.setStrokeWidth(2.0f*u);
                    c.drawCircle(12*u, 12*u, 8.6f*u, stroke);
                    c.drawCircle(8.4f*u, 10.6f*u, 1.5f*u, fill);
                    c.drawCircle(12*u, 7.6f*u, 1.5f*u, fill);
                    c.drawCircle(15.6f*u, 10.6f*u, 1.5f*u, fill);
                    c.drawCircle(14.5f*u, 15.2f*u, 2.0f*u, stroke);
                    break;
                }
                case TARGET: {
                    stroke.setStrokeWidth(2.1f*u);
                    c.drawCircle(12*u, 12*u, 8.5f*u, stroke);
                    c.drawCircle(12*u, 12*u, 4.8f*u, stroke);
                    c.drawCircle(12*u, 12*u, 1.8f*u, fill);
                    break;
                }
                case SLIDERS: {
                    stroke.setStrokeWidth(2.1f*u);
                    c.drawLine(4*u, 7*u, 20*u, 7*u, stroke);
                    c.drawLine(4*u, 12*u, 20*u, 12*u, stroke);
                    c.drawLine(4*u, 17*u, 20*u, 17*u, stroke);
                    c.drawCircle(9*u, 7*u, 2.2f*u, fill);
                    c.drawCircle(15*u, 12*u, 2.2f*u, fill);
                    c.drawCircle(10*u, 17*u, 2.2f*u, fill);
                    break;
                }
                case HEART: {
                    Path p = new Path();
                    p.moveTo(12*u, 20.5f*u);
                    p.cubicTo(4.5f*u, 15.2f*u, 2.5f*u, 9.6f*u, 5.5f*u, 6.2f*u);
                    p.cubicTo(7.8f*u, 3.8f*u, 10.6f*u, 4.8f*u, 12*u, 7.2f*u);
                    p.cubicTo(13.4f*u, 4.8f*u, 16.2f*u, 3.8f*u, 18.5f*u, 6.2f*u);
                    p.cubicTo(21.5f*u, 9.6f*u, 19.5f*u, 15.2f*u, 12*u, 20.5f*u);
                    p.close();
                    c.drawPath(p, fill);
                    break;
                }
                case CLOUD: {
                    Path p = new Path();
                    p.addCircle(9*u, 13.5f*u, 4.5f*u, Path.Direction.CW);
                    p.addCircle(14.8f*u, 14*u, 4*u, Path.Direction.CW);
                    p.addCircle(12*u, 10.5f*u, 4.5f*u, Path.Direction.CW);
                    p.addRect(8*u, 14*u, 16*u, 18*u, Path.Direction.CW);
                    c.drawPath(p, fill);
                    break;
                }
                case FOLDER: {
                    Path p = new Path();
                    p.moveTo(3*u, 6*u); p.lineTo(10*u, 6*u); p.lineTo(12*u, 8.5f*u);
                    p.lineTo(21*u, 8.5f*u); p.lineTo(21*u, 19*u); p.lineTo(3*u, 19*u); p.close();
                    c.drawPath(p, fill);
                    break;
                }
                case PHONE: {
                    stroke.setStrokeWidth(2.1f*u);
                    c.drawRoundRect(new RectF(6.5f*u, 2.5f*u, 17.5f*u, 21.5f*u), 2.5f*u, 2.5f*u, stroke);
                    c.drawLine(10*u, 18.5f*u, 14*u, 18.5f*u, stroke);
                    break;
                }
                case CHECK: {
                    stroke.setStrokeWidth(2.6f*u);
                    Path p = new Path();
                    p.moveTo(5*u, 12.5f*u); p.lineTo(9.8f*u, 17.2f*u); p.lineTo(19*u, 7*u);
                    c.drawPath(p, stroke);
                    break;
                }
                case CHEVRON_DOWN: {
                    stroke.setStrokeWidth(2.2f*u);
                    Path p = new Path();
                    p.moveTo(6*u, 9.5f*u); p.lineTo(12*u, 15.5f*u); p.lineTo(18*u, 9.5f*u);
                    c.drawPath(p, stroke);
                    break;
                }
                case PLUS: {
                    stroke.setStrokeWidth(2.5f*u);
                    c.drawLine(12*u, 5*u, 12*u, 19*u, stroke);
                    c.drawLine(5*u, 12*u, 19*u, 12*u, stroke);
                    break;
                }
                case HOME: {
                    Path roof = new Path();
                    roof.moveTo(3.2f*u, 11.2f*u);
                    roof.lineTo(12*u, 3.6f*u);
                    roof.lineTo(20.8f*u, 11.2f*u);
                    roof.lineTo(18.6f*u, 11.2f*u);
                    roof.lineTo(18.6f*u, 20.2f*u);
                    roof.lineTo(14.2f*u, 20.2f*u);
                    roof.lineTo(14.2f*u, 14.4f*u);
                    roof.lineTo(9.8f*u, 14.4f*u);
                    roof.lineTo(9.8f*u, 20.2f*u);
                    roof.lineTo(5.4f*u, 20.2f*u);
                    roof.lineTo(5.4f*u, 11.2f*u);
                    roof.close();
                    c.drawPath(roof, fill);
                    break;
                }
                case BAR_CHART: {
                    c.drawRoundRect(new RectF(3.5f*u, 12.2f*u, 7.6f*u, 20.2f*u), 1.4f*u, 1.4f*u, fill);
                    c.drawRoundRect(new RectF(9.95f*u, 4.4f*u, 14.05f*u, 20.2f*u), 1.4f*u, 1.4f*u, fill);
                    c.drawRoundRect(new RectF(16.4f*u, 8.6f*u, 20.5f*u, 20.2f*u), 1.4f*u, 1.4f*u, fill);
                    break;
                }
                case CALENDAR: {
                    stroke.setStrokeWidth(2.0f*u);
                    c.drawRoundRect(new RectF(3.5f*u, 5.2f*u, 20.5f*u, 20.5f*u), 2.8f*u, 2.8f*u, stroke);
                    c.drawLine(3.5f*u, 9.8f*u, 20.5f*u, 9.8f*u, stroke);
                    c.drawLine(8.0f*u, 2.8f*u, 8.0f*u, 6.2f*u, stroke);
                    c.drawLine(16.0f*u, 2.8f*u, 16.0f*u, 6.2f*u, stroke);
                    c.drawCircle(8.4f*u, 14.0f*u, 1.2f*u, fill);
                    c.drawCircle(12.0f*u, 14.0f*u, 1.2f*u, fill);
                    c.drawCircle(15.6f*u, 14.0f*u, 1.2f*u, fill);
                    c.drawCircle(8.4f*u, 17.2f*u, 1.2f*u, fill);
                    c.drawCircle(12.0f*u, 17.2f*u, 1.2f*u, fill);
                    break;
                }
                case CHEVRON_RIGHT: {
                    stroke.setStrokeWidth(2.3f*u);
                    Path p = new Path();
                    p.moveTo(9.2f*u, 5.5f*u);
                    p.lineTo(15.6f*u, 12.0f*u);
                    p.lineTo(9.2f*u, 18.5f*u);
                    c.drawPath(p, stroke);
                    break;
                }
                case SHARE: {
                    stroke.setStrokeWidth(2.0f*u);
                    c.drawLine(8.2f*u, 10.6f*u, 15.6f*u, 6.3f*u, stroke);
                    c.drawLine(8.2f*u, 13.4f*u, 15.6f*u, 17.7f*u, stroke);
                    c.drawCircle(6.2f*u, 12.0f*u, 2.5f*u, fill);
                    c.drawCircle(17.6f*u, 5.2f*u, 2.5f*u, fill);
                    c.drawCircle(17.6f*u, 18.8f*u, 2.5f*u, fill);
                    break;
                }
                case INFO: {
                    stroke.setStrokeWidth(2.0f*u);
                    c.drawCircle(12*u, 12*u, 8.8f*u, stroke);
                    c.drawCircle(12*u, 7.8f*u, 1.3f*u, fill);
                    c.drawLine(12*u, 11.2f*u, 12*u, 16.6f*u, stroke);
                    break;
                }
                case FONT: {
                    stroke.setStrokeWidth(2.1f*u);
                    c.drawLine(5.5f*u, 18.5f*u, 11.5f*u, 5.5f*u, stroke);
                    c.drawLine(11.5f*u, 5.5f*u, 17.5f*u, 18.5f*u, stroke);
                    c.drawLine(7.6f*u, 14.0f*u, 15.4f*u, 14.0f*u, stroke);
                    c.drawLine(16.0f*u, 6.5f*u, 20.5f*u, 6.5f*u, stroke);
                    break;
                }
                case COPY: {
                    stroke.setStrokeWidth(2.0f*u);
                    c.drawRoundRect(new RectF(8.5f*u, 8.5f*u, 19.5f*u, 20.0f*u), 2.0f*u, 2.0f*u, stroke);
                    Path p = new Path();
                    p.moveTo(6.2f*u, 15.5f*u);
                    p.lineTo(5.0f*u, 15.5f*u);
                    p.quadTo(4.0f*u, 15.5f*u, 4.0f*u, 14.2f*u);
                    p.lineTo(4.0f*u, 5.4f*u);
                    p.quadTo(4.0f*u, 4.0f*u, 5.4f*u, 4.0f*u);
                    p.lineTo(14.2f*u, 4.0f*u);
                    p.quadTo(15.5f*u, 4.0f*u, 15.5f*u, 5.4f*u);
                    p.lineTo(15.5f*u, 6.4f*u);
                    c.drawPath(p, stroke);
                    break;
                }
                case INSTAGRAM: {
                    stroke.setStrokeWidth(2.0f*u);
                    c.drawRoundRect(new RectF(3.5f*u, 3.5f*u, 20.5f*u, 20.5f*u), 5.0f*u, 5.0f*u, stroke);
                    c.drawCircle(12*u, 12*u, 4.0f*u, stroke);
                    c.drawCircle(16.8f*u, 7.2f*u, 1.2f*u, fill);
                    break;
                }
                case FACEBOOK: {
                    Path fb = new Path();
                    fb.moveTo(13.6f*u, 21.0f*u);
                    fb.lineTo(13.6f*u, 13.0f*u);
                    fb.lineTo(16.4f*u, 13.0f*u);
                    fb.lineTo(16.8f*u, 9.8f*u);
                    fb.lineTo(13.6f*u, 9.8f*u);
                    fb.lineTo(13.6f*u, 7.8f*u);
                    fb.quadTo(13.6f*u, 6.6f*u, 14.9f*u, 6.6f*u);
                    fb.lineTo(16.9f*u, 6.6f*u);
                    fb.lineTo(16.9f*u, 3.6f*u);
                    fb.quadTo(15.6f*u, 3.4f*u, 14.2f*u, 3.4f*u);
                    fb.quadTo(10.2f*u, 3.4f*u, 10.2f*u, 7.4f*u);
                    fb.lineTo(10.2f*u, 9.8f*u);
                    fb.lineTo(7.4f*u, 9.8f*u);
                    fb.lineTo(7.4f*u, 13.0f*u);
                    fb.lineTo(10.2f*u, 13.0f*u);
                    fb.lineTo(10.2f*u, 21.0f*u);
                    fb.close();
                    c.drawPath(fb, fill);
                    break;
                }
                case X_LOGO: {
                    stroke.setStrokeWidth(2.4f*u);
                    c.drawLine(4.8f*u, 4.5f*u, 19.2f*u, 19.5f*u, stroke);
                    c.drawLine(19.2f*u, 4.5f*u, 4.8f*u, 19.5f*u, stroke);
                    break;
                }
                case TELEGRAM: {
                    Path tg = new Path();
                    tg.moveTo(20.8f*u, 4.2f*u);
                    tg.lineTo(3.2f*u, 11.2f*u);
                    tg.lineTo(9.4f*u, 13.4f*u);
                    tg.lineTo(17.2f*u, 8.0f*u);
                    tg.lineTo(11.4f*u, 14.6f*u);
                    tg.lineTo(16.8f*u, 19.4f*u);
                    tg.close();
                    c.drawPath(tg, fill);
                    break;
                }
                case FOOTPRINT: {
                    if (shoeBitmap != null) {
                        c.drawBitmap(shoeBitmap, null, new RectF(0.6f*u, 0.6f*u, 23.4f*u, 23.4f*u), bmpPaint);
                    } else {
                        // Minimal running shoe fallback
                        Path shoe = new Path();
                        shoe.moveTo(3.5f*u, 15.5f*u);
                        shoe.lineTo(6.2f*u, 8.2f*u);
                        shoe.lineTo(10.0f*u, 10.8f*u);
                        shoe.lineTo(14.0f*u, 9.5f*u);
                        shoe.lineTo(20.6f*u, 15.2f*u);
                        shoe.lineTo(20.4f*u, 18.0f*u);
                        shoe.lineTo(3.6f*u, 18.0f*u);
                        shoe.close();
                        c.drawPath(shoe, fill);
                    }
                    break;
                }
                case REFRESH: {
                    stroke.setStrokeWidth(2.1f*u);
                    c.drawArc(new RectF(4.6f*u, 4.6f*u, 19.4f*u, 19.4f*u), -40, 290, false, stroke);
                    Path arr = new Path();
                    arr.moveTo(15.2f*u, 4.2f*u);
                    arr.lineTo(19.6f*u, 6.4f*u);
                    arr.lineTo(16.6f*u, 10.2f*u);
                    c.drawPath(arr, stroke);
                    break;
                }
                case EDIT: {
                    stroke.setStrokeWidth(2.0f*u);
                    Path p = new Path();
                    p.moveTo(4.5f*u, 19.5f*u);
                    p.lineTo(5.6f*u, 14.8f*u);
                    p.lineTo(15.8f*u, 4.6f*u);
                    p.lineTo(19.4f*u, 8.2f*u);
                    p.lineTo(9.2f*u, 18.4f*u);
                    p.close();
                    c.drawPath(p, stroke);
                    break;
                }
                case SHIELD: {
                    Path sh = new Path();
                    sh.moveTo(12*u, 2.8f*u);
                    sh.lineTo(19.6f*u, 6.0f*u);
                    sh.lineTo(19.6f*u, 11.4f*u);
                    sh.cubicTo(19.6f*u, 16.4f*u, 16.4f*u, 19.8f*u, 12*u, 21.4f*u);
                    sh.cubicTo(7.6f*u, 19.8f*u, 4.4f*u, 16.4f*u, 4.4f*u, 11.4f*u);
                    sh.lineTo(4.4f*u, 6.0f*u);
                    sh.close();
                    c.drawPath(sh, fill);
                    break;
                }
                case USER: {
                    c.drawCircle(12f*u, 8.0f*u, 4.0f*u, fill);
                    Path body = new Path();
                    body.moveTo(4.2f*u, 20.2f*u);
                    body.cubicTo(4.2f*u, 15.6f*u, 7.6f*u, 13.6f*u, 12f*u, 13.6f*u);
                    body.cubicTo(16.4f*u, 13.6f*u, 19.8f*u, 15.6f*u, 19.8f*u, 20.2f*u);
                    body.close();
                    c.drawPath(body, fill);
                    break;
                }
                case VIBRATE: {
                    stroke.setStrokeWidth(2.0f*u);
                    c.drawRoundRect(new RectF(7.6f*u, 4.2f*u, 16.4f*u, 19.8f*u), 2.2f*u, 2.2f*u, stroke);
                    c.drawLine(4.6f*u, 8.4f*u, 4.6f*u, 15.6f*u, stroke);
                    c.drawLine(2.2f*u, 10.2f*u, 2.2f*u, 13.8f*u, stroke);
                    c.drawLine(19.4f*u, 8.4f*u, 19.4f*u, 15.6f*u, stroke);
                    c.drawLine(21.8f*u, 10.2f*u, 21.8f*u, 13.8f*u, stroke);
                    break;
                }
                case CAMERA: {
                    Path cam = new Path();
                    cam.addRoundRect(new RectF(2.8f*u, 6.8f*u, 21.2f*u, 19.2f*u), 2.6f*u, 2.6f*u, Path.Direction.CW);
                    Path top = new Path();
                    top.moveTo(7.4f*u, 6.8f*u);
                    top.lineTo(9.2f*u, 4.2f*u);
                    top.lineTo(14.8f*u, 4.2f*u);
                    top.lineTo(16.6f*u, 6.8f*u);
                    top.close();
                    cam.op(top, Path.Op.UNION);
                    Path lens = new Path();
                    lens.addCircle(12f*u, 13.0f*u, 3.6f*u, Path.Direction.CW);
                    cam.op(lens, Path.Op.DIFFERENCE);
                    c.drawPath(cam, fill);
                    c.drawCircle(12f*u, 13.0f*u, 1.9f*u, fill);
                    break;
                }
                case IMAGE: {
                    stroke.setStrokeWidth(1.9f*u);
                    c.drawRoundRect(new RectF(3.0f*u, 4.6f*u, 21.0f*u, 19.4f*u), 2.5f*u, 2.5f*u, stroke);
                    c.drawCircle(8.4f*u, 9.6f*u, 1.7f*u, fill);
                    Path mnt = new Path();
                    mnt.moveTo(4.2f*u, 18.2f*u);
                    mnt.lineTo(9.4f*u, 12.6f*u);
                    mnt.lineTo(12.8f*u, 15.8f*u);
                    mnt.lineTo(16.2f*u, 11.4f*u);
                    mnt.lineTo(19.8f*u, 18.2f*u);
                    mnt.close();
                    c.drawPath(mnt, fill);
                    break;
                }
                case BELL: {
                    Path bell = new Path();
                    bell.moveTo(12f*u, 3.0f*u);
                    bell.cubicTo(8.3f*u, 3.0f*u, 5.8f*u, 6.0f*u, 5.8f*u, 10.0f*u);
                    bell.lineTo(5.8f*u, 14.6f*u);
                    bell.lineTo(4.0f*u, 17.0f*u);
                    bell.lineTo(20.0f*u, 17.0f*u);
                    bell.lineTo(18.2f*u, 14.6f*u);
                    bell.lineTo(18.2f*u, 10.0f*u);
                    bell.cubicTo(18.2f*u, 6.0f*u, 15.7f*u, 3.0f*u, 12f*u, 3.0f*u);
                    bell.close();
                    c.drawPath(bell, fill);
                    c.drawCircle(12f*u, 19.6f*u, 1.9f*u, fill);
                    break;
                }
                case PHONE_UPDATE: {
                    stroke.setStrokeWidth(Math.max(1.8f, s * 0.085f));
                    c.drawRoundRect(new RectF(6.2f*u, 2.8f*u, 17.8f*u, 21.2f*u), 2.4f*u, 2.4f*u, stroke);
                    c.drawLine(12f*u, 7.6f*u, 12f*u, 15.2f*u, stroke);
                    Path arr = new Path();
                    arr.moveTo(9.0f*u, 12.6f*u);
                    arr.lineTo(12f*u, 15.8f*u);
                    arr.lineTo(15.0f*u, 12.6f*u);
                    c.drawPath(arr, stroke);
                    break;
                }
                case EXTERNAL_LINK: {
                    stroke.setStrokeWidth(Math.max(1.6f, s * 0.085f));
                    Path box = new Path();
                    box.moveTo(13.2f*u, 4.8f*u);
                    box.lineTo(6.2f*u, 4.8f*u);
                    box.quadTo(4.4f*u, 4.8f*u, 4.4f*u, 6.6f*u);
                    box.lineTo(4.4f*u, 17.8f*u);
                    box.quadTo(4.4f*u, 19.6f*u, 6.2f*u, 19.6f*u);
                    box.lineTo(17.4f*u, 19.6f*u);
                    box.quadTo(19.2f*u, 19.6f*u, 19.2f*u, 17.8f*u);
                    box.lineTo(19.2f*u, 10.8f*u);
                    c.drawPath(box, stroke);
                    c.drawLine(11.4f*u, 12.6f*u, 19.4f*u, 4.6f*u, stroke);
                    Path head = new Path();
                    head.moveTo(14.8f*u, 4.6f*u);
                    head.lineTo(19.4f*u, 4.6f*u);
                    head.lineTo(19.4f*u, 9.2f*u);
                    c.drawPath(head, stroke);
                    break;
                }
                case NEW_BADGE: {
                    int layer = c.saveLayer(0, 0, s, s, null);
                    Path seal = new Path();
                    int pts = 20;
                    float cx = 12f*u, cy = 12f*u;
                    float outerR = 10.2f*u, innerR = 8.4f*u;
                    for (int i = 0; i < pts; i++) {
                        double ang = (i * Math.PI * 2.0 / pts) - Math.PI / 2.0;
                        float rad = (i % 2 == 0) ? outerR : innerR;
                        float px = cx + (float) (Math.cos(ang) * rad);
                        float py = cy + (float) (Math.sin(ang) * rad);
                        if (i == 0) seal.moveTo(px, py);
                        else seal.lineTo(px, py);
                    }
                    seal.close();
                    c.drawPath(seal, fill);
                    Paint cut = new Paint(Paint.ANTI_ALIAS_FLAG);
                    cut.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_OUT));
                    cut.setStyle(Paint.Style.STROKE);
                    cut.setStrokeCap(Paint.Cap.ROUND);
                    cut.setStrokeWidth(Math.max(1.8f, s * 0.10f));
                    c.drawLine(cx, 7.6f*u, cx, 12.8f*u, cut);
                    cut.setStyle(Paint.Style.FILL);
                    c.drawCircle(cx, 16.0f*u, 1.35f*u, cut);
                    c.restoreToCount(layer);
                    break;
                }
                case CHAI_CUP: {
                    // Warm steaming chai cup + handle + saucer
                    stroke.setStrokeWidth(Math.max(1.5f, 1.7f * u));
                    Path s1 = new Path();
                    s1.moveTo(8.0f*u, 6.8f*u);
                    s1.cubicTo(7.0f*u, 5.2f*u, 9.2f*u, 4.4f*u, 8.2f*u, 2.8f*u);
                    c.drawPath(s1, stroke);
                    Path s2 = new Path();
                    s2.moveTo(12.2f*u, 6.8f*u);
                    s2.cubicTo(11.2f*u, 5.0f*u, 13.4f*u, 4.2f*u, 12.4f*u, 2.4f*u);
                    c.drawPath(s2, stroke);

                    Path cup = new Path();
                    cup.moveTo(4.6f*u, 9.2f*u);
                    cup.lineTo(15.8f*u, 9.2f*u);
                    cup.lineTo(15.2f*u, 14.2f*u);
                    cup.cubicTo(14.9f*u, 17.2f*u, 12.9f*u, 18.6f*u, 10.2f*u, 18.6f*u);
                    cup.cubicTo(7.5f*u, 18.6f*u, 5.5f*u, 17.2f*u, 5.2f*u, 14.2f*u);
                    cup.close();
                    c.drawPath(cup, fill);

                    // Rounded cup handle
                    stroke.setStrokeWidth(Math.max(1.6f, 1.9f * u));
                    c.drawArc(new RectF(13.8f*u, 10.2f*u, 19.6f*u, 15.8f*u), -85f, 175f, false, stroke);

                    // Saucer base
                    c.drawRoundRect(new RectF(3.2f*u, 19.6f*u, 17.4f*u, 21.5f*u), 1.0f*u, 1.0f*u, fill);
                    break;
                }
            }
            c.restore();
        }

        @Override public void setAlpha(int alpha) { fill.setAlpha(alpha); stroke.setAlpha(alpha); bmpPaint.setAlpha(alpha); }
        @Override public void setColorFilter(ColorFilter cf) { fill.setColorFilter(cf); stroke.setColorFilter(cf); if (cf != null) bmpPaint.setColorFilter(cf); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }
}

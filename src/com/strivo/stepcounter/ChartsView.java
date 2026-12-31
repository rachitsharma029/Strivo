package com.strivo.stepcounter;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;
import java.text.NumberFormat;
import java.util.Locale;

public class ChartsView {

    // 7-segment horizontal streak bar (matches top of Stats screenshot)
    public static class StreakBarView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private int filled = 0;
        private int accent = Color.parseColor("#E30512");
        private int track = Color.parseColor("#2A2A2A");

        public StreakBarView(Context c) {
            super(c);
        }

        public void setData(int streakDays, int accentColor, int trackColor) {
            this.filled = Math.max(0, Math.min(7, streakDays));
            this.accent = accentColor;
            this.track = trackColor;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas c) {
            float d = getResources().getDisplayMetrics().density;
            float w = getWidth(), h = getHeight();
            float gap = 5f * d;
            float segW = (w - gap * 6f) / 7f;
            float r = h / 2f;
            for (int i = 0; i < 7; i++) {
                paint.setColor(i < filled ? accent : track);
                float x = i * (segW + gap);
                rect.set(x, 0, x + segW, h);
                c.drawRoundRect(rect, r, r, paint);
            }
        }
    }

    // Tall vertical rounded pill bar chart for ACTIVITY card (7 days, tappable)
    public static class ActivityBarChartView extends View {
        public interface OnBarTap { void onTap(int index); }

        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint txt = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private int[] values = new int[7];
        private String[] labels = new String[]{"W", "T", "F", "S", "S", "M", "T"};
        private int goal = 10000;
        private int accent = Color.parseColor("#E30512");
        private int track = Color.parseColor("#262626");
        private int labelColor = Color.parseColor("#888888");
        private OnBarTap listener;

        public ActivityBarChartView(Context c) {
            super(c);
            txt.setTextAlign(Paint.Align.CENTER);
            txt.setTypeface(Fonts.regular());
        }

        public void setOnBarTap(OnBarTap l) { this.listener = l; }

        public void setData(int[] values, String[] labels, int goal, int accent, int track, int labelColor) {
            this.values = values;
            this.labels = labels;
            this.goal = Math.max(100, goal);
            this.accent = accent;
            this.track = track;
            this.labelColor = labelColor;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas c) {
            int n = values.length;
            if (n == 0) return;
            float d = getResources().getDisplayMetrics().density;
            float w = getWidth(), h = getHeight();
            float labelArea = 26f * d;
            float barH = h - labelArea - 4f * d;
            float slot = w / n;
            float barW = Math.min(34f * d, slot * 0.56f);
            float radius = 8f * d;
            int max = goal;
            for (int v : values) if (v > max) max = v;

            txt.setTextSize(12f * d);
            int dimAccent = Color.argb(125, Color.red(accent), Color.green(accent), Color.blue(accent));

            for (int i = 0; i < n; i++) {
                float cx = i * slot + slot / 2f;
                float left = cx - barW / 2f;
                p.setColor(track);
                rect.set(left, 2f * d, left + barW, 2f * d + barH);
                c.drawRoundRect(rect, radius, radius, p);

                if (values[i] > 0) {
                    float frac = Math.min(1f, values[i] / (float) max);
                    float fh = Math.max(10f * d, barH * frac);
                    boolean bright = (i == n - 1) || values[i] >= goal;
                    p.setColor(bright ? accent : dimAccent);
                    rect.set(left, 2f * d + barH - fh, left + barW, 2f * d + barH);
                    c.drawRoundRect(rect, radius, radius, p);
                }
                txt.setColor(i == n - 1 ? accent : labelColor);
                c.drawText(labels[i], cx, h - 6f * d, txt);
            }
        }

        @Override
        public boolean onTouchEvent(MotionEvent ev) {
            if (ev.getAction() == MotionEvent.ACTION_UP && listener != null && values.length > 0) {
                int idx = Math.max(0, Math.min(values.length - 1, (int) (ev.getX() / (getWidth() / (float) values.length))));
                listener.onTap(idx);
                return true;
            }
            return listener != null;
        }
    }

    // Horizontal rounded Walk vs Run segmented bar (TODAY BREAKDOWN)
    public static class BreakdownBarView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private int walk = 0, run = 0;
        private int accent = Color.parseColor("#E30512");
        private int runColor = Color.parseColor("#F59E0B");
        private int track = Color.parseColor("#2A2A2A");

        public BreakdownBarView(Context c) { super(c); }

        public void setData(int walk, int run, int accent, int track) {
            this.walk = Math.max(0, walk);
            this.run = Math.max(0, run);
            this.accent = accent;
            this.track = track;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), r = h / 2f;
            p.setColor(track);
            rect.set(0, 0, w, h);
            c.drawRoundRect(rect, r, r, p);
            int total = walk + run;
            if (total <= 0) return;
            float walkW = w * (walk / (float) total);
            if (walk > 0) {
                p.setColor(accent);
                rect.set(0, 0, Math.max(h, walkW), h);
                c.drawRoundRect(rect, r, r, p);
            }
            if (run > 0) {
                p.setColor(runColor);
                float startX = Math.max(0, walkW - (walk > 0 ? r * 0.4f : 0));
                rect.set(startX, 0, w, h);
                c.drawRoundRect(rect, r, r, p);
            }
        }
    }

    // 4-column slim pill vertical distribution chart (NIGHT / MORNING / AFTERNOON / EVENING)
    public static class HourlyDistView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint countTxt = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF trackRect = new RectF();
        private final RectF fillRect = new RectF();
        private final Path clipPath = new Path();
        private final NumberFormat nf = NumberFormat.getIntegerInstance(Locale.getDefault());
        private int[] buckets = new int[4];
        private int accent = Color.parseColor("#E30512");
        private int track = Color.parseColor("#2A2A2A");
        private int textColor = Color.WHITE;

        public HourlyDistView(Context c) {
            super(c);
            countTxt.setTextAlign(Paint.Align.CENTER);
            countTxt.setTypeface(Fonts.medium());
        }

        public void setData(int[] buckets, int accent, int track, int textColor) {
            this.buckets = buckets != null ? buckets : new int[4];
            this.accent = accent;
            this.track = track;
            this.textColor = textColor;
            countTxt.setTypeface(Fonts.medium());
            invalidate();
        }

        @Override
        protected void onDraw(Canvas c) {
            float d = getResources().getDisplayMetrics().density;
            float w = getWidth(), h = getHeight();
            float topPad = 24f * d;
            float barH = Math.max(0f, h - topPad - 4f * d);
            float barW = 14f * d;
            float r = barW / 2f;
            float slot = w / 4f;
            int max = 1;
            int count = Math.min(4, buckets.length);
            for (int i = 0; i < count; i++) {
                if (buckets[i] > max) max = buckets[i];
            }

            countTxt.setColor(textColor);
            for (int i = 0; i < count; i++) {
                int val = Math.max(0, buckets[i]);
                float cx = i * slot + slot / 2f;
                float textSp = val >= 100000 ? 9.5f : val >= 10000 ? 11f : 12f;
                countTxt.setTextSize(textSp * d);
                c.drawText(nf.format(val), cx, 15f * d, countTxt);

                float left = cx - barW / 2f;
                trackRect.set(left, topPad, left + barW, topPad + barH);
                p.setColor(track);
                c.drawRoundRect(trackRect, r, r, p);

                // Only draw accent fill when steps > 0; clip inside track capsule so small bars never bulge
                if (val > 0 && barH > 0f) {
                    float fh = Math.min(barH, Math.max(barW * 0.65f, barH * (val / (float) max)));
                    c.save();
                    clipPath.reset();
                    clipPath.addRoundRect(trackRect, r, r, Path.Direction.CW);
                    c.clipPath(clipPath);
                    p.setColor(accent);
                    fillRect.set(left, topPad + barH - fh, left + barW, topPad + barH);
                    c.drawRoundRect(fillRect, r, r, p);
                    c.restore();
                }
            }
        }
    }

    // Interactive Monthly Calendar Grid (touch any date to inspect exact steps)
    public static class MonthCalendarView extends View {
        public interface OnDateSelect { void onSelect(String dateKey); }

        private final Paint fillP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint strokeP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint txtP = new Paint(Paint.ANTI_ALIAS_FLAG);

        private int year;
        private int monthZeroBased;
        private int firstDayOffset; // 0 = Sunday .. 6 = Saturday
        private int daysInMonth;
        private int[] daySteps = new int[32];
        private int goal = 10000;
        private int threshold = 10000;
        private String todayKey = "";
        private String minDateKey = "";
        private String selectedKey = "";
        private int accent = Color.parseColor("#E30512");
        private int onAccent = Color.WHITE;
        private int emptyCell = Color.parseColor("#1F1F23");
        private int textPrimary = Color.WHITE;
        private int textMuted = Color.parseColor("#8A8A8E");
        private OnDateSelect listener;

        public MonthCalendarView(Context c) {
            super(c);
            strokeP.setStyle(Paint.Style.STROKE);
            txtP.setTextAlign(Paint.Align.CENTER);
        }

        public void setOnDateSelect(OnDateSelect l) { this.listener = l; }

        public void setData(int year, int monthZeroBased, int[] daySteps, int goal, int threshold,
                            String todayKey, String minDateKey, String selectedKey,
                            int accent, int onAccent, int emptyCell, int textPrimary, int textMuted) {
            this.year = year;
            this.monthZeroBased = monthZeroBased;
            this.daySteps = daySteps;
            this.goal = Math.max(100, goal);
            this.threshold = Math.max(1, threshold);
            this.todayKey = todayKey != null ? todayKey : "";
            this.minDateKey = minDateKey != null ? minDateKey : "";
            this.selectedKey = selectedKey != null ? selectedKey : "";
            this.accent = accent;
            this.onAccent = onAccent;
            this.emptyCell = emptyCell;
            this.textPrimary = textPrimary;
            this.textMuted = textMuted;

            java.util.Calendar cal = java.util.Calendar.getInstance();
            cal.clear();
            cal.set(year, monthZeroBased, 1);
            this.firstDayOffset = cal.get(java.util.Calendar.DAY_OF_WEEK) - 1;
            this.daysInMonth = cal.getActualMaximum(java.util.Calendar.DAY_OF_MONTH);
            requestLayout();
            invalidate();
        }

        private int rowCount() {
            return (int) Math.ceil((firstDayOffset + daysInMonth) / 7.0);
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            int w = MeasureSpec.getSize(widthMeasureSpec);
            float d = getResources().getDisplayMetrics().density;
            float headerH = 26f * d;
            float cellW = w / 7f;
            float cellH = Math.max(40f * d, Math.min(50f * d, cellW * 0.92f));
            int h = Math.round(headerH + rowCount() * cellH + 6f * d);
            setMeasuredDimension(w, h);
        }

        @Override
        protected void onDraw(Canvas c) {
            float d = getResources().getDisplayMetrics().density;
            float w = getWidth();
            float headerH = 26f * d;
            float cellW = w / 7f;
            float cellH = Math.max(40f * d, Math.min(50f * d, cellW * 0.92f));
            float pad = 3.5f * d;
            float r = 10f * d;

            String[] wk = {"S", "M", "T", "W", "T", "F", "S"};
            txtP.setTypeface(Fonts.medium());
            txtP.setTextSize(11f * d);
            txtP.setColor(textMuted);
            for (int col = 0; col < 7; col++) {
                c.drawText(wk[col], col * cellW + cellW / 2f, 16f * d, txtP);
            }

            txtP.setTextSize(13f * d);
            int ar = Color.red(accent), ag = Color.green(accent), ab = Color.blue(accent);

            for (int day = 1; day <= daysInMonth; day++) {
                int slot = firstDayOffset + (day - 1);
                int row = slot / 7;
                int col = slot % 7;
                float left = col * cellW + pad;
                float top = headerH + row * cellH + pad;
                float right = (col + 1) * cellW - pad;
                float bottom = headerH + (row + 1) * cellH - pad;
                RectF rf = new RectF(left, top, right, bottom);

                String key = StridePrefs.dateKeyFor(year, monthZeroBased, day);
                boolean isFuture = !todayKey.isEmpty() && key.compareTo(todayKey) > 0;
                boolean isTooOld = !minDateKey.isEmpty() && key.compareTo(minDateKey) < 0;
                boolean isToday = key.equals(todayKey);
                boolean isSelected = key.equals(selectedKey);
                int steps = (day < daySteps.length) ? daySteps[day] : 0;

                if (isFuture || isTooOld) {
                    fillP.setColor(Color.argb(60, Color.red(emptyCell), Color.green(emptyCell), Color.blue(emptyCell)));
                    c.drawRoundRect(rf, r, r, fillP);
                } else if (steps <= 0) {
                    fillP.setColor(emptyCell);
                    c.drawRoundRect(rf, r, r, fillP);
                } else if (steps >= threshold) {
                    fillP.setColor(accent);
                    c.drawRoundRect(rf, r, r, fillP);
                } else {
                    float ratio = Math.min(1f, steps / (float) goal);
                    int alpha = ratio >= 0.65f ? 175 : ratio >= 0.35f ? 115 : 65;
                    fillP.setColor(Color.argb(alpha, ar, ag, ab));
                    c.drawRoundRect(rf, r, r, fillP);
                }

                // Subtle outline for Today
                if (isToday && !isSelected) {
                    strokeP.setColor(textPrimary);
                    strokeP.setStrokeWidth(1.5f * d);
                    c.drawRoundRect(rf, r, r, strokeP);
                }
                // Strong selection ring
                if (isSelected) {
                    strokeP.setColor(steps >= threshold ? textPrimary : accent);
                    strokeP.setStrokeWidth(2.4f * d);
                    RectF selRf = new RectF(left - 0.8f * d, top - 0.8f * d, right + 0.8f * d, bottom + 0.8f * d);
                    c.drawRoundRect(selRf, r + 1f * d, r + 1f * d, strokeP);
                }

                int labelCol;
                if (isFuture || isTooOld) {
                    labelCol = Color.argb(90, Color.red(textMuted), Color.green(textMuted), Color.blue(textMuted));
                } else if (steps >= threshold) {
                    labelCol = onAccent;
                } else if (steps >= goal * 0.65f) {
                    labelCol = StridePrefs.isColorLight(accent) ? textPrimary : 0xFFFFFFFF;
                } else {
                    labelCol = steps > 0 ? textPrimary : textMuted;
                }
                txtP.setTypeface(isSelected || isToday || steps >= threshold ? Fonts.bold() : Fonts.regular());
                txtP.setColor(labelCol);
                float baseY = (top + bottom) / 2f - (txtP.ascent() + txtP.descent()) / 2f - (steps > 0 && !isFuture && !isTooOld ? 2.5f * d : 0);
                c.drawText(String.valueOf(day), (left + right) / 2f, baseY, txtP);

                // Small progress dot under day number when user walked that day
                if (steps > 0 && !isFuture && !isTooOld) {
                    fillP.setColor(steps >= threshold ? onAccent : accent);
                    float dotR = steps >= threshold ? 2.1f * d : 1.7f * d;
                    c.drawCircle((left + right) / 2f, bottom - 5.5f * d, dotR, fillP);
                }
            }
        }

        @Override
        public boolean onTouchEvent(MotionEvent ev) {
            if (ev.getAction() == MotionEvent.ACTION_UP && listener != null) {
                float d = getResources().getDisplayMetrics().density;
                float headerH = 26f * d;
                float cellW = getWidth() / 7f;
                float cellH = Math.max(40f * d, Math.min(50f * d, cellW * 0.92f));
                float y = ev.getY() - headerH;
                if (y < 0) return false;
                int col = Math.max(0, Math.min(6, (int) (ev.getX() / cellW)));
                int row = (int) (y / cellH);
                int day = row * 7 + col - firstDayOffset + 1;
                if (day >= 1 && day <= daysInMonth) {
                    String key = StridePrefs.dateKeyFor(year, monthZeroBased, day);
                    boolean isFuture = !todayKey.isEmpty() && key.compareTo(todayKey) > 0;
                    boolean isTooOld = !minDateKey.isEmpty() && key.compareTo(minDateKey) < 0;
                    if (!isFuture && !isTooOld) {
                        selectedKey = key;
                        invalidate();
                        listener.onSelect(key);
                        return true;
                    }
                }
            }
            return listener != null;
        }
    }

    // 53-week (1-year) compact contribution heatmap — tap any day square to inspect
    public static class YearHeatmapView extends View {
        public interface OnDateSelect { void onSelect(String dateKey); }

        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint txt = new Paint(Paint.ANTI_ALIAS_FLAG);

        private String[] cellKeys = new String[0];
        private int[] cellSteps = new int[0];
        private int numCols = 53;
        private int goal = 10000;
        private int threshold = 10000;
        private String todayKey = "";
        private String selectedKey = "";
        private int accent = Color.parseColor("#E30512");
        private int emptyCell = Color.parseColor("#1F1F23");
        private int textPrimary = Color.WHITE;
        private int textMuted = Color.parseColor("#8A8A8E");
        private OnDateSelect listener;

        public YearHeatmapView(Context c) {
            super(c);
            ring.setStyle(Paint.Style.STROKE);
        }

        public void setOnDateSelect(OnDateSelect l) { this.listener = l; }

        public void setData(String todayKey, StridePrefs sp, String selectedKey,
                            int accent, int emptyCell, int textPrimary, int textMuted) {
            this.todayKey = todayKey;
            this.selectedKey = selectedKey != null ? selectedKey : "";
            this.goal = sp.getGoal();
            this.threshold = sp.getStreakThreshold();
            this.accent = accent;
            this.emptyCell = emptyCell;
            this.textPrimary = textPrimary;
            this.textMuted = textMuted;

            // Align end of grid to Saturday of current week; start ~52 weeks earlier (365+ days)
            java.util.Calendar end = java.util.Calendar.getInstance();
            int dow = end.get(java.util.Calendar.DAY_OF_WEEK); // 1=Sun..7=Sat
            String startKey = StridePrefs.shiftKey(todayKey, -(364 + (dow - 1)));
            int totalSlots = 365 + (dow - 1);
            numCols = (int) Math.ceil(totalSlots / 7.0);
            cellKeys = new String[numCols * 7];
            cellSteps = new int[numCols * 7];
            for (int i = 0; i < cellKeys.length; i++) {
                String k = StridePrefs.shiftKey(startKey, i);
                cellKeys[i] = k;
                cellSteps[i] = sp.getStepsForDay(k);
            }
            requestLayout();
            invalidate();
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            float d = getResources().getDisplayMetrics().density;
            float cell = 12f * d;
            float gap = 3f * d;
            int w = Math.round(numCols * (cell + gap) + 8f * d);
            int h = Math.round(20f * d + 7 * (cell + gap) + 6f * d);
            setMeasuredDimension(w, h);
        }

        @Override
        protected void onDraw(Canvas c) {
            float d = getResources().getDisplayMetrics().density;
            float cell = 12f * d;
            float gap = 3f * d;
            float topPad = 20f * d;
            float r = 2.6f * d;
            int ar = Color.red(accent), ag = Color.green(accent), ab = Color.blue(accent);

            txt.setTypeface(Fonts.regular());
            txt.setTextSize(9.5f * d);
            txt.setColor(textMuted);
            String lastMonth = "";
            String[] months = {"Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"};

            for (int col = 0; col < numCols; col++) {
                float x = 4f * d + col * (cell + gap);
                // Month label on top row when month changes
                int firstIdx = col * 7;
                if (firstIdx < cellKeys.length && cellKeys[firstIdx].length() >= 7) {
                    String mCode = cellKeys[firstIdx].substring(5, 7);
                    if (!mCode.equals(lastMonth)) {
                        lastMonth = mCode;
                        try {
                            int mi = Integer.parseInt(mCode) - 1;
                            if (mi >= 0 && mi < 12) c.drawText(months[mi], x, 13f * d, txt);
                        } catch (Exception ignored) {}
                    }
                }
                for (int row = 0; row < 7; row++) {
                    int idx = col * 7 + row;
                    if (idx >= cellKeys.length) continue;
                    String k = cellKeys[idx];
                    if (k.compareTo(todayKey) > 0) continue;
                    float y = topPad + row * (cell + gap);
                    RectF rf = new RectF(x, y, x + cell, y + cell);
                    int s = cellSteps[idx];
                    if (s <= 0) p.setColor(emptyCell);
                    else if (s >= threshold) p.setColor(accent);
                    else {
                        float ratio = Math.min(1f, s / (float) goal);
                        int alpha = ratio >= 0.65f ? 185 : ratio >= 0.35f ? 120 : 70;
                        p.setColor(Color.argb(alpha, ar, ag, ab));
                    }
                    c.drawRoundRect(rf, r, r, p);
                    if (k.equals(selectedKey)) {
                        ring.setColor(textPrimary);
                        ring.setStrokeWidth(1.8f * d);
                        c.drawRoundRect(rf, r, r, ring);
                    }
                }
            }
        }

        @Override
        public boolean onTouchEvent(MotionEvent ev) {
            if (ev.getAction() == MotionEvent.ACTION_UP && listener != null && cellKeys.length > 0) {
                float d = getResources().getDisplayMetrics().density;
                float cell = 12f * d;
                float gap = 3f * d;
                float topPad = 20f * d;
                int col = (int) ((ev.getX() - 4f * d) / (cell + gap));
                int row = (int) ((ev.getY() - topPad) / (cell + gap));
                if (col >= 0 && col < numCols && row >= 0 && row < 7) {
                    int idx = col * 7 + row;
                    if (idx >= 0 && idx < cellKeys.length && cellKeys[idx].compareTo(todayKey) <= 0) {
                        selectedKey = cellKeys[idx];
                        invalidate();
                        listener.onSelect(selectedKey);
                        return true;
                    }
                }
            }
            return listener != null;
        }
    }

    // Glowing circular progress arc ring (for Ring Dashboard & Minimal Ring themes)
    public static class ProgressRingView extends View {
        private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint arcPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float progress = 0f;
        private int accent = Color.parseColor("#E30512");
        private int track = Color.parseColor("#242428");

        public ProgressRingView(Context c) {
            super(c);
            trackPaint.setStyle(Paint.Style.STROKE);
            trackPaint.setStrokeCap(Paint.Cap.ROUND);
            arcPaint.setStyle(Paint.Style.STROKE);
            arcPaint.setStrokeCap(Paint.Cap.ROUND);
            glowPaint.setStyle(Paint.Style.STROKE);
            glowPaint.setStrokeCap(Paint.Cap.ROUND);
        }

        public void setData(float progress, int accent, int track) {
            this.progress = Math.max(0f, Math.min(1f, progress));
            this.accent = accent;
            this.track = track;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas c) {
            float d = getResources().getDisplayMetrics().density;
            float size = Math.min(getWidth(), getHeight());
            if (size <= 0) return;
            float strokeW = Math.max(10f * d, size * 0.056f);
            float pad = strokeW * 1.15f;
            float left = (getWidth() - size) / 2f + pad;
            float top = (getHeight() - size) / 2f + pad;
            RectF oval = new RectF(left, top, left + size - pad * 2f, top + size - pad * 2f);

            trackPaint.setStrokeWidth(strokeW);
            trackPaint.setColor(track);
            c.drawArc(oval, 135f, 270f, false, trackPaint);

            float sweep = Math.max(progress > 0f ? 6f : 0f, 270f * progress);
            if (sweep > 0f) {
                glowPaint.setStrokeWidth(strokeW * 1.85f);
                glowPaint.setColor(Color.argb(58, Color.red(accent), Color.green(accent), Color.blue(accent)));
                c.drawArc(oval, 135f, sweep, false, glowPaint);

                arcPaint.setStrokeWidth(strokeW);
                arcPaint.setColor(accent);
                c.drawArc(oval, 135f, sweep, false, arcPaint);
            }
        }
    }
}

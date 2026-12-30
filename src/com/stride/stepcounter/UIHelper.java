package com.stride.stepcounter;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

public class UIHelper {
    public static int dp(Context c, float val) {
        return Math.round(val * c.getResources().getDisplayMetrics().density);
    }

    public static GradientDrawable roundRect(int fill, float radiusPx) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(fill);
        gd.setCornerRadius(radiusPx);
        return gd;
    }

    public static GradientDrawable roundRectStroke(int fill, float radiusPx, int strokeColor, int strokePx) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(fill);
        gd.setCornerRadius(radiusPx);
        gd.setStroke(strokePx, strokeColor);
        return gd;
    }

    public static GradientDrawable circle(int fill, int strokeColor, int strokePx) {
        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.OVAL);
        gd.setColor(fill);
        if (strokePx > 0) gd.setStroke(strokePx, strokeColor);
        return gd;
    }

    public static LinearLayout.LayoutParams llMatchWrap() {
        return new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
    }

    public static LinearLayout.LayoutParams llMatchWrapMargin(Context c, int l, int t, int r, int b) {
        LinearLayout.LayoutParams lp = llMatchWrap();
        lp.setMargins(dp(c, l), dp(c, t), dp(c, r), dp(c, b));
        return lp;
    }

    public static TextView label(Context c, String text, float sp, int color, android.graphics.Typeface tf) {
        TextView tv = new TextView(c);
        tv.setText(text);
        tv.setTextSize(sp);
        tv.setTextColor(color);
        tv.setTypeface(tf);
        return tv;
    }

    public static LinearLayout sectionHeader(Context c, Icons.Kind icon, String title, int accent, int muted) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams lp = llMatchWrap();
        lp.setMargins(dp(c, 4), dp(c, 22), dp(c, 4), dp(c, 10));
        row.setLayoutParams(lp);

        View iv = new View(c);
        int sz = dp(c, 18);
        iv.setBackground(Icons.of(icon, accent, sz));
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(sz, sz);
        ilp.rightMargin = dp(c, 10);
        row.addView(iv, ilp);

        TextView tv = label(c, title, 12.5f, muted, Fonts.regular());
        tv.setLetterSpacing(0.12f);
        row.addView(tv);
        return row;
    }

    // Chunky pill toggle matching reference screenshots (solid accent pill when ON, muted dark pill when OFF)
    public static class PillSwitch extends View {
        public interface OnToggle { void onChange(boolean checked); }

        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private boolean checked = false;
        private int accent = Color.parseColor("#E30512");
        private int offColor = Color.parseColor("#2A2A2D");
        private OnToggle listener;

        public PillSwitch(Context c) {
            super(c);
            setClickable(true);
            setOnClickListener(v -> {
                checked = !checked;
                invalidate();
                if (listener != null) listener.onChange(checked);
            });
        }

        public void configure(boolean checked, int accent, int offColor, OnToggle l) {
            this.checked = checked;
            this.accent = accent;
            this.offColor = offColor;
            this.listener = l;
            invalidate();
        }

        public boolean isChecked() { return checked; }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), r = h / 2f;
            p.setColor(checked ? accent : offColor);
            c.drawRoundRect(new RectF(0, 0, w, h), r, r, p);
            if (!checked) {
                float pad = 4f * getResources().getDisplayMetrics().density;
                float tr = (h - pad * 2f) / 2f;
                p.setColor(Color.argb(95, 255, 255, 255));
                c.drawCircle(pad + tr, h / 2f, tr, p);
            } else {
                // Clean subtle highlight matching the solid red pill toggle in screenshot 3
                float pad = 4f * getResources().getDisplayMetrics().density;
                float tr = (h - pad * 2f) / 2f;
                p.setColor(Color.argb(40, 255, 255, 255));
                c.drawCircle(w - pad - tr, h / 2f, tr, p);
            }
        }
    }
}

package com.strivo.stepcounter;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.View;

public class WaveFillView extends View {
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float currentProgress = 0f;
    private int accentColor = Color.parseColor("#E30512");

    public WaveFillView(Context context) {
        super(context);
        fillPaint.setStyle(Paint.Style.FILL);
        setAccentColor(accentColor);
    }

    public void setAccentColor(int color) {
        this.accentColor = color;
        fillPaint.setColor(color);
        invalidate();
    }

    public void setProgress(float progress, boolean animate) {
        this.currentProgress = Math.max(0f, Math.min(1f, progress));
        invalidate();
    }

    public float getCurrentProgress() {
        return currentProgress;
    }

    public void setAnimating(boolean active) {
        // Static flat fill — no continuous fluid wave animation
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        // Completely filled when goal complete (100%)
        if (currentProgress >= 0.999f) {
            canvas.drawRect(0, 0, w, h, fillPaint);
            return;
        }

        // Crisp flat horizontal accent fill rising from bottom with zero fluid wave animation
        float density = getResources().getDisplayMetrics().density;
        float minBar = 4f * density;
        float baseHeight = currentProgress <= 0.008f ? minBar : Math.max(minBar, h * currentProgress);
        canvas.drawRect(0, h - baseHeight, w, h, fillPaint);
    }
}


package com.elantra.assistant;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.SweepGradient;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.animation.LinearInterpolator;

public class EdgeLightView extends View {

    private Paint edgePaint;
    private Paint innerGlowPaint;
    private RectF borderRect = new RectF();
    private Matrix rotateMatrix = new Matrix();
    private float angle = 0f;
    private boolean isShowing = false;
    private boolean isPersistent = false;

    private int[] currentColors = new int[]{
            Color.parseColor("#00A8FF"),
            Color.parseColor("#00E5FF"),
            Color.parseColor("#0055FF"),
            Color.parseColor("#00A8FF")
    };

    private Handler hideHandler = new Handler(Looper.getMainLooper());
    private Runnable hideRunnable = new Runnable() {
        @Override
        public void run() {
            if (!isPersistent) {
                isShowing = false;
                invalidate();
            }
        }
    };

    public EdgeLightView(Context context) {
        super(context);
        init();
    }

    private void init() {
        setLayerType(LAYER_TYPE_SOFTWARE, null);

        edgePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        edgePaint.setStyle(Paint.Style.STROKE);
        edgePaint.setStrokeWidth(14f);
        edgePaint.setMaskFilter(new BlurMaskFilter(12f, BlurMaskFilter.Blur.NORMAL));

        innerGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        innerGlowPaint.setStyle(Paint.Style.STROKE);
        innerGlowPaint.setStrokeWidth(5f);

        ValueAnimator animator = ValueAnimator.ofFloat(0f, 360f);
        animator.setDuration(3000);
        animator.setRepeatCount(ValueAnimator.INFINITE);
        animator.setInterpolator(new LinearInterpolator());
        animator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                if (isShowing) {
                    angle = (float) animation.getAnimatedValue();
                    invalidate();
                }
            }
        });
        animator.start();
    }

    public void showAppTheme(String appType, boolean persistent) {
        this.isPersistent = persistent;
        hideHandler.removeCallbacks(hideRunnable);

        if ("youtube".equals(appType)) {
            currentColors = new int[]{
                    Color.parseColor("#FF0000"),
                    Color.parseColor("#FF5252"),
                    Color.parseColor("#B71C1C"),
                    Color.parseColor("#FF0000")
            };
        } else if ("maps".equals(appType)) {
            currentColors = new int[]{
                    Color.parseColor("#00E676"),
                    Color.parseColor("#00B0FF"),
                    Color.parseColor("#FFD600"),
                    Color.parseColor("#00E676")
            };
        } else if ("music".equals(appType) || "radio".equals(appType)) {
            currentColors = new int[]{
                    Color.parseColor("#D500F9"),
                    Color.parseColor("#00E5FF"),
                    Color.parseColor("#651FFF"),
                    Color.parseColor("#D500F9")
            };
        } else if ("call".equals(appType)) {
            currentColors = new int[]{
                    Color.parseColor("#00E676"),
                    Color.parseColor("#69F0AE"),
                    Color.parseColor("#00C853"),
                    Color.parseColor("#00E676")
            };
        } else if ("sport".equals(appType)) {
            currentColors = new int[]{
                    Color.parseColor("#E60012"),
                    Color.parseColor("#FF1744"),
                    Color.parseColor("#D50000"),
                    Color.parseColor("#E60012")
            };
        } else {
            currentColors = new int[]{
                    Color.parseColor("#00A8FF"),
                    Color.parseColor("#00E5FF"),
                    Color.parseColor("#2979FF"),
                    Color.parseColor("#00A8FF")
            };
        }

        isShowing = true;
        invalidate();

        if (!persistent) {
            hideHandler.postDelayed(hideRunnable, 6000);
        }
    }

    public void hideEdgeLight() {
        isPersistent = false;
        isShowing = false;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (!isShowing) return;

        float w = getWidth();
        float h = getHeight();
        float pad = 7f;
        borderRect.set(pad, pad, w - pad, h - pad);

        SweepGradient sweep = new SweepGradient(w / 2f, h / 2f, currentColors, null);
        rotateMatrix.setRotate(angle, w / 2f, h / 2f);
        sweep.setLocalMatrix(rotateMatrix);

        edgePaint.setShader(sweep);
        innerGlowPaint.setShader(sweep);

        canvas.drawRoundRect(borderRect, 24f, 24f, edgePaint);
        canvas.drawRoundRect(borderRect, 24f, 24f, innerGlowPaint);
    }
}

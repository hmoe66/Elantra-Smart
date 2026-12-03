package com.elantra.assistant;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;
import android.view.animation.LinearInterpolator;

public class HyundaiOrbView extends View {

    public static final int STATE_IDLE = 0;
    public static final int STATE_LISTENING = 1;
    public static final int STATE_SPEAKING = 2;
    public static final int STATE_SPORT = 3;

    private int modeColor = Color.parseColor("#00A8FF");
    private int currentState = STATE_IDLE;
    private boolean isMiniButton = false;

    private float voiceLevel = 0f;
    private float pulsePhase = 0f;
    private float blinkProgress = 0f;
    private long lastBlinkTime = 0;
    private boolean isBlinking = false;

    private Paint glowPaint;
    private Paint corePaint;
    private Paint rimPaint;
    private Paint facePaint;
    private Paint highlightPaint;

    private Path mouthPath = new Path();
    private RectF eyeRect = new RectF();

    public HyundaiOrbView(Context context) {
        super(context);
        init();
    }

    private void init() {
        setLayerType(LAYER_TYPE_SOFTWARE, null);

        glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        corePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        rimPaint.setStyle(Paint.Style.STROKE);

        facePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        facePaint.setColor(Color.WHITE);
        facePaint.setStyle(Paint.Style.STROKE);
        facePaint.setStrokeCap(Paint.Cap.ROUND);

        highlightPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        highlightPaint.setColor(Color.argb(90, 255, 255, 255));

        ValueAnimator animator = ValueAnimator.ofFloat(0f, (float) (Math.PI * 2));
        animator.setDuration(2400);
        animator.setRepeatCount(ValueAnimator.INFINITE);
        animator.setInterpolator(new LinearInterpolator());
        animator.addUpdateListener(animation -> {
            pulsePhase = (float) animation.getAnimatedValue();
            updateBlink();
            invalidate();
        });
        animator.start();
    }

    private void updateBlink() {
        long now = System.currentTimeMillis();
        if (!isBlinking && now - lastBlinkTime > 3200) {
            isBlinking = true;
            lastBlinkTime = now;
        }
        if (isBlinking) {
            long elapsed = now - lastBlinkTime;
            if (elapsed < 150) {
                blinkProgress = elapsed / 150f;
            } else if (elapsed < 300) {
                blinkProgress = 1f - ((elapsed - 150f) / 150f);
            } else {
                blinkProgress = 0f;
                isBlinking = false;
            }
        }
    }

    public void setMiniButton(boolean mini) {
        this.isMiniButton = mini;
        invalidate();
    }

    public void setModeColor(int color) {
        this.modeColor = color;
        invalidate();
    }

    public void setState(int state) {
        this.currentState = state;
        invalidate();
    }

    public void updateVoiceLevel(float rmsdB) {
        float target = Math.max(0f, Math.min(12f, rmsdB));
        this.voiceLevel = this.voiceLevel * 0.6f + target * 0.4f;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float maxRadius = Math.min(cx, cy);

        float breath = (float) Math.sin(pulsePhase) * (isMiniButton ? 2.5f : 5f);
        float voiceBoost = isMiniButton ? 0f : (voiceLevel * 1.6f);
        float baseRadius = maxRadius * (isMiniButton ? 0.68f : 0.64f) + breath + voiceBoost;

        int r = Color.red(modeColor);
        int g = Color.green(modeColor);
        int b = Color.blue(modeColor);

        // 1. الهالة الخارجية المتوهجة
        RadialGradient outerGlow = new RadialGradient(
                cx, cy, maxRadius,
                new int[]{
                        Color.argb(140, r, g, b),
                        Color.argb(55, r, g, b),
                        Color.TRANSPARENT
                },
                new float[]{0.5f, 0.8f, 1.0f},
                Shader.TileMode.CLAMP
        );
        glowPaint.setShader(outerGlow);
        canvas.drawCircle(cx, cy, maxRadius, glowPaint);

        // 2. جسم الكرة الزجاجي ثلاثي الأبعاد
        RadialGradient coreGradient = new RadialGradient(
                cx - baseRadius * 0.25f,
                cy - baseRadius * 0.25f,
                baseRadius * 1.3f,
                new int[]{
                        Color.argb(230, Math.min(255, r + 130), Math.min(255, g + 130), Math.min(255, b + 130)),
                        Color.argb(215, r, g, b),
                        Color.argb(245, r / 3, g / 3, b / 2)
                },
                new float[]{0.0f, 0.65f, 1.0f},
                Shader.TileMode.CLAMP
        );
        corePaint.setShader(coreGradient);
        canvas.drawCircle(cx, cy, baseRadius, corePaint);

        // 3. الإطار الزجاجي المضيء للكرة
        rimPaint.setStrokeWidth(isMiniButton ? 3.5f : 5f);
        rimPaint.setColor(Color.argb(210, 210, 245, 255));
        canvas.drawCircle(cx, cy, baseRadius, rimPaint);

        // 4. لمعة الإضاءة العلوية
        canvas.drawOval(
                cx - baseRadius * 0.45f,
                cy - baseRadius * 0.72f,
                cx + baseRadius * 0.25f,
                cy - baseRadius * 0.42f,
                highlightPaint
        );

        // إذا كانت الكرة في وضع الزر العائم الصغير، لا نرسم ملامح الوجه
        if (isMiniButton) {
            return;
        }

        // 5. رسم ملامح الوجه التفاعلية للكرة الرئيسية
        drawFace(canvas, cx, cy, baseRadius);
    }

    private void drawFace(Canvas canvas, float cx, float cy, float radius) {
        float eyeOffsetX = radius * 0.34f;
        float eyeOffsetY = -radius * 0.08f;
        float eyeWidth = radius * 0.24f;
        float eyeHeight = radius * 0.20f * (1f - blinkProgress * 0.85f);

        facePaint.setStrokeWidth(radius * 0.085f);
        facePaint.setColor(Color.WHITE);
        facePaint.setShadowLayer(12f, 0f, 0f, Color.WHITE);

        if (currentState == STATE_SPORT) {
            // عيون حادة للوضع الرياضي
            canvas.drawLine(cx - eyeOffsetX - eyeWidth * 0.5f, cy + eyeOffsetY - eyeHeight * 0.4f,
                    cx - eyeOffsetX + eyeWidth * 0.5f, cy + eyeOffsetY + eyeHeight * 0.3f, facePaint);
            canvas.drawLine(cx + eyeOffsetX - eyeWidth * 0.5f, cy + eyeOffsetY + eyeHeight * 0.3f,
                    cx + eyeOffsetX + eyeWidth * 0.5f, cy + eyeOffsetY - eyeHeight * 0.4f, facePaint);
        } else {
            // عيون مبتسمة مقوسة للأعلى مطابقة للصورة
            float lookX = (currentState == STATE_LISTENING) ? (float) Math.sin(pulsePhase * 2) * (radius * 0.06f) : 0f;

            // العين اليسرى
            eyeRect.set(
                    cx - eyeOffsetX - eyeWidth * 0.5f + lookX,
                    cy + eyeOffsetY - eyeHeight * 0.5f,
                    cx - eyeOffsetX + eyeWidth * 0.5f + lookX,
                    cy + eyeOffsetY + eyeHeight * 0.5f
            );
            canvas.drawArc(eyeRect, 195f, 150f, false, facePaint);

            // العين اليمنى
            eyeRect.set(
                    cx + eyeOffsetX - eyeWidth * 0.5f + lookX,
                    cy + eyeOffsetY - eyeHeight * 0.5f,
                    cx + eyeOffsetX + eyeWidth * 0.5f + lookX,
                    cy + eyeOffsetY + eyeHeight * 0.5f
            );
            canvas.drawArc(eyeRect, 195f, 150f, false, facePaint);
        }

        // رسم الفم الصغير المبتسم في المنتصف
        float mouthY = cy + radius * 0.22f;
        float mouthWidth = radius * 0.18f;
        float mouthSmile = radius * 0.10f;

        if (currentState == STATE_SPEAKING) {
            mouthSmile += (voiceLevel * 1.2f);
        }

        mouthPath.reset();
        mouthPath.moveTo(cx - mouthWidth * 0.5f, mouthY);
        mouthPath.quadTo(cx, mouthY + mouthSmile, cx + mouthWidth * 0.5f, mouthY);
        canvas.drawPath(mouthPath, facePaint);
    }
    }

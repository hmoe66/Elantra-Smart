package com.elantra.assistant;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

public class HyundaiOrbView extends View {
    private Paint auraPaint;
    private Paint spherePaint;
    private Paint eyePaint;
    private Paint eyeGlowPaint;
    private float voiceLevel = 1.0f;
    private int themeColor = Color.parseColor("#00A8FF");

    public HyundaiOrbView(Context context) {
        super(context);
        auraPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        spherePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        
        eyePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        eyePaint.setColor(Color.WHITE);

        eyeGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        eyeGlowPaint.setColor(Color.parseColor("#B3E5FC"));
        eyeGlowPaint.setAlpha(150);
    }

    public void updateVoiceLevel(float rmsdB) {
        float normalized = Math.max(0.9f, Math.min(1.8f, 1.0f + (rmsdB / 18.0f)));
        this.voiceLevel = normalized;
        invalidate();
    }

    public void setModeColor(int color) {
        this.themeColor = color;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float baseRadius = Math.min(cx, cy) * 0.42f * voiceLevel;

        RadialGradient outerAura = new RadialGradient(
            cx, cy, baseRadius * 1.6f,
            new int[]{themeColor, Color.TRANSPARENT},
            new float[]{0.2f, 1.0f},
            Shader.TileMode.CLAMP
        );
        auraPaint.setShader(outerAura);
        canvas.drawCircle(cx, cy, baseRadius * 1.6f, auraPaint);

        RadialGradient sphereGradient = new RadialGradient(
            cx - baseRadius * 0.25f, cy - baseRadius * 0.25f, baseRadius * 1.2f,
            new int[]{Color.parseColor("#E1F5FE"), themeColor, Color.parseColor("#0A192F")},
            new float[]{0.0f, 0.55f, 1.0f},
            Shader.TileMode.CLAMP
        );
        spherePaint.setShader(sphereGradient);
        canvas.drawCircle(cx, cy, baseRadius * 0.85f, spherePaint);

        float eyeOffsetX = baseRadius * 0.26f;
        float eyeOffsetY = baseRadius * 0.05f;
        float eyeWidth = baseRadius * 0.14f;
        float eyeHeight = baseRadius * 0.08f * voiceLevel;

        RectF leftEyeGlow = new RectF(cx - eyeOffsetX - eyeWidth * 1.3f, cy + eyeOffsetY - eyeHeight * 1.4f,
                                      cx - eyeOffsetX + eyeWidth * 1.3f, cy + eyeOffsetY + eyeHeight * 1.4f);
        RectF rightEyeGlow = new RectF(cx + eyeOffsetX - eyeWidth * 1.3f, cy + eyeOffsetY - eyeHeight * 1.4f,
                                       cx + eyeOffsetX + eyeWidth * 1.3f, cy + eyeOffsetY + eyeHeight * 1.4f);
        canvas.drawOval(leftEyeGlow, eyeGlowPaint);
        canvas.drawOval(rightEyeGlow, eyeGlowPaint);

        RectF leftEye = new RectF(cx - eyeOffsetX - eyeWidth, cy + eyeOffsetY - eyeHeight,
                                  cx - eyeOffsetX + eyeWidth, cy + eyeOffsetY + eyeHeight);
        RectF rightEye = new RectF(cx + eyeOffsetX - eyeWidth, cy + eyeOffsetY - eyeHeight,
                                   cx + eyeOffsetX + eyeWidth, cy + eyeOffsetY + eyeHeight);
        canvas.drawOval(leftEye, eyePaint);
        canvas.drawOval(rightEye, eyePaint);
    }
}

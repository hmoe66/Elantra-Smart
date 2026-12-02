package com.elantra.assistant;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.View;

public class HyundaiOrbView extends View {
    private Paint glowPaint;
    private Paint ringPaint;
    private Paint corePaint;
    private Paint textPaint;
    private float voiceLevel = 1.0f;
    // اللون الأزرق الرسمي لهيونداي (Hyundai Blue / N-Blue)
    private int themeColor = Color.parseColor("#0072CE");

    public HyundaiOrbView(Context context) {
        super(context);
        glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        
        ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        ringPaint.setStyle(Paint.Style.STROKE);
        ringPaint.setStrokeWidth(6f);

        corePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textPaint.setColor(Color.WHITE);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD_ITALIC));
    }

    // تحديث نبض الكرة وحجمها حسب صوتك
    public void updateVoiceLevel(float rmsdB) {
        float normalized = Math.max(0.85f, Math.min(2.1f, 1.0f + (rmsdB / 15.0f)));
        this.voiceLevel = normalized;
        invalidate();
    }

    // تغيير لون الوضع (رياضي / مريح)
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

        // 1. الهالة الضوئية المتوهجة حول الكرة
        RadialGradient gradient = new RadialGradient(
            cx, cy, baseRadius * 1.5f,
            new int[]{themeColor, Color.TRANSPARENT},
            new float[]{0.3f, 1.0f},
            Shader.TileMode.CLAMP
        );
        glowPaint.setShader(gradient);
        canvas.drawCircle(cx, cy, baseRadius * 1.5f, glowPaint);

        // 2. حلقة خارجية ديناميكية تتسع مع الصوت
        ringPaint.setColor(Color.WHITE);
        ringPaint.setAlpha(140);
        canvas.drawCircle(cx, cy, baseRadius * 0.85f, ringPaint);

        // 3. قلب الكرة بلون هيونداي
        corePaint.setColor(themeColor);
        corePaint.setAlpha(235);
        canvas.drawCircle(cx, cy, baseRadius * 0.55f, corePaint);

        // 4. حرف H المائل المضيء في المنتصف
        textPaint.setTextSize(baseRadius * 0.65f);
        float textY = cy - ((textPaint.descent() + textPaint.ascent()) / 2f);
        canvas.drawText("H", cx, textY, textPaint);
    }
}

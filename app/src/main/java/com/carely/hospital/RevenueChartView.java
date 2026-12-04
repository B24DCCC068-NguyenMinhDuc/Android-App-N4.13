
package com.carely.hospital;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

public class RevenueChartView extends View {

    private final Paint paint =
            new Paint(Paint.ANTI_ALIAS_FLAG);

    private final float[] revenues = {
            74f, 86f, 94f, 107f, 113f, 128f
    };

    private final String[] months = {
            "T1", "T2", "T3", "T4", "T5", "T6"
    };

    public RevenueChartView(Context context) {
        super(context);
    }

    public RevenueChartView(
            Context context,
            AttributeSet attrs) {
        super(context, attrs);
    }

    public RevenueChartView(
            Context context,
            AttributeSet attrs,
            int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    private float dp(float value) {
        return value *
                getResources().getDisplayMetrics().density;
    }

    private float sp(float value) {
        return value *
                getResources().getDisplayMetrics().scaledDensity;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        float width = getWidth();
        float height = getHeight();

        float left = dp(27);
        float right = width - dp(5);

        float top = dp(10);
        float bottom = height - dp(23);

        float chartHeight = bottom - top;
        float chartWidth = right - left;

        // CAC MOC TRUC Y
        int[] ticks = {150, 100, 50, 0};

        for (int tick : ticks) {

            float y = bottom
                    - (tick / 150f) * chartHeight;

            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.parseColor("#9199A3"));
            paint.setTextSize(sp(9));
            paint.setTextAlign(Paint.Align.LEFT);

            canvas.drawText(
                    String.valueOf(tick),
                    dp(1),
                    y + dp(3),
                    paint
            );

            paint.setColor(Color.parseColor("#E7EAED"));
            paint.setStrokeWidth(dp(0.8f));

            canvas.drawLine(
                    left,
                    y,
                    right,
                    y,
                    paint
            );
        }

        // VE 6 COT DOANH THU
        float cell = chartWidth / revenues.length;
        float barWidth = Math.min(dp(20), cell * 0.45f);

        for (int i = 0; i < revenues.length; i++) {

            float centerX =
                    left + cell * (i + 0.5f);

            float barHeight =
                    (revenues[i] / 150f) * chartHeight;

            float barTop = bottom - barHeight;

            paint.setColor(Color.parseColor("#9AEFDF"));
            paint.setStyle(Paint.Style.FILL);

            RectF bar = new RectF(
                    centerX - barWidth / 2,
                    barTop,
                    centerX + barWidth / 2,
                    bottom
            );

            canvas.drawRoundRect(
                    bar,
                    dp(3),
                    dp(3),
                    paint
            );

            // TEN THANG
            paint.setColor(Color.parseColor("#9199A3"));
            paint.setTextSize(sp(10));
            paint.setTextAlign(Paint.Align.CENTER);

            canvas.drawText(
                    months[i],
                    centerX,
                    bottom + dp(16),
                    paint
            );
        }
    }
}

package com.reciclash.app.ui.common;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.reciclash.app.R;

/**
 * Fondo de puntos en cuadrícula. Reemplaza el {@code radial-gradient} repetido que la
 * simulación HTML usaba para el visor de cámara y el mapa del campus.
 */
public class DotGridView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float dotRadius;
    private float spacing;

    public DotGridView(@NonNull Context context) {
        this(context, null);
    }

    public DotGridView(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        float density = getResources().getDisplayMetrics().density;
        int color = Color.BLACK;
        dotRadius = density;
        spacing = 16 * density;
        if (attrs != null) {
            TypedArray a = context.obtainStyledAttributes(attrs, R.styleable.DotGridView);
            try {
                color = a.getColor(R.styleable.DotGridView_dotColor, color);
                dotRadius = a.getDimension(R.styleable.DotGridView_dotRadius, dotRadius);
                spacing = a.getDimension(R.styleable.DotGridView_dotSpacing, spacing);
            } finally {
                a.recycle();
            }
        }
        paint.setColor(color);
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        if (spacing <= 0) return;
        for (float y = spacing / 2; y < getHeight(); y += spacing) {
            for (float x = spacing / 2; x < getWidth(); x += spacing) {
                canvas.drawCircle(x, y, dotRadius, paint);
            }
        }
    }
}

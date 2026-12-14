// SPDX-License-Identifier: GPL-3.0-or-later
package uk.blackyt.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

/** Locally drawn sleeves. Station cards need neither an image service nor a network request. */
final class RadarArtwork extends View {
    private static final int[] COLORS = {0xffc3ef74, 0xfff5aa96, 0xffb4c9fc, 0xfff6d372, 0xffd5b9ff, 0xff8fe4d2};
    private static final int[] HEIGHTS = {14, 26, 37, 25, 45, 37, 20, 32, 19, 11};
    private static final int INK = 0xff13201c;
    private final Paint brush = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path wave = new Path();
    private final int style;

    public RadarArtwork(Context context) { this(context, "rinse"); }

    RadarArtwork(Context context, String id) {
        super(context);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        switch (id) {
            case "rinse": style = 0; break;
            case "nts": style = 1; break;
            case "worldwide": style = 2; break;
            case "unsigned": style = 3; break;
            default: style = Math.floorMod(id.hashCode(), COLORS.length);
        }
        for (int i=0; i<10; i++) {
            int y = 20 + i * 9;
            wave.moveTo(0, y);
            wave.quadTo(30, y-37, 60, y);
            wave.quadTo(90, y+37, 120, y);
        }
    }

    int accent() { return COLORS[style]; }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.save();
        canvas.scale(getWidth() / 120f, getHeight() / 120f);
        brush.setStyle(Paint.Style.FILL);
        brush.setColor(accent());
        canvas.drawRoundRect(0, 0, 120, 120, 15, 15, brush);
        brush.setColor(INK);
        canvas.save();
        switch (style % 4) {
            case 0:
                canvas.rotate(-46, 60, 60);
                brush.setStyle(Paint.Style.STROKE);
                brush.setStrokeWidth(2.6f);
                for (int i=0; i<9; i++) {
                    int w = 31 + i*4, h = 9 + i*3;
                    canvas.drawOval(60-w, 60-h, 60+w, 60+h, brush);
                }
                break;
            case 1:
                for (int i=0; i<10; i++) {
                    canvas.drawOval(47, 5, 73, 60, brush);
                    canvas.rotate(36, 60, 60);
                }
                break;
            case 2:
                brush.setStyle(Paint.Style.STROKE);
                brush.setStrokeWidth(5);
                canvas.drawPath(wave, brush);
                break;
            default:
                for (int i=0; i<HEIGHTS.length; i++) {
                    int x = 12 + 10*i;
                    canvas.drawRoundRect(x, 60-HEIGHTS[i], x+6, 60+HEIGHTS[i], 3, 3, brush);
                }
        }
        canvas.restore();
        brush.setStyle(Paint.Style.FILL);
        canvas.drawCircle(60, 60, 16, brush);
        brush.setColor(accent());
        canvas.drawCircle(60, 60, 8, brush);
        brush.setColor(INK);
        canvas.drawCircle(60, 60, 2.5f, brush);
        canvas.restore();
    }
}

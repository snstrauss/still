package dev.still;

import android.graphics.*;
import android.view.View;

import java.util.Random;

/** A quiet lake in a 360 × 174 print, with a changing sky at night. */
final class Lake extends View {
    private final boolean dark;
    private final Picture lake = new Picture();
    private final Paint brush = new Paint(Paint.ANTI_ALIAS_FLAG);

    public Lake(android.content.Context context) {
        super(context);
        Screen screen = (Screen) context;
        dark = screen.night;
        paintLake(lake.beginRecording(360, 174));
        lake.endRecording();
        setBackground(screen.shape(screen.tint, 22));
        setClipToOutline(true);
    }

    private void fill(Canvas c, Path path, int light, int night) {
        brush.setColor(dark ? night : light);
        c.drawPath(path, brush);
    }

    @Override
    protected void onDraw(Canvas c) {
        c.scale(getWidth() / 360f, getHeight() / 174f);
        c.drawPicture(lake);
    }

    private void paintLake(Canvas c) {
        brush.setShader(
                new LinearGradient(
                        0,
                        0,
                        0,
                        130,
                        dark ? 0xff16303c : 0xffc9dfd9,
                        dark ? 0xff696477 : 0xffffe4bd,
                        Shader.TileMode.CLAMP));
        c.drawRect(0, 0, 360, 174, brush);
        brush.setShader(null);
        brush.setColor(dark ? 0xffffe6c1 : 0xffff955d);
        c.drawCircle(254, 67, 32, brush);
        Path far = new Path();
        far.moveTo(0, 99);
        far.cubicTo(54, 80, 84, 113, 150, 87);
        far.cubicTo(190, 69, 190, 93, 232, 89);
        far.cubicTo(280, 86, 295, 50, 360, 56);
        far.lineTo(360, 130);
        far.lineTo(0, 130);
        fill(c, far, 0xff98b7a8, 0xff455a67);
        Path near = new Path();
        near.moveTo(0, 75);
        near.cubicTo(75, 76, 122, 111, 217, 110);
        near.lineTo(360, 117);
        near.lineTo(0, 125);
        fill(c, near, 0xff5d9082, 0xff304e50);
        brush.setColor(dark ? 0xff405960 : 0xffb7d8ca);
        c.drawRect(0, 112, 360, 174, brush);
        Random rng = new Random(190);
        for (int i = 0; i < 165; i++) {
            float y = 113 + rng.nextFloat() * 60;
            brush.setColor(i % 2 == 0 ? 0x36fff5d0 : 0x203c6c65);
            float x = rng.nextFloat() * 360;
            c.drawRect(x, y, x + 4 + rng.nextFloat() * 40, y + 0.8f, brush);
        }
        brush.setColor(dark ? 0xffacaa97 : 0xffffe4b3);
        for (int i = 0; i < 15; i++) {
            float width = (16 - i) * (1 + rng.nextFloat());
            float x = 254 + rng.nextFloat() * 14 - 7;
            c.drawRect(x - width, 113 + i * 3, x + width, 114.4f + i * 3, brush);
        }
        Path bank = new Path();
        bank.moveTo(360, 74);
        bank.cubicTo(295, 78, 277, 109, 179, 111);
        bank.lineTo(360, 116);
        fill(c, bank, 0xff376f62, 0xff203f40);
        Path foreground = new Path();
        foreground.moveTo(0, 109);
        foreground.cubicTo(65, 112, 104, 159, 199, 160);
        foreground.lineTo(66, 166);
        foreground.lineTo(100, 174);
        foreground.lineTo(0, 174);
        for (int i = 0; i < 92; i++) {
            float x = rng.nextFloat() * 116, y = 115 + x * 0.34f;
            float h = (6 + rng.nextFloat() * 36) * (1 - x / 130);
            foreground.moveTo(x - h / 6, y + 4);
            foreground.lineTo(x, y - h);
            foreground.lineTo(x + h / 6, y + 4);
        }
        fill(c, foreground, 0xff1c5048, 0xff112f2e);
        brush.setColor(dark ? 0xffe2dbbe : 0xff31584e);
        brush.setStrokeWidth(1.4f);
        brush.setStyle(Paint.Style.STROKE);
        for (int i = 0; i < 3; i++) {
            int x = 157 + i * 17, y = i == 1 ? 41 : 52 - i * 2;
            Path wing = new Path();
            wing.moveTo(x - 6, y - 3);
            wing.quadTo(x - 2, y - 3, x, y);
            wing.quadTo(x + 2, y - 5, x + 6, y - 5);
            c.drawPath(wing, brush);
        }
        brush.setStyle(Paint.Style.FILL);
    }
}

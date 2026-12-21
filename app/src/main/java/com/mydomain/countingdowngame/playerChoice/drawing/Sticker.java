package com.mydomain.countingdowngame.playerChoice.drawing;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

/** Face parts to drop onto a portrait. Each is drawn around 0,0, sized for a portrait 640 across. */
enum Sticker {
    GOOGLY_EYES(0, -60, 280, 140) {
        @Override
        void draw(Canvas canvas) {
            for (int side = -1; side <= 1; side += 2) {
                circle(canvas, side * 68, 0, 60, WHITE);
                circle(canvas, side * 68 + 16, 14, 25, INK);
                spot(canvas, side * 68 + 24, 5, 8, WHITE);
            }
        }
    },
    DIZZY_EYES(0, -60, 280, 140) {
        @Override
        void draw(Canvas canvas) {
            for (int side = -1; side <= 1; side += 2) {
                circle(canvas, side * 68, 0, 60, WHITE);
                Path spiral = new Path();
                spiral.moveTo(side * 68, 0);
                for (float turn = 0; turn < 15; turn += 0.3f) {
                    float reach = turn * 3.1f;
                    spiral.lineTo(side * (68 + reach * (float) Math.cos(turn)), reach * (float) Math.sin(turn));
                }
                line(canvas, spiral, 8, INK);
            }
        }
    },
    SUNGLASSES(0, -60, 380, 130) {
        @Override
        void draw(Canvas canvas) {
            Path arms = new Path();
            arms.moveTo(-180, -38);
            arms.lineTo(180, -38);
            line(canvas, arms, 14, INK);
            for (int side = -1; side <= 1; side += 2) {
                Path lens = new Path();
                lens.moveTo(side * 16, -42);
                lens.lineTo(side * 150, -42);
                lens.cubicTo(side * 156, 70, side * 40, 76, side * 16, -42);
                lens.close();
                shape(canvas, lens, INK);
                Path shine = new Path();
                shine.moveTo(side * 83 - 30, -4);
                shine.lineTo(side * 83 - 8, -24);
                line(canvas, shine, 9, WHITE);
            }
        }
    },
    GRIN(0, 110, 240, 130) {
        @Override
        void draw(Canvas canvas) {
            Path mouth = new Path();
            mouth.moveTo(-105, -45);
            mouth.lineTo(105, -45);
            mouth.cubicTo(95, 82, -95, 82, -105, -45);
            mouth.close();
            shape(canvas, mouth, WHITE);
            canvas.save();
            canvas.clipPath(mouth);
            Path teeth = new Path();
            teeth.moveTo(-110, -4);
            teeth.lineTo(110, -4);
            for (int x = -56; x <= 56; x += 56) {
                teeth.moveTo(x, -45);
                teeth.lineTo(x, 60);
            }
            line(canvas, teeth, 6, INK);
            canvas.restore();
            line(canvas, mouth, 10, INK);
        }
    },
    TONGUE(0, 120, 220, 170) {
        @Override
        void draw(Canvas canvas) {
            Path tongue = new Path();
            tongue.moveTo(5, -22);
            tongue.lineTo(5, 35);
            tongue.cubicTo(5, 85, 82, 85, 82, 35);
            tongue.lineTo(82, -45);
            tongue.close();
            shape(canvas, tongue, 0xFFFF7F9F);
            Path middle = new Path();
            middle.moveTo(43, 0);
            middle.lineTo(43, 32);
            line(canvas, middle, 6, INK);
            Path smile = new Path();
            smile.moveTo(-100, -60);
            smile.cubicTo(-60, 0, 60, 0, 100, -60);
            line(canvas, smile, 14, INK);
        }
    },
    MOUSTACHE(0, 50, 280, 100) {
        @Override
        void draw(Canvas canvas) {
            Path hair = new Path();
            hair.moveTo(0, -22);
            hair.cubicTo(45, -62, 85, 22, 132, -28);
            hair.cubicTo(122, 52, 32, 56, 0, 14);
            hair.cubicTo(-32, 56, -122, 52, -132, -28);
            hair.cubicTo(-85, 22, -45, -62, 0, -22);
            hair.close();
            shape(canvas, hair, 0xFF6B3F22);
        }
    },
    CROWN(0, -205, 280, 170) {
        @Override
        void draw(Canvas canvas) {
            Path crown = new Path();
            crown.moveTo(-115, 65);
            crown.lineTo(-130, -45);
            crown.lineTo(-62, 5);
            crown.lineTo(0, -70);
            crown.lineTo(62, 5);
            crown.lineTo(130, -45);
            crown.lineTo(115, 65);
            crown.close();
            shape(canvas, crown, 0xFFFFCC33);
            spot(canvas, 0, 32, 14, 0xFFE5394B);
            spot(canvas, -62, 36, 10, 0xFF3D7DFF);
            spot(canvas, 62, 36, 10, 0xFF3D7DFF);
        }
    },
    PARTY_HAT(0, -190, 190, 220) {
        @Override
        void draw(Canvas canvas) {
            Path hat = new Path();
            hat.moveTo(0, -80);
            hat.lineTo(85, 85);
            hat.quadTo(0, 108, -85, 85);
            hat.close();
            shape(canvas, hat, 0xFFFF7FB5);
            canvas.save();
            canvas.clipPath(hat);
            for (int y = -30; y <= 90; y += 56) {
                Path stripe = new Path();
                stripe.moveTo(-95, y + 30);
                stripe.lineTo(95, y - 15);
                line(canvas, stripe, 18, 0xFFFFE14D);
            }
            canvas.restore();
            line(canvas, hat, 10, INK);
            circle(canvas, 0, -84, 20, WHITE);
        }
    },
    ROSY_CHEEKS(0, 35, 400, 90) {
        @Override
        void draw(Canvas canvas) {
            PAINT.setStyle(Paint.Style.FILL);
            PAINT.setColor(0xB3FF6F85);
            canvas.drawOval(new RectF(-196, -32, -104, 32), PAINT);
            canvas.drawOval(new RectF(104, -32, 196, 32), PAINT);
        }
    };

    private static final int INK = 0xFF021457;
    private static final int WHITE = 0xFFFFFFFF;
    private static final Paint PAINT = new Paint(Paint.ANTI_ALIAS_FLAG);

    final float startX; // Where it belongs on a face, from the middle
    final float startY;
    final float width;
    final float height;

    Sticker(float startX, float startY, float width, float height) {
        this.startX = startX;
        this.startY = startY;
        this.width = width;
        this.height = height;
    }

    abstract void draw(Canvas canvas);

    private static void spot(Canvas canvas, float x, float y, float radius, int color) {
        PAINT.setStyle(Paint.Style.FILL);
        PAINT.setColor(color);
        canvas.drawCircle(x, y, radius, PAINT);
    }

    private static void circle(Canvas canvas, float x, float y, float radius, int color) {
        Path path = new Path();
        path.addCircle(x, y, radius, Path.Direction.CW);
        shape(canvas, path, color);
    }

    private static void shape(Canvas canvas, Path path, int color) {
        PAINT.setStyle(Paint.Style.FILL);
        PAINT.setColor(color);
        canvas.drawPath(path, PAINT);
        line(canvas, path, 10, INK);
    }

    private static void line(Canvas canvas, Path path, float thickness, int color) {
        PAINT.setStyle(Paint.Style.STROKE);
        PAINT.setStrokeCap(Paint.Cap.ROUND);
        PAINT.setStrokeJoin(Paint.Join.ROUND);
        PAINT.setStrokeWidth(thickness);
        PAINT.setColor(color);
        canvas.drawPath(path, PAINT);
    }
}

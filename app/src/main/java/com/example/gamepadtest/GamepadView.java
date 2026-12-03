package com.example.gamepadtest;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.SparseArray;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Рисует схему геймпада в условных координатах 1000 x 560. */
public class GamepadView extends View {

    private static final int OFF = Color.rgb(55, 60, 70);
    private static final int ON = Color.rgb(60, 220, 120);
    private static final int SEEN = Color.rgb(40, 100, 160); // уже проверено

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Set<Integer> down = new HashSet<>();
    private final Set<Integer> seen = new HashSet<>();
    private final Path leftTrail = new Path();
    private final Path rightTrail = new Path();

    private final SparseArray<Float> axisValues = new SparseArray<>();
    private InputDevice device;
    private float lx, ly, rx, ry, lt, rt, hatX, hatY;
    private String lastKey = "—";

    public GamepadView(Context context) {
        super(context);
        setBackgroundColor(Color.rgb(20, 22, 28));
    }

    void setDevice(InputDevice d) {
        device = d;
        invalidate();
    }

    void releaseAll() {
        down.clear();
        axisValues.clear();
        lx = ly = rx = ry = lt = rt = hatX = hatY = 0;
        invalidate();
    }

    void reset() {
        seen.clear();
        leftTrail.reset();
        rightTrail.reset();
        lastKey = "—";
        releaseAll();
    }

    void onKey(int code, int scanCode, boolean pressed) {
        if (pressed) {
            down.add(code);
            seen.add(code);
            lastKey = KeyEvent.keyCodeToString(code) + "  (scan " + scanCode + ")";
        } else {
            down.remove(code);
        }
        invalidate();
    }

    void onMotion(MotionEvent e) {
        InputDevice d = e.getDevice();
        if (d == null) return;

        for (InputDevice.MotionRange r : d.getMotionRanges()) {
            axisValues.put(r.getAxis(), e.getAxisValue(r.getAxis()));
        }

        lx = e.getAxisValue(MotionEvent.AXIS_X);
        ly = e.getAxisValue(MotionEvent.AXIS_Y);

        // У большинства геймпадов правый стик это Z/RZ, у некоторых RX/RY
        boolean zrz = d.getMotionRange(MotionEvent.AXIS_Z) != null
                && d.getMotionRange(MotionEvent.AXIS_RZ) != null;
        rx = e.getAxisValue(zrz ? MotionEvent.AXIS_Z : MotionEvent.AXIS_RX);
        ry = e.getAxisValue(zrz ? MotionEvent.AXIS_RZ : MotionEvent.AXIS_RY);

        lt = Math.max(e.getAxisValue(MotionEvent.AXIS_LTRIGGER),
                e.getAxisValue(MotionEvent.AXIS_BRAKE));
        rt = Math.max(e.getAxisValue(MotionEvent.AXIS_RTRIGGER),
                e.getAxisValue(MotionEvent.AXIS_GAS));

        hatX = e.getAxisValue(MotionEvent.AXIS_HAT_X);
        hatY = e.getAxisValue(MotionEvent.AXIS_HAT_Y);
        if (hatX < -0.5f) seen.add(KeyEvent.KEYCODE_DPAD_LEFT);
        if (hatX > 0.5f) seen.add(KeyEvent.KEYCODE_DPAD_RIGHT);
        if (hatY < -0.5f) seen.add(KeyEvent.KEYCODE_DPAD_UP);
        if (hatY > 0.5f) seen.add(KeyEvent.KEYCODE_DPAD_DOWN);

        addPoint(leftTrail, 280 + lx * 80, 280 + ly * 80);
        addPoint(rightTrail, 620 + rx * 80, 420 + ry * 80);
        invalidate();
    }

    private static void addPoint(Path path, float x, float y) {
        if (path.isEmpty()) path.moveTo(x, y);
        else path.lineTo(x, y);
    }

    @Override
    protected void onDraw(Canvas c) {
        float scale = Math.min(getWidth() / 1000f, getHeight() / 560f);
        c.translate((getWidth() - 1000 * scale) / 2, (getHeight() - 560 * scale) / 2);
        c.scale(scale, scale);

        String name = device == null
                ? "Геймпад не найден. Подключите его и нажмите любую кнопку."
                : device.getName() + String.format(Locale.US, "  [VID %04X / PID %04X]",
                        device.getVendorId(), device.getProductId());
        text(c, name, 500, 25, 20, Color.WHITE);

        trigger(c, 120, "L2", lt, KeyEvent.KEYCODE_BUTTON_L2);
        trigger(c, 680, "R2", rt, KeyEvent.KEYCODE_BUTTON_R2);
        box(c, 120, 100, 200, 40, "L1", KeyEvent.KEYCODE_BUTTON_L1);
        box(c, 680, 100, 200, 40, "R1", KeyEvent.KEYCODE_BUTTON_R1);

        box(c, 380, 180, 75, 40, "Select", KeyEvent.KEYCODE_BUTTON_SELECT,
                KeyEvent.KEYCODE_BACK);
        box(c, 462, 180, 75, 40, "Mode", KeyEvent.KEYCODE_BUTTON_MODE);
        box(c, 545, 180, 75, 40, "Start", KeyEvent.KEYCODE_BUTTON_START);

        stick(c, 280, 280, lx, ly, leftTrail, "L3", KeyEvent.KEYCODE_BUTTON_THUMBL);
        stick(c, 620, 420, rx, ry, rightTrail, "R3", KeyEvent.KEYCODE_BUTTON_THUMBR);

        dpad(c, 380, 390, "▲", KeyEvent.KEYCODE_DPAD_UP, hatY < -0.5f);
        dpad(c, 380, 480, "▼", KeyEvent.KEYCODE_DPAD_DOWN, hatY > 0.5f);
        dpad(c, 335, 435, "◀", KeyEvent.KEYCODE_DPAD_LEFT, hatX < -0.5f);
        dpad(c, 425, 435, "▶", KeyEvent.KEYCODE_DPAD_RIGHT, hatX > 0.5f);

        round(c, 780, 220, "Y", KeyEvent.KEYCODE_BUTTON_Y);
        round(c, 780, 340, "A", KeyEvent.KEYCODE_BUTTON_A);
        round(c, 720, 280, "X", KeyEvent.KEYCODE_BUTTON_X);
        round(c, 840, 280, "B", KeyEvent.KEYCODE_BUTTON_B);

        text(c, "Последняя кнопка: " + lastKey, 500, 545, 18, Color.LTGRAY);
        drawAxes(c);
    }

    /** Все оси, которые сообщает сам геймпад: полезно при нестандартной раскладке. */
    private void drawAxes(Canvas c) {
        if (device == null) return;
        List<InputDevice.MotionRange> ranges = device.getMotionRanges();
        paint.setTextAlign(Paint.Align.LEFT);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.GRAY);
        paint.setTextSize(14);
        float y = 180;
        for (InputDevice.MotionRange r : ranges) {
            int axis = r.getAxis();
            Float v = axisValues.get(axis);
            c.drawText(String.format(Locale.US, "%s %+.2f",
                    MotionEvent.axisToString(axis).replace("AXIS_", ""),
                    v == null ? 0f : v), 885, y, paint);
            y += 20;
            if (y > 540) break;
        }
        text(c, "Оси:", 920, 158, 14, Color.GRAY);
    }

    private int color(boolean pressed, int... codes) {
        if (pressed) return ON;
        for (int code : codes) if (down.contains(code)) return ON;
        for (int code : codes) if (seen.contains(code)) return SEEN;
        return OFF;
    }

    private void fill(int color) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(color);
    }

    private void text(Canvas c, String s, float x, float y, float size, int color) {
        fill(color);
        paint.setTextSize(size);
        paint.setTextAlign(Paint.Align.CENTER);
        c.drawText(s, x, y, paint);
    }

    private void box(Canvas c, float x, float y, float w, float h, String label, int... codes) {
        fill(color(false, codes));
        c.drawRoundRect(new RectF(x, y, x + w, y + h), 10, 10, paint);
        text(c, label, x + w / 2, y + h / 2 + 7, 20, Color.WHITE);
    }

    private void round(Canvas c, float x, float y, String label, int code) {
        fill(color(false, code));
        c.drawCircle(x, y, 33, paint);
        text(c, label, x, y + 9, 26, Color.WHITE);
    }

    private void dpad(Canvas c, float x, float y, String label, int code, boolean hat) {
        fill(color(hat, code));
        c.drawRect(x - 22, y - 22, x + 22, y + 22, paint);
        text(c, label, x, y + 7, 20, Color.WHITE);
    }

    private void trigger(Canvas c, float x, String label, float value, int code) {
        fill(color(false, code));
        c.drawRect(x, 45, x + 200, 90, paint);
        fill(ON);
        c.drawRect(x, 45, x + 200 * value, 90, paint);
        text(c, String.format(Locale.US, "%s  %.0f%%", label, value * 100),
                x + 100, 75, 20, Color.WHITE);
    }

    private void stick(Canvas c, float x, float y, float vx, float vy, Path trail,
                       String label, int code) {
        fill(color(false, code));
        c.drawCircle(x, y, 80, paint);

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1);
        paint.setColor(Color.GRAY);
        c.drawCircle(x, y, 80, paint);
        c.drawLine(x - 80, y, x + 80, y, paint);
        c.drawLine(x, y - 80, x, y + 80, paint);
        paint.setColor(Color.YELLOW);
        c.drawPath(trail, paint);

        fill(Color.WHITE);
        c.drawCircle(x + vx * 80, y + vy * 80, 9, paint);
        text(c, String.format(Locale.US, "%s  X %+.3f  Y %+.3f", label, vx, vy),
                x, y + 103, 16, Color.LTGRAY);
    }
}

package com.example.gamepadtest;

import android.app.Activity;
import android.content.Context;
import android.hardware.input.InputManager;
import android.os.Bundle;
import android.os.Vibrator;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Toast;

public class MainActivity extends Activity implements InputManager.InputDeviceListener {

    private GamepadView pad;
    private InputManager inputManager;
    private int deviceId = -1;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        pad = new GamepadView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        LinearLayout bar = new LinearLayout(this);
        bar.addView(makeButton("Вибрация", new View.OnClickListener() {
            @Override public void onClick(View v) { vibrate(); }
        }));
        bar.addView(makeButton("Сброс", new View.OnClickListener() {
            @Override public void onClick(View v) { pad.reset(); }
        }));

        root.addView(bar);
        root.addView(pad, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);

        inputManager = (InputManager) getSystemService(Context.INPUT_SERVICE);
    }

    private Button makeButton(String text, View.OnClickListener listener) {
        Button b = new Button(this);
        b.setText(text);
        b.setFocusable(false); // чтобы кнопка A геймпада не нажимала элементы экрана
        b.setOnClickListener(listener);
        return b;
    }

    @Override
    protected void onResume() {
        super.onResume();
        inputManager.registerInputDeviceListener(this, null);
        findGamepad();
    }

    @Override
    protected void onPause() {
        super.onPause();
        inputManager.unregisterInputDeviceListener(this);
        pad.releaseAll();
    }

    private static boolean isGamepad(InputDevice d) {
        if (d == null || d.isVirtual()) return false;
        int s = d.getSources();
        return (s & InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
                || (s & InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK;
    }

    private void findGamepad() {
        for (int id : InputDevice.getDeviceIds()) {
            if (isGamepad(InputDevice.getDevice(id))) {
                select(id);
                return;
            }
        }
        select(-1);
    }

    /** Показываем тот геймпад, которым пользуются прямо сейчас. */
    private void select(int id) {
        if (id != deviceId) pad.reset();
        deviceId = id;
        pad.setDevice(id < 0 ? null : InputDevice.getDevice(id));
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        if (!isGamepad(e.getDevice())) return super.dispatchKeyEvent(e);
        if (e.getDeviceId() != deviceId) select(e.getDeviceId());
        pad.onKey(e.getKeyCode(), e.getScanCode(), e.getAction() == KeyEvent.ACTION_DOWN);
        return true; // не даём кнопкам B / Select закрыть приложение
    }

    @Override
    public boolean dispatchGenericMotionEvent(MotionEvent e) {
        boolean joystick = (e.getSource() & InputDevice.SOURCE_JOYSTICK)
                == InputDevice.SOURCE_JOYSTICK;
        if (!joystick || e.getAction() != MotionEvent.ACTION_MOVE) {
            return super.dispatchGenericMotionEvent(e);
        }
        if (e.getDeviceId() != deviceId) select(e.getDeviceId());
        pad.onMotion(e);
        return true;
    }

    @SuppressWarnings("deprecation")
    private void vibrate() {
        InputDevice d = deviceId < 0 ? null : InputDevice.getDevice(deviceId);
        Vibrator v = d == null ? null : d.getVibrator();
        if (v != null && v.hasVibrator()) {
            v.vibrate(600);
        } else {
            Toast.makeText(this, "Android не видит вибромотор у этого геймпада",
                    Toast.LENGTH_SHORT).show();
        }
    }

    @Override public void onInputDeviceAdded(int id) {
        if (deviceId < 0) findGamepad();
    }

    @Override public void onInputDeviceRemoved(int id) {
        if (id == deviceId) findGamepad();
    }

    @Override public void onInputDeviceChanged(int id) {
        if (id == deviceId) pad.setDevice(InputDevice.getDevice(id));
    }
}

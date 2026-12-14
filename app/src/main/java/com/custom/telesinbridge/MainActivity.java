package com.custom.telesinbridge;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.util.LinkedHashMap;
import java.util.Map;

public class MainActivity extends Activity {

    public static final String ACTION_UPDATE_MAP = "com.custom.telesinbridge.UPDATE_MAP";

    static final String[] CONTROLS = {
        "dial_cw", "dial_ccw", "shutter_half", "shutter_full", "shutter_single",
        "zoom_in", "zoom_out", "cam_switch", "video_pause", "video_shot", "mode_btn", "light_btn"
    };

    static final String[] CONTROL_LABELS = {
        "Dial Clockwise (0x00)",
        "Dial Counter-Clockwise (0x01)",
        "Shutter Half-Press (0x2E/0x2F)",
        "Shutter Full-Press (0x04)",
        "Single-Shot Trigger (0x02)",
        "Zoom In Lever (0x10/0x14)",
        "Zoom Out Lever (0x15/0x19)",
        "Camera Switch Front/Rear (0x20)",
        "Video Pause / Resume (0x29)",
        "Video Screenshot (0x2A)",
        "Mode / System Button (0x05-0x08)",
        "Fill-Light / Flash Button (0x22-0x41)"
    };

    static final int[] DEFAULT_KEYS = {
        131, 132, 133, 134, 135, 136, 137, 138, 139, 140, 141, 142
    };

    static final Map<String, int[]> KEY_OPTIONS = new LinkedHashMap<>();
    static {
        KEY_OPTIONS.put("Disabled (None)", new int[]{0, 0});
        KEY_OPTIONS.put("F1 (131)", new int[]{131, 59});
        KEY_OPTIONS.put("F2 (132)", new int[]{132, 60});
        KEY_OPTIONS.put("F3 (133)", new int[]{133, 61});
        KEY_OPTIONS.put("F4 (134)", new int[]{134, 62});
        KEY_OPTIONS.put("F5 (135)", new int[]{135, 63});
        KEY_OPTIONS.put("F6 (136)", new int[]{136, 64});
        KEY_OPTIONS.put("F7 (137)", new int[]{137, 65});
        KEY_OPTIONS.put("F8 (138)", new int[]{138, 66});
        KEY_OPTIONS.put("F9 (139)", new int[]{139, 67});
        KEY_OPTIONS.put("F10 (140)", new int[]{140, 68});
        KEY_OPTIONS.put("F11 (141)", new int[]{141, 87});
        KEY_OPTIONS.put("F12 (142)", new int[]{142, 88});
        KEY_OPTIONS.put("Volume Up (24)", new int[]{24, 115});
        KEY_OPTIONS.put("Volume Down (25)", new int[]{25, 114});
        KEY_OPTIONS.put("Camera Shutter (27)", new int[]{27, 212});
        KEY_OPTIONS.put("Focus (80)", new int[]{80, 211});
        KEY_OPTIONS.put("Zoom In (168)", new int[]{168, 418});
        KEY_OPTIONS.put("Zoom Out (169)", new int[]{169, 419});
        KEY_OPTIONS.put("Media Play/Pause (85)", new int[]{85, 164});
        KEY_OPTIONS.put("Media Next (87)", new int[]{87, 163});
        KEY_OPTIONS.put("Media Previous (88)", new int[]{88, 165});
        KEY_OPTIONS.put("D-Pad Up (19)", new int[]{19, 103});
        KEY_OPTIONS.put("D-Pad Down (20)", new int[]{20, 108});
        KEY_OPTIONS.put("D-Pad Left (21)", new int[]{21, 105});
        KEY_OPTIONS.put("D-Pad Right (22)", new int[]{22, 106});
        KEY_OPTIONS.put("Enter (66)", new int[]{66, 28});
    }

    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences("keymap", MODE_PRIVATE);

        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(40, 60, 40, 60);

        TextView header = new TextView(this);
        header.setText("Telesin Master Grip Control Panel");
        header.setTextSize(20f);
        header.setTextColor(Color.WHITE);
        root.addView(header);

        TextView sub = new TextView(this);
        sub.setText("Changes apply live to system_server without rebooting.");
        sub.setTextSize(13f);
        sub.setPadding(0, 8, 0, 32);
        root.addView(sub);

        String[] optionNames = KEY_OPTIONS.keySet().toArray(new String[0]);

        for (int i = 0; i < CONTROLS.length; i++) {
            final String ctrlKey = CONTROLS[i];
            final int defCode = DEFAULT_KEYS[i];

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setPadding(0, 14, 0, 14);

            TextView label = new TextView(this);
            label.setText(CONTROL_LABELS[i]);
            label.setTextSize(14f);
            row.addView(label);

            Spinner spinner = new Spinner(this);
            ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_dropdown_item, optionNames);
            spinner.setAdapter(adapter);

            int savedCode = prefs.getInt(ctrlKey + "_kc", defCode);
            int selIdx = 0;
            for (int j = 0; j < optionNames.length; j++) {
                if (KEY_OPTIONS.get(optionNames[j])[0] == savedCode) {
                    selIdx = j;
                    break;
                }
            }
            spinner.setSelection(selIdx, false);

            spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override
                public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                    int[] pair = KEY_OPTIONS.get(optionNames[pos]);
                    prefs.edit()
                        .putInt(ctrlKey + "_kc", pair[0])
                        .putInt(ctrlKey + "_sc", pair[1])
                        .apply();
                    pushConfigToSystem();
                }

                @Override
                public void onNothingSelected(AdapterView<?> parent) {}
            });

            row.addView(spinner);
            root.addView(row);
        }

        Button resetBtn = new Button(this);
        resetBtn.setText("Reset All to Default (F1 - F12)");
        resetBtn.setOnClickListener(v -> {
            SharedPreferences.Editor ed = prefs.edit();
            for (int i = 0; i < CONTROLS.length; i++) {
                int kc = DEFAULT_KEYS[i];
                int sc = 59 + i;
                if (kc == 141) sc = 87;
                if (kc == 142) sc = 88;
                ed.putInt(CONTROLS[i] + "_kc", kc).putInt(CONTROLS[i] + "_sc", sc);
            }
            ed.apply();
            pushConfigToSystem();
            Toast.makeText(this, "Reset to F1-F12 defaults", Toast.LENGTH_SHORT).show();
            recreate();
        });
        root.addView(resetBtn);

        scroll.addView(root);
        setContentView(scroll);
        pushConfigToSystem();
    }

    private void pushConfigToSystem() {
        Intent intent = new Intent(ACTION_UPDATE_MAP);
        for (int i = 0; i < CONTROLS.length; i++) {
            String k = CONTROLS[i];
            intent.putExtra(k + "_kc", prefs.getInt(k + "_kc", DEFAULT_KEYS[i]));
            intent.putExtra(k + "_sc", prefs.getInt(k + "_sc", 59 + i));
        }
        sendBroadcast(intent);
    }
}

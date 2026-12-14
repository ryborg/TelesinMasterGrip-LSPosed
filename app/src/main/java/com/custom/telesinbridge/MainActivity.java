package com.custom.telesinbridge;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.util.TypedValue;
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

    static final String[] CONTROL_TITLES = {
        "Dial Clockwise",
        "Dial Counter-Clockwise",
        "Shutter Half-Press",
        "Shutter Full-Press",
        "Single-Shot Trigger",
        "Zoom In Lever",
        "Zoom Out Lever",
        "Camera Switch (Front / Rear)",
        "Video Pause / Resume",
        "Video Screenshot",
        "Mode / System Button",
        "Fill-Light / Flash Button"
    };

    static final String[] CONTROL_SUBS = {
        "BLE Packet 0x00 • Step tick",
        "BLE Packet 0x01 • Step tick",
        "BLE Packet 0x2E / 0x2F • Hold & Release",
        "BLE Packet 0x04 • Hold & Release",
        "BLE Packet 0x02 • Tap",
        "BLE Packet 0x10 / 0x14 • Step & Hold",
        "BLE Packet 0x15 / 0x19 • Step & Hold",
        "BLE Packet 0x20 • Tap",
        "BLE Packet 0x29 • Tap",
        "BLE Packet 0x2A • Tap",
        "BLE Packet 0x05–0x08 • Tap",
        "BLE Packet 0x22–0x41 • Tap"
    };

    static final int[] DEFAULT_KEYS = {
        131, 132, 80, 134, 135, 136, 137, 138, 139, 140, 141, 142
    };

    static final int[] DEFAULT_SCANS = {
        59, 60, 211, 62, 63, 64, 65, 66, 67, 68, 87, 88
    };

    static final Map<String, Long> KEY_OPTIONS = new LinkedHashMap<>();
    static {
        KEY_OPTIONS.put("Disabled (None)", pack(0, 0));
        KEY_OPTIONS.put("Focus — KEYCODE_FOCUS (80)", pack(80, 211));
        KEY_OPTIONS.put("Camera Shutter — KEYCODE_CAMERA (27)", pack(27, 212));
        KEY_OPTIONS.put("Volume Up (24)", pack(24, 115));
        KEY_OPTIONS.put("Volume Down (25)", pack(25, 114));
        KEY_OPTIONS.put("Zoom In (168)", pack(168, 418));
        KEY_OPTIONS.put("Zoom Out (169)", pack(169, 419));
        KEY_OPTIONS.put("F1 (131)", pack(131, 59));
        KEY_OPTIONS.put("F2 (132)", pack(132, 60));
        KEY_OPTIONS.put("F3 (133)", pack(133, 61));
        KEY_OPTIONS.put("F4 (134)", pack(134, 62));
        KEY_OPTIONS.put("F5 (135)", pack(135, 63));
        KEY_OPTIONS.put("F6 (136)", pack(136, 64));
        KEY_OPTIONS.put("F7 (137)", pack(137, 65));
        KEY_OPTIONS.put("F8 (138)", pack(138, 66));
        KEY_OPTIONS.put("F9 (139)", pack(139, 67));
        KEY_OPTIONS.put("F10 (140)", pack(140, 68));
        KEY_OPTIONS.put("F11 (141)", pack(141, 87));
        KEY_OPTIONS.put("F12 (142)", pack(142, 88));
        KEY_OPTIONS.put("Media Play/Pause (85)", pack(85, 164));
        KEY_OPTIONS.put("Media Next (87)", pack(87, 163));
        KEY_OPTIONS.put("Media Previous (88)", pack(88, 165));
        KEY_OPTIONS.put("D-Pad Up (19)", pack(19, 103));
        KEY_OPTIONS.put("D-Pad Down (20)", pack(20, 108));
        KEY_OPTIONS.put("D-Pad Left (21)", pack(21, 105));
        KEY_OPTIONS.put("D-Pad Right (22)", pack(22, 106));
        KEY_OPTIONS.put("Enter (66)", pack(66, 28));
    }

    private static long pack(int kc, int sc) {
        return (((long) kc) << 32) | (sc & 0xFFFFFFFFL);
    }

    private SharedPreferences prefs;
    private int cBg, cSurface, cSurfaceHigh, cPrimary, cOnPrimary, cText, cSubText, cOutline;

    private int dp(int v) {
        return (int) TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
    }

    private GradientDrawable pill(int fillColor, int strokeColor, int radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fillColor);
        d.setCornerRadius(dp(radiusDp));
        if (strokeColor != 0) d.setStroke(dp(1), strokeColor);
        return d;
    }

    private int sysColor(String name, int fallback) {
        int id = getResources().getIdentifier(name, "color", "android");
        return id != 0 ? getColor(id) : fallback;
    }

    private void initMaterialYouColors() {
        boolean dark = (getResources().getConfiguration().uiMode
            & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        if (Build.VERSION.SDK_INT >= 31) {
            cBg = sysColor(dark ? "system_neutral1_900" : "system_neutral1_50", dark ? 0xFF121316 : 0xFFF8F9FA);
            cSurface = sysColor(dark ? "system_neutral1_800" : "system_neutral1_100", dark ? 0xFF1E2025 : 0xFFFFFFFF);
            cSurfaceHigh = sysColor(dark ? "system_neutral2_800" : "system_neutral2_200", dark ? 0xFF282A30 : 0xFFEEF0F4);
            cPrimary = sysColor(dark ? "system_accent1_200" : "system_accent1_600", dark ? 0xFFA8C7FA : 0xFF0B57D0);
            cOnPrimary = sysColor(dark ? "system_accent1_900" : "system_neutral1_0", dark ? 0xFF062E6F : 0xFFFFFFFF);
            cText = sysColor(dark ? "system_neutral1_50" : "system_neutral1_900", dark ? 0xFFE3E3E3 : 0xFF1F1F1F);
            cSubText = sysColor(dark ? "system_neutral2_200" : "system_neutral2_700", dark ? 0xFFC4C7C5 : 0xFF444746);
            cOutline = sysColor(dark ? "system_neutral2_600" : "system_neutral2_400", dark ? 0xFF444746 : 0xFFC4C7C5);
            return;
        }
        cBg = dark ? 0xFF121316 : 0xFFF8F9FA;
        cSurface = dark ? 0xFF1E2025 : 0xFFFFFFFF;
        cSurfaceHigh = dark ? 0xFF282A30 : 0xFFEEF0F4;
        cPrimary = dark ? 0xFFA8C7FA : 0xFF0B57D0;
        cOnPrimary = dark ? 0xFF062E6F : 0xFFFFFFFF;
        cText = dark ? 0xFFE3E3E3 : 0xFF1F1F1F;
        cSubText = dark ? 0xFFC4C7C5 : 0xFF444746;
        cOutline = dark ? 0xFF444746 : 0xFFC4C7C5;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        initMaterialYouColors();
        prefs = getSharedPreferences("keymap", MODE_PRIVATE);

        getWindow().setStatusBarColor(cBg);
        getWindow().setNavigationBarColor(cBg);

        LinearLayout screen = new LinearLayout(this);
        screen.setOrientation(LinearLayout.VERTICAL);
        screen.setBackgroundColor(cBg);
        screen.setFitsSystemWindows(true);

        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(dp(12), dp(12), dp(16), dp(12));

        TextView backBtn = new TextView(this);
        backBtn.setText("←");
        backBtn.setTextSize(22f);
        backBtn.setTextColor(cText);
        backBtn.setGravity(Gravity.CENTER);
        backBtn.setBackground(pill(cSurfaceHigh, 0, 100));
        backBtn.setLayoutParams(new LinearLayout.LayoutParams(dp(42), dp(42)));
        backBtn.setOnClickListener(v -> finish());
        topBar.addView(backBtn);

        TextView title = new TextView(this);
        title.setText("Telesin Grip Settings");
        title.setTextSize(20f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(cText);
        title.setPadding(dp(14), 0, dp(8), 0);
        title.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        topBar.addView(title);

        TextView rebootBtn = new TextView(this);
        rebootBtn.setText("Soft Reboot");
        rebootBtn.setTextSize(13f);
        rebootBtn.setTypeface(Typeface.DEFAULT_BOLD);
        rebootBtn.setTextColor(cOnPrimary);
        rebootBtn.setBackground(pill(cPrimary, 0, 100));
        rebootBtn.setPadding(dp(16), dp(10), dp(16), dp(10));
        rebootBtn.setOnClickListener(v -> confirmSoftReboot());
        topBar.addView(rebootBtn);

        screen.addView(topBar);

        ScrollView scroll = new ScrollView(this);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(dp(16), dp(4), dp(16), dp(28));

        TextView banner = new TextView(this);
        banner.setText("Changes broadcast live to system_server. Use Soft Reboot if you just updated the module.");
        banner.setTextSize(13f);
        banner.setTextColor(cSubText);
        banner.setBackground(pill(cSurfaceHigh, 0, 16));
        banner.setPadding(dp(16), dp(12), dp(16), dp(12));
        LinearLayout.LayoutParams banLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        banLp.setMargins(0, 0, 0, dp(14));
        banner.setLayoutParams(banLp);
        list.addView(banner);

        String[] optionNames = KEY_OPTIONS.keySet().toArray(new String[0]);

        for (int i = 0; i < CONTROLS.length; i++) {
            final String ctrlKey = CONTROLS[i];
            final int defCode = DEFAULT_KEYS[i];

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackground(pill(cSurface, cOutline, 20));
            card.setPadding(dp(18), dp(14), dp(18), dp(14));
            LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            cardLp.setMargins(0, 0, 0, dp(10));
            card.setLayoutParams(cardLp);

            TextView cTitle = new TextView(this);
            cTitle.setText(CONTROL_TITLES[i]);
            cTitle.setTextSize(16f);
            cTitle.setTypeface(Typeface.DEFAULT_BOLD);
            cTitle.setTextColor(cText);
            card.addView(cTitle);

            TextView cSub = new TextView(this);
            cSub.setText(CONTROL_SUBS[i]);
            cSub.setTextSize(12f);
            cSub.setTextColor(cSubText);
            cSub.setPadding(0, dp(2), 0, dp(10));
            card.addView(cSub);

            Spinner spinner = new Spinner(this);
            spinner.setBackground(pill(cSurfaceHigh, 0, 12));
            spinner.setPadding(dp(12), dp(6), dp(12), dp(6));
            ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_dropdown_item, optionNames);
            spinner.setAdapter(adapter);

            int savedCode = prefs.getInt(ctrlKey + "_kc", defCode);
            int selIdx = 0;
            for (int j = 0; j < optionNames.length; j++) {
                long p = KEY_OPTIONS.get(optionNames[j]);
                if ((int) (p >>> 32) == savedCode) { selIdx = j; break; }
            }
            spinner.setSelection(selIdx, false);

            spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                    long p = KEY_OPTIONS.get(optionNames[pos]);
                    prefs.edit()
                        .putInt(ctrlKey + "_kc", (int) (p >>> 32))
                        .putInt(ctrlKey + "_sc", (int) p)
                        .apply();
                    pushConfigToSystem();
                }
                public void onNothingSelected(AdapterView<?> parent) {}
            });

            card.addView(spinner);
            list.addView(card);
        }

        Button resetBtn = new Button(this);
        resetBtn.setText("Reset All Mappings to Default");
        resetBtn.setAllCaps(false);
        resetBtn.setTextSize(15f);
        resetBtn.setTypeface(Typeface.DEFAULT_BOLD);
        resetBtn.setTextColor(cText);
        resetBtn.setBackground(pill(cSurfaceHigh, cOutline, 100));
        resetBtn.setPadding(dp(20), dp(14), dp(20), dp(14));
        LinearLayout.LayoutParams resLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        resLp.setMargins(0, dp(10), 0, 0);
        resetBtn.setLayoutParams(resLp);
        resetBtn.setOnClickListener(v -> {
            SharedPreferences.Editor ed = prefs.edit();
            for (int i = 0; i < CONTROLS.length; i++) {
                ed.putInt(CONTROLS[i] + "_kc", DEFAULT_KEYS[i]).putInt(CONTROLS[i] + "_sc", DEFAULT_SCANS[i]);
            }
            ed.apply();
            pushConfigToSystem();
            Toast.makeText(this, "Defaults restored", Toast.LENGTH_SHORT).show();
            recreate();
        });
        list.addView(resetBtn);

        scroll.addView(list);
        screen.addView(scroll);
        setContentView(screen);
        pushConfigToSystem();
    }

    private void confirmSoftReboot() {
        new AlertDialog.Builder(this)
            .setTitle("Soft Reboot")
            .setMessage("Restart Android userspace (zygote) now to reload system_server?")
            .setPositiveButton("Reboot", (d, w) -> {
                try {
                    Runtime.getRuntime().exec(new String[]{"su", "-c", "setprop ctl.restart zygote"});
                } catch (Throwable t) {
                    Toast.makeText(this, "Root access required for Soft Reboot", Toast.LENGTH_SHORT).show();
                }
            })
            .setNegativeButton("Cancel", null)
            .show();
    }

    private void pushConfigToSystem() {
        Intent intent = new Intent(ACTION_UPDATE_MAP);
        for (int i = 0; i < CONTROLS.length; i++) {
            String k = CONTROLS[i];
            intent.putExtra(k + "_kc", prefs.getInt(k + "_kc", DEFAULT_KEYS[i]));
            intent.putExtra(k + "_sc", prefs.getInt(k + "_sc", DEFAULT_SCANS[i]));
        }
        sendBroadcast(intent);
    }
}        // Zoom Repeat Rate Card
        LinearLayout repCard = makeCard();
        repCard.addView(makeLabel("Zoom Lever Hold Repeat Rate", 16f, true, cText));
        repCard.addView(makeLabel("Repeat tap interval while holding Zoom In / Out (0x14 / 0x19)", 12f, false, cSubText));

        int savedRep = prefs.getInt("zoom_repeat_ms", 0);
        int repIdx = 0;
        for (int j = 0; j < REPEAT_VALUES.length; j++) {
            if (REPEAT_VALUES[j] == savedRep) { repIdx = j; break; }
        }
        TextView repSelector = makeSelectorPill(REPEAT_LABELS[repIdx]);
        repSelector.setOnClickListener(v -> {
            int curVal = prefs.getInt("zoom_repeat_ms", 0);
            int checked = 0;
            for (int j = 0; j < REPEAT_VALUES.length; j++) {
                if (REPEAT_VALUES[j] == curVal) { checked = j; break; }
            }
            new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Zoom Hold Repeat Rate")
                .setSingleChoiceItems(REPEAT_LABELS, checked, (dlg, which) -> {
                    prefs.edit().putInt("zoom_repeat_ms", REPEAT_VALUES[which]).apply();
                    repSelector.setText(REPEAT_LABELS[which] + "   ▼");
                    pushConfigToSystem();
                    dlg.dismiss();
                })
                .setNegativeButton("Cancel", null)
                .show();
        });
        repCard.addView(repSelector);
        list.addView(repCard);

        String[] optionNames = KEY_OPTIONS.keySet().toArray(new String[0]);
        for (int i = 0; i < CONTROLS.length; i++) {
            final String ctrlKey = CONTROLS[i];
            final String ctrlTitle = CONTROL_TITLES[i];
            final int defCode = DEFAULT_KEYS[i];

            LinearLayout card = makeCard();
            card.addView(makeLabel(ctrlTitle, 16f, true, cText));
            card.addView(makeLabel(CONTROL_SUBS[i], 12f, false, cSubText));

            int savedCode = prefs.getInt(ctrlKey + "_kc", defCode);
            int selIdx = 0;
            for (int j = 0; j < optionNames.length; j++) {
                if ((int) (KEY_OPTIONS.get(optionNames[j]) >>> 32) == savedCode) {
                    selIdx = j;
                    break;
                }
            }

            TextView selector = makeSelectorPill(optionNames[selIdx]);
            selector.setOnClickListener(v -> {
                int curKc = prefs.getInt(ctrlKey + "_kc", defCode);
                int checked = 0;
                for (int j = 0; j < optionNames.length; j++) {
                    if ((int) (KEY_OPTIONS.get(optionNames[j]) >>> 32) == curKc) {
                        checked = j;
                        break;
                    }
                }
                new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                    .setTitle(ctrlTitle)
                    .setSingleChoiceItems(optionNames, checked, (dlg, which) -> {
                        long pair = KEY_OPTIONS.get(optionNames[which]);
                        prefs.edit()
                            .putInt(ctrlKey + "_kc", (int) (pair >>> 32))
                            .putInt(ctrlKey + "_sc", (int) pair)
                            .apply();
                        selector.setText(optionNames[which] + "   ▼");
                        pushConfigToSystem();
                        dlg.dismiss();
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
            });

            card.addView(selector);
            list.addView(card);
        }

        Button resetBtn = new Button(this);
        resetBtn.setText("Reset All Mappings to Default");
        resetBtn.setAllCaps(false);
        resetBtn.setTextSize(15f);
        resetBtn.setTypeface(Typeface.DEFAULT_BOLD);
        resetBtn.setTextColor(cText);
        resetBtn.setBackground(pill(cSurfaceHigh, cOutline, 100));
        resetBtn.setPadding(dp(20), dp(14), dp(20), dp(14));
        LinearLayout.LayoutParams resLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        resLp.setMargins(0, dp(10), 0, 0);
        resetBtn.setLayoutParams(resLp);
        resetBtn.setOnClickListener(v -> {
            SharedPreferences.Editor ed = prefs.edit();
            for (int i = 0; i < CONTROLS.length; i++) {
                ed.putInt(CONTROLS[i] + "_kc", DEFAULT_KEYS[i]).putInt(CONTROLS[i] + "_sc", DEFAULT_SCANS[i]);
            }
            ed.apply();
            pushConfigToSystem();
            Toast.makeText(this, "Defaults restored", Toast.LENGTH_SHORT).show();
            recreate();
        });
        list.addView(resetBtn);

        scroll.addView(list);
        screen.addView(scroll);
        setContentView(screen);
        pushConfigToSystem();
    }

    private void confirmSoftReboot() {
        new AlertDialog.Builder(this)
            .setTitle("Soft Reboot")
            .setMessage("Restart Android userspace (zygote) now to reload system_server?")
            .setPositiveButton("Reboot", (d, w) -> {
                try {
                    Runtime.getRuntime().exec(new String[]{"su", "-c", "setprop ctl.restart zygote"});
                } catch (Throwable t) {
                    Toast.makeText(this, "Root access required for Soft Reboot", Toast.LENGTH_SHORT).show();
                }
            })
            .setNegativeButton("Cancel", null)
            .show();
    }

    private void pushConfigToSystem() {
        Intent intent = new Intent(ACTION_UPDATE_MAP);
        for (int i = 0; i < CONTROLS.length; i++) {
            String k = CONTROLS[i];
            intent.putExtra(k + "_kc", prefs.getInt(k + "_kc", DEFAULT_KEYS[i]));
            intent.putExtra(k + "_sc", prefs.getInt(k + "_sc", DEFAULT_SCANS[i]));
        }
        sendBroadcast(intent);
    }
}        // Zoom Repeat Rate Card
        LinearLayout repCard = makeCard();
        repCard.addView(makeLabel("Zoom Lever Hold Repeat Rate", 16f, true, cText));
        repCard.addView(makeLabel("Repeat tap interval while holding Zoom In / Out (0x14 / 0x19)", 12f, false, cSubText));

        int savedRep = prefs.getInt("zoom_repeat_ms", 0);
        int repIdx = 0;
        for (int j = 0; j < REPEAT_VALUES.length; j++) {
            if (REPEAT_VALUES[j] == savedRep) { repIdx = j; break; }
        }
        TextView repSelector = makeSelectorPill(REPEAT_LABELS[repIdx]);
        repSelector.setOnClickListener(v -> {
            int curVal = prefs.getInt("zoom_repeat_ms", 0);
            int checked = 0;
            for (int j = 0; j < REPEAT_VALUES.length; j++) {
                if (REPEAT_VALUES[j] == curVal) { checked = j; break; }
            }
            new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Zoom Hold Repeat Rate")
                .setSingleChoiceItems(REPEAT_LABELS, checked, (dlg, which) -> {
                    prefs.edit().putInt("zoom_repeat_ms", REPEAT_VALUES[which]).apply();
                    repSelector.setText(REPEAT_LABELS[which] + "   ▼");
                    pushConfigToSystem();
                    dlg.dismiss();
                })
                .setNegativeButton("Cancel", null)
                .show();
        });
        repCard.addView(repSelector);
        list.addView(repCard);

        String[] optionNames = KEY_OPTIONS.keySet().toArray(new String[0]);
        for (int i = 0; i < CONTROLS.length; i++) {
            final String ctrlKey = CONTROLS[i];
            final String ctrlTitle = CONTROL_TITLES[i];
            final int defCode = DEFAULT_KEYS[i];

            LinearLayout card = makeCard();
            card.addView(makeLabel(ctrlTitle, 16f, true, cText));
            card.addView(makeLabel(CONTROL_SUBS[i], 12f, false, cSubText));

            int savedCode = prefs.getInt(ctrlKey + "_kc", defCode);
            int selIdx = 0;
            for (int j = 0; j < optionNames.length; j++) {
                if ((int) (KEY_OPTIONS.get(optionNames[j]) >>> 32) == savedCode) {
                    selIdx = j;
                    break;
                }
            }

            TextView selector = makeSelectorPill(optionNames[selIdx]);
            selector.setOnClickListener(v -> {
                int curKc = prefs.getInt(ctrlKey + "_kc", defCode);
                int checked = 0;
                for (int j = 0; j < optionNames.length; j++) {
                    if ((int) (KEY_OPTIONS.get(optionNames[j]) >>> 32) == curKc) {
                        checked = j;
                        break;
                    }
                }
                new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                    .setTitle(ctrlTitle)
                    .setSingleChoiceItems(optionNames, checked, (dlg, which) -> {
                        long pair = KEY_OPTIONS.get(optionNames[which]);
                        prefs.edit()
                            .putInt(ctrlKey + "_kc", (int) (pair >>> 32))
                            .putInt(ctrlKey + "_sc", (int) pair)
                            .apply();
                        selector.setText(optionNames[which] + "   ▼");
                        pushConfigToSystem();
                        dlg.dismiss();
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
            });

            card.addView(selector);
            list.addView(card);
        }

        Button resetBtn = new Button(this);
        resetBtn.setText("Reset All Mappings to Default");
        resetBtn.setAllCaps(false);
        resetBtn.setTextSize(15f);
        resetBtn.setTypeface(Typeface.DEFAULT_BOLD);
        resetBtn.setTextColor(cText);
        resetBtn.setBackground(pill(cSurfaceHigh, cOutline, 100));
        resetBtn.setPadding(dp(20), dp(14), dp(20), dp(14));
        LinearLayout.LayoutParams resLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        resLp.setMargins(0, dp(10), 0, 0);
        resetBtn.setLayoutParams(resLp);
        resetBtn.setOnClickListener(v -> {
            SharedPreferences.Editor ed = prefs.edit();
            for (int i = 0; i < CONTROLS.length; i++) {
                ed.putInt(CONTROLS[i] + "_kc", DEFAULT_KEYS[i]).putInt(CONTROLS[i] + "_sc", DEFAULT_SCANS[i]);
            }
            ed.apply();
            pushConfigToSystem();
            Toast.makeText(this, "Defaults restored", Toast.LENGTH_SHORT).show();
            recreate();
        });
        list.addView(resetBtn);

        scroll.addView(list);
        screen.addView(scroll);
        setContentView(screen);
        pushConfigToSystem();
    }

    private void confirmSoftReboot() {
        new AlertDialog.Builder(this)
            .setTitle("Soft Reboot")
            .setMessage("Restart Android userspace (zygote) now to reload system_server?")
            .setPositiveButton("Reboot", (d, w) -> {
                try {
                    Runtime.getRuntime().exec(new String[]{"su", "-c", "setprop ctl.restart zygote"});
                } catch (Throwable t) {
                    Toast.makeText(this, "Root access required for Soft Reboot", Toast.LENGTH_SHORT).show();
                }
            })
            .setNegativeButton("Cancel", null)
            .show();
    }

    private void pushConfigToSystem() {
        Intent intent = new Intent(ACTION_UPDATE_MAP);
        for (int i = 0; i < CONTROLS.length; i++) {
            String k = CONTROLS[i];
            intent.putExtra(k + "_kc", prefs.getInt(k + "_kc", DEFAULT_KEYS[i]));
            intent.putExtra(k + "_sc", prefs.getInt(k + "_sc", DEFAULT_SCANS[i]));
        }
        sendBroadcast(intent);
    }
}

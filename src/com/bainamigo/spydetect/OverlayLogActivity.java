package com.bainamigo.spydetect;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Spy Detector v2.0 — OVERLAY LOG.
 * Newest-first list of apps that drew windows.
 * SUSPICIOUS = the package was not the foreground app
 * when it drew — the adware / tapjacking signature.
 * Needs the accessibility service on; without Usage
 * access the verdict reads UNKNOWN instead of a guess.
 */
public class OverlayLogActivity extends Activity {

    private final Handler handler = new Handler();
    private LinearLayout list;
    private TextView note;

    private static final SimpleDateFormat TFMT =
            new SimpleDateFormat("HH:mm:ss", Locale.US);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        SpyLog.d("overlay-log screen opened");

        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF0D1117);
        root.setPadding(28, 28, 28, 28);
        scroll.addView(root);

        TextView title = new TextView(this);
        title.setText("\uD83E\uDE9F OVERLAYS");
        title.setTextColor(0xFFFFD700);
        title.setTextSize(22);
        title.setTypeface(null, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 0, 0, 4);
        root.addView(title);

        TextView sub = new TextView(this);
        sub.setText("Who is drawing over other apps");
        sub.setTextColor(0xFF00D4FF);
        sub.setTextSize(13);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, 0, 0, 16);
        root.addView(sub);

        note = new TextView(this);
        note.setTextColor(0xFFAAAAAA);
        note.setTextSize(13);
        note.setGravity(Gravity.CENTER);
        note.setPadding(0, 0, 0, 8);
        root.addView(note);

        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        root.addView(list);

        addFooter(root);
        setContentView(scroll);
        load();
    }

    private void load() {
        if (!SpyOverlayService.isEnabled(this)) {
            SpyLog.d("overlay-log: service not enabled");
            note.setText("The overlay catcher is off.\n" +
                    "Enable it in Accessibility settings " +
                    "so Spy Detector can see which apps " +
                    "draw windows over others.\n" +
                    "For best results also grant Usage " +
                    "access, so background pop-ups can be " +
                    "flagged SUSPICIOUS instead of UNKNOWN.");
            Button grant = bigButton(
                    "OPEN ACCESSIBILITY SETTINGS",
                    0xFF00D4FF, 0xFF000000);
            grant.setOnClickListener(
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            try {
                                startActivity(new Intent(
                                        Settings.ACTION_ACCESSIBILITY_SETTINGS));
                                SpyLog.d("opened accessibility settings");
                            } catch (Exception e) {
                                SpyLog.d("cannot open a11y settings: "
                                        + e.getMessage());
                            }
                        }
                    });
            list.addView(grant);
            return;
        }
        new Thread(new Runnable() {
            @Override
            public void run() {
                final List<SpyOverlayService.OverlayEvent>
                        evts = SpyOverlayService.snapshot();
                handler.post(new Runnable() {
                    @Override
                    public void run() {
                        show(evts);
                    }
                });
            }
        }).start();
    }

    private void show(
            List<SpyOverlayService.OverlayEvent> evts) {
        list.removeAllViews();
        int sus = 0;
        for (SpyOverlayService.OverlayEvent e : evts) {
            if (e.verdict == 1) sus++;
        }
        if (evts.isEmpty()) {
            note.setText("Catcher is on. No overlay events " +
                    "recorded yet.");
            TextView tv = new TextView(this);
            tv.setText("Nothing drawing over anything.");
            tv.setTextColor(0xFF888888);
            tv.setTextSize(14);
            tv.setGravity(Gravity.CENTER);
            list.addView(tv);
            return;
        }
        note.setText(evts.size() + " overlay events \u00B7 " +
                sus + " SUSPICIOUS");
        PackageManager pm = getPackageManager();
        for (SpyOverlayService.OverlayEvent e : evts) {
            String label = e.pkg;
            try {
                ApplicationInfo ai = pm.getApplicationInfo(
                        e.pkg, 0);
                label = String.valueOf(
                        pm.getApplicationLabel(ai));
            } catch (Exception ex) {
                // keep package name
            }
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setBackgroundColor(e.verdict == 1
                    ? 0xFF3A1F1F : 0xFF161B22);
            row.setPadding(20, 14, 20, 14);
            LinearLayout.LayoutParams lp =
                    new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams
                                    .MATCH_PARENT,
                            LinearLayout.LayoutParams
                                    .WRAP_CONTENT);
            lp.setMargins(0, 0, 0, 10);
            row.setLayoutParams(lp);
            row.setGravity(Gravity.CENTER_VERTICAL);

            LinearLayout mid = new LinearLayout(this);
            mid.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams mp =
                    new LinearLayout.LayoutParams(0,
                            LinearLayout.LayoutParams
                                    .WRAP_CONTENT,
                            1f);
            row.addView(mid, mp);

            TextView name = new TextView(this);
            name.setText(label);
            name.setTextColor(0xFFFFFFFF);
            name.setTextSize(15);
            name.setTypeface(null, Typeface.BOLD);
            mid.addView(name);

            TextView when = new TextView(this);
            when.setText(TFMT.format(new Date(e.time)));
            when.setTextColor(0xFF888888);
            when.setTextSize(12);
            mid.addView(when);

            TextView badge = new TextView(this);
            if (e.verdict == 1) {
                badge.setText("SUSPICIOUS");
                badge.setTextColor(0xFFFFFFFF);
                badge.setBackgroundColor(0xFFF44336);
            } else if (e.verdict == 0) {
                badge.setText("normal");
                badge.setTextColor(0xFFAAAAAA);
                badge.setBackgroundColor(0xFF2A2A2A);
            } else {
                badge.setText("UNKNOWN");
                badge.setTextColor(0xFF000000);
                badge.setBackgroundColor(0xFFFFC107);
            }
            badge.setTextSize(12);
            badge.setTypeface(null, Typeface.BOLD);
            badge.setGravity(Gravity.CENTER);
            badge.setPadding(14, 8, 14, 8);
            row.addView(badge);
            list.addView(row);
        }
        SpyLog.d("overlay-log shown: " + evts.size() +
                " events, " + sus + " suspicious");
    }

    private Button bigButton(String text, int bg,
                             int fg) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextSize(14);
        b.setTypeface(null, Typeface.BOLD);
        b.setTextColor(fg);
        b.setBackgroundColor(bg);
        LinearLayout.LayoutParams lp =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams
                                .MATCH_PARENT,
                        LinearLayout.LayoutParams
                                .WRAP_CONTENT);
        lp.setMargins(0, 8, 0, 8);
        b.setLayoutParams(lp);
        return b;
    }

    private void addFooter(LinearLayout root) {
        TextView footer = new TextView(this);
        footer.setText("Developed by Bain Amigo \u00B7 v" +
                appVersion());
        footer.setTextColor(0xFFFFD700);
        footer.setTextSize(12);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, 20, 0, 8);
        footer.setOnLongClickListener(
                new View.OnLongClickListener() {
                    @Override
                    public boolean onLongClick(View v) {
                        startActivity(new Intent(
                                OverlayLogActivity.this,
                                LogViewActivity.class));
                        return true;
                    }
                });
        root.addView(footer);
    }

    private String appVersion() {
        try {
            PackageInfo pi = getPackageManager()
                    .getPackageInfo(getPackageName(), 0);
            return pi.versionName;
        } catch (Exception e) {
            return "2.0";
        }
    }
}

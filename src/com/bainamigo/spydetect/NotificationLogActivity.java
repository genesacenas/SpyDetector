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
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Spy Detector v2.0 — NOTIFICATION LOG.
 * Per-app notification counts, newest first. A quiet app
 * that suddenly spams notifications is worth a look.
 * Only counts while the listener is enabled and the app
 * has been running — history starts when you turn it on.
 */
public class NotificationLogActivity extends Activity {

    private final Handler handler = new Handler();
    private LinearLayout list;
    private TextView note;

    private static final SimpleDateFormat TFMT =
            new SimpleDateFormat("HH:mm:ss", Locale.US);

    private static class AppCount {
        String label;
        int count;
        long newest;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        SpyLog.d("notification-log screen opened");

        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF0D1117);
        root.setPadding(28, 28, 28, 28);
        scroll.addView(root);

        TextView title = new TextView(this);
        title.setText("\uD83D\uDD14 NOTIFICATIONS");
        title.setTextColor(0xFFFFD700);
        title.setTextSize(22);
        title.setTypeface(null, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 0, 0, 4);
        root.addView(title);

        TextView sub = new TextView(this);
        sub.setText("Which apps are making noise");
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
        if (!SpyNotificationService.isEnabled(this)) {
            SpyLog.d("notif-log: listener not enabled");
            note.setText("Notification access is off.\n" +
                    "Enable it so Spy Detector can count " +
                    "which apps post notifications.\n" +
                    "Only titles are recorded \u2014 never " +
                    "message content.");
            Button grant = bigButton(
                    "OPEN NOTIFICATION ACCESS SETTINGS",
                    0xFF00D4FF, 0xFF000000);
            grant.setOnClickListener(
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            try {
                                startActivity(new Intent(
                                        Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
                                SpyLog.d("opened notif-listener settings");
                            } catch (Exception e) {
                                SpyLog.d("cannot open notif settings: "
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
                final List<AppCount> rows = aggregate();
                handler.post(new Runnable() {
                    @Override
                    public void run() {
                        show(rows);
                    }
                });
            }
        }).start();
    }

    private List<AppCount> aggregate() {
        List<SpyNotificationService.NotifEntry> all =
                SpyNotificationService.snapshot();
        Map<String, AppCount> map =
                new HashMap<String, AppCount>();
        PackageManager pm = getPackageManager();
        for (SpyNotificationService.NotifEntry e : all) {
            AppCount ac = map.get(e.pkg);
            if (ac == null) {
                ac = new AppCount();
                String label = e.pkg;
                try {
                    ApplicationInfo ai = pm
                            .getApplicationInfo(e.pkg, 0);
                    label = String.valueOf(
                            pm.getApplicationLabel(ai));
                } catch (Exception ex) {
                    // keep package name
                }
                ac.label = label;
                ac.count = 0;
                ac.newest = 0;
                map.put(e.pkg, ac);
            }
            ac.count++;
            if (e.time > ac.newest) ac.newest = e.time;
        }
        List<AppCount> rows =
                new ArrayList<AppCount>(map.values());
        Collections.sort(rows, new Comparator<AppCount>() {
            @Override
            public int compare(AppCount a, AppCount b) {
                return Integer.compare(b.count, a.count);
            }
        });
        SpyLog.d("notif-log: " + all.size() +
                " notifications from " + rows.size() +
                " apps");
        return rows;
    }

    private void show(List<AppCount> rows) {
        list.removeAllViews();
        if (rows.isEmpty()) {
            note.setText("Listener is on. No notifications " +
                    "recorded yet \u2014 history starts when " +
                    "you enable it.");
            TextView tv = new TextView(this);
            tv.setText("Quiet so far.");
            tv.setTextColor(0xFF888888);
            tv.setTextSize(14);
            tv.setGravity(Gravity.CENTER);
            list.addView(tv);
            return;
        }
        note.setText(rows.size() + " noisy apps");
        for (AppCount ac : rows) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setBackgroundColor(0xFF161B22);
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
            name.setText(ac.label);
            name.setTextColor(0xFFFFFFFF);
            name.setTextSize(15);
            name.setTypeface(null, Typeface.BOLD);
            mid.addView(name);

            TextView when = new TextView(this);
            when.setText("latest " +
                    TFMT.format(new Date(ac.newest)));
            when.setTextColor(0xFF888888);
            when.setTextSize(12);
            mid.addView(when);

            TextView count = new TextView(this);
            count.setText(String.valueOf(ac.count));
            count.setTextColor(0xFFFFD700);
            count.setTextSize(20);
            count.setTypeface(null, Typeface.BOLD);
            row.addView(count);
            list.addView(row);
        }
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
                                NotificationLogActivity.this,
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

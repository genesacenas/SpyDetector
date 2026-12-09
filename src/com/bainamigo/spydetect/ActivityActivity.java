package com.bainamigo.spydetect;

import android.app.Activity;
import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Spy Detector v2.0 — APP ACTIVITY.
 * Lists third-party apps by foreground time today
 * (UsageStatsManager). Needs Usage access; without it we
 * show the grant button instead of guessing.
 */
public class ActivityActivity extends Activity {

    private final Handler handler = new Handler();
    private LinearLayout list;
    private TextView note;

    private static class Row {
        String pkg;
        String label;
        long fgMs;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        SpyLog.d("activity screen opened");

        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF0D1117);
        root.setPadding(28, 28, 28, 28);
        scroll.addView(root);

        TextView title = new TextView(this);
        title.setText("\uD83D\uDCCA APP ACTIVITY");
        title.setTextColor(0xFFFFD700);
        title.setTextSize(22);
        title.setTypeface(null, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 0, 0, 4);
        root.addView(title);

        TextView sub = new TextView(this);
        sub.setText("Foreground time today");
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
        if (!UsageGate.hasAccess(this)) {
            SpyLog.d("activity: no usage access");
            note.setText("Usage access is off, so Android " +
                    "won't share app activity.\nGrant it to " +
                    "see foreground times.");
            Button grant = bigButton("OPEN USAGE ACCESS SETTINGS",
                    0xFF00D4FF, 0xFF000000);
            grant.setOnClickListener(
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            UsageGate.openSettings(
                                    ActivityActivity.this);
                        }
                    });
            list.addView(grant);
            return;
        }
        note.setText("Reading usage stats\u2026");
        new Thread(new Runnable() {
            @Override
            public void run() {
                final List<Row> rows = query();
                handler.post(new Runnable() {
                    @Override
                    public void run() {
                        show(rows);
                    }
                });
            }
        }).start();
    }

    private List<Row> query() {
        List<Row> out = new ArrayList<Row>();
        try {
            UsageStatsManager usm = (UsageStatsManager)
                    getSystemService(
                            Context.USAGE_STATS_SERVICE);
            if (usm == null) {
                SpyLog.d("activity: no UsageStatsManager");
                return out;
            }
            long end = System.currentTimeMillis();
            long start = end - 24L * 60 * 60 * 1000;
            List<UsageStats> stats = usm.queryUsageStats(
                    UsageStatsManager.INTERVAL_DAILY,
                    start, end);
            if (stats == null) {
                SpyLog.d("activity: null stats");
                return out;
            }
            PackageManager pm = getPackageManager();
            String own = getPackageName();
            for (UsageStats s : stats) {
                if (s.getTotalTimeInForeground() <= 0)
                    continue;
                String pkg = s.getPackageName();
                if (pkg.equals(own)) continue;
                try {
                    ApplicationInfo ai = pm
                            .getApplicationInfo(pkg, 0);
                    if ((ai.flags &
                            ApplicationInfo.FLAG_SYSTEM)
                            != 0) {
                        continue;
                    }
                    Row r = new Row();
                    r.pkg = pkg;
                    r.label = String.valueOf(
                            pm.getApplicationLabel(ai));
                    r.fgMs = s.getTotalTimeInForeground();
                    out.add(r);
                } catch (PackageManager.NameNotFoundException
                        e) {
                    // App gone since stats were taken.
                }
            }
            Collections.sort(out,
                    new Comparator<Row>() {
                        @Override
                        public int compare(Row a, Row b) {
                            return Long.compare(b.fgMs,
                                    a.fgMs);
                        }
                    });
            SpyLog.d("activity: " + out.size() +
                    " apps with foreground time");
        } catch (SecurityException se) {
            SpyLog.d("activity refused: " + se.getMessage());
            final String m = se.getMessage();
            handler.post(new Runnable() {
                @Override
                public void run() {
                    Toast.makeText(ActivityActivity.this,
                            "Usage access refused",
                            Toast.LENGTH_SHORT).show();
                    note.setText("Refused: " + m);
                }
            });
        } catch (Exception e) {
            SpyLog.d("activity failed: " + e.getMessage());
        }
        return out;
    }

    private void show(List<Row> rows) {
        note.setText(rows.size() +
                " apps used in the last 24h");
        list.removeAllViews();
        if (rows.isEmpty()) {
            TextView tv = new TextView(this);
            tv.setText("No foreground activity recorded.");
            tv.setTextColor(0xFF888888);
            tv.setTextSize(14);
            tv.setGravity(Gravity.CENTER);
            list.addView(tv);
            return;
        }
        for (Row r : rows) {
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

            TextView name = new TextView(this);
            name.setText(r.label);
            name.setTextColor(0xFFFFFFFF);
            name.setTextSize(15);
            name.setTypeface(null, Typeface.BOLD);
            LinearLayout.LayoutParams np =
                    new LinearLayout.LayoutParams(0,
                            LinearLayout.LayoutParams
                                    .WRAP_CONTENT,
                            1f);
            row.addView(name, np);

            TextView t = new TextView(this);
            t.setText(fmtTime(r.fgMs));
            t.setTextColor(0xFFFFD700);
            t.setTextSize(14);
            t.setTypeface(null, Typeface.BOLD);
            row.addView(t);
            list.addView(row);
        }
    }

    private static String fmtTime(long ms) {
        long s = ms / 1000;
        long h = s / 3600;
        long m = (s % 3600) / 60;
        s = s % 60;
        if (h > 0) return h + "h " + m + "m";
        if (m > 0) return m + "m " + s + "s";
        return s + "s";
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
                                ActivityActivity.this,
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

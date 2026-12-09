package com.bainamigo.spydetect;

import android.app.Activity;
import android.app.usage.NetworkStats;
import android.app.usage.NetworkStatsManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.net.ConnectivityManager;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Spy Detector v2.0 — DATA HISTORY.
 * Per-app mobile + WiFi bytes for the last 24h
 * (NetworkStatsManager). Needs Usage access, same gate
 * as APP ACTIVITY. A sudden uploader stands out here.
 */
public class DataHistoryActivity extends Activity {

    private final Handler handler = new Handler();
    private LinearLayout list;
    private TextView note;

    private static class Row {
        String label;
        long tx;
        long rx;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        SpyLog.d("data-history screen opened");

        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF0D1117);
        root.setPadding(28, 28, 28, 28);
        scroll.addView(root);

        TextView title = new TextView(this);
        title.setText("\uD83D\uDCE1 DATA HISTORY");
        title.setTextColor(0xFFFFD700);
        title.setTextSize(22);
        title.setTypeface(null, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 0, 0, 4);
        root.addView(title);

        TextView sub = new TextView(this);
        sub.setText("Per-app bytes, last 24h (mobile + WiFi)");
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
            SpyLog.d("data-history: no usage access");
            note.setText("Usage access is off, so Android " +
                    "won't share per-app data history.\n" +
                    "Grant it to see 24h upload/download.");
            Button grant = bigButton("OPEN USAGE ACCESS SETTINGS",
                    0xFF00D4FF, 0xFF000000);
            grant.setOnClickListener(
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            UsageGate.openSettings(
                                    DataHistoryActivity.this);
                        }
                    });
            list.addView(grant);
            return;
        }
        note.setText("Reading network stats\u2026");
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
        Map<Integer, long[]> byUid =
                new HashMap<Integer, long[]>();
        try {
            NetworkStatsManager nsm =
                    (NetworkStatsManager) getSystemService(
                            Context.NETWORK_STATS_SERVICE);
            if (nsm == null) {
                SpyLog.d("data-history: no NetworkStatsManager");
                return new ArrayList<Row>();
            }
            long end = System.currentTimeMillis();
            long start = end - 24L * 60 * 60 * 1000;
            // TYPE_MOBILE / TYPE_WIFI cover API 24+; the
            // TRANSPORT_* constants only work on 28+.
            accumulate(nsm, ConnectivityManager.TYPE_MOBILE,
                    start, end, byUid);
            accumulate(nsm, ConnectivityManager.TYPE_WIFI,
                    start, end, byUid);
        } catch (SecurityException se) {
            SpyLog.d("data-history refused: " +
                    se.getMessage());
            final String m = se.getMessage();
            handler.post(new Runnable() {
                @Override
                public void run() {
                    Toast.makeText(
                            DataHistoryActivity.this,
                            "Usage access refused",
                            Toast.LENGTH_SHORT).show();
                    note.setText("Refused: " + m);
                }
            });
            return new ArrayList<Row>();
        } catch (Exception e) {
            SpyLog.d("data-history failed: " +
                    e.getMessage());
            return new ArrayList<Row>();
        }

        // Map UIDs to third-party package labels.
        List<Row> out = new ArrayList<Row>();
        PackageManager pm = getPackageManager();
        String own = getPackageName();
        for (Map.Entry<Integer, long[]> e :
                byUid.entrySet()) {
            int uid = e.getKey();
            long[] b = e.getValue();
            if (b[0] <= 0 && b[1] <= 0) continue;
            String[] pkgs;
            try {
                pkgs = pm.getPackagesForUid(uid);
            } catch (Exception ex) {
                continue;
            }
            if (pkgs == null || pkgs.length == 0) continue;
            String label = null;
            for (String p : pkgs) {
                if (p.equals(own)) continue;
                try {
                    ApplicationInfo ai = pm
                            .getApplicationInfo(p, 0);
                    if ((ai.flags &
                            ApplicationInfo.FLAG_SYSTEM)
                            != 0) {
                        continue;
                    }
                    label = String.valueOf(
                            pm.getApplicationLabel(ai));
                    break;
                } catch (PackageManager.NameNotFoundException
                        ex) {
                    // skip
                }
            }
            if (label == null) continue;
            Row r = new Row();
            r.label = label;
            r.tx = b[0];
            r.rx = b[1];
            out.add(r);
        }
        Collections.sort(out, new Comparator<Row>() {
            @Override
            public int compare(Row a, Row b) {
                return Long.compare(b.tx, a.tx);
            }
        });
        SpyLog.d("data-history: " + out.size() +
                " apps with traffic in 24h");
        return out;
    }

    private void accumulate(NetworkStatsManager nsm,
                            int type, long start, long end,
                            Map<Integer, long[]> byUid)
            throws Exception {
        NetworkStats stats = null;
        try {
            stats = nsm.querySummary(type, null, start, end);
            NetworkStats.Bucket bucket =
                    new NetworkStats.Bucket();
            while (stats.hasNextBucket()) {
                stats.getNextBucket(bucket);
                int uid = bucket.getUid();
                long[] b = byUid.get(uid);
                if (b == null) {
                    b = new long[2];
                    byUid.put(uid, b);
                }
                b[0] += bucket.getTxBytes();
                b[1] += bucket.getRxBytes();
            }
        } finally {
            if (stats != null) stats.close();
        }
    }

    private void show(List<Row> rows) {
        note.setText(rows.size() +
                " apps moved data in the last 24h");
        list.removeAllViews();
        if (rows.isEmpty()) {
            TextView tv = new TextView(this);
            tv.setText("No per-app traffic recorded.");
            tv.setTextColor(0xFF888888);
            tv.setTextSize(14);
            tv.setGravity(Gravity.CENTER);
            list.addView(tv);
            return;
        }
        for (Row r : rows) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.VERTICAL);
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

            TextView name = new TextView(this);
            name.setText(r.label);
            name.setTextColor(0xFFFFFFFF);
            name.setTextSize(15);
            name.setTypeface(null, Typeface.BOLD);
            row.addView(name);

            TextView data = new TextView(this);
            data.setText("\u2191 " +
                    SpyScan.fmtBytes(r.tx) + " sent / " +
                    "\u2193 " + SpyScan.fmtBytes(r.rx) +
                    " received");
            // Heavy uploaders get the gold flag.
            boolean heavyUp = r.tx > 10L * 1024 * 1024;
            data.setTextColor(heavyUp ? 0xFFFFC107
                    : 0xFFAAAAAA);
            data.setTextSize(13);
            if (heavyUp) {
                data.setTypeface(null, Typeface.BOLD);
            }
            row.addView(data);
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
                                DataHistoryActivity.this,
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

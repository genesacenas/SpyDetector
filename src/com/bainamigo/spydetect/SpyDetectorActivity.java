package com.bainamigo.spydetect;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

/**
 * Spy Detector v2.0 — permission audit + data-usage scan,
 * plus APP ACTIVITY, DATA HISTORY, DEVICE ADMINS,
 * NOTIFICATION LOG and OVERLAY CATCHER.
 * Flags third-party apps that pair sensitive permissions
 * with internet access.
 */
public class SpyDetectorActivity extends Activity {

    private final Handler handler = new Handler();
    private LinearLayout resultsList;
    private TextView progressNote;
    private TextView summaryText;
    private Button scanBtn;
    private volatile boolean scanning = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        SpyLog.init(this);

        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF0D1117);
        root.setPadding(28, 28, 28, 28);
        scroll.addView(root);

        TextView title = new TextView(this);
        title.setText("\uD83D\uDD75\uFE0F SPY DETECTOR");
        title.setTextColor(0xFFFFD700);
        title.setTextSize(26);
        title.setTypeface(null, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        TextView sub = new TextView(this);
        sub.setText("Permission audit + data usage");
        sub.setTextColor(0xFF00D4FF);
        sub.setTextSize(14);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, 0, 0, 16);
        root.addView(sub);

        scanBtn = new Button(this);
        scanBtn.setText("\uD83D\uDD0D SCAN NOW");
        scanBtn.setTextSize(16);
        scanBtn.setTypeface(null, Typeface.BOLD);
        scanBtn.setTextColor(0xFF000000);
        scanBtn.setBackgroundColor(0xFF00D4FF);
        LinearLayout.LayoutParams blp =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);
        blp.setMargins(0, 0, 0, 12);
        scanBtn.setLayoutParams(blp);
        scanBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                runScan();
            }
        });
        root.addView(scanBtn);

        // v2.0: five new capability screens.
        addNavRow(root, "\uD83D\uDCCA  APP ACTIVITY",
                ActivityActivity.class);
        addNavRow(root, "\uD83D\uDCE1  DATA HISTORY",
                DataHistoryActivity.class);
        addNavRow(root, "\uD83D\uDEE1\uFE0F  DEVICE ADMINS",
                DeviceAdminsActivity.class);
        addNavRow(root, "\uD83D\uDD14  NOTIFICATIONS",
                NotificationLogActivity.class);
        addNavRow(root, "\uD83E\uDE9F  OVERLAYS",
                OverlayLogActivity.class);

        progressNote = new TextView(this);
        progressNote.setTextColor(0xFFAAAAAA);
        progressNote.setTextSize(13);
        progressNote.setGravity(Gravity.CENTER);
        progressNote.setPadding(0, 0, 0, 8);
        root.addView(progressNote);

        summaryText = new TextView(this);
        summaryText.setTextColor(0xFFFFFFFF);
        summaryText.setTextSize(15);
        summaryText.setTypeface(null, Typeface.BOLD);
        summaryText.setGravity(Gravity.CENTER);
        summaryText.setPadding(0, 0, 0, 12);
        root.addView(summaryText);

        resultsList = new LinearLayout(this);
        resultsList.setOrientation(LinearLayout.VERTICAL);
        root.addView(resultsList);

        addFooter(root);
        setContentView(scroll);

        runScan();
    }

    private void addNavRow(LinearLayout root, String label,
                             final Class<?> cls) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextSize(14);
        b.setTypeface(null, Typeface.BOLD);
        b.setTextColor(0xFFFFD700);
        b.setBackgroundColor(0xFF161B22);
        b.setGravity(Gravity.LEFT | Gravity.CENTER_VERTICAL);
        b.setPadding(24, 0, 24, 0);
        LinearLayout.LayoutParams lp =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, 8);
        b.setLayoutParams(lp);
        b.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                SpyLog.d("nav: " + cls.getSimpleName());
                startActivity(new Intent(
                        SpyDetectorActivity.this, cls));
            }
        });
        root.addView(b);
    }

    private void addFooter(LinearLayout root) {        TextView footer = new TextView(this);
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
                                SpyDetectorActivity.this,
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

    private void runScan() {
        if (scanning) return;
        scanning = true;
        scanBtn.setEnabled(false);
        progressNote.setText("Scanning installed apps\u2026");
        summaryText.setText("");
        resultsList.removeAllViews();
        SpyLog.d("scan started");
        new Thread(new Runnable() {
            @Override
            public void run() {
                final List<SpyScan.AppRisk> res =
                        SpyScan.scan(SpyDetectorActivity.this);
                handler.post(new Runnable() {
                    @Override
                    public void run() {
                        showResults(res);
                        scanning = false;
                        scanBtn.setEnabled(true);
                        progressNote.setText("");
                    }
                });
            }
        }).start();
    }

    private void showResults(List<SpyScan.AppRisk> res) {
        int high = 0, med = 0;
        for (SpyScan.AppRisk r : res) {
            if (r.risk == SpyScan.RISK_HIGH) high++;
            else if (r.risk == SpyScan.RISK_MEDIUM) med++;
        }
        summaryText.setText(res.size() + " apps scanned \u00B7 " +
                high + " HIGH \u00B7 " + med + " MEDIUM");
        SpyLog.d("results shown: " + res.size() +
                " apps, " + high + " HIGH, " + med +
                " MEDIUM");
        if (res.isEmpty()) {
            TextView tv = new TextView(this);
            tv.setText("No third-party apps found.");
            tv.setTextColor(0xFF888888);
            tv.setTextSize(14);
            tv.setGravity(Gravity.CENTER);
            resultsList.addView(tv);
            return;
        }
        for (final SpyScan.AppRisk r : res) {
            resultsList.addView(rowFor(r));
        }
    }

    private LinearLayout rowFor(final SpyScan.AppRisk r) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setBackgroundColor(0xFF161B22);
        row.setPadding(16, 14, 16, 14);
        LinearLayout.LayoutParams lp =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, 10);
        row.setLayoutParams(lp);
        row.setGravity(Gravity.CENTER_VERTICAL);

        ImageView icon = new ImageView(this);
        if (r.icon != null) {
            icon.setImageDrawable(r.icon);
        }
        LinearLayout.LayoutParams ip =
                new LinearLayout.LayoutParams(96, 96);
        ip.setMargins(0, 0, 16, 0);
        row.addView(icon, ip);

        LinearLayout mid = new LinearLayout(this);
        mid.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams mp =
                new LinearLayout.LayoutParams(0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1f);
        row.addView(mid, mp);

        TextView name = new TextView(this);
        name.setText(r.appName);
        name.setTextColor(0xFFFFFFFF);
        name.setTextSize(15);
        name.setTypeface(null, Typeface.BOLD);
        mid.addView(name);

        TextView data = new TextView(this);
        data.setText("\u2191 " +
                SpyScan.fmtBytes(r.txBytes) + " sent / \u2193 " +
                SpyScan.fmtBytes(r.rxBytes) + " received");
        data.setTextColor(0xFFAAAAAA);
        data.setTextSize(12);
        mid.addView(data);

        TextView badge = new TextView(this);
        badge.setText(SpyScan.riskName(r.risk));
        badge.setTextSize(13);
        badge.setTypeface(null, Typeface.BOLD);
        badge.setGravity(Gravity.CENTER);
        badge.setPadding(18, 10, 18, 10);
        if (r.risk == SpyScan.RISK_HIGH) {
            badge.setTextColor(0xFFFFFFFF);
            badge.setBackgroundColor(0xFFF44336);
        } else if (r.risk == SpyScan.RISK_MEDIUM) {
            badge.setTextColor(0xFF000000);
            badge.setBackgroundColor(0xFFFFC107);
        } else {
            badge.setTextColor(0xFFFFFFFF);
            badge.setBackgroundColor(0xFF4CAF50);
        }
        row.addView(badge);

        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(
                        SpyDetectorActivity.this,
                        AppDetailActivity.class);
                i.putExtra("pkg", r.packageName);
                startActivity(i);
            }
        });
        return row;
    }
}

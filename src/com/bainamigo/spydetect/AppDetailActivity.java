package com.bainamigo.spydetect;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

/**
 * Spy Detector v2.0 — per-app detail: permissions,
 * data usage, running state, one-tap close.
 */
public class AppDetailActivity extends Activity {

    private String pkg;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        pkg = getIntent().getStringExtra("pkg");
        if (pkg == null) {
            finish();
            return;
        }
        SpyLog.d("detail opened: " + pkg);

        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF0D1117);
        root.setPadding(28, 28, 28, 28);
        scroll.addView(root);

        PackageManager pm = getPackageManager();
        String appName = pkg;
        Drawable icon = null;
        List<String> perms = new ArrayList<String>();
        boolean hasInternet = false;
        long tx = -1, rx = -1;
        try {
            PackageInfo pi = pm.getPackageInfo(pkg,
                    PackageManager.GET_PERMISSIONS);
            ApplicationInfo ai = pi.applicationInfo;
            appName = String.valueOf(
                    pm.getApplicationLabel(ai));
            icon = pm.getApplicationIcon(ai);
            if (pi.requestedPermissions != null) {
                for (String p : pi.requestedPermissions) {
                    perms.add(p);
                    if (p.equals(
                            "android.permission.INTERNET")) {
                        hasInternet = true;
                    }
                }
            }
            tx = android.net.TrafficStats
                    .getUidTxBytes(ai.uid);
            rx = android.net.TrafficStats
                    .getUidRxBytes(ai.uid);
        } catch (Exception e) {
            SpyLog.d("detail load failed " + pkg + ": " +
                    e.getMessage());
        }

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(0, 0, 0, 12);
        root.addView(head);

        ImageView iv = new ImageView(this);
        if (icon != null) iv.setImageDrawable(icon);
        LinearLayout.LayoutParams ip =
                new LinearLayout.LayoutParams(128, 128);
        ip.setMargins(0, 0, 20, 0);
        head.addView(iv, ip);

        LinearLayout ht = new LinearLayout(this);
        ht.setOrientation(LinearLayout.VERTICAL);
        head.addView(ht, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView name = new TextView(this);
        name.setText(appName);
        name.setTextColor(0xFFFFFFFF);
        name.setTextSize(20);
        name.setTypeface(null, Typeface.BOLD);
        ht.addView(name);

        TextView pkgTv = new TextView(this);
        pkgTv.setText(pkg);
        pkgTv.setTextColor(0xFF888888);
        pkgTv.setTextSize(12);
        ht.addView(pkgTv);

        // Risk badge
        int sens = 0;
        for (String p : perms) {
            if (SpyScan.isSensitive(p)) sens++;
        }
        int risk;
        if (!hasInternet) risk = SpyScan.RISK_LOW;
        else if (sens == 0) risk = SpyScan.RISK_LOW;
        else if (sens <= 2) risk = SpyScan.RISK_MEDIUM;
        else risk = SpyScan.RISK_HIGH;

        TextView badge = new TextView(this);
        badge.setText("RISK: " + SpyScan.riskName(risk) +
                " \u00B7 " + sens + " sensitive permission" +
                (sens == 1 ? "" : "s"));
        badge.setTextSize(14);
        badge.setTypeface(null, Typeface.BOLD);
        badge.setGravity(Gravity.CENTER);
        badge.setPadding(16, 14, 16, 14);
        if (risk == SpyScan.RISK_HIGH) {
            badge.setTextColor(0xFFFFFFFF);
            badge.setBackgroundColor(0xFFF44336);
        } else if (risk == SpyScan.RISK_MEDIUM) {
            badge.setTextColor(0xFF000000);
            badge.setBackgroundColor(0xFFFFC107);
        } else {
            badge.setTextColor(0xFFFFFFFF);
            badge.setBackgroundColor(0xFF4CAF50);
        }
        LinearLayout.LayoutParams blp =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);
        blp.setMargins(0, 0, 0, 12);
        badge.setLayoutParams(blp);
        root.addView(badge);

        // Data usage card
        LinearLayout card = card(root);
        addLine(card, "DATA USAGE", 0xFFFFD700, 14, true);
        addLine(card, "\u2191 Sent: " +
                SpyScan.fmtBytes(tx), 0xFFCCCCCC, 13,
                false);
        addLine(card, "\u2193 Received: " +
                SpyScan.fmtBytes(rx), 0xFFCCCCCC, 13,
                false);

        // Status card
        LinearLayout card2 = card(root);
        addLine(card2, "STATUS", 0xFFFFD700, 14, true);
        boolean running = SpyScan.isRunning(this, pkg);
        addLine(card2,
                running ? "\u25CF Currently running"
                        : "\u25CB Not running",
                running ? 0xFFFFC107 : 0xFF888888, 13,
                false);

        // Permissions card
        LinearLayout card3 = card(root);
        addLine(card3, "PERMISSIONS (" + perms.size() + ")",
                0xFFFFD700, 14, true);
        if (perms.isEmpty()) {
            addLine(card3, "None declared.",
                    0xFF888888, 13, false);
        }
        for (String p : perms) {
            boolean s = SpyScan.isSensitive(p);
            TextView tv = new TextView(this);
            tv.setText((s ? "\u26A0 " : "\u00B7 ") +
                    SpyScan.shortPerm(p));
            tv.setTextColor(s ? 0xFFFFC107 : 0xFFAAAAAA);
            tv.setTextSize(13);
            if (s) tv.setTypeface(null, Typeface.BOLD);
            tv.setPadding(0, 4, 0, 4);
            card3.addView(tv);
        }

        // Close button
        Button closeBtn = new Button(this);
        closeBtn.setText(running ? "CLOSE APP" : "APP NOT RUNNING");
        closeBtn.setTextSize(15);
        closeBtn.setTypeface(null, Typeface.BOLD);
        closeBtn.setTextColor(0xFFFFFFFF);
        closeBtn.setBackgroundColor(
                running ? 0xFFF44336 : 0xFF555555);
        closeBtn.setEnabled(running);
        LinearLayout.LayoutParams clp =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);
        clp.setMargins(0, 4, 0, 8);
        closeBtn.setLayoutParams(clp);
        closeBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                SpyScan.kill(AppDetailActivity.this, pkg);
                Toast.makeText(AppDetailActivity.this,
                        "Close requested for " + pkg,
                        Toast.LENGTH_SHORT).show();
                finish();
            }
        });
        root.addView(closeBtn);

        // Footer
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
                                AppDetailActivity.this,
                                LogViewActivity.class));
                        return true;
                    }
                });
        root.addView(footer);

        setContentView(scroll);
    }

    private String appVersion() {
        try {
            PackageInfo pi = getPackageManager()
                    .getPackageInfo(getPackageName(), 0);
            return pi.versionName;
        } catch (Exception e) {
            return "1.0";
        }
    }

    private LinearLayout card(LinearLayout root) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackgroundColor(0xFF161B22);
        c.setPadding(24, 20, 24, 20);
        LinearLayout.LayoutParams lp =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, 16);
        c.setLayoutParams(lp);
        root.addView(c);
        return c;
    }

    private void addLine(LinearLayout card, String text,
                         int color, int size, boolean bold) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(color);
        tv.setTextSize(size);
        if (bold) tv.setTypeface(null, Typeface.BOLD);
        tv.setPadding(0, 4, 0, 4);
        card.addView(tv);
    }
}

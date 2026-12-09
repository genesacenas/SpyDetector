package com.bainamigo.spydetect;

import android.app.Activity;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

/**
 * Spy Detector v2.0 — DEVICE ADMINS.
 * Lists active device-admin apps. Admins hold special
 * power (lock, wipe, password rules) and cannot be
 * killed like normal apps — worth knowing who they are.
 * No special permission needed.
 */
public class DeviceAdminsActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        SpyLog.d("device-admins screen opened");

        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF0D1117);
        root.setPadding(28, 28, 28, 28);
        scroll.addView(root);

        TextView title = new TextView(this);
        title.setText("\uD83D\uDEE1\uFE0F DEVICE ADMINS");
        title.setTextColor(0xFFFFD700);
        title.setTextSize(22);
        title.setTypeface(null, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 0, 0, 4);
        root.addView(title);

        TextView sub = new TextView(this);
        sub.setText("Apps with device-admin power");
        sub.setTextColor(0xFF00D4FF);
        sub.setTextSize(13);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, 0, 0, 8);
        root.addView(sub);

        TextView warn = new TextView(this);
        warn.setText("Device admins can lock or wipe this " +
                "phone and cannot be closed like normal " +
                "apps. Remove them only in Settings.");
        warn.setTextColor(0xFFFFC107);
        warn.setTextSize(13);
        warn.setGravity(Gravity.CENTER);
        warn.setPadding(0, 0, 0, 16);
        root.addView(warn);

        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        root.addView(list);

        List<ComponentName> admins = null;
        try {
            DevicePolicyManager dpm =
                    (DevicePolicyManager) getSystemService(
                            Context.DEVICE_POLICY_SERVICE);
            if (dpm != null) {
                admins = dpm.getActiveAdmins();
            }
        } catch (SecurityException se) {
            SpyLog.d("device-admins refused: " +
                    se.getMessage());
        } catch (Exception e) {
            SpyLog.d("device-admins failed: " +
                    e.getMessage());
        }

        PackageManager pm = getPackageManager();
        int count = 0;
        if (admins != null) {
            for (ComponentName cn : admins) {
                String pkg = cn.getPackageName();
                String label = pkg;
                try {
                    label = String.valueOf(pm
                            .getApplicationLabel(pm
                                    .getApplicationInfo(
                                            pkg, 0)));
                } catch (Exception e) {
                    // keep package name
                }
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
                name.setText("\u26A0 " + label);
                name.setTextColor(0xFFFFC107);
                name.setTextSize(15);
                name.setTypeface(null, Typeface.BOLD);
                row.addView(name);

                TextView cls = new TextView(this);
                cls.setText(pkg + "\n" + cn.getClassName());
                cls.setTextColor(0xFF888888);
                cls.setTextSize(12);
                row.addView(cls);
                list.addView(row);
                count++;
            }
        }
        SpyLog.d("device-admins: " + count + " active");

        if (count == 0) {
            TextView tv = new TextView(this);
            tv.setText("No active device admins.\n" +
                    "That is the normal, healthy state.");
            tv.setTextColor(0xFF4CAF50);
            tv.setTextSize(14);
            tv.setGravity(Gravity.CENTER);
            tv.setPadding(0, 8, 0, 8);
            list.addView(tv);
        }

        Button settingsBtn = new Button(this);
        settingsBtn.setText("OPEN DEVICE ADMIN SETTINGS");
        settingsBtn.setTextSize(14);
        settingsBtn.setTypeface(null, Typeface.BOLD);
        settingsBtn.setTextColor(0xFF000000);
        settingsBtn.setBackgroundColor(0xFF00D4FF);
        LinearLayout.LayoutParams blp =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams
                                .MATCH_PARENT,
                        LinearLayout.LayoutParams
                                .WRAP_CONTENT);
        blp.setMargins(0, 8, 0, 8);
        settingsBtn.setLayoutParams(blp);
        settingsBtn.setOnClickListener(
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        try {
                            startActivity(new Intent(
                                    Settings
                                            .ACTION_SECURITY_SETTINGS));
                            SpyLog.d("opened security settings");
                        } catch (Exception e) {
                            SpyLog.d("cannot open security " +
                                    "settings: " +
                                    e.getMessage());
                        }
                    }
                });
        list.addView(settingsBtn);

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
                                DeviceAdminsActivity.this,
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
            return "2.0";
        }
    }
}

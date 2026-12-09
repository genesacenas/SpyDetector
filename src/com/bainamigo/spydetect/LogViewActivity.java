package com.bainamigo.spydetect;

import android.app.Activity;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.method.ScrollingMovementMethod;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/**
 * Spy Detector v2.0 — debug log viewer.
 */
public class LogViewActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF0D1117);
        root.setPadding(28, 28, 28, 28);

        TextView title = new TextView(this);
        title.setText("DEBUG LOG");
        title.setTextColor(0xFFFFD700);
        title.setTextSize(20);
        title.setTypeface(null, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 0, 0, 16);
        root.addView(title);

        ScrollView scroll = new ScrollView(this);
        TextView logText = new TextView(this);
        logText.setText(SpyLog.readAll());
        logText.setTextColor(0xFFCCCCCC);
        logText.setTextSize(12);
        logText.setTypeface(Typeface.MONOSPACE);
        logText.setTextIsSelectable(true);
        logText.setMovementMethod(
                new ScrollingMovementMethod());
        scroll.addView(logText);
        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0,
                1f));

        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        btnRow.setPadding(0, 16, 0, 0);

        Button clearBtn = new Button(this);
        clearBtn.setText("CLEAR");
        clearBtn.setTextColor(0xFFFFFFFF);
        clearBtn.setBackgroundColor(0xFFF44336);
        final TextView tv = logText;
        clearBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                SpyLog.clear();
                tv.setText(SpyLog.readAll());
            }
        });
        LinearLayout.LayoutParams p1 =
                new LinearLayout.LayoutParams(0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1f);
        p1.setMargins(0, 0, 8, 0);
        btnRow.addView(clearBtn, p1);

        Button copyBtn = new Button(this);
        copyBtn.setText("COPY");
        copyBtn.setTextColor(0xFF000000);
        copyBtn.setBackgroundColor(0xFF00D4FF);
        copyBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                android.content.ClipboardManager cm =
                        (android.content.ClipboardManager)
                                getSystemService(
                                        android.content.Context
                                                .CLIPBOARD_SERVICE);
                cm.setPrimaryClip(
                        android.content.ClipData.newPlainText(
                                "spy-log",
                                SpyLog.readAll()));
                Toast.makeText(LogViewActivity.this,
                        "Log copied", Toast.LENGTH_SHORT)
                        .show();
            }
        });
        LinearLayout.LayoutParams pCopy =
                new LinearLayout.LayoutParams(0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1f);
        pCopy.setMargins(8, 0, 8, 0);
        btnRow.addView(copyBtn, pCopy);

        Button closeBtn = new Button(this);
        closeBtn.setText("CLOSE");
        closeBtn.setTextColor(0xFF000000);
        closeBtn.setBackgroundColor(0xFFFFD700);
        closeBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        LinearLayout.LayoutParams p2 =
                new LinearLayout.LayoutParams(0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1f);
        p2.setMargins(8, 0, 0, 0);
        btnRow.addView(closeBtn, p2);

        root.addView(btnRow);
        setContentView(root);
    }
}

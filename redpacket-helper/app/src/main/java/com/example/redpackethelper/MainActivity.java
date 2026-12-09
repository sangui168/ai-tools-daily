package com.example.redpackethelper;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(28, 36, 28, 28);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setBackgroundColor(0xFFF5F7FA);

        TextView title = new TextView(this);
        title.setText("直播红包福袋助手");
        title.setTextSize(25);
        title.setTextColor(0xFF172B4D);
        title.setPadding(0, 8, 0, 18);
        root.addView(title);

        TextView desc = new TextView(this);
        desc.setText("支持抖音、快手直播页面的可见红包和福袋按钮识别。\n\n开启辅助功能后，在直播页面检测到明确的参与按钮时会尝试自动点击。\n\n注意：本工具不能自动寻找直播间，也不能绕过验证码、平台限制或风控。手机必须保持开机，应用和直播页面需处于可访问状态。");
        desc.setTextSize(16);
        desc.setTextColor(0xFF334155);
        desc.setLineSpacing(8, 1f);
        root.addView(desc);

        Button enable = new Button(this);
        enable.setText("开启自动识别 / 辅助功能");
        enable.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        root.addView(enable);

        TextView hint = new TextView(this);
        hint.setText("开启后返回本应用，再打开抖音或快手并进入直播间。");
        hint.setTextSize(14);
        hint.setTextColor(0xFF64748B);
        hint.setPadding(0, 18, 0, 0);
        root.addView(hint);
        setContentView(root);
    }
}

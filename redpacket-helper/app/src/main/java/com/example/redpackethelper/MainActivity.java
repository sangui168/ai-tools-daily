package com.example.redpackethelper;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private SharedPreferences prefs;
    private TextView status;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("runner", MODE_PRIVATE);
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
        desc.setText("选择平台后启动自动巡查：尝试打开直播入口、浏览当前可见直播卡片、进入直播间监测参与按钮；约 52 秒未发现可参与项目时尝试返回并继续浏览。\n\n请先开启辅助功能。平台页面更新、入口文字差异或系统后台限制都可能导致自动导航失败。不会绕过验证码、风控或平台参与规则。");
        desc.setTextSize(15);
        desc.setTextColor(0xFF334155);
        desc.setLineSpacing(7, 1f);
        root.addView(desc);

        Button enable = new Button(this);
        enable.setText("第一步：开启辅助功能");
        enable.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        root.addView(enable);

        Button douyin = new Button(this);
        douyin.setText("第二步：启动抖音自动巡查");
        douyin.setOnClickListener(v -> launchPlatform("douyin", "com.ss.android.ugc.aweme"));
        root.addView(douyin);

        Button kuaishou = new Button(this);
        kuaishou.setText("启动快手自动巡查");
        kuaishou.setOnClickListener(v -> launchPlatform("kuaishou", "com.smile.gifmaker"));
        root.addView(kuaishou);

        Button stop = new Button(this);
        stop.setText("停止自动巡查");
        stop.setOnClickListener(v -> {
            prefs.edit().putBoolean("running", false).apply();
            status.setText("状态：已停止");
            Toast.makeText(this, "已停止", Toast.LENGTH_SHORT).show();
        });
        root.addView(stop);

        status = new TextView(this);
        status.setTextSize(15);
        status.setTextColor(0xFF0F766E);
        status.setPadding(0, 18, 0, 0);
        status.setText(prefs.getBoolean("running", false) ? "状态：运行中" : "状态：未启动");
        root.addView(status);

        TextView note = new TextView(this);
        note.setText("说明：自动巡查只针对应用当前显示、可访问的直播列表，不等于全网搜索。建议保持屏幕常亮并将本应用设为不受电池优化限制。");
        note.setTextSize(13);
        note.setTextColor(0xFF64748B);
        note.setPadding(0, 20, 0, 0);
        root.addView(note);
        setContentView(root);
    }

    private void launchPlatform(String platform, String packageName) {
        prefs.edit().putString("platform", platform).putBoolean("running", true).apply();
        status.setText("状态：正在启动 " + (platform.equals("douyin") ? "抖音" : "快手"));
        Intent launch = getPackageManager().getLaunchIntentForPackage(packageName);
        if (launch == null) {
            prefs.edit().putBoolean("running", false).apply();
            Toast.makeText(this, "未找到对应应用，请先安装", Toast.LENGTH_LONG).show();
            return;
        }
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(launch);
    }
}

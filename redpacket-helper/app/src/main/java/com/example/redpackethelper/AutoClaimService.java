package com.example.redpackethelper;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.os.SystemClock;
import android.widget.Toast;
import java.util.Locale;

public class AutoClaimService extends AccessibilityService {
    private long lastActionAt = 0L;
    private String lastTarget = "";

    private static final String[] TARGETS = {
        "立即参与", "参与福袋", "福袋参与", "抢红包", "领取红包",
        "开红包", "参与抽奖", "立即抢", "点击领取"
    };

    @Override public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null || event.getPackageName() == null) return;
        String pkg = event.getPackageName().toString();
        if (!pkg.equals("com.ss.android.ugc.aweme")
                && !pkg.equals("com.smile.gifmaker")
                && !pkg.equals("com.kuaishou.nebula")) return;
        if (event.getEventType() != AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED
                && event.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return;

        long now = SystemClock.elapsedRealtime();
        if (now - lastActionAt < 1800) return;
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return;
        try {
            AccessibilityNodeInfo target = findTarget(root);
            if (target == null) return;
            CharSequence label = target.getText();
            if (label == null) label = target.getContentDescription();
            String key = label == null ? "live-action" : label.toString();
            if (key.equals(lastTarget) && now - lastActionAt < 5000) return;
            AccessibilityNodeInfo clickable = target;
            while (clickable != null && !clickable.isClickable()) {
                AccessibilityNodeInfo parent = clickable.getParent();
                if (clickable != target) clickable.recycle();
                clickable = parent;
            }
            if (clickable != null) {
                boolean clicked = clickable.performAction(AccessibilityNodeInfo.ACTION_CLICK);
                if (clickable != target) clickable.recycle();
                if (clicked) {
                    lastActionAt = now;
                    lastTarget = key;
                    Toast.makeText(this, "已尝试点击：" + key, Toast.LENGTH_SHORT).show();
                }
            }
        } finally {
            root.recycle();
        }
    }

    private AccessibilityNodeInfo findTarget(AccessibilityNodeInfo node) {
        if (node == null) return null;
        CharSequence t = node.getText();
        CharSequence d = node.getContentDescription();
        String text = ((t == null ? "" : t.toString()) + " " +
                (d == null ? "" : d.toString())).toLowerCase(Locale.ROOT);
        for (String phrase : TARGETS) {
            if (text.contains(phrase.toLowerCase(Locale.ROOT)) && node.isVisibleToUser()) {
                return AccessibilityNodeInfo.obtain(node);
            }
        }
        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo child = node.getChild(i);
            if (child == null) continue;
            AccessibilityNodeInfo found = findTarget(child);
            child.recycle();
            if (found != null) return found;
        }
        return null;
    }

    @Override public void onInterrupt() { }
}

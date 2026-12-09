package com.example.redpackethelper;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.content.SharedPreferences;
import android.widget.Toast;
import java.util.Locale;

public class AutoClaimService extends AccessibilityService {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private long lastActionAt = 0L;
    private long roomEnteredAt = 0L;
    private long lastScrollAt = 0L;
    private boolean inRoom = false;
    private final Runnable loop = new Runnable() {
        @Override public void run() {
            processCurrentScreen();
            handler.postDelayed(this, 2200);
        }
    };

    private static final String[] CLAIM_WORDS = {
        "立即参与", "参与福袋", "福袋参与", "抢红包", "领取红包",
        "开红包", "参与抽奖", "立即抢", "点击领取"
    };
    private static final String[] ROOM_WORDS = {"说点什么", "发送弹幕", "礼物", "粉丝团"};
    private static final String[] LIVE_CARD_WORDS = {"直播中", "正在直播", "人气", "在线"};

    @Override public void onServiceConnected() {
        super.onServiceConnected();
        handler.post(loop);
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event != null && event.getPackageName() != null) {
            String pkg = event.getPackageName().toString();
            if (isSupported(pkg)) handler.removeCallbacks(loop);
        }
        handler.removeCallbacks(loop);
        handler.post(loop);
    }

    private boolean isSupported(String pkg) {
        return pkg.equals("com.ss.android.ugc.aweme")
            || pkg.equals("com.smile.gifmaker")
            || pkg.equals("com.kuaishou.nebula");
    }

    private void processCurrentScreen() {
        SharedPreferences prefs = getSharedPreferences("runner", MODE_PRIVATE);
        if (!prefs.getBoolean("running", false)) {
            inRoom = false;
            return;
        }
        String wanted = prefs.getString("platform", "douyin");
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return;
        try {
            CharSequence p = root.getPackageName();
            String pkg = p == null ? "" : p.toString();
            if (!isSupported(pkg)) return;
            if (wanted.equals("douyin") && !pkg.equals("com.ss.android.ugc.aweme")) return;
            if (wanted.equals("kuaishou") && !(pkg.equals("com.smile.gifmaker") || pkg.equals("com.kuaishou.nebula"))) return;

            long now = SystemClock.elapsedRealtime();
            AccessibilityNodeInfo claim = findAny(root, CLAIM_WORDS);
            if (claim != null) {
                clickNode(claim);
                claim.recycle();
                lastActionAt = now;
                return;
            }

            boolean roomNow = containsAny(root, ROOM_WORDS);
            if (roomNow) {
                if (!inRoom) {
                    inRoom = true;
                    roomEnteredAt = now;
                }
                if (now - roomEnteredAt >= 52000 && now - lastActionAt > 6000) {
                    performGlobalAction(GLOBAL_ACTION_BACK);
                    inRoom = false;
                    lastActionAt = now;
                }
                return;
            }

            inRoom = false;
            AccessibilityNodeInfo liveTab = findExactOrContains(root, new String[]{"直播"});
            if (liveTab != null && now - lastActionAt > 5000) {
                clickNode(liveTab);
                liveTab.recycle();
                lastActionAt = now;
                return;
            }

            AccessibilityNodeInfo card = findAny(root, LIVE_CARD_WORDS);
            if (card != null && now - lastActionAt > 5000) {
                clickNode(card);
                card.recycle();
                lastActionAt = now;
                roomEnteredAt = now;
                return;
            }

            if (now - lastScrollAt > 9000) {
                if (root.isScrollable()) root.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD);
                else scrollScrollableChild(root);
                lastScrollAt = now;
            }
        } finally {
            root.recycle();
        }
    }

    private boolean scrollScrollableChild(AccessibilityNodeInfo node) {
        if (node == null) return false;
        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo child = node.getChild(i);
            if (child == null) continue;
            boolean done = false;
            if (child.isScrollable()) done = child.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD);
            if (!done) done = scrollScrollableChild(child);
            child.recycle();
            if (done) return true;
        }
        return false;
    }

    private boolean containsAny(AccessibilityNodeInfo node, String[] words) {
        if (node == null) return false;
        String s = nodeText(node).toLowerCase(Locale.ROOT);
        for (String word : words) if (s.contains(word.toLowerCase(Locale.ROOT))) return true;
        for (int i=0;i<node.getChildCount();i++) {
            AccessibilityNodeInfo child=node.getChild(i);
            if (child == null) continue;
            boolean found=containsAny(child, words);
            child.recycle();
            if (found) return true;
        }
        return false;
    }

    private AccessibilityNodeInfo findAny(AccessibilityNodeInfo node, String[] words) {
        if (node == null) return null;
        String s = nodeText(node).toLowerCase(Locale.ROOT);
        for (String word : words) {
            if (s.contains(word.toLowerCase(Locale.ROOT)) && node.isVisibleToUser())
                return AccessibilityNodeInfo.obtain(node);
        }
        for (int i=0;i<node.getChildCount();i++) {
            AccessibilityNodeInfo child=node.getChild(i);
            if (child == null) continue;
            AccessibilityNodeInfo found=findAny(child, words);
            child.recycle();
            if (found != null) return found;
        }
        return null;
    }

    private AccessibilityNodeInfo findExactOrContains(AccessibilityNodeInfo node, String[] words) {
        if (node == null) return null;
        String s = nodeText(node).trim();
        for (String word : words) {
            if (s.equals(word) && node.isVisibleToUser()) return AccessibilityNodeInfo.obtain(node);
        }
        for (int i=0;i<node.getChildCount();i++) {
            AccessibilityNodeInfo child=node.getChild(i);
            if (child == null) continue;
            AccessibilityNodeInfo found=findExactOrContains(child, words);
            child.recycle();
            if (found != null) return found;
        }
        return null;
    }

    private String nodeText(AccessibilityNodeInfo node) {
        CharSequence t=node.getText(), d=node.getContentDescription();
        return (t == null ? "" : t.toString()) + " " + (d == null ? "" : d.toString());
    }

    private void clickNode(AccessibilityNodeInfo node) {
        AccessibilityNodeInfo current=AccessibilityNodeInfo.obtain(node);
        while (current != null) {
            if (current.isClickable()) {
                current.performAction(AccessibilityNodeInfo.ACTION_CLICK);
                current.recycle();
                return;
            }
            AccessibilityNodeInfo parent=current.getParent();
            current.recycle();
            current=parent;
        }
    }

    @Override public void onInterrupt() { handler.removeCallbacks(loop); }
    @Override public void onDestroy() {
        handler.removeCallbacks(loop);
        super.onDestroy();
    }
}

package com.example.redpackethelper;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.content.SharedPreferences;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class AutoClaimService extends AccessibilityService {
    private static final int MAX_ENTRY_SECONDS = 15;
    private static final long CHECK_INTERVAL_MS = 500;
    private static final long UNKNOWN_ROOM_GRACE_MS = 2200;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private long lastActionAt = 0L;
    private long roomEnteredAt = 0L;
    private long lastScrollAt = 0L;
    private boolean inRoom = false;

    private final Runnable loop = new Runnable() {
        @Override public void run() {
            processCurrentScreen();
            handler.postDelayed(this, CHECK_INTERVAL_MS);
        }
    };

    private static final String[] CLAIM_WORDS = {
        "立即参与", "参与福袋", "福袋参与", "抢红包", "领取红包",
        "开红包", "参与抽奖", "立即抢", "点击领取"
    };
    private static final String[] ROOM_WORDS = {"说点什么", "发送弹幕", "礼物", "粉丝团"};
    private static final String[] EVENT_WORDS = {"福袋", "红包", "开奖", "抽奖", "倒计时", "剩余"};
    private static final String[] PACKAGE_WORDS = {"福袋", "红包"};

    private static final Pattern CLOCK_PATTERN =
        Pattern.compile("(?<!\\d)(\\d{1,2}):(\\d{2})(?::(\\d{2}))?(?!\\d)");
    private static final Pattern SECONDS_PATTERN =
        Pattern.compile("(\\d{1,3})\\s*(?:秒|s)(?:钟)?(?:后|倒计时|结束|开奖)?", Pattern.CASE_INSENSITIVE);
    private static final Pattern MINUTES_PATTERN =
        Pattern.compile("(\\d{1,3})\\s*分钟(?:后|倒计时|结束|开奖)?");

    @Override public void onServiceConnected() {
        super.onServiceConnected();
        handler.removeCallbacks(loop);
        handler.post(loop);
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent event) {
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
            boolean roomNow = containsAny(root, ROOM_WORDS);
            int eventSeconds = eventCountdownSeconds(root);

            // Once this service clicks an event card, keep the room-entry state
            // even if the app does not expose the usual chat/room labels in its
            // accessibility tree. The previous roomNow-only gate cleared
            // inRoom on the next tick and left the scanner stranded in the room.
            if (inRoom || roomNow) {
                if (!inRoom) {
                    inRoom = true;
                    roomEnteredAt = now;
                }

                if (eventSeconds >= 0 && eventSeconds <= MAX_ENTRY_SECONDS) {
                    AccessibilityNodeInfo claim = findAny(root, CLAIM_WORDS);
                    if (claim != null) {
                        clickNode(claim);
                        claim.recycle();
                        lastActionAt = now;
                        return;
                    }
                    if (eventSeconds == 0) leaveRoom(now);
                    return;
                }

                if (eventSeconds > MAX_ENTRY_SECONDS ||
                    (eventSeconds < 0 && now - roomEnteredAt >= UNKNOWN_ROOM_GRACE_MS)) {
                    leaveRoom(now);
                }
                return;
            }

            inRoom = false;

            AccessibilityNodeInfo eligible = findEligibleEvent(root);
            if (eligible != null && now - lastActionAt > 900) {
                clickNode(eligible);
                eligible.recycle();
                lastActionAt = now;
                roomEnteredAt = now;
                inRoom = true;
                return;
            }

            AccessibilityNodeInfo liveTab = findExactOrContains(root, new String[]{"直播"});
            if (liveTab != null && now - lastActionAt > 3000) {
                clickNode(liveTab);
                liveTab.recycle();
                lastActionAt = now;
                return;
            }

            if (now - lastScrollAt > 1800) {
                if (root.isScrollable()) root.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD);
                else scrollScrollableChild(root);
                lastScrollAt = now;
            }
        } finally {
            root.recycle();
        }
    }

    private void leaveRoom(long now) {
        performGlobalAction(GLOBAL_ACTION_BACK);
        inRoom = false;
        lastActionAt = now;
    }

    private int eventCountdownSeconds(AccessibilityNodeInfo root) {
        String text = collectText(root).toLowerCase(Locale.ROOT);
        if (!containsPackageWord(text)) return -1;
        return parseCountdown(text);
    }

    private boolean containsEventWord(String text) {
        for (String word : EVENT_WORDS) {
            if (text.contains(word.toLowerCase(Locale.ROOT))) return true;
        }
        return false;
    }

    private boolean containsPackageWord(String text) {
        for (String word : PACKAGE_WORDS) {
            if (text.contains(word.toLowerCase(Locale.ROOT))) return true;
        }
        return false;
    }

    private int parseCountdown(String text) {
        int best = Integer.MAX_VALUE;
        Matcher clock = CLOCK_PATTERN.matcher(text);
        while (clock.find()) {
            try {
                int first = Integer.parseInt(clock.group(1));
                int second = Integer.parseInt(clock.group(2));
                int seconds;
                if (clock.group(3) != null) {
                    int third = Integer.parseInt(clock.group(3));
                    seconds = first * 3600 + second * 60 + third;
                } else {
                    seconds = first * 60 + second;
                }
                best = Math.min(best, seconds);
            } catch (NumberFormatException ignored) { }
        }

        Matcher sec = SECONDS_PATTERN.matcher(text);
        while (sec.find()) {
            try { best = Math.min(best, Integer.parseInt(sec.group(1))); }
            catch (NumberFormatException ignored) { }
        }

        Matcher min = MINUTES_PATTERN.matcher(text);
        while (min.find()) {
            try { best = Math.min(best, Integer.parseInt(min.group(1)) * 60); }
            catch (NumberFormatException ignored) { }
        }
        return best == Integer.MAX_VALUE ? -1 : best;
    }

    private AccessibilityNodeInfo findEligibleEvent(AccessibilityNodeInfo node) {
        if (node == null) return null;

        // Detect the event label on one compact card subtree. Many Douyin/
        // Kuaishou feed cards expose the 福袋/红包 label but do not expose the
        // countdown until the room is opened, so requiring a timer here makes
        // every event card invisible to AccessibilityService.
        String text = collectText(node).trim().toLowerCase(Locale.ROOT);
        if (text.length() <= 800 && containsPackageWord(text) && node.isVisibleToUser()) {
            AccessibilityNodeInfo clickable = findNearbyClickable(node);
            if (clickable != null) {
                String cardText = collectText(clickable).trim().toLowerCase(Locale.ROOT);
                if (cardText.length() <= 1000 && containsPackageWord(cardText)) {
                    return clickable;
                }
                clickable.recycle();
            }
        }

        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo child = node.getChild(i);
            if (child == null) continue;
            AccessibilityNodeInfo found = findEligibleEvent(child);
            child.recycle();
            if (found != null) return found;
        }
        return null;
    }

    private AccessibilityNodeInfo findNearbyClickable(AccessibilityNodeInfo node) {
        AccessibilityNodeInfo current = AccessibilityNodeInfo.obtain(node);
        for (int depth = 0; current != null && depth <= 6; depth++) {
            if (current.isClickable()) return current;
            AccessibilityNodeInfo parent = current.getParent();
            current.recycle();
            current = parent;
        }
        if (current != null) current.recycle();
        return null;
    }

    private String collectText(AccessibilityNodeInfo node) {
        if (node == null) return "";
        StringBuilder out = new StringBuilder(nodeText(node));
        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo child = node.getChild(i);
            if (child == null) continue;
            out.append(" ").append(collectText(child));
            child.recycle();
        }
        return out.toString();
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
        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo child = node.getChild(i);
            if (child == null) continue;
            boolean found = containsAny(child, words);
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
        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo child = node.getChild(i);
            if (child == null) continue;
            AccessibilityNodeInfo found = findAny(child, words);
            child.recycle();
            if (found != null) return found;
        }
        return null;
    }

    private AccessibilityNodeInfo findExactOrContains(AccessibilityNodeInfo node, String[] words) {
        if (node == null) return null;
        String s = nodeText(node).trim();
        for (String word : words) {
            // Match only the actual navigation tab. Substring matching can click
            // a "直播中" room card and enter it without a qualifying red packet.
            if (s.equals(word) && node.isVisibleToUser())
                return AccessibilityNodeInfo.obtain(node);
        }
        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo child = node.getChild(i);
            if (child == null) continue;
            AccessibilityNodeInfo found = findExactOrContains(child, words);
            child.recycle();
            if (found != null) return found;
        }
        return null;
    }

    private String nodeText(AccessibilityNodeInfo node) {
        CharSequence t = node.getText(), d = node.getContentDescription();
        return (t == null ? "" : t.toString()) + " " + (d == null ? "" : d.toString());
    }

    private void clickNode(AccessibilityNodeInfo node) {
        AccessibilityNodeInfo current = AccessibilityNodeInfo.obtain(node);
        while (current != null) {
            if (current.isClickable()) {
                current.performAction(AccessibilityNodeInfo.ACTION_CLICK);
                current.recycle();
                return;
            }
            AccessibilityNodeInfo parent = current.getParent();
            current.recycle();
            current = parent;
        }
    }

    @Override public void onInterrupt() { handler.removeCallbacks(loop); }
    @Override public void onDestroy() {
        handler.removeCallbacks(loop);
        super.onDestroy();
    }
}

package com.javatitan.engine;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class RequestLimiter {
    private final int maxPerWindow;
    private final long windowMs;
    private final Map<String, Window> windows = new ConcurrentHashMap<>();
    private volatile long lastCleanup;

    public RequestLimiter(int maxPerWindow, long windowMs) {
        this.maxPerWindow = maxPerWindow;
        this.windowMs = windowMs;
    }

    public boolean enabled() {
        return maxPerWindow > 0;
    }

    public boolean tryAcquire(String key) {
        if (!enabled()) {
            return true;
        }
        long now = System.currentTimeMillis();
        Window window = windows.computeIfAbsent(key, k -> new Window(now));
        boolean allowed;
        synchronized (window) {
            if (now - window.windowStart >= windowMs) {
                window.windowStart = now;
                window.count = 0;
            }
            allowed = window.count < maxPerWindow;
            if (allowed) {
                window.count++;
            }
        }
        cleanupExpired(now);
        return allowed;
    }

    private void cleanupExpired(long now) {
        if (now - lastCleanup < windowMs) {
            return;
        }
        lastCleanup = now;
        windows.entrySet().removeIf(entry -> now - entry.getValue().windowStart >= windowMs * 2);
    }

    int trackedKeys() {
        return windows.size();
    }

    private static class Window {
        private long windowStart;
        private int count;

        Window(long windowStart) {
            this.windowStart = windowStart;
        }
    }
}

package com.transformlang.plugin.util;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Token bucket don gian: cho phep toi da N yeu cau dich moi giay.
 * Dung chung cho MOI loai dich (chat, GUI, item, scoreboard...) de dam bao
 * du co bao nhieu packet can dich cung luc, server cung khong bi spam goi
 * API hay tao qua nhieu luong xu ly HTTP cung mot luc.
 *
 * Khi het token, yeu cau bi tu choi ngay (khong block, khong xep hang cho) -
 * lan sau (giay tiep theo, hoac packet ke tiep) se duoc thu lai. Vi da co
 * cache, phan lon cac yeu cau chi can thanh cong 1 lan la du.
 */
public class RateLimiter {

    private final int maxPerSecond;
    private final AtomicInteger tokens;

    public RateLimiter(int maxPerSecond) {
        this.maxPerSecond = Math.max(1, maxPerSecond);
        this.tokens = new AtomicInteger(this.maxPerSecond);
    }

    /** Goi 1 lan/giay (qua Bukkit scheduler) de nap lai token. */
    public void refill() {
        tokens.set(maxPerSecond);
    }

    /** Thu lay 1 token. Tra ve false neu da het token trong giay hien tai. */
    public boolean tryAcquire() {
        return tokens.getAndUpdate(t -> t > 0 ? t - 1 : t) > 0;
    }
}

package com.fadedmods.fadeddepths.net;

import com.fadedmods.fadeddepths.FadedDepths;

public final class PacketBudget {
    private int limit = FadedDepths.DEFAULT_PACKET_BUDGET;
    private int sent;
    private int dropped;
    private int totalSent;
    private int totalDropped;

    public void setLimit(int limit) {
        this.limit = Math.max(1, limit);
    }

    public void beginTick() {
        sent = 0;
    }

    public boolean tryConsume() {
        if (sent >= limit) {
            dropped++;
            totalDropped++;
            return false;
        }
        sent++;
        totalSent++;
        return true;
    }

    public int sent() {
        return sent;
    }

    public int dropped() {
        return dropped;
    }

    public int totalSent() {
        return totalSent;
    }

    public int totalDropped() {
        return totalDropped;
    }

    public int limit() {
        return limit;
    }

    public String snapshot() {
        return "tick=" + sent + "/" + limit + " dropped=" + dropped
                + " totalSent=" + totalSent + " totalDropped=" + totalDropped;
    }
}

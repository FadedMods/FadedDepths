package com.fadedmods.fadeddepths.diag;

public final class Diagnostics {
    public long lastPlanNanos;
    public long lastCommitNanos;
    public long lastTickNanos;
    public int queueDepth;
    public int activeFloors;
    public int packetsSent;
    public int packetsDropped;
    public int opsThisTick;
    public long memoryBytes;
    public String lastError = "";

    public void touchMemory() {
        Runtime runtime = Runtime.getRuntime();
        memoryBytes = runtime.totalMemory() - runtime.freeMemory();
    }

    public String snapshot() {
        touchMemory();
        return "planNs=" + lastPlanNanos
                + " commitNs=" + lastCommitNanos
                + " tickNs=" + lastTickNanos
                + " queue=" + queueDepth
                + " activeFloors=" + activeFloors
                + " packets=" + packetsSent
                + " dropped=" + packetsDropped
                + " ops=" + opsThisTick
                + " mem=" + memoryBytes
                + " err=" + lastError;
    }
}

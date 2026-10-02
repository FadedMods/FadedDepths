package com.fadedmods.fadeddepths.dungeon;

import java.util.LinkedHashSet;
import java.util.Set;

public final class TransitionSession {
    public String sessionId = "";
    public String partyId = "";
    public String fromFloorId = "";
    public String toFloorId = "";
    public String digest = "";
    public TransitionState state = TransitionState.IDLE;
    public final Set<String> members = new LinkedHashSet<>();
    public final Set<String> ready = new LinkedHashSet<>();
    public long deadlineMs;
    public String error = "";
    public boolean destinationValidated;
    public boolean destinationCommitted;
    public boolean surface;
    public int destX;
    public int destY;
    public int destZ;
    public String completedFloorId = "";
    public String title = "";
    public boolean danger;
    public String entranceId = "";

    public boolean allReady() {
        return !members.isEmpty() && ready.containsAll(members);
    }
}

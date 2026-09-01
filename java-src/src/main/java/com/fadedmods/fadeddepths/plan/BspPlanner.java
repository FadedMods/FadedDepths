package com.fadedmods.fadeddepths.plan;

import com.fadedmods.fadeddepths.rng.DepthsRng;

import java.util.ArrayList;
import java.util.List;

/**
 * Binary space partition. Interior walls sit on tile edges, so a cut at column k
 * splits [x0..x1] into [x0..k-1] and [k..x1] without shrinking floor area.
 */
public final class BspPlanner {
    private BspPlanner() {}

    public static Result partition(int x0, int y0, int x1, int y1, int minRoom, int maxDepth, DepthsRng rng) {
        List<RoomNode> rooms = new ArrayList<>();
        List<Cut> cuts = new ArrayList<>();
        recurse(x0, y0, x1, y1, maxDepth, minRoom, rng, rooms, cuts);
        int id = 0;
        for (RoomNode room : rooms) {
            room.id = id++;
        }
        for (Cut cut : cuts) {
            int lo = cut.from + 1;
            int hi = cut.to - 1;
            cut.doorAt = hi < lo ? cut.from : rng.nextInt(lo, hi);
        }
        return new Result(rooms, cuts);
    }

    private static void recurse(int rx0, int ry0, int rx1, int ry1, int depth, int minRoom,
            DepthsRng rng, List<RoomNode> rooms, List<Cut> cuts) {
        int w = rx1 - rx0 + 1;
        int h = ry1 - ry0 + 1;
        boolean canCutX = w >= minRoom * 2;
        boolean canCutY = h >= minRoom * 2;
        if (depth <= 0 || (!canCutX && !canCutY)) {
            rooms.add(new RoomNode(rooms.size(), rx0, ry0, rx1, ry1));
            return;
        }
        boolean cutX;
        if (canCutX && canCutY) {
            if (w > h * 1.25) {
                cutX = true;
            } else if (h > w * 1.25) {
                cutX = false;
            } else {
                cutX = rng.chance(0.5);
            }
        } else {
            cutX = canCutX;
        }
        if (cutX) {
            int lo = rx0 + minRoom;
            int hi = rx1 - minRoom + 1;
            if (hi < lo) {
                rooms.add(new RoomNode(rooms.size(), rx0, ry0, rx1, ry1));
                return;
            }
            int k = rng.nextInt(lo, hi);
            int mid = (lo + hi) / 2;
            k = (k + mid) / 2;
            if (k < lo) {
                k = lo;
            }
            if (k > hi) {
                k = hi;
            }
            cuts.add(new Cut('W', k, ry0, ry1, 0));
            recurse(rx0, ry0, k - 1, ry1, depth - 1, minRoom, rng, rooms, cuts);
            recurse(k, ry0, rx1, ry1, depth - 1, minRoom, rng, rooms, cuts);
        } else {
            int lo = ry0 + minRoom;
            int hi = ry1 - minRoom + 1;
            if (hi < lo) {
                rooms.add(new RoomNode(rooms.size(), rx0, ry0, rx1, ry1));
                return;
            }
            int k = rng.nextInt(lo, hi);
            int mid = (lo + hi) / 2;
            k = (k + mid) / 2;
            if (k < lo) {
                k = lo;
            }
            if (k > hi) {
                k = hi;
            }
            cuts.add(new Cut('N', k, rx0, rx1, 0));
            recurse(rx0, ry0, rx1, k - 1, depth - 1, minRoom, rng, rooms, cuts);
            recurse(rx0, k, rx1, ry1, depth - 1, minRoom, rng, rooms, cuts);
        }
    }

    public record Result(List<RoomNode> rooms, List<Cut> cuts) {}
}

package com.fadedmods.fadeddepths.world;

/**
 * SP/MP player lookup without assuming GameServer is live. Reflection keeps
 * self-tests off the engine classpath happy when PZ classes are present.
 */
public final class PlayerLookup {
    private PlayerLookup() {}

    public static Object byUsername(String username) {
        if (username == null || username.isBlank()) {
            return null;
        }
        try {
            Class<?> server = Class.forName("zombie.network.GameServer");
            if (server.getField("server").getBoolean(null)) {
                Object found = server.getMethod("getPlayerByUserName", String.class).invoke(null, username);
                if (found != null) {
                    return found;
                }
            }
        } catch (Throwable ignored) {
            // SP or pre-server
        }
        try {
            Class<?> player = Class.forName("zombie.characters.IsoPlayer");
            Object list = player.getMethod("getPlayers").invoke(null);
            if (list instanceof Iterable<?> iterable) {
                for (Object candidate : iterable) {
                    if (candidate != null && username.equalsIgnoreCase(String.valueOf(
                            candidate.getClass().getMethod("getUsername").invoke(candidate)))) {
                        return candidate;
                    }
                }
            }
            Object instance = player.getMethod("getInstance").invoke(null);
            if (instance != null) {
                Object name = instance.getClass().getMethod("getUsername").invoke(instance);
                if (name == null || username.equalsIgnoreCase(String.valueOf(name))
                        || "player".equalsIgnoreCase(username)) {
                    return instance;
                }
            }
        } catch (Throwable ignored) {
            return null;
        }
        return null;
    }
}

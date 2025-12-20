package com.renxin.time;

import com.renxin.time.storage.TimeStorage;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public final class TimeTracker {
    private static final Map<UUID, Long> lastActive = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> lastSlot = new ConcurrentHashMap<>();
    private static final Map<UUID, Float> lastYaw = new ConcurrentHashMap<>();
    private static final Map<UUID, Float> lastPitch = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> tickMs = new ConcurrentHashMap<>();
    private static int afkTimeoutSeconds = 60;
    private static MinecraftServer SERVER;

    public static void init(MinecraftServer server, int afkSeconds) {
        SERVER = server;
        afkTimeoutSeconds = Math.max(10, afkSeconds);
    }
    public static void onJoin(ServerPlayerEntity p) {
        UUID id = p.getUuid();
        lastActive.put(id, System.currentTimeMillis());
        lastSlot.put(id, p.getInventory().selectedSlot);
        lastYaw.put(id, p.getYaw());
        lastPitch.put(id, p.getPitch());
        tickMs.put(id, 0L);
        TimeStorage.onJoin(p);
    }
    public static void onLeave(ServerPlayerEntity p) {
        UUID id = p.getUuid();
        tickMs.remove(id);
        lastActive.remove(id);
        lastSlot.remove(id);
        lastYaw.remove(id);
        lastPitch.remove(id);
        TimeStorage.onLeave(id);
    }
    public static void onTick() {
        if (SERVER == null) return;
        for (ServerPlayerEntity p : SERVER.getPlayerManager().getPlayerList()) {
            UUID id = p.getUuid();
            if (p.getInventory().selectedSlot != lastSlot.getOrDefault(id, -1)) {
                lastSlot.put(id, p.getInventory().selectedSlot);
                lastActive.put(id, System.currentTimeMillis());
            }
            if (p.getYaw() != lastYaw.getOrDefault(id, Float.MIN_VALUE) ||
                p.getPitch() != lastPitch.getOrDefault(id, Float.MIN_VALUE)) {
                lastYaw.put(id, p.getYaw());
                lastPitch.put(id, p.getPitch());
                lastActive.put(id, System.currentTimeMillis());
            }
            long since = System.currentTimeMillis() - lastActive.getOrDefault(id, 0L);
            if (since <= afkTimeoutSeconds * 1000L) {
                long acc = tickMs.getOrDefault(id, 0L) + 50L;
                if (acc >= 1000L) {
                    long seconds = acc / 1000L;
                    tickMs.put(id, acc % 1000L);
                    TimeStorage.addOnlineSeconds(id, seconds);
                } else {
                    tickMs.put(id, acc);
                }
            } else {
                tickMs.put(id, 0L);
            }
        }
    }
    private TimeTracker() {}
}

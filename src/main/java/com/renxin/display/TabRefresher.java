package com.renxin.display;

import com.renxin.config.ChhConfig;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

public final class TabRefresher {
    private static int tick;
    public static void init(MinecraftServer server) { tick = 0; }

    public static void tick(MinecraftServer server) {
        // 读取配置中的刷新间隔 (默认40)
        int interval = Math.max(1, ChhConfig.get().tabRefreshTicks);

        // 简单的计数器，没到时间就直接返回
        if (++tick < interval) return;
        tick = 0;

        // 遍历所有在线玩家，更新他们的 Ping 和 时间
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            try {
                NameComposeService.refreshOne(server, p);
            } catch (Throwable ignored) {}
        }
    }
    private TabRefresher() {}
}
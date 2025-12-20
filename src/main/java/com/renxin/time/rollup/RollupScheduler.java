package com.renxin.time.rollup;

import com.renxin.time.storage.TimeStorage;
import net.minecraft.server.MinecraftServer;
import java.time.*;

public final class RollupScheduler {
    private static LocalDate lastRunDate;
    public static void init(MinecraftServer server) { lastRunDate = LocalDate.now(ZoneId.systemDefault()); }
    public static void tick(MinecraftServer server) {
        LocalDate today = LocalDate.now(ZoneId.systemDefault());
        if (!today.equals(lastRunDate)) {
            try { TimeStorage.rotateAndSnapshot(); // ← 跨日：写当期 + 打包上一期
                com.renxin.time.storage.TimeStorage.rotateAndSnapshot(); // ← 跨日：写当期 + 打包上一期
            } catch (Throwable ignored) {}
            lastRunDate = today;
        }
    }

    private RollupScheduler() {}
}

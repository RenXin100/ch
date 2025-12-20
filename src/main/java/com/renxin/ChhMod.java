package com.renxin;

import com.renxin.command.ChtitleCommands;
import com.renxin.command.TimeCommands;
import com.renxin.config.ChhConfig;
import com.renxin.display.TabRefresher;
import com.renxin.time.TimeTracker;
import com.renxin.time.rollup.RollupScheduler;
import com.renxin.time.storage.TimeStorage;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.network.ServerPlayerEntity;

public class ChhMod implements ModInitializer {
    @Override
    public void onInitialize() {
        System.out.println("[chh-mod] onInitialize");

        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            System.out.println("[chh-mod] SERVER_STARTING");
            ChhConfig.load(server);
            TimeStorage.init(server);
            TimeTracker.init(server, ChhConfig.get().afkTimeoutSeconds);
            TabRefresher.init(server);
            RollupScheduler.init(server);
            System.out.println("[chh-mod] SERVER_STOPPING -> flush + week/month snapshot");
            try {
                com.renxin.time.storage.TimeStorage.writeWeeklyMonthlySnapshots(); // ← 新增：关服时也写快照
            } catch (Throwable t) {
                t.printStackTrace();
            }
            com.renxin.time.storage.TimeStorage.shutdown();
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            TimeTracker.onTick();
            TabRefresher.tick(server);
            RollupScheduler.tick(server);
            TimeStorage.tick();
        });

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayerEntity p = handler.player;
            System.out.println("[chh-mod] JOIN " + p.getGameProfile().getName());
            TimeTracker.onJoin(p);
            com.renxin.title.TitleManager.applyStoredTitle(server, p);
            com.renxin.display.NameComposeService.refreshOne(server, p);
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            System.out.println("[chh-mod] DISCONNECT " + handler.player.getGameProfile().getName());
            TimeTracker.onLeave(handler.player);
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            ChtitleCommands.register(dispatcher);
            TimeCommands.register(dispatcher);
        });

        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            System.out.println("[chh-mod] SERVER_STOPPING -> flush");
            try {
                TimeStorage.rotateAndSnapshot(); // 关服：先写当期&打包上一期
            } catch (Throwable t) {
                t.printStackTrace();
            }
            TimeStorage.shutdown(); // 再做总表强制落盘
        });
    }
}

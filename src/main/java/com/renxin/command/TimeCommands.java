package com.renxin.command;

import com.mojang.brigadier.CommandDispatcher;
import com.renxin.config.ChhConfig;
import com.renxin.time.storage.TimeStorage;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

public final class TimeCommands {
    public static void register(CommandDispatcher<ServerCommandSource> d) {
        d.register(CommandManager.literal("chh")
                .requires(src -> src.hasPermissionLevel(ChhConfig.get().requiredOpLevel))

                // ... 原有的 reset-total ...
                .then(CommandManager.literal("reset-total")
                        .then(CommandManager.argument("player", EntityArgumentType.player())
                                .executes(ctx -> {
                                    ServerPlayerEntity p = EntityArgumentType.getPlayer(ctx, "player");
                                    TimeStorage.setTotalSeconds(p.getUuid(), 0L);
                                    ctx.getSource().sendFeedback(() -> Text.literal("已重置 " + p.getName().getString() + " 的总在线时长"), false);
                                    return 1;
                                })))

                // ... 原有的 snapshot-now ...
                .then(CommandManager.literal("snapshot-now").executes(ctx -> {
                    com.renxin.time.storage.TimeStorage.writeWeeklyMonthlySnapshots();
                    ctx.getSource().sendFeedback(() -> Text.literal("已生成当期周/月快照"), false);
                    return 1;
                }))

                // === 新增：强制保存指令 ===
                .then(CommandManager.literal("save-data").executes(ctx -> {
                    // 调用强制落盘
                    com.renxin.time.storage.TimeStorage.flushForce();
                    ctx.getSource().sendFeedback(() -> Text.literal("已执行立即落盘操作 (请检查控制台是否有报错)"), true);
                    return 1;
                }))

                .then(CommandManager.literal("reload-config").executes(ctx -> {
                    com.renxin.config.ChhConfig.load(ctx.getSource().getServer());
                    ctx.getSource().sendFeedback(() -> Text.literal("配置已重载 (注意：修改路径后建议重启服务器生效)"), false);
                    return 1;
                }))

                .then(CommandManager.literal("reset-total-all")
                        .executes(ctx -> {
                            com.renxin.time.storage.TimeStorage.resetAllTotals();
                            var server = ctx.getSource().getServer();
                            for (net.minecraft.server.network.ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
                                try {
                                    com.renxin.display.NameComposeService.refreshOne(server, p);
                                } catch (Throwable ignored) {}
                            }
                            ctx.getSource().sendFeedback(
                                    () -> Text.literal("已重置全体玩家的总在线时长"),
                                    true
                            );
                            return 1;
                        })
                )
        );
    }
    private TimeCommands() {}
}
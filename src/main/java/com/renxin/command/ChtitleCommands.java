package com.renxin.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.renxin.config.ChhConfig;
import com.renxin.title.TitleManager;
import com.renxin.title.TitleSpec;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import java.util.*;

public final class ChtitleCommands {
    private static final Map<String, Integer> COLOR_MAP = buildColorMap();

    public static void register(CommandDispatcher<ServerCommandSource> d) {
        d.register(CommandManager.literal("chtitle")
            .requires(src -> src.hasPermissionLevel(ChhConfig.get().requiredOpLevel))
            .then(CommandManager.literal("set")
                .then(CommandManager.argument("player", EntityArgumentType.player())
                .then(CommandManager.argument("title", StringArgumentType.greedyString())
                .executes(ctx -> {
                    ServerPlayerEntity p = EntityArgumentType.getPlayer(ctx, "player");
                    String title = StringArgumentType.getString(ctx, "title");
                    TitleSpec spec = new TitleSpec(title, TitleSpec.Mode.SINGLE, new int[]{0xFFD700});
                    TitleManager.setTitle(ctx.getSource().getServer(), p, spec);
                    ctx.getSource().sendFeedback(() -> Text.literal("已为 " + p.getName().getString() + " 设置称号: " + title), false);
                    return 1;
                }))))

            .then(CommandManager.literal("color")
                .then(CommandManager.argument("player", EntityArgumentType.player())
                .then(CommandManager.argument("colorOrPalette", StringArgumentType.greedyString())
                .executes(ctx -> {
                    ServerPlayerEntity p = EntityArgumentType.getPlayer(ctx, "player");
                    String raw = StringArgumentType.getString(ctx, "colorOrPalette");
                    int[] colors = parseColors(raw);
                    if (colors.length == 0) {
                        ctx.getSource().sendError(Text.literal("颜色名无效"));
                        return 0;
                    }
                    TitleSpec.Mode mode = colors.length == 1 ? TitleSpec.Mode.SINGLE : TitleSpec.Mode.PALETTE;
                    String title = Optional.ofNullable(com.renxin.title.TitlesStore.get(p.getUuidAsString()))
                            .map(TitleSpec::title).orElse("称号");
                    TitleManager.setTitle(ctx.getSource().getServer(), p, new TitleSpec(title, mode, colors));
                    ctx.getSource().sendFeedback(() -> Text.literal("颜色已为 " + p.getName().getString() + " 设置"), false);
                    return 1;
                }))))

            .then(CommandManager.literal("clear")
                .then(CommandManager.argument("player", EntityArgumentType.player())
                .executes(ctx -> {
                    ServerPlayerEntity p = EntityArgumentType.getPlayer(ctx, "player");
                    TitleManager.clearTitle(ctx.getSource().getServer(), p);
                    ctx.getSource().sendFeedback(() -> Text.literal("已清除 " + p.getName().getString() + " 的称号"), false);
                    return 1;
                })))
        );
    }

    private static int[] parseColors(String raw) {
        String[] parts = raw.replace("＋", "+").replace("，", ",").replace("　", " ")
                .replace("+", " ").replace(",", " ").trim().split("\\s+");
        List<Integer> out = new ArrayList<>();
        for (String p : parts) {
            p = p.replace("色", "");
            Integer v = COLOR_MAP.get(p.toLowerCase(Locale.ROOT));
            if (v != null) out.add(v);
        }
        return out.stream().mapToInt(Integer::intValue).toArray();
    }

    private static Map<String, Integer> buildColorMap() {
        Map<String, Integer> m = new HashMap<>();
        m.put("red", 0xFF0000); m.put("红", 0xFF0000); m.put("紅", 0xFF0000);
        m.put("gold", 0xFFD700); m.put("金", 0xFFD700);
        m.put("orange", 0xFFA500); m.put("橙", 0xFFA500);
        m.put("yellow", 0xFFFF00); m.put("黄", 0xFFFF00); m.put("黃", 0xFFFF00);
        m.put("green", 0x00FF00); m.put("绿", 0x00FF00); m.put("綠", 0x00FF00);
        m.put("aqua", 0x00FFFF); m.put("青", 0x00FFFF); m.put("青色", 0x00FFFF);
        m.put("blue", 0x0000FF); m.put("蓝", 0x0000FF); m.put("藍", 0x0000FF);
        m.put("purple", 0x800080); m.put("紫", 0x800080);
        m.put("white", 0xFFFFFF); m.put("白", 0xFFFFFF);
        m.put("gray", 0x808080); m.put("灰", 0x808080);
        m.put("black", 0x000000); m.put("黑", 0x000000);
        m.put("pink", 0xFFC0CB); m.put("粉", 0xFFC0CB);
        return m;
    }
    private ChtitleCommands() {}
}

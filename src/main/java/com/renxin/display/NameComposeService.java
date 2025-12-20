package com.renxin.display;

import com.renxin.time.storage.TimeStorage;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.Team;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting; // 记得引入这个
import java.util.Objects;

public final class NameComposeService {
    public static void refreshOne(MinecraftServer server, ServerPlayerEntity p) {
        Scoreboard sb = server.getScoreboard();
        Team t = sb.getPlayerTeam(p.getEntityName());

        // 保持原有的 Team 创建/获取逻辑不变
        if (t == null) {
            String id = "cht_d_" + Integer.toHexString(Objects.hash(p.getUuidAsString())).toLowerCase();
            if (id.length() > 16) id = id.substring(0, 16);
            t = sb.getTeam(id);
            if (t == null) {
                t = sb.addTeam(id);
                t.setCollisionRule(Team.CollisionRule.PUSH_OWN_TEAM);
                t.setFriendlyFireAllowed(true);
                t.setPrefix(Text.empty());
            }
            sb.addPlayerToTeam(p.getEntityName(), t);
        }

        // === 核心修改逻辑 ===

        // 1. 获取在线时间文本
        String timeStr = display(TimeStorage.getTotalSeconds(p.getUuid()));

        // 2. 获取延迟并确定颜色
        int ping = p.pingMilliseconds;
        Formatting pingColor;
        if (ping < 50) {
            pingColor = Formatting.GREEN;       // 极佳 (绿色)
        } else if (ping < 150) {
            pingColor = Formatting.YELLOW;      // 一般 (黄色)
        } else {
            pingColor = Formatting.RED;         // 较差 (红色)
        }

        // 3. 组合后缀： " 10小时 [15ms]"
        // 使用 Text.literal 拼接，保证颜色独立
        var suffixText = Text.literal(timeStr.isEmpty() ? "" : " " + timeStr)
                .append(Text.literal(" "))
                .append(Text.literal("[" + ping + "ms]").formatted(pingColor));

        t.setSuffix(suffixText);
    }

    private static String display(long seconds) {
        long mins = seconds / 60;
        if (mins < 60) return mins + "分";
        long hours = mins / 60;
        if (hours < 24) return hours + "时";
        long days = hours / 24;
        if (days < 30) return days + "天";
        long months = days / 30;
        return months + "月";
    }
    private NameComposeService() {}
}
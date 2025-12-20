package com.renxin.title;

import com.renxin.config.ChhConfig;
import com.renxin.display.NameComposeService;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.Team;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.text.TextColor;
import java.util.Arrays;
import java.util.Objects;

public final class TitleManager {
    public static void setTitle(MinecraftServer server, ServerPlayerEntity player, TitleSpec spec) {
        TitlesStore.store(player.getUuidAsString(), spec);
        if (!ChhConfig.get().useScoreboard) return;
        Scoreboard sb = server.getScoreboard();
        String teamId = buildTeamId(spec);
        Team team = sb.getTeam(teamId);
        if (team == null) {
            team = sb.addTeam(teamId);
            team.setCollisionRule(Team.CollisionRule.PUSH_OWN_TEAM);
            team.setFriendlyFireAllowed(true);
        }
        team.setPrefix(buildBracketedPrefix(spec));
        Team cur = sb.getPlayerTeam(player.getEntityName());
        if (cur != null && cur != team && cur.getName().startsWith("cht_")) {
            sb.removePlayerFromTeam(player.getEntityName(), cur);
        }
        sb.addPlayerToTeam(player.getEntityName(), team);
        try { NameComposeService.refreshOne(server, player); } catch (Throwable ignored) {}
    }
    public static void clearTitle(MinecraftServer server, ServerPlayerEntity player) {
        TitlesStore.remove(player.getUuidAsString());
        if (!ChhConfig.get().useScoreboard) return;
        Scoreboard sb = server.getScoreboard();
        Team current = sb.getPlayerTeam(player.getEntityName());
        if (current != null && current.getName().startsWith("cht_")) {
            sb.removePlayerFromTeam(player.getEntityName(), current);
        }
    }
    public static void applyStoredTitle(MinecraftServer server, ServerPlayerEntity player) {
        TitlesStore.init(server);
        TitleSpec spec = TitlesStore.get(player.getUuidAsString());
        if (spec != null) setTitle(server, player, spec);
        else try { NameComposeService.refreshOne(server, player); } catch (Throwable ignored) {}
    }
    private static String buildTeamId(TitleSpec spec) {
        int h = Objects.hash(spec.title(), spec.mode(), Arrays.hashCode(spec.colors()));
        String hex = Integer.toHexString(h);
        if (hex.length() > 10) hex = hex.substring(0, 10);
        return "cht_" + hex;
    }
    private static Text buildBracketedPrefix(TitleSpec spec) {
        Text inner = switch (spec.mode()) {
            case SINGLE -> Text.literal(spec.title()).styled(st -> st.withColor(TextColor.fromRgb(spec.colors()[0])));
            case PALETTE -> paletteRun(spec.title(), spec.colors());
        };
        return Text.literal("<").append(inner).append(Text.literal("> "));
    }
    private static Text paletteRun(String s, int[] palette) {
        net.minecraft.text.MutableText out = Text.empty();
        int[] cps = s.codePoints().toArray();
        int n = cps.length;
        int m = Math.max(1, palette.length);
        for (int i = 0; i < n; i++) {
            int rgb = palette[i % m];
            out = out.append(Text.literal(new String(Character.toChars(cps[i])))
                    .styled(st -> st.withColor(TextColor.fromRgb(rgb))));
        }
        return out;
    }
    private TitleManager() {}
}
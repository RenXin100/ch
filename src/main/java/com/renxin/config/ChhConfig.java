package com.renxin.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.minecraft.server.MinecraftServer;
import java.io.*;
import java.nio.charset.StandardCharsets;

public final class ChhConfig {
    public static final class Data {
        public boolean useScoreboard = true;
        public int requiredOpLevel = 3;
        public int afkTimeoutSeconds = 60;

        // === 修改：默认改为 40 tick (2秒) ===
        // 这样既能更新 Ping，又极大节省带宽
        public int tabRefreshTicks = 40;

        public String storagePath = "config/chh-mod";
    }
    private static final Gson G = new GsonBuilder().setPrettyPrinting().create();
    private static Data CFG = new Data();
    private static File FILE;

    public static Data get() { return CFG; }

    public static void load(MinecraftServer server) {
        try {
            File dir = new File(server.getRunDirectory(), "config/chh-mod");
            if (!dir.exists()) dir.mkdirs();
            FILE = new File(dir, "config.json");
            if (FILE.exists()) {
                try (Reader r = new InputStreamReader(new FileInputStream(FILE), StandardCharsets.UTF_8)) {
                    Data d = G.fromJson(r, Data.class);
                    if (d != null) CFG = d;
                }
            } else {
                save();
            }
        } catch (Exception e) {
            System.err.println("[chh-mod] config load failed: " + e);
            e.printStackTrace();
            CFG = new Data();
        }
    }
    public static void save() {
        if (FILE == null) return;
        try (Writer w = new OutputStreamWriter(new FileOutputStream(FILE), StandardCharsets.UTF_8)) {
            G.toJson(CFG, w);
        } catch (Exception e) {
            System.err.println("[chh-mod] config save failed: " + e);
            e.printStackTrace();
        }
    }
    private ChhConfig() {}
}
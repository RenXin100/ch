package com.renxin.title;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.minecraft.server.MinecraftServer;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public final class TitlesStore {
    private static final Gson G = new GsonBuilder().setPrettyPrinting().create();
    private static Map<String, TitleSpec> MEM = new HashMap<>();
    private static File FILE;
    public static void init(MinecraftServer server) {
        File dir = new File(server.getRunDirectory(), "config/chh-mod");
        if (!dir.exists()) dir.mkdirs();
        FILE = new File(dir, "chh-mod-titles.json");
        load();
    }
    public static void load() {
        if (FILE == null) return;
        if (!FILE.exists()) { save(); return; }
        try (Reader r = new InputStreamReader(new FileInputStream(FILE), StandardCharsets.UTF_8)) {
            Map<String, Map> raw = G.fromJson(r, Map.class);
            if (raw != null) {
                Map<String, TitleSpec> out = new HashMap<>();
                for (Map.Entry<String, Map> e : raw.entrySet()) {
                    Map m = e.getValue();
                    String title = (String) m.get("title");
                    String mode = (String) m.get("mode");
                    java.util.List<Double> arr = (java.util.List<Double>) m.get("colors");
                    int[] colors = new int[arr == null ? 0 : arr.size()];
                    for (int i = 0; i < colors.length; i++) colors[i] = arr.get(i).intValue();
                    out.put(e.getKey(), new TitleSpec(title, "PALETTE".equals(mode) ? TitleSpec.Mode.PALETTE : TitleSpec.Mode.SINGLE, colors));
                }
                MEM = out;
            }
        } catch (Exception ignored) {}
    }
    public static void save() {
        if (FILE == null) return;
        try (Writer w = new OutputStreamWriter(new FileOutputStream(FILE), StandardCharsets.UTF_8)) {
            G.toJson(MEM, w);
        } catch (Exception ignored) {}
    }
    public static void store(String uuid, TitleSpec spec) { MEM.put(uuid, spec); save(); }
    public static TitleSpec get(String uuid) { return MEM.get(uuid); }
    public static void remove(String uuid) { MEM.remove(uuid); save(); }
    private TitlesStore() {}
}
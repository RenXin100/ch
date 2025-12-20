package com.renxin.time.storage;

import com.renxin.config.ChhConfig; // 引入配置
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public final class TimeStorage {
    private static final Map<UUID, Long> TOTALS = new ConcurrentHashMap<>();
    private static final Map<UUID, String> LAST_NAMES = new ConcurrentHashMap<>();
    private static File baseDir, totalDir, weeklyDir, monthlyDir;
    private static File totalCsv, totalTxt;
    private static long lastFlushWall = 0L;

    public static void init(MinecraftServer server) {
        // === 修改：从配置读取路径 ===
        String pathStr = ChhConfig.get().storagePath;
        if (pathStr == null || pathStr.trim().isEmpty()) {
            pathStr = "config/chh-mod";
        }

        File configuredPath = new File(pathStr);
        // 判断是否为绝对路径 (比如 E:/xxx)
        if (configuredPath.isAbsolute()) {
            baseDir = configuredPath;
        } else {
            baseDir = new File(server.getRunDirectory(), pathStr);
        }

        System.out.println("[chh-mod] Storage 存储路径初始化为: " + baseDir.getAbsolutePath());

        if (!baseDir.exists()) {
            boolean created = baseDir.mkdirs();
            if (!created) System.err.println("[chh-mod] 哎呀！没办法创建目录呢!");
        }

        totalDir = new File(baseDir, "total");
        weeklyDir = new File(baseDir, "weekly");
        monthlyDir = new File(baseDir, "monthly");

        // 确保子目录存在
        totalDir.mkdirs(); weeklyDir.mkdirs(); monthlyDir.mkdirs();

        totalCsv = new File(totalDir, "online_time.csv");
        totalTxt = new File(totalDir, "online_time.txt");

        loadCsv(totalCsv);
        flushForce(); // 初始化时尝试写一次，测试权限
    }

    public static void onJoin(ServerPlayerEntity p) {
        LAST_NAMES.put(p.getUuid(), p.getGameProfile().getName());
        flushForce();
    }
    public static void onLeave(UUID id) { flushForce(); }
    public static void addOnlineSeconds(UUID id, long delta) { TOTALS.merge(id, delta, Long::sum); }
    public static long getTotalSeconds(UUID id) { return TOTALS.getOrDefault(id, 0L); }
    public static void setTotalSeconds(UUID id, long seconds) { TOTALS.put(id, Math.max(0L, seconds)); flushForce(); }

    public static void tick() {
        long now = System.currentTimeMillis();
        if (now - lastFlushWall > 60_000L) { flushForce(); lastFlushWall = now; }
    }
    public static void shutdown() { flushForce(); }

    public static void resetAllTotals() {
        for (UUID id : new ArrayList<>(TOTALS.keySet())) {
            TOTALS.put(id, 0L);
        }
        flushForce();
    }

    private static void loadCsv(File f) {
        if (!f.exists()) return;
        try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] parts = line.split(",", -1);
                if (parts.length >= 3) {
                    UUID id = UUID.fromString(parts[0].trim());
                    String name = parts[1].trim();
                    long sec = Long.parseLong(parts[2].trim());
                    LAST_NAMES.put(id, name);
                    TOTALS.put(id, sec);
                }
            }
        } catch (Exception e) {
            // === 修改：打印读取错误 ===
            System.err.println("[chh-mod] 读取CSV失败，路径： " + f.getAbsolutePath());
            e.printStackTrace();
        }
    }

    private static void writeCsv(File f) {
        try (PrintWriter pw = new PrintWriter(new OutputStreamWriter(new FileOutputStream(f), StandardCharsets.UTF_8))) {
            for (Map.Entry<UUID, Long> e : TOTALS.entrySet()) {
                UUID id = e.getKey();
                long sec = e.getValue();
                String name = LAST_NAMES.getOrDefault(id, id.toString());
                pw.println(id + "," + name + "," + sec);
            }
        } catch (Exception e) {
            // === 修改：打印写入错误 ===
            System.err.println("[chh-mod] 严重错误：无法写入CSV至： " + f.getAbsolutePath());
            e.printStackTrace();
        }
    }

    private static void writeTxt(File f) {
        try (PrintWriter pw = new PrintWriter(new OutputStreamWriter(new FileOutputStream(f), StandardCharsets.UTF_8))) {
            pw.println("玩家名：（在线时间）单位");
            for (Map.Entry<UUID, Long> e : TOTALS.entrySet()) {
                String name = LAST_NAMES.getOrDefault(e.getKey(), e.getKey().toString());
                String display = pretty(e.getValue());
                pw.println(name + "：(" + display + ")");
            }
        } catch (Exception e) {
            // === 修改：打印写入错误 ===
            System.err.println("[chh-mod] 无法写入TXT至： " + f.getAbsolutePath());
            e.printStackTrace();
        }
    }

    public static void writeWeeklyMonthlySnapshots() {
        java.time.ZoneId zone = java.time.ZoneId.systemDefault();
        java.time.LocalDate today = java.time.LocalDate.now(zone);

        String monthName = monthNameFor(today);
        File monthCsv = new File(monthlyDir, monthName + ".csv");
        writeCsvSnapshot(monthCsv);

        String weekName = weekNameFor(today);
        File weekCsv = new File(weeklyDir, weekName + ".csv");
        writeCsvSnapshot(weekCsv);
    }

    private static void writeCsvSnapshot(File target) {
        try (PrintWriter pw = new PrintWriter(new OutputStreamWriter(new FileOutputStream(target), StandardCharsets.UTF_8))) {
            pw.println("uuid,name,seconds");
            for (Map.Entry<UUID, Long> e : TOTALS.entrySet()) {
                UUID id = e.getKey();
                long sec = e.getValue();
                String name = LAST_NAMES.getOrDefault(id, id.toString());
                pw.println(id + "," + name + "," + sec);
            }
        } catch (Exception e) {
            System.err.println("[chh-mod] 快照写入失败: " + target.getAbsolutePath());
            e.printStackTrace();
        }
    }

    private static String pretty(long seconds) {
        long mins = seconds / 60;
        if (mins < 60) return mins + "分";
        long hours = mins / 60;
        if (hours < 24) return hours + "时";
        long days = hours / 24;
        if (days < 30) return days + "天";
        long months = days / 30;
        return months + "月";
    }

    public static void flushForce() {
        if (totalCsv != null && totalTxt != null) {
            writeCsv(totalCsv);
            writeTxt(totalTxt);
        }
    }

    private TimeStorage() {}

    public static void rotateAndSnapshot() {
        writeWeeklyMonthlySnapshots();
        packOldSnapshots();
    }

    public static void packOldSnapshots() {
        java.time.ZoneId zone = java.time.ZoneId.systemDefault();
        java.time.LocalDate today = java.time.LocalDate.now(zone);
        String curMonth = monthNameFor(today);
        String curWeek  = weekNameFor(today);

        packDirExceptCurrent(monthlyDir, curMonth);
        packDirExceptCurrent(weeklyDir, curWeek);
    }

    private static void packDirExceptCurrent(File dir, String currentBase) {
        File[] files = dir.listFiles((d, name) -> name.endsWith(".csv"));
        if (files == null) return;
        for (File f : files) {
            String base = f.getName().substring(0, f.getName().length() - 4);
            if (base.equals(currentBase)) continue;
            File zip = new File(dir, base + ".zip");
            zipSingleCsv(f, zip);
            try { f.delete(); } catch (Exception ignored) {}
        }
    }

    private static void zipSingleCsv(File csv, File zip) {
        try (java.util.zip.ZipOutputStream zos = new java.util.zip.ZipOutputStream(new java.io.FileOutputStream(zip))) {
            zos.putNextEntry(new java.util.zip.ZipEntry(csv.getName()));
            java.nio.file.Files.copy(csv.toPath(), zos);
            zos.closeEntry();
        } catch (Exception e) {
            System.err.println("[chh-mod] 文件打包失败（zip） " + csv.getName());
            e.printStackTrace();
        }
    }

    private static String monthNameFor(java.time.LocalDate d) {
        return String.format("%d年%d月计时", d.getYear(), d.getMonthValue());
    }
    private static String weekNameFor(java.time.LocalDate d) {
        java.time.LocalDate monday = d.with(java.time.DayOfWeek.MONDAY);
        int month = monday.getMonthValue();
        int year  = monday.getYear();
        java.time.LocalDate firstDay = java.time.LocalDate.of(year, month, 1);
        java.time.LocalDate firstMonday = firstDay.with(java.time.temporal.TemporalAdjusters.nextOrSame(java.time.DayOfWeek.MONDAY));
        int weekIndex = 1 + (int) java.time.temporal.ChronoUnit.WEEKS.between(firstMonday, monday);
        return String.format("%d年%d月%d周计时", year, month, weekIndex);
    }
}
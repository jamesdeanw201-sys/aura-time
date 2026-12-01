package com.auratime;

import net.fabricmc.loader.api.FabricLoader;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public class AuraConfig {
    public static int range = 4;            // 1 - 20 blocks
    public static int hitsPerSecond = 10;   // 1 - 50
    public static int speedMultiplier = 2;  // 1 - 20 (x normal speed)
    public static int mineSpeed = 100;      // 1 - 500 (x normal mining speed)
    public static int aimAccuracy = 80;     // 1 - 100 (%)
    public static int extraHearts = 10;     // 0 - 90 (hearts added on top of the normal 10)
    public static int healthRegen = 2;      // 0 - 20 (HP per second, 0 = off)
    public static int foodRegen = 1;        // 0 - 20 (hunger points per second, 0 = off)
    public static int refillFood = 20;      // 1 - 20 (hunger level set by the refill key)
    public static int zoom = 10;            // 1 - 500 (x zoom)

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("aura_time.properties");
    }

    public static void load() {
        try {
            Path f = file();
            if (!Files.exists(f)) return;
            Properties p = new Properties();
            try (InputStream in = Files.newInputStream(f)) {
                p.load(in);
            }
            range = clamp(Integer.parseInt(p.getProperty("range", "4")), 1, 20);
            hitsPerSecond = clamp(Integer.parseInt(p.getProperty("hitsPerSecond", "10")), 1, 50);
            speedMultiplier = clamp(Integer.parseInt(p.getProperty("speedMultiplier", "2")), 1, 20);
            mineSpeed = clamp(Integer.parseInt(p.getProperty("mineSpeed", "100")), 1, 500);
            aimAccuracy = clamp(Integer.parseInt(p.getProperty("aimAccuracy", "80")), 1, 100);
            extraHearts = clamp(Integer.parseInt(p.getProperty("extraHearts", "10")), 0, 90);
            healthRegen = clamp(Integer.parseInt(p.getProperty("healthRegen", "2")), 0, 20);
            foodRegen = clamp(Integer.parseInt(p.getProperty("foodRegen", "1")), 0, 20);
            refillFood = clamp(Integer.parseInt(p.getProperty("refillFood", "20")), 1, 20);
            zoom = clamp(Integer.parseInt(p.getProperty("zoom", "10")), 1, 500);
        } catch (Exception ignored) {
        }
    }

    public static void save() {
        try {
            Properties p = new Properties();
            p.setProperty("range", Integer.toString(range));
            p.setProperty("hitsPerSecond", Integer.toString(hitsPerSecond));
            p.setProperty("speedMultiplier", Integer.toString(speedMultiplier));
            p.setProperty("mineSpeed", Integer.toString(mineSpeed));
            p.setProperty("aimAccuracy", Integer.toString(aimAccuracy));
            p.setProperty("extraHearts", Integer.toString(extraHearts));
            p.setProperty("healthRegen", Integer.toString(healthRegen));
            p.setProperty("foodRegen", Integer.toString(foodRegen));
            p.setProperty("refillFood", Integer.toString(refillFood));
            p.setProperty("zoom", Integer.toString(zoom));
            try (OutputStream out = Files.newOutputStream(file())) {
                p.store(out, "Aura Time config");
            }
        } catch (Exception ignored) {
        }
    }

    private static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }
}

package dev.manipulator;

import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.*;
import java.util.*;

public class Config {
    public static class Hud { public boolean on = true; public int x, y; public float scale = 1f;
        /* per-module style: -1 means "use the Style tab" */
        public int textRgb = -1;
        public int bg = -1, color = -1, textColor = -1, opacity = -1, bar = -1;
        public boolean dynamic = false, sound = true;
        public int round = -1; /* corner roundness in percent, -1 uses the theme */
        public Hud() {} public Hud(int y) { x = 4; this.y = y; } }

    public Map<String, Boolean> toggles = new HashMap<>();
    public Map<String, Hud> hud = new LinkedHashMap<>();
    public boolean hudBackground = true, hudBar = true;
    public int hudOpacity = 60, hudColor = 0, menuStyle = 0, accent = 13, textColor = 5;
    public double oldGamma = 0.5;
    public int fireDrop = 30, shieldDrop = 25, brightness = 1000, particleKeep = 4;
    public int zoomFov = 30;
    public boolean solerzyTheme;
    public int hudRound = 57, textRgb = -1;
    public int entityRange = 48, blockRange = 24, lagFps = 30, lagSeconds = 30;
    public boolean oldShadows = true;
    public String oldClouds = "FANCY";

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("manipulator.json");
    public static Config INSTANCE = load();

    public static boolean on(String id) { return INSTANCE.toggles.getOrDefault(id, false); }

    private static Config load() {
        Config c = null;
        try { c = new GsonBuilder().create().fromJson(Files.readString(FILE), Config.class); } catch (Exception ignored) {}
        if (c == null) c = new Config();
        if (!c.solerzyTheme) { c.accent = 13; c.solerzyTheme = true; }
        String[] ids = {"FPS", "XYZ", "Facing", "Ping", "Clock"};
        for (int i = 0; i < ids.length; i++) c.hud.putIfAbsent(ids[i], new Hud(4 + i * 16));
        return c;
    }

    public static void save() {
        try { Files.writeString(FILE, new GsonBuilder().setPrettyPrinting().create().toJson(INSTANCE)); }
        catch (Exception e) { e.printStackTrace(); }
    }
}

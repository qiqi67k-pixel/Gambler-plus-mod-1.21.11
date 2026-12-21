package com.donuttracker;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Everything the mod saves (settings, HUD texts, sessions) lives in config/donuttracker.json. */
public class Config {
    public static class HudText {
        public String text = "Text";
        public int color = 0xFFFFFF;
        public int x = 6;
        public int y = 6;
        public float scale = 1.0f;
        public boolean visible = true;
        public boolean shadow = true;
        public boolean background = false;
        public boolean profitColor = false;
        public boolean rainbow = false;

        public HudText() {}

        public HudText(String text, int x, int y, boolean profitColor) {
            this.text = text;
            this.x = x;
            this.y = y;
            this.profitColor = profitColor;
        }
    }

    public static class Session {
        public String name = "Session";
        public long startTime;
        public long endTime;
        public long startBalance = -1;
        public long endBalance = -1;
        public long adjust;
        public boolean manual;

        public Session() {}

        public long profit() {
            if (manual) return adjust;
            if (startBalance < 0 || endBalance < 0) return adjust;
            return endBalance - startBalance + adjust;
        }
    }

    public static Config INSTANCE = new Config();

    public boolean hudEnabled = true;
    public boolean onlyOnDonut = true;
    public boolean autoSession = true;
    public String keyword = "money";
    public int sessionCounter = 0;
    public List<HudText> texts = new ArrayList<>();
    public List<Session> sessions = new ArrayList<>();
    public Session active = null;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("donuttracker.json");
    }

    public static void load() {
        Config loaded = null;
        Path p = path();
        try {
            if (Files.exists(p)) {
                loaded = GSON.fromJson(Files.readString(p), Config.class);
                // A session left "active" means the game closed unexpectedly: close it at the file's last-save time.
                if (loaded != null && loaded.active != null) {
                    loaded.active.endTime = Files.getLastModifiedTime(p).toMillis();
                    loaded.sessions.add(loaded.active);
                    loaded.active = null;
                }
            }
        } catch (Exception e) {
            loaded = null;
        }
        if (loaded == null) loaded = new Config();
        if (loaded.texts == null) loaded.texts = new ArrayList<>();
        if (loaded.sessions == null) loaded.sessions = new ArrayList<>();
        if (loaded.keyword == null || loaded.keyword.isBlank()) loaded.keyword = "money";
        if (loaded.texts.isEmpty()) {
            loaded.texts.add(new HudText("Session: {profit}", 6, 6, true));
            loaded.texts.add(new HudText("Balance: {balance}", 6, 18, false));
        }
        INSTANCE = loaded;
        save();
    }

    public static void save() {
        try {
            Files.writeString(path(), GSON.toJson(INSTANCE));
        } catch (Exception ignored) {
            // Saving is best-effort; never crash the game over it.
        }
    }
}

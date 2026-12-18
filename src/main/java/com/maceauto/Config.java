package com.maceauto;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

public class Config {
    public enum ClickMode { RIGHT_CLICK, LEFT_CLICK }

    public boolean enabled = false;          // G
    public boolean clutchEnabled = false;    // H
    public ClickMode clickMode = ClickMode.RIGHT_CLICK;
    public int delayTicks = 5;               // пауза между кликами
    public boolean autoSwitchToKey = false;  // сам брать ключ из хотбара
    public double minFallDistance = 4.0;     // с какой высоты падения включать clutch

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("maceauto.json");
    public static Config INSTANCE = new Config();

    public static void load() {
        try {
            if (Files.exists(PATH)) {
                Config c = GSON.fromJson(Files.readString(PATH), Config.class);
                if (c != null) INSTANCE = c;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        if (INSTANCE.clickMode == null) INSTANCE.clickMode = ClickMode.RIGHT_CLICK;
    }

    public static void save() {
        try {
            Files.writeString(PATH, GSON.toJson(INSTANCE));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}

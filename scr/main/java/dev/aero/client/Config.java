package dev.aero.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;

public final class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public boolean esp;
    public boolean espPlayers = true;
    public boolean espHostile = true;
    public boolean espPassive;
    public boolean espItems;
    public boolean fullbright;
    public boolean autoSprint;
    public boolean storageEsp;
    public boolean autoTotem;
    public boolean autoTool;
    public boolean autoEat;
    public boolean hud = true;
    public int susVineLength = 12;
    public int susDripstoneLength = 8;
    public boolean spawnerEsp;
    public boolean susChunks;
    public boolean tracers;
    public boolean playerAlarm;
    public boolean triggerBot;
    public boolean shieldBreaker;
    public boolean aimAssist;
    public boolean autoCrystal;
    public boolean autoLog;
    public boolean stashFinder;
    public boolean logoutSpots;

    public static Config load(Path file) {
        try {
            Config config = GSON.fromJson(Files.readString(file), Config.class);
            return config != null ? config : new Config();
        } catch (NoSuchFileException e) {
            return new Config();
        } catch (IOException | JsonParseException e) {
            AeroClient.LOGGER.warn("Cannot read {}, using defaults", file, e);
            return new Config();
        }
    }

    public void save(Path file) {
        try {
            Files.writeString(file, GSON.toJson(this));
        } catch (IOException e) {
            AeroClient.LOGGER.warn("Cannot write {}", file, e);
        }
    }
}

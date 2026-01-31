package me.seyit.quicksplash.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class Config {
    
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("quicksplash.json");
    private static Config instance;
    
    private int throwDelay = 150;
    private boolean autoThrow = true;
    private boolean trajectory = true;
    
    public static Config getInstance() {
        if (instance == null) instance = load();
        return instance;
    }
    
    public int getThrowDelay() {
        return throwDelay;
    }
    
    public void setThrowDelay(int delay) {
        this.throwDelay = Math.max(50, Math.min(500, delay));
        save();
    }
    
    public boolean isAutoThrow() {
        return autoThrow;
    }
    
    public void setAutoThrow(boolean autoThrow) {
        this.autoThrow = autoThrow;
        save();
    }
    
    public boolean isTrajectory() {
        return trajectory;
    }
    
    public void setTrajectory(boolean trajectory) {
        this.trajectory = trajectory;
        save();
    }
    
    public void save() {
        try {
            Files.writeString(CONFIG_PATH, GSON.toJson(this));
        } catch (IOException ignored) {}
    }
    
    private static Config load() {
        if (Files.exists(CONFIG_PATH)) {
            try {
                Config config = GSON.fromJson(Files.readString(CONFIG_PATH), Config.class);
                if (config != null) return config;
            } catch (IOException ignored) {}
        }
        Config config = new Config();
        config.save();
        return config;
    }
}

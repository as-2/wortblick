package dev.wortblick;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.nio.file.*;
import java.io.IOException;

final class Config {
    private static final Gson JSON = new GsonBuilder().setPrettyPrinting().create();
    boolean speech = true, handAuto = true, menuAuto = true, gazeAuto, offhand;
    boolean hand = true, gaze = true, hints = true, background = true;
    boolean whisperMode = false;
    int volume = 80, handMs = 3000, menuMs = 1000, corner, x = 8, y = 8, scale = 100;

    static Config load(Path file) {
        if (Files.isRegularFile(file)) try {
            Config c = JSON.fromJson(Files.readString(file), Config.class);
            if (c != null) {
                c.volume = Math.clamp(c.volume, 0, 100);
                c.handMs = Math.clamp(c.handMs, 250, 30000);
                c.menuMs = Math.clamp(c.menuMs, 250, 30000);
                c.corner = Math.clamp(c.corner, 0, 3);
                c.x = Math.clamp(c.x, 2, 200);
                c.y = Math.clamp(c.y, 2, 200);
                c.scale = Math.clamp(c.scale, 60, 180);
                return c;
            }
        } catch (IOException | RuntimeException ex) {
            System.getLogger("Wortblick").log(System.Logger.Level.WARNING, "Using default settings", ex);
        }
        return new Config();
    }

    void save(Path file) {
        try {
            Files.createDirectories(file.getParent());
            Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.writeString(tmp, JSON.toJson(this));
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            System.getLogger("Wortblick").log(System.Logger.Level.WARNING, "Cannot save settings", ex);
        }
    }
}

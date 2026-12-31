package dev.wortblick;

import java.nio.file.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class ConfigTest {
    @Test void settingsRoundTripAndBoundInvalidInput(@TempDir Path root) throws Exception {
        var file = root.resolve("config/wortblick.json");
        var settings = Config.load(file);
        assertTrue(settings.speech);
        assertEquals(3000,settings.handMs);
        assertEquals(1000,settings.menuMs);
        settings.speech = false;
        settings.scale = 10000;
        settings.volume = -8;
        settings.save(file);
        var saved = Config.load(file);
        assertFalse(saved.speech);
        assertEquals(180,saved.scale);
        assertEquals(0,saved.volume);
        Files.writeString(file,"null");
        assertEquals(80,Config.load(file).volume);
        Files.writeString(file,"{\"volume\":70}");
        assertEquals(70,Config.load(file).volume);
        assertTrue(Config.load(file).speech);
    }
}

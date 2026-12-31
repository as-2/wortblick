package dev.wortblick;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.IntSupplier;
import java.util.function.BooleanSupplier;

/** Only ever stops a sound instance created by this mod. */
final class VoiceOutput implements Speech.Output {
    private final Map<String,Identifier> clips = new HashMap<>();
    private final Map<String,Identifier> whisperClips = new HashMap<>();
    private final BooleanSupplier whisperMode;
    private final IntSupplier volume;
    private SimpleSoundInstance current;

    VoiceOutput(IntSupplier volume, BooleanSupplier whisperMode) {
        this.volume = volume;
        this.whisperMode = whisperMode;
        loadIndex("/wortblick-voices.tsv", clips);
        loadIndex("/wortblick-whisper-voices.tsv", whisperClips);
    }

    private void loadIndex(String resource, Map<String,Identifier> target) {
        var index = VoiceOutput.class.getResourceAsStream(resource);
        if (index == null) return;
        try (var reader = new BufferedReader(new InputStreamReader(index, StandardCharsets.UTF_8))) {
            for (String row; (row = reader.readLine()) != null;) {
                String[] columns = row.split("\t");
                if (columns.length == 2 && columns[1].matches("[0-9a-f]{16}"))
                    target.put(columns[0], Identifier.fromNamespaceAndPath("wortblick", "say." + columns[1]));
            }
        } catch (IOException ex) {
            System.getLogger("Wortblick").log(System.Logger.Level.WARNING, "Voice index unavailable", ex);
        }
    }

    boolean has(String phrase) { return clips.containsKey(Lexicon.stamp(phrase)); }

    public boolean play(String phrase) {
        stop();
        String key = Lexicon.stamp(phrase);
        Identifier id = whisperMode.getAsBoolean() ? whisperClips.getOrDefault(key, clips.get(key)) : clips.get(key);
        if (id == null || volume.getAsInt() == 0) return false;
        var sound = Holder.direct(SoundEvent.createVariableRangeEvent(id));
        current = SimpleSoundInstance.forUI(sound, 1f, volume.getAsInt() / 100f);
        Minecraft.getInstance().getSoundManager().play(current);
        return true;
    }

    public boolean active() {
        return current != null && Minecraft.getInstance().getSoundManager().isActive(current);
    }

    public void stop() {
        if (current != null) Minecraft.getInstance().getSoundManager().stop(current);
        current = null;
    }
}

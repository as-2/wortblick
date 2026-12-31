package dev.wortblick;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;

/** Version-checked article data is separate from the player's two vanilla dictionaries. */
final class Lexicon {
    record Entry(String key, String label, String phrase, String english,
                 boolean plural, boolean speakable, boolean inflected) {
        String display() { return phrase + (plural ? " (Pl.)" : ""); }
    }
    private record Form(String stamp, String article, boolean plural, String override) {}
    private final Map<String,Entry> vocabulary;
    final Map<String,String> german, english;

    Lexicon(Map<String,String> german, Map<String,String> english) throws IOException {
        this.german = Map.copyOf(german);
        this.english = Map.copyOf(english);
        var forms = readForms();
        var words = new HashMap<String,Entry>();
        for (var row : german.entrySet()) {
            String key = row.getKey(), label = row.getValue();
            if (!(key.startsWith("item.minecraft.") || key.startsWith("block.minecraft.")
                    || key.startsWith("entity.minecraft.")) || label.contains("%")) continue;
            Form f = forms.get(key);
            boolean known = f != null && f.stamp.equals(stamp(label));
            boolean changed = known && !f.override.isBlank();
            String phrase = known ? f.article + (changed ? f.override : label) : label;
            words.put(key, new Entry(key, label, phrase, english.getOrDefault(key, ""),
                    known && f.plural, known, changed));
        }
        vocabulary = Map.copyOf(words);
    }

    Entry find(String key) { return key == null ? null : vocabulary.get(key); }

    static String stamp(String value) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash, 0, 8);
        } catch (NoSuchAlgorithmException impossible) {
            throw new AssertionError(impossible);
        }
    }

    private static Map<String,Form> readForms() throws IOException {
        var forms = new HashMap<String,Form>();
        var in = Lexicon.class.getResourceAsStream("/wortblick.tsv");
        if (in == null) throw new FileNotFoundException("wortblick.tsv");
        try (var reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            for (String line; (line = reader.readLine()) != null;) {
                String[] a = line.split("\t", -1);
                if (a.length < 3 || a.length > 4 || !a[1].matches("[0-9a-f]{16}"))
                    throw new IOException("Invalid vocabulary row " + a[0]);
                String article = switch (a[2]) {
                    case "m" -> "der ";
                    case "f", "pl" -> "die ";
                    case "n" -> "das ";
                    case "bare" -> "";
                    default -> throw new IOException("Unknown form for " + a[0]);
                };
                var form = new Form(a[1], article, "pl".equals(a[2]), a.length == 4 ? a[3] : "");
                if (forms.put(a[0], form) != null) throw new IOException("Repeated key " + a[0]);
            }
        }
        return forms;
    }
}

package dev.wortblick;

import java.util.*;
import java.util.regex.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.PlainTextContents;
import net.minecraft.network.chat.contents.TranslatableContents;

/** Resolve the same translation graph twice. Only allow safe numeric/formatting literals. */
final class MenuText {
    record Label(String english, String german, String speak) {}
    private static final Pattern TOKEN = Pattern.compile("%(?:(\\d+)\\$)?([sdf%])");

    static Label from(Component text, Lexicon lex) {
        if (text == null) return null;
        var candidates = new ArrayList<String>();
        String de = render(text, lex.german, candidates, 0);
        if (de == null || de.isBlank() || candidates.isEmpty()) return null;
        String en = render(text, lex.english, new ArrayList<>(), 0);
        if (en == null || en.isBlank()) return null;
        return new Label(en, de, candidates.getFirst().replaceFirst("[. …]+$", ""));
    }

    private static String render(Component c, Map<String,String> lang, List<String> candidates, int depth) {
        if (depth > 12) return null;
        StringBuilder result = new StringBuilder();
        if (c.getContents() instanceof TranslatableContents tr) {
            String template = lang.get(tr.getKey());
            if (template == null || template.length() > 200) return null;
            if (!template.contains("%")) candidates.add(template);
            var values = new ArrayList<String>();
            for (Object arg : tr.getArgs()) {
                String value = arg instanceof Component child ? render(child, lang, candidates, depth+1)
                        : literal(String.valueOf(arg));
                if (value == null) return null;
                values.add(value);
            }
            String translated = format(template, values);
            if (translated == null) return null;
            result.append(translated);
        } else if (c.getContents() instanceof PlainTextContents plain) {
            if (literal(plain.text()) == null) return null;
            result.append(plain.text());
        } else return null;
        for (Component sibling : c.getSiblings()) {
            String value = render(sibling,lang,candidates,depth+1);
            if (value == null) return null;
            result.append(value);
        }
        return result.toString();
    }

    private static String literal(String value) {
        return value.length() <= 40 && value.matches("[0-9% :+.,×/()°−–-]*") ? value : null;
    }

    static String format(String pattern, List<String> arguments) {
        Matcher matcher = TOKEN.matcher(pattern);
        StringBuilder out = new StringBuilder();
        int last = 0, next = 0;
        while (matcher.find()) {
            if (pattern.substring(last,matcher.start()).contains("%")) return null;
            out.append(pattern,last,matcher.start());
            if ("%".equals(matcher.group(2))) out.append('%');
            else {
                String index = matcher.group(1);
                if (index != null && index.length() > 4) return null;
                int i = index == null ? next++ : Integer.parseInt(index)-1;
                if (i < 0 || i >= arguments.size()) return null;
                out.append(arguments.get(i));
            }
            last = matcher.end();
        }
        String tail = pattern.substring(last);
        return tail.contains("%") ? null : out.append(tail).toString();
    }
}

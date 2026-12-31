package dev.wortblick;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import java.util.*;

final class WordHud {
    private record Line(FormattedCharSequence text, int color) {}
    private final List<Line> lines = new ArrayList<>();
    private final Font font;
    private final int limit;
    private int width;

    private WordHud(Font font, int limit) {
        this.font = font;
        this.limit = limit;
    }

    private void add(String value, int color) {
        for (var line : font.split(Component.literal(value), limit)) {
            width = Math.max(width, font.width(line));
            lines.add(new Line(line, color));
        }
    }

    private void row(String label, Lexicon.Entry entry, boolean reveal) {
        if (entry == null) return;
        String word = entry.display().replaceFirst("^(der|die|das) ", "$1\u00a0");
        add(label + "  " + word, 0xffffffff);
        if (entry.inflected()) add("   " + entry.label(), 0xffc8c8c8);
        if (reveal && !entry.english().isEmpty()) add("   " + entry.english(), 0xff98e5da);
    }

    static void draw(GuiGraphicsExtractor g, Font font, Config c, Lexicon.Entry hand,
                     Lexicon.Entry target, boolean reveal) {
        if (!c.hand) hand = null;
        if (!c.gaze) target = null;
        if (hand == null && target == null) return;
        float scale = c.scale / 100f;
        int marginX = Math.min(c.x, g.guiWidth()/5), marginY = Math.min(c.y, g.guiHeight()/5);
        int limit = Math.max(32, (int)((g.guiWidth()-2*marginX)/scale)-8);
        var hud = new WordHud(font, Math.min(260, limit));
        if (hand != null && hand.equals(target)) hud.row("Hand · Blick",hand,reveal);
        else {
            hud.row("Hand",hand,reveal);
            hud.row("Blick",target,reveal);
        }
        int step = font.lineHeight+2, h = step*hud.lines.size()+4, w = hud.width+8;
        scale = Math.min(scale,(g.guiHeight()-2*marginY)/(float)h);
        float x = (c.corner & 1) == 0 ? marginX : g.guiWidth()-marginX-w*scale;
        float y = c.corner < 2 ? marginY : g.guiHeight()-marginY-h*scale;
        g.pose().pushMatrix();
        try {
            g.pose().translate(x,y).scale(scale);
            if (c.background) g.fill(0,0,w,h,0x90000000);
            int offset = 3;
            for (Line line : hud.lines) {
                g.text(font,line.text,4,offset,line.color,true);
                offset += step;
            }
        } finally { g.pose().popMatrix(); }
    }
}

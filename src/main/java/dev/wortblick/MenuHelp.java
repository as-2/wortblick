package dev.wortblick;

import java.util.*;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.components.events.*;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.recipebook.RecipeButton;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import static dev.wortblick.Speech.Channel.HOVER;

final class MenuHelp {
    private record Hover(Screen screen, AbstractWidget widget, String key) {}

    static void tooltip(ItemStack stack, List<Component> lines, Lexicon lex, Config c) {
        var entry = GameWords.item(lex,stack);
        if (entry == null) return;
        if (entry.speakable()) lines.add(Component.literal(entry.display()).withStyle(ChatFormatting.GOLD));
        if (c.hints && !entry.english().isBlank())
            lines.add(Component.literal(entry.english()).withStyle(ChatFormatting.AQUA));
    }

    static void extract(Screen screen, GuiGraphicsExtractor graphics, Lexicon lex, Config c, Speech speech) {
        var widget = screen.isDragging() ? null : hit(screen,graphics.mouseX(),graphics.mouseY(),0);
        if (widget == null || widget instanceof EditBox) {
            speech.clear(HOVER);
            return;
        }
        ItemStack item = switch (widget) {
            case SlotWidget slot -> slot.slot().getItem();
            case RecipeButton recipe -> recipe.getDisplayStack();
            default -> null;
        };
        if (item != null) {
            var word = GameWords.item(lex,item);
            if (word == null) speech.clear(HOVER);
            else speech.watch(HOVER,new Hover(screen,widget,word.key()),Wortblick.spoken(word),c.menuMs,c.menuAuto);
            return;
        }
        var label = MenuText.from(widget.getMessage(),lex);
        if (label == null) {
            speech.clear(HOVER);
            return;
        }
        if (c.hints) drawHint(graphics,widget,label.english());
        speech.watch(HOVER,new Hover(screen,widget,label.german()),label.speak(),c.menuMs,c.menuAuto);
    }

    private static AbstractWidget hit(ContainerEventHandler parent, int x, int y, int depth) {
        if (depth > 12) return null;
        var list = parent.children();
        for (int i = list.size()-1; i >= 0; --i) {
            GuiEventListener child = list.get(i);
            if (child instanceof AbstractWidget widget && !widget.isVisible()) continue;
            if (!child.isMouseOver(x,y)) continue;
            if (child instanceof ContainerEventHandler group) {
                AbstractWidget nested = hit(group,x,y,depth+1);
                if (nested != null) return nested;
            }
            if (child instanceof AbstractWidget widget && widget.isHovered()) return widget;
        }
        return null;
    }

    // A passive strip on the opposite edge avoids replacing the game's own delayed tooltip.
    private static void drawHint(GuiGraphicsExtractor g, AbstractWidget widget, String text) {
        var font = Minecraft.getInstance().font;
        var lines = font.split(Component.literal(text),Math.max(24,g.guiWidth()-28));
        int w = lines.stream().mapToInt(font::width).max().orElse(0) + 12;
        int h = lines.size()*(font.lineHeight+2)+6;
        int x = (g.guiWidth()-w)/2;
        int y = widget.getY() > g.guiHeight()/2 ? 5 : g.guiHeight()-h-5;
        g.nextStratum();
        g.fill(x,y,x+w,y+h,0xe5100d18);
        g.fill(x,y,x+2,y+h,0xff83dac9);
        for (var line : lines) {
            g.text(font,line,x+6,y+4,0xffadffed,true);
            y += font.lineHeight+2;
        }
    }
}

package dev.wortblick;

import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

final class SettingsScreen extends Screen {
    private static final String[] CORNERS = {"links oben","rechts oben","links unten","rechts unten"};
    private Config c;
    private final Consumer<Config> save;
    private final VoiceOutput voice;
    private int left, top, col, rowHeight;
    private boolean layout;

    SettingsScreen(Config settings, Consumer<Config> save, VoiceOutput output) {
        super(Component.literal("Wortblick"));
        this.c = settings;
        this.save = save;
        this.voice = output;
    }

    @Override protected void init() {
        col = Math.min(154, (width-22)/2);
        left = (width-2*col-6)/2;
        rowHeight = Math.clamp((height-40)/8, 16, 23);
        top = Math.max(22,(height-8*rowHeight)/2+6);
        button(0,0,"Sprache","Speech controls",() -> layout = false);
        button(1,0,"Anzeige","Display controls",() -> layout = true);
        if (!layout) {
            toggle(0,1,"Sprachausgabe","Master speech",c.speech,() -> c.speech = !c.speech);
            button(1,1,"Lautstärke · "+c.volume+" %","Speech volume",() -> c.volume = c.volume >= 100 ? 10 : c.volume+10);
            toggle(0,2,"Hand","Read the held item",c.handAuto,() -> c.handAuto = !c.handAuto);
            button(1,2,"Hand · "+seconds(c.handMs),"Held item and gaze delay",() -> c.handMs=next(c.handMs,500,10000));
            toggle(0,3,"Menüs","Read menu and inventory hints",c.menuAuto,() -> c.menuAuto = !c.menuAuto);
            button(1,3,"Menüs · "+seconds(c.menuMs),"Menu hover delay",() -> c.menuMs=next(c.menuMs,250,5000));
            toggle(0,4,"Blick","Read a steady crosshair target",c.gazeAuto,() -> c.gazeAuto = !c.gazeAuto);
            button(1,4,"Stimme testen","Play a German sample",() -> {
                if (c.speech) voice.play("die Diamantspitzhacke");
            });
            toggle(0,5,"Nebenhand","Use the offhand when the main hand is empty",c.offhand,() -> c.offhand = !c.offhand);
            toggle(1,5,"Englische Hilfe","English hover hints",c.hints,() -> c.hints = !c.hints);
            toggle(0,6,"Flüstermodus","Whisper mode",c.whisperMode,() -> { c.whisperMode = !c.whisperMode; voice.stop(); });
        } else {
            toggle(0,1,"Hand anzeigen","Show held item",c.hand,() -> c.hand = !c.hand);
            toggle(1,1,"Blick anzeigen","Show crosshair target",c.gaze,() -> c.gaze = !c.gaze);
            button(0,2,"Ecke · "+CORNERS[c.corner],"Change HUD corner",() -> c.corner = (c.corner+1)%4);
            button(1,2,"Größe · "+c.scale+" %","Change HUD scale",() -> c.scale = c.scale >= 150 ? 70 : c.scale+10);
            button(0,3,"Abstand X · "+c.x,"Horizontal inset",() -> c.x = next(c.x,4,60));
            button(1,3,"Abstand Y · "+c.y,"Vertical inset",() -> c.y = next(c.y,4,60));
            toggle(0,4,"Hintergrund","Dark backing behind vocabulary",c.background,() -> c.background = !c.background);
        }
        button(0,7,"Zurücksetzen","Restore defaults",() -> c = new Config());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"),button -> onClose())
                .tooltip(Component.literal("Save and return"))
                .bounds(left+col+6,top+7*rowHeight,col,rowHeight-2).build());
    }

    private static int next(int n, int step, int limit) { return n+step > limit ? step : n+step; }
    private static String seconds(int ms) { return (ms/1000.0+" s").replace('.',','); }

    private void toggle(int x, int row, String de, String en, boolean value, Runnable action) {
        button(x,row,de+(value ? " · An" : " · Aus"),en+(value ? " • On" : " • Off"),action);
    }

    private void button(int x, int row, String text, String help, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(text), b -> {
            action.run();
            save.accept(c);
            if (!c.speech) voice.stop();
            rebuildWidgets();
        }).tooltip(Component.literal(help)).bounds(left+x*(col+6),top+row*rowHeight,col,rowHeight-2).build());
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g) {
        super.extractRenderState(g);
        g.centeredText(font, title, width/2, top-16, 0xffffffff);
    }

    @Override public void onClose() {
        voice.stop();
        save.accept(c);
        super.onClose();
    }
}

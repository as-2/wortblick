package dev.wortblick;

import com.mojang.blaze3d.platform.InputConstants;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import static dev.wortblick.Speech.Channel.*;

public final class Wortblick implements ClientModInitializer {
    private static final System.Logger LOG = System.getLogger("Wortblick");
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("wortblick.json");
    private Config config = Config.load(FILE);
    private final VoiceOutput voice = new VoiceOutput(() -> config.volume, () -> config.whisperMode);
    private final Speech speech = new Speech(() -> TimeUnit.NANOSECONDS.toMillis(System.nanoTime()), voice);
    private Lexicon lex;
    private Lexicon.Entry hand, target;
    private KeyMapping reveal, sayHand, sayGaze, settings;
    private boolean hintSent;
    private Object lastWorld;

    private record Held(boolean offhand, int slot, String key) {}
    private static Identifier id(String name) { return Identifier.fromNamespaceAndPath("wortblick", name); }
    private static KeyMapping bind(KeyMapping.Category category, String action, int code) {
        return KeyMappingHelper.registerKeyMapping(new KeyMapping("key.wortblick." + action, code, category));
    }

    @Override public void onInitializeClient() {
        var category = KeyMapping.Category.register(id("learning"));
        reveal = bind(category, "reveal", InputConstants.KEY_G);
        sayHand = bind(category, "hand", InputConstants.KEY_J);
        sayGaze = bind(category, "target", InputConstants.KEY_K);
        settings = bind(category, "settings", InputConstants.KEY_Y);
        ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloadListener(id("languages"),
                (ResourceManagerReloadListener) manager -> reload(Minecraft.getInstance()));
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        ItemTooltipCallback.EVENT.register((stack, context, flags, lines) -> {
            var game = Minecraft.getInstance();
            if (game.gui.screen() != null && german(game)) MenuHelp.tooltip(stack, lines, lex, config);
        });
        ScreenEvents.AFTER_INIT.register((game, screen, width, height) -> {
            speech.enterMenu();
            hand = target = null;
            ScreenEvents.afterExtract(screen).register((current, graphics) -> {
                if (game.gui.screen() == current && game.gui.overlay() == null && german(game)
                        && game.isWindowActive()) MenuHelp.extract(current, graphics, lex, config, speech);
                else speech.clear(HOVER);
            });
            ScreenEvents.remove(screen).register(old -> speech.clear(HOVER));
        });
        HudElementRegistry.addLast(id("words"), graphics -> {
            Minecraft game = Minecraft.getInstance();
            if (worldVisible(game)) WordHud.draw(graphics, game.font, config, hand, target, reveal.isDown());
        });
    }

    private void reload(Minecraft game) {
        speech.reset();
        hand = target = null;
        try {
            lex = new Lexicon(GameWords.vanilla(game, "de_de"), GameWords.vanilla(game, "en_us"));
            LOG.log(System.Logger.Level.INFO, "Loaded German and English dictionaries: "
                    + lex.german.size() + " / " + lex.english.size());
        } catch (Exception e) {
            lex = null;
            LOG.log(System.Logger.Level.WARNING, "Could not read vanilla language files", e);
        }
    }

    private boolean german(Minecraft game) {
        return lex != null && "de_de".equals(game.getLanguageManager().getSelected());
    }

    private boolean worldVisible(Minecraft game) {
        return game.level != null && game.player != null && game.gui.screen() == null
                && game.gui.overlay() == null && !game.gui.hud.isHidden() && german(game);
    }

    private void tick(Minecraft game) {
        speech.enable(config.speech);
        if (lastWorld != game.level) {
            lastWorld = game.level;
            speech.reset();
            hand = target = null;
        }
        if (game.gui.screen() == null && settings.consumeClick()) {
            game.gui.setScreen(new SettingsScreen(config, updated -> {
                config = updated;
                speech.enable(config.speech);
                config.save(FILE);
            }, voice));
            return;
        }
        if (!german(game) || !game.isWindowActive() || game.gui.overlay() != null) {
            speech.reset();
            hand = target = null;
            if (game.player != null && !hintSent && !german(game)) {
                game.gui.hud.setOverlayMessage(Component.literal(lex == null
                        ? "Wortblick: language assets unavailable" : "Wortblick: select Deutsch (Deutschland)"), false);
                hintSent = true;
            }
            return;
        }
        if (game.gui.screen() != null) return;
        speech.clear(HOVER);
        if (!worldVisible(game)) {
            speech.reset();
            hand = target = null;
            return;
        }
        var player = game.player;
        boolean offhand = config.offhand && player.getMainHandItem().isEmpty();
        hand = GameWords.item(lex, offhand ? player.getOffhandItem() : player.getMainHandItem());
        target = GameWords.target(game, lex);
        var held = hand == null ? null : new Held(offhand, offhand ? -1 : player.getInventory().getSelectedSlot(), hand.key());
        speech.watch(HAND, held, spoken(hand), config.handMs, config.handAuto);
        boolean same = hand != null && hand.equals(target);
        speech.watch(GAZE, target, spoken(target), config.handMs, config.gazeAuto && !same);
        while (sayHand.consumeClick()) speech.replay(HAND);
        while (sayGaze.consumeClick()) speech.replay(same ? HAND : GAZE);
    }

    static String spoken(Lexicon.Entry word) {
        return word != null && word.speakable() ? word.phrase() : null;
    }
}

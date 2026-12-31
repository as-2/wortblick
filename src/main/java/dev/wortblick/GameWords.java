package dev.wortblick;

import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.*;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

final class GameWords {
    private GameWords() {}

    static Map<String,String> vanilla(Minecraft game, String language) throws IOException {
        var id = Identifier.withDefaultNamespace("lang/" + language + ".json");
        var stream = game.getVanillaPackResources().fullResources().getResource(PackType.CLIENT_RESOURCES, id);
        if (stream == null) throw new FileNotFoundException(id.toString());
        try (var input = new InputStreamReader(stream.get(), StandardCharsets.UTF_8)) {
            var labels = new HashMap<String,String>();
            JsonParser.parseReader(input).getAsJsonObject().entrySet()
                    .forEach(e -> labels.put(e.getKey(), e.getValue().getAsString()));
            return labels;
        }
    }

    static Lexicon.Entry item(Lexicon lex, ItemStack stack) {
        if (stack.isEmpty()) return null;
        // The item name preserves potion variants. A custom hover name can contain player text.
        String base = stack.getItem().getDescriptionId();
        if (stack.getItemName().getContents() instanceof TranslatableContents tr) {
            String key = tr.getKey();
            if (key.equals(base) || key.startsWith(base + ".effect.")) {
                var found = lex.find(key);
                if (found != null) return found;
            }
        }
        return lex.find(base);
    }

    static Lexicon.Entry target(Minecraft game, Lexicon lex) {
        var hit = game.hitResult;
        var camera = game.getCameraEntity();
        if (hit == null || camera == null || game.level == null || game.player == null) return null;
        // Dropped stacks aren't normally pickable. Search only the unobstructed part of the view ray.
        Vec3 eye = camera.getEyePosition();
        double reach = game.player.entityInteractionRange();
        if (hit.getType() != HitResult.Type.MISS) reach = Math.min(reach, eye.distanceTo(hit.getLocation()));
        Vec3 end = eye.add(camera.getViewVector(1f).scale(reach));
        ItemEntity nearest = null;
        double distance = reach * reach;
        for (var drop : game.level.getEntitiesOfClass(ItemEntity.class, new AABB(eye,end).inflate(.1))) {
            if (!drop.isAlive() || drop.isInvisibleTo(game.player)) continue;
            var p = drop.getBoundingBox().inflate(.045).clip(eye, end);
            if (p.isPresent() && p.get().distanceToSqr(eye) < distance) {
                distance = p.get().distanceToSqr(eye);
                nearest = drop;
            }
        }
        if (nearest != null) return item(lex, nearest.getItem());
        if (hit.getType() == HitResult.Type.MISS) return null;
        if (hit instanceof BlockHitResult b) {
            var state = game.level.getBlockState(b.getBlockPos());
            return state.isAir() ? null : lex.find(state.getBlock().getDescriptionId());
        }
        if (hit instanceof EntityHitResult e) {
            var entity = e.getEntity();
            if (entity instanceof Player || entity.isInvisibleTo(game.player)) return null;
            if (entity instanceof ItemEntity drop) return item(lex, drop.getItem());
            if (entity instanceof ItemFrame frame && !frame.getItem().isEmpty()) return item(lex, frame.getItem());
            return lex.find(entity.getType().getDescriptionId());
        }
        return null;
    }
}

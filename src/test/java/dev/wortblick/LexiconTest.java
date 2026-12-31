package dev.wortblick;

import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LexiconTest {
    @Test void phrasesFollowTheGameAndGermanGrammar() throws Exception {
        var de = Map.of("item.minecraft.diamond_pickaxe","Diamantspitzhacke",
                "item.minecraft.golden_apple","Goldener Apfel","block.minecraft.red_bed","Rotes Bett",
                "block.minecraft.oak_planks","Eichenholzbretter","block.minecraft.stone","Stein",
                "item.minecraft.bread","Brot","item.minecraft.shield","Schild","item.minecraft.sign","Schild");
        var lex = new Lexicon(de, Map.of("block.minecraft.red_bed","Red Bed"));
        var bed = lex.find("block.minecraft.red_bed");
        assertEquals("Rotes Bett",bed.label());
        assertEquals("Red Bed",bed.english());
        assertEquals("das rote Bett",bed.phrase());
        assertTrue(bed.inflected());
        assertEquals("der goldene Apfel",lex.find("item.minecraft.golden_apple").phrase());
        assertEquals("die Diamantspitzhacke",lex.find("item.minecraft.diamond_pickaxe").phrase());
        assertEquals("der Stein",lex.find("block.minecraft.stone").phrase());
        assertEquals("das Brot",lex.find("item.minecraft.bread").phrase());
        assertEquals("der Schild",lex.find("item.minecraft.shield").phrase());
        assertEquals("das Schild",lex.find("item.minecraft.sign").phrase());
        assertEquals("die Eichenholzbretter (Pl.)",lex.find("block.minecraft.oak_planks").display());
        assertEquals("die Eichenholzbretter",lex.find("block.minecraft.oak_planks").phrase());
    }

    @Test void staleMissingAndUnknownKeysCannotTeachAnIncorrectArticle() throws Exception {
        var lex = new Lexicon(Map.of("block.minecraft.stone","der Stein","item.minecraft.next","Neu",
                "entity.minecraft.falling_block_type","Fallender %s"), Map.of());
        assertFalse(lex.find("block.minecraft.stone").speakable());
        assertEquals("der Stein",lex.find("block.minecraft.stone").phrase());
        assertFalse(lex.find("item.minecraft.next").speakable());
        assertNull(lex.find("entity.minecraft.falling_block_type"));
        assertNull(lex.find("item.minecraft.missing"));
        assertNull(lex.find(null));
    }
}

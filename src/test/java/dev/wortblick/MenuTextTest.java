package dev.wortblick;

import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MenuTextTest {
    @Test void indexedArgumentsAndEscapesAreLocalized() {
        assertEquals("Volume: 75%",MenuText.format("%2$s: %1$s%%",List.of("75","Volume")));
        assertEquals("One / Two",MenuText.format("%s / %s",List.of("One","Two")));
        assertNull(MenuText.format("%s: %s",List.of("Missing")));
        assertNull(MenuText.format("%0$s",List.of("bad")));
        assertNull(MenuText.format("%x",List.of()));
    }
}

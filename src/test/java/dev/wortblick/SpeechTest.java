package dev.wortblick;

import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static dev.wortblick.Speech.Channel.*;

class SpeechTest implements Speech.Output {
    long now;
    List<String> events = new ArrayList<>();
    boolean running;
    Speech speech = new Speech(() -> now, this);
    public boolean active() { return running; }
    public boolean play(String phrase) { events.add(phrase); return running = true; }
    public void stop() { if (running) events.add("stop"); running = false; }
    void hand(long t, String key) {
        now = t;
        speech.watch(HAND, key, "der Stein", 3000, true);
    }
    void hover(long t, String key) {
        now = t;
        speech.watch(HOVER, key, "Zurück zum Spiel", 1000, true);
    }

    @Test void heldItemSpeaksOnlyOnceEvenWhenGazeChanges() {
        hand(0, "slot1");
        speech.watch(GAZE, "pig", "das Schwein", 3000, false);
        hand(2999,"slot1");
        speech.clear(GAZE);
        assertTrue(events.isEmpty());
        hand(3000,"slot1");
        running = false;
        hand(20000,"slot1");
        assertEquals(List.of("der Stein"),events);
    }
    @Test void earlySwitchAndEmptyHandCancel() {
        hand(0,"slot1"); hand(2900,"slot2"); hand(3100,null); hand(5000,"slot1");
        hand(7999,"slot1"); assertTrue(events.isEmpty());
        hand(8000,"slot1"); hand(8001,null);
        assertEquals(List.of("der Stein","stop"),events);
    }
    @Test void hoverUsesAnIndependentClockAndCancelsOnLeave() {
        hover(0,"first"); hover(900,null); hover(1200,"first"); hover(2199,"first");
        assertTrue(events.isEmpty());
        hover(2200,"first"); hover(8000,"first"); speech.clear(HOVER);
        assertEquals(List.of("Zurück zum Spiel","stop"),events);
    }
    @Test void replayConsumesWaitAndMuteStopsAudio() {
        hand(0,"slot"); speech.replay(HAND); hand(3200,"slot");
        speech.enable(false); speech.replay(HAND); hand(5000,"slot");
        speech.enable(true); hand(6000,"slot"); hand(8999,"slot");
        assertEquals(List.of("der Stein","stop"),events);
        hand(9000,"slot"); assertEquals(3,events.size());
    }
    @Test void menusPreserveOnlyCompletedHandWaits() {
        hand(0,"slot"); hand(2999,"slot"); speech.enterMenu(); hand(5000,"slot"); hand(7999,"slot");
        assertTrue(events.isEmpty());
        hand(8000,"slot"); speech.enterMenu(); speech.enterMenu(); hand(9000,"slot"); hand(15000,"slot");
        assertEquals(List.of("der Stein","stop"),events);
    }
    @Test void manualGazeWinsAndIsCancelledOnTargetLoss() {
        hand(0,"slot");
        speech.watch(GAZE,"pig","das Schwein",3000,false);
        speech.replay(GAZE); hand(3000,"slot");
        assertEquals(List.of("das Schwein"),events);
        speech.clear(GAZE); hand(3100,"slot");
        assertEquals(List.of("das Schwein","stop","der Stein"),events);
    }
}

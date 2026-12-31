package dev.wortblick;

import java.util.EnumMap;
import java.util.Objects;
import java.util.function.LongSupplier;

/** All calls run on the client thread. No timers, queued sound jobs or game-time dependencies. */
final class Speech {
    enum Channel { HAND, GAZE, HOVER }
    interface Output {
        boolean play(String phrase);
        boolean active();
        void stop();
    }

    private static final class Wait {
        Object id;
        String phrase;
        long start;
        boolean fired;
    }
    private final EnumMap<Channel, Wait> waits = new EnumMap<>(Channel.class);
    private final LongSupplier clock;
    private final Output audio;
    private Channel playing;
    private Object rememberedHand;
    private boolean enabled = true;
    private boolean manual;

    Speech(LongSupplier clock, Output audio) {
        this.clock = clock;
        this.audio = audio;
        for (Channel c : Channel.values()) waits.put(c, new Wait());
    }

    void enable(boolean on) {
        if (on != enabled) reset();
        enabled = on;
    }

    void watch(Channel channel, Object identity, String phrase, int delay, boolean automatic) {
        Wait w = waits.get(channel);
        if (!enabled || identity == null || phrase == null || phrase.isBlank()) {
            clear(channel);
            if (channel == Channel.HAND) rememberedHand = null;
            return;
        }
        long now = clock.getAsLong();
        if (!Objects.equals(identity, w.id) || !phrase.equals(w.phrase)) {
            clear(channel);
            w.id = identity;
            w.phrase = phrase;
            w.start = now;
            w.fired = channel == Channel.HAND && identity.equals(rememberedHand);
            if (channel == Channel.HAND) rememberedHand = null;
        }
        if (!automatic || w.fired || now - w.start < delay) return;
        if (playing != null && audio.active()
                && (manual || playing == Channel.HOVER || channel == Channel.GAZE)) return;
        speak(channel, false);
    }

    void replay(Channel channel) {
        if (enabled && waits.get(channel).id != null) speak(channel, true);
    }

    private void speak(Channel channel, boolean replay) {
        Wait w = waits.get(channel);
        stop();
        w.fired = true;
        if (audio.play(w.phrase)) {
            playing = channel;
            manual = replay;
        }
    }

    void enterMenu() {
        Wait hand = waits.get(Channel.HAND);
        if (hand.id != null) rememberedHand = hand.fired ? hand.id : null;
        clear(Channel.HAND);
        clear(Channel.GAZE);
        clear(Channel.HOVER);
    }

    void clear(Channel channel) {
        if (playing == channel) stop();
        Wait w = waits.get(channel);
        w.id = null;
        w.phrase = null;
        w.fired = false;
    }

    void reset() {
        for (Channel c : Channel.values()) clear(c);
        rememberedHand = null;
    }

    private void stop() {
        if (playing != null) audio.stop();
        playing = null;
        manual = false;
    }
}

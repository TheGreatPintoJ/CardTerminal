package me.pintoadmin.cardTerminal.games.multiplayer.uno;

/**
 * Every pause and animation length used by Hearts, in one place.
 *
 * <p>All values are in milliseconds and go through {@link #ms(long)}, so a single {@link #speed}
 * value can make the whole game faster or slower (for example, a future "bot speed" option, or
 * {@code 0} in tests to skip waiting entirely).
 *
 * <p>To add a new delay, add a constant here and use it with the engine's or UI's {@code Timeline}
 * — do not call {@code Thread.sleep} directly from game code.
 */
public final class UnoTiming {
    private UnoTiming() {}

    /**
     * Multiplier applied to every duration. {@code 1.0} = normal, {@code 0.5} = twice as fast,
     * {@code 2.0} = twice as slow, {@code 0} = no waiting.
     */
    public static volatile double speed = 1.0;

    /** How long a bot "thinks" before playing a card. */
    public static final long BOT_PLAY = 500;

    public static final long BOT_CALL = 5000;

    public static final long BOT_MAX_SELF_CALL = 7500;

    /** How often the bot thread checks whether it has something to do. Not scaled by speed. */
    public static final long BOT_POLL = 100;

    /** How long the end-of-deal score screen stays up before the next deal is dealt. */
    public static final long DEAL_SCORES = 3000;

    /** Returns {@code base} scaled by {@link #speed}. */
    public static long ms(long base) {
        return Math.max(0, Math.round(base * speed));
    }
}

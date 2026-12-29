package online.remind.remind.gunbreaker;

/** All timing in 20 Hz game ticks, relative to the start of the action. */
public final class BurstTiming {
    private BurstTiming() {}
    public static final int COUNT = 8, FIRST = 88, PERIOD = 8;
    public static final int GAUGE = 70, LION = 154, END = LION + 106;
    public static final int PERFECT = (1 << COUNT) - 1;

    public static int cue(int i) { return FIRST + i * PERIOD; }
    public static int impact(int i) { return cue(i) + 4; }

    // One press per beat. A miss inside a beat spends its attempt.
    public static int beat(int tick) {
        int n = Math.floorDiv(tick - FIRST + PERIOD / 2, PERIOD);
        return n >= 0 && n < COUNT ? n : -1;
    }

    public static final class Score {
        private int attempted, hits;
        public int attempted() { return attempted; }
        public int hits() { return hits; }
        public boolean perfect() { return hits == PERFECT; }
        public boolean press(int tick) {
            int i = beat(tick);
            if (i < 0 || (attempted & (1 << i)) != 0) return false;
            attempted |= 1 << i;
            int offset = tick - cue(i);
            if (offset >= -2 && offset <= 1) hits |= 1 << i;
            return true;
        }
    }
}

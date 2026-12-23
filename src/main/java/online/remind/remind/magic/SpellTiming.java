package online.remind.remind.magic;

final class SpellTiming {
    private SpellTiming() {}

    static int barrierDuration(int tier, double magic) {
        double seconds = (tier + 1) * 10.0D + magic * 0.1D;
        return (int) (seconds * 20);
    }
}

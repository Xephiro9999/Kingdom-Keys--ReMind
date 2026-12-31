package online.remind.remind.finishcommands;

/** Per-cast state. The handler starts polling after launch, once per server tick. */
final class TerraLanding {
    enum Cue { WAIT, IMPACT, FINISH, CANCEL }

    static final int DEADLINE = 58;
    private static final int RECOVERY = 16; // ceil((58 - 35) * 20 / 30)
    private int impactTick = -1;
    private boolean airborne;

    boolean impacted() { return impactTick >= 0; }

    Cue update(int tick, boolean grounded) {
        if (impacted()) return tick >= impactTick + RECOVERY ? Cue.FINISH : Cue.WAIT;
        if (tick > DEADLINE) return Cue.CANCEL;
        if (!grounded) airborne = true;
        // A low ceiling may put us back on the floor before the second swing.
        // Never stack the slam on that hit, or invent contact for a blocked jump.
        if (tick > 17 && airborne && grounded) {
            impactTick = tick;
            return Cue.IMPACT;
        }
        if (tick >= 24 && !airborne) return Cue.CANCEL;
        return Cue.WAIT;
    }
}

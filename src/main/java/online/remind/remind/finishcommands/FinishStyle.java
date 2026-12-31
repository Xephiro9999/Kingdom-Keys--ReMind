package online.remind.remind.finishcommands;

import online.kingdomkeys.kingdomkeys.lib.SoAState;

/** PATH follows the current starting choice. Explicit styles survive path changes. */
public enum FinishStyle {
    PATH("Path", -1), TERRA("Terra", 0), VENTUS("Ventus", 1), AQUA("Aqua", 2);

    public final String label;
    public final int track;

    FinishStyle(String label, int track) {
        this.label = label;
        this.track = track;
    }

    public FinishStyle resolve(SoAState path) {
        if (this != PATH) return this;
        if (path == SoAState.WARRIOR) return VENTUS;
        if (path == SoAState.MYSTIC) return AQUA;
        return TERRA;
    }

    public static FinishStyle read(String name) {
        for (FinishStyle style : values()) if (style.name().equals(name)) return style;
        return PATH;
    }
}

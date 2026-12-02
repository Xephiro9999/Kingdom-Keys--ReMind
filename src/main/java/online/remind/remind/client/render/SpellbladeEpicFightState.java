
package online.remind.remind.client.render;

import net.neoforged.fml.ModList;

import java.lang.reflect.Method;

public final class SpellbladeEpicFightState {

    private SpellbladeEpicFightState() {}

    private static Method getInstance;
    private static Method isEpicFightMode;
    private static boolean initialized = false;

    public static boolean isBattleMode() {
        if (!ModList.get().isLoaded("epicfight")) {
            return false;
        }

        try {
            if (!initialized) {
                initialized = true;

                Class<?> engineClass = Class.forName(
                        "yesman.epicfight.client.ClientEngine"
                );

                getInstance = engineClass.getMethod("getInstance");
                isEpicFightMode = engineClass.getMethod(
                        "isEpicFightMode"
                );
            }

            if (getInstance == null || isEpicFightMode == null) {
                return false;
            }

            Object engine = getInstance.invoke(null);
            return Boolean.TRUE.equals(
                    isEpicFightMode.invoke(engine)
            );

        } catch (ReflectiveOperationException | LinkageError e) {
            return false;
        }
    }
}

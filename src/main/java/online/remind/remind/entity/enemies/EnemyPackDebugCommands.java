package online.remind.remind.entity.enemies;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** Operator-only preview command: animations only, with no damage or effects. */
@EventBusSubscriber(modid = "kkremind")
public final class EnemyPackDebugCommands {
    private EnemyPackDebugCommands() {}

    @SubscribeEvent
    public static void commands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("rm_enemy_anim")
                .requires(source -> source.hasPermission(2))
                .then(Commands.argument("target", EntityArgument.entity())
                        .then(Commands.argument("animation", StringArgumentType.word())
                                .executes(context -> {
                                    var target = EntityArgument.getEntity(context, "target");
                                    String animation = StringArgumentType.getString(context, "animation");
                                    if (!(target instanceof PackEnemyEntity enemy)
                                            || !enemy.previewAction(animation)) {
                                        context.getSource().sendFailure(Component.literal(
                                                "Select a living Re:Mind pack enemy and a valid action or hurt clip."));
                                        return 0;
                                    }
                                    context.getSource().sendSuccess(() -> Component.literal(
                                            "Playing " + animation + " (visual preview only)"), false);
                                    return 1;
                                }))));
    }
}

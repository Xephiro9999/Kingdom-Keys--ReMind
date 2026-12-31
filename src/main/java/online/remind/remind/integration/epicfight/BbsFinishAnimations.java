package online.remind.remind.integration.epicfight;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import yesman.epicfight.api.animation.AnimationManager;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.JointTransform;
import yesman.epicfight.api.animation.Keyframe;
import yesman.epicfight.api.animation.TransformSheet;
import yesman.epicfight.api.animation.property.AnimationEvent;
import yesman.epicfight.api.animation.property.AnimationProperty.ActionAnimationProperty;
import yesman.epicfight.api.animation.property.AnimationProperty.StaticAnimationProperty;
import yesman.epicfight.api.animation.types.ActionAnimation;
import yesman.epicfight.gameasset.Armatures;
import yesman.epicfight.model.armature.types.ToolHolderArmature;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/** The finish handlers own all movement, damage and effects. */
public final class BbsFinishAnimations {
    private BbsFinishAnimations() {}

    static AnimationAccessor<ActionAnimation> terra, landing, ventus, aqua;
    static AnimationAccessor<ActionAnimation> heat0, heat1, heat2, gold0, gold1, gold2;

    public static void register(AnimationManager.AnimationBuilder builder) {
        heat0 = builder.nextAccessor("biped/finish/heat0_bbs", BbsFinishAnimations::pose);
        heat1 = builder.nextAccessor("biped/finish/heat1_bbs", BbsFinishAnimations::pose);
        heat2 = builder.nextAccessor("biped/finish/heat2_bbs", BbsFinishAnimations::pose);
        gold0 = builder.nextAccessor("biped/finish/gold0_bbs", BbsFinishAnimations::pose);
        gold1 = builder.nextAccessor("biped/finish/gold1_bbs", BbsFinishAnimations::pose);
        gold2 = builder.nextAccessor("biped/finish/gold2_bbs", BbsFinishAnimations::pose);
        terra = builder.nextAccessor("biped/finish/terra_320", BbsFinishAnimations::pose);
        landing = builder.nextAccessor("biped/finish/terra_land_320", BbsFinishAnimations::pose);
        ventus = builder.nextAccessor("biped/finish/ventus_320", BbsFinishAnimations::pose);
        aqua = builder.nextAccessor("biped/finish/aqua_320", BbsFinishAnimations::pose);
    }

    private static final AnimationEvent.E0 GRIP = (patch, animation, args) -> {
        if (patch.getArmature() instanceof ToolHolderArmature holder) {
            var joint = holder.rightToolJoint();
            if (joint != null && patch.getParentJointOfHand(InteractionHand.MAIN_HAND) != joint)
                patch.setParentJointOfHand(InteractionHand.MAIN_HAND, joint);
        }
    };

    private static ActionAnimation pose(AnimationAccessor<ActionAnimation> accessor) {
        var motion = new ActionAnimation(0F, accessor, Armatures.BIPED);
        motion.addProperty(ActionAnimationProperty.COORD, new TransformSheet(new Keyframe[]{
                new Keyframe(0F, JointTransform.empty()), new Keyframe(4F, JointTransform.empty())}));
        motion.addProperty(ActionAnimationProperty.STOP_MOVEMENT, false);
        motion.addProperty(ActionAnimationProperty.MOVE_VERTICAL, false);
        motion.addEvents(StaticAnimationProperty.ON_BEGIN_EVENTS,
                AnimationEvent.SimpleEvent.create(GRIP, AnimationEvent.Side.CLIENT));
        motion.addEvents(StaticAnimationProperty.TICK_EVENTS,
                AnimationEvent.SimpleEvent.create(GRIP, AnimationEvent.Side.CLIENT));
        return motion;
    }

    static void play(ServerPlayer player, AnimationAccessor<ActionAnimation> motion) {
        if (player == null || motion == null) return;
        var patch = EpicFightCapabilities.getEntityPatch(player, ServerPlayerPatch.class);
        if (patch != null && patch.isEpicFightMode()) patch.playAnimationSynchronized(motion, 0F);
    }
}

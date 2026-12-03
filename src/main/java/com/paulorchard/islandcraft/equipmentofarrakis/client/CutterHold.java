package com.paulorchard.islandcraft.equipmentofarrakis.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.paulorchard.islandcraft.equipmentofarrakis.EquipmentOfArrakis;
import com.paulorchard.islandcraft.equipmentofarrakis.client.worm.WormAttack;
import com.paulorchard.islandcraft.equipmentofarrakis.core.CutterTuning;
import com.paulorchard.islandcraft.equipmentofarrakis.item.EquipmentItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * How the Cutter Ray is held, on the game's own terms: the vanilla charged-crossbow arm pose in every view (the item's
 * client extension), and in first person the charged crossbow's hand transform, from the tuning file. Needs no other
 * mod. Also the left click, which does nothing, and the log of the pose starting and stopping.
 */
final class CutterHold {
    /** The pose is on the local player: what Punchy is asked to step aside for. */
    private static volatile boolean posing;
    private static boolean hookLogged;

    private CutterHold() {}

    static boolean posing() {
        return posing;
    }

    /** The Player Animation Library pose is the pose: the game's crossbow pose stays out of it. */
    static boolean palPose() {
        return OtherMods.palPresent() && CutterTuningLoader.get().palPose();
    }

    static boolean holds(Player player) {
        return player.getMainHandItem().is(EquipmentItems.CUTTER_RAY.get());
    }

    /** Why the gear (and so the pose and the beam) is off for this player, or null. */
    static String goneReason(Player player) {
        if (!player.isAlive()) return "dead";
        if (player.isRemoved()) return "removed";
        if (player.isSpectator()) return "spectator";
        if (WormAttack.gearHidden(player)) return "gear hidden (worm death view)";
        // Movement of Arrakis draws its own arms for a climb or a vault; the pose's arms would be a second pair.
        if (OtherMods.movementClimbing(player)) return "climbing (Movement of Arrakis)";
        return null;
    }

    static void register(IEventBus modBus, IEventBus gameBus) {
        modBus.addListener((RegisterClientExtensionsEvent event) ->
                event.registerItem(new Extensions(), EquipmentItems.CUTTER_RAY.get()));
        gameBus.addListener(CutterHold::onClick);
        gameBus.addListener(CutterHold::tick);
        gameBus.addListener((ClientPlayerNetworkEvent.Clone event) -> stop("respawn: the old player is gone"));
        gameBus.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> stop("logout"));
    }

    private static void stop(String reason) {
        if (!posing) return;
        posing = false;
        EquipmentOfArrakis.LOGGER.info("CutterRay pose stopped ({})", reason);
    }

    private static void tick(PlayerTickEvent.Pre event) {
        if (!(event.getEntity() instanceof LocalPlayer player)) return;
        String gone = goneReason(player);
        boolean want = gone == null && holds(player);
        if (want == posing) return;
        posing = want;
        if (want) {
            EquipmentOfArrakis.LOGGER.info("CutterRay pose started (held in the main hand)");
        } else {
            EquipmentOfArrakis.LOGGER.info("CutterRay pose stopped ({})", gone != null ? gone : "put away");
        }
    }

    /**
     * A left click with the Cutter Ray does nothing: no swing, no mining, no attack. The server refuses them too. The
     * right click is the ray itself, and swings nothing.
     */
    private static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!event.isAttack() || minecraft.player == null || !holds(minecraft.player)) return;
        event.setCanceled(true);
        event.setSwingHand(false);
        if (minecraft.gameMode != null) minecraft.gameMode.stopDestroyBlock();
    }

    private static final class Extensions implements IClientItemExtensions {
        /** Asked by the player renderer before its own crossbow check, for every player, in every view. */
        @Override
        public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
            if (entity instanceof LocalPlayer && !hookLogged) {
                hookLogged = true;
                EquipmentOfArrakis.LOGGER.info("CutterRay arm-pose hook asked for the local player ({})", hand);
            }
            if (palPose() || hand != InteractionHand.MAIN_HAND || !(entity instanceof Player player)
                    || goneReason(player) != null) {
                return null;
            }
            return HumanoidModel.ArmPose.CROSSBOW_HOLD;
        }

        /**
         * First person: what the game does for a charged crossbow in the main hand, which is the arm offset
         * (0.56, -0.52, -0.72) lowered by the raise, then (-0.641864, 0, 0) and 10 degrees about y. The numbers are the
         * tuning file's, mirrored for a left hand. The swing is not applied: the ray never swings.
         */
        @Override
        public boolean applyForgeHandTransform(PoseStack pose, LocalPlayer player, HumanoidArm arm, ItemStack stack,
                float partialTick, float inverseArmHeight, float swing) {
            if (palPose() || arm != player.getMainArm() || !holds(player) || goneReason(player) != null) return false;
            CutterTuning tuning = CutterTuningLoader.get();
            int side = arm == HumanoidArm.RIGHT ? 1 : -1;
            double[] t = tuning.handTranslation();
            double[] r = tuning.handRotation();
            double[] s = tuning.handScale();
            pose.translate(side * t[0], t[1] + inverseArmHeight * -0.6F, t[2]);
            pose.mulPose(Axis.XP.rotationDegrees((float) r[0]));
            pose.mulPose(Axis.YP.rotationDegrees((float) (side * r[1])));
            pose.mulPose(Axis.ZP.rotationDegrees((float) (side * r[2])));
            pose.scale((float) s[0], (float) s[1], (float) s[2]);
            return true;
        }
    }
}

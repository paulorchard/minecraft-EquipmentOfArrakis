package com.paulorchard.islandcraft.equipmentofarrakis.client.arm;

import com.mojang.blaze3d.vertex.PoseStack;
import com.paulorchard.islandcraft.equipmentofarrakis.client.item.ItemShimmer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RenderArmEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;

/**
 * The routes through NeoForge's two first-person events. Both listen last, so that a mod which cancels
 * either one to draw its own hands is left alone.
 */
final class VanillaRoutes {
    private VanillaRoutes() {}

    static void register(IEventBus gameBus) {
        gameBus.addListener(EventPriority.LOWEST, VanillaRoutes::arm);
        gameBus.addListener(EventPriority.LOWEST, VanillaRoutes::hand);
    }

    /** Fired only where vanilla draws a bare arm: an empty main hand, and the arms holding a map. */
    private static void arm(RenderArmEvent event) {
        ArmShimmer.Method method = ArmShimmer.method();
        if (method != ArmShimmer.Method.OVERLAY && method != ArmShimmer.Method.TINT) return;
        if (!(event.getPlayer() instanceof LocalPlayer player)) return;
        AbstractClientPlayer avatar = player;
        PlayerModel model = Minecraft.getInstance().getEntityRenderDispatcher().getPlayerRenderer(avatar).getModel();
        boolean right = event.getArm() == HumanoidArm.RIGHT;
        ModelPart part = right ? model.rightArm : model.leftArm;
        PoseStack pose = event.getPoseStack();

        // As AvatarRenderer.renderHand poses the arm. The part is read when it is drawn, not now.
        part.resetPose();
        part.visible = true;
        model.rightSleeve.visible = player.isModelPartShown(PlayerModelPart.RIGHT_SLEEVE);
        model.leftSleeve.visible = player.isModelPartShown(PlayerModelPart.LEFT_SLEEVE);
        part.zRot = right ? 0.1F : -0.1F;

        if (method == ArmShimmer.Method.OVERLAY) {
            event.getSubmitNodeCollector().order(1).submitModelPart(part, pose,
                    RenderTypes.entityTranslucentEmissive(ArmShimmer.WHITE), LightCoordsUtil.FULL_BRIGHT,
                    OverlayTexture.NO_OVERLAY, null, ArmShimmer.overlayColour(), null);
        } else {
            event.setCanceled(true);
            event.getSubmitNodeCollector().submitModelPart(part, pose,
                    RenderTypes.entityTranslucent(player.getSkin().body().texturePath()),
                    LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, null, ArmShimmer.multiplyColour(), null);
        }
        ArmShimmer.drewArm(method.id, event.getArm());
    }

    /**
     * Fired for each hand vanilla is about to draw, whatever it holds. Cancels it and draws the same thing
     * through a collector that adds the tint. Also the item method `tint` outside PAL.
     */
    private static void hand(RenderHandEvent event) {
        boolean arm = ArmShimmer.method() == ArmShimmer.Method.HAND;
        boolean item = ItemShimmer.tints(event.getItemStack());
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || !arm && !item) return;
        event.setCanceled(true);
        InteractionHand hand = event.getHand();
        Minecraft.getInstance().gameRenderer.itemInHandRenderer.renderArmWithItem(player, event.getPartialTick(),
                event.getInterpolatedPitch(), hand, event.getSwingProgress(), event.getItemStack(),
                event.getEquipProgress(), event.getPoseStack(),
                TintingCollector.overVanilla(event.getSubmitNodeCollector(), hand, arm, item),
                event.getPackedLight());
    }
}

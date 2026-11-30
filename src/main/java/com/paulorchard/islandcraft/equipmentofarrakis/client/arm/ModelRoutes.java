package com.paulorchard.islandcraft.equipmentofarrakis.client.arm;

import com.mojang.blaze3d.vertex.PoseStack;
import com.paulorchard.islandcraft.equipmentofarrakis.client.ClientConfig;
import com.paulorchard.islandcraft.equipmentofarrakis.client.item.ItemShimmer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.PlayerItemInHandLayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerModelType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.FrameGraphSetupEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;

/**
 * The routes for PAL's first-person view, which draws the player model through the ordinary entity renderer.
 * Both act only on a render state PAL has marked as its first-person pass.
 */
final class ModelRoutes {
    private ModelRoutes() {}

    static void register(IEventBus modBus, IEventBus gameBus) {
        modBus.addListener((EntityRenderersEvent.AddLayers event) -> {
            for (PlayerModelType type : event.getSkins()) {
                AvatarRenderer<AbstractClientPlayer> renderer = event.getPlayerRenderer(type);
                if (renderer != null) renderer.addLayer(new ShimmerLayer(renderer));
            }
        });
        gameBus.addListener((FrameGraphSetupEvent event) -> {
            if (ArmShimmer.method() == ArmShimmer.Method.OUTLINE) event.enableOutlineProcessing();
        });
        gameBus.addListener(ModelRoutes::outline);
    }

    private static void outline(RenderPlayerEvent.Pre<?> event) {
        if (ArmShimmer.method() != ArmShimmer.Method.OUTLINE || !isFirstPersonArms(event.getRenderState())) return;
        event.getRenderState().outlineColor = ARGB.opaque(ClientConfig.armColour());
        ArmShimmer.drew(ArmShimmer.Method.OUTLINE.id, InteractionHand.MAIN_HAND);
    }

    private static boolean isFirstPersonArms(Object state) {
        return OtherMods.palFirstPersonPass(state) && !OtherMods.irisShadowPass();
    }

    /**
     * PAL lets only item-in-hand and armour layers run in its first-person pass, and tests that by class. This
     * layer is therefore a subclass of the item-in-hand layer. It draws nothing anywhere else.
     */
    private static final class ShimmerLayer extends PlayerItemInHandLayer<AvatarRenderState, PlayerModel> {
        ShimmerLayer(RenderLayerParent<AvatarRenderState, PlayerModel> renderer) {
            super(renderer);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector collector, int lightCoords, AvatarRenderState state,
                float yRot, float xRot) {
            boolean arm = ArmShimmer.method() == ArmShimmer.Method.LAYER;
            boolean item = ItemShimmer.method() == ItemShimmer.Method.TINT;
            if (!arm && !item || !isFirstPersonArms(state) || Minecraft.getInstance().player == null) return;
            if (arm) {
                // The whole model again: PAL hides all but the arms it wants shown, for this pass.
                PlayerModel model = getParentModel();
                collector.order(1).submitModel(model, state, poseStack,
                        RenderTypes.entityTranslucentEmissive(ArmShimmer.WHITE), LightCoordsUtil.FULL_BRIGHT,
                        OverlayTexture.NO_OVERLAY, ArmShimmer.overlayColour(), null, 0, null);
                if (model.rightArm.visible) ArmShimmer.drewArm(ArmShimmer.Method.LAYER.id, HumanoidArm.RIGHT);
                if (model.leftArm.visible) ArmShimmer.drewArm(ArmShimmer.Method.LAYER.id, HumanoidArm.LEFT);
            }
            if (item) {
                // The ordinary item layer has drawn the item; this adds only a tinted copy, with its placing.
                for (HumanoidArm side : HumanoidArm.values()) {
                    boolean right = side == HumanoidArm.RIGHT;
                    if (!ItemShimmer.tints(right ? state.rightHandItemStack : state.leftHandItemStack)) continue;
                    InteractionHand hand = side == state.mainArm ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
                    submitArmWithItem(state, right ? state.rightHandItemState : state.leftHandItemState,
                            right ? state.rightHandItemStack : state.leftHandItemStack, side, poseStack,
                            TintingCollector.itemCopyOnly(collector, hand), lightCoords);
                }
            }
        }
    }
}

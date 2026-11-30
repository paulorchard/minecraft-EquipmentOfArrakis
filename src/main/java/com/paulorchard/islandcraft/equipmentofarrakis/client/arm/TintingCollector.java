package com.paulorchard.islandcraft.equipmentofarrakis.client.arm;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.paulorchard.islandcraft.equipmentofarrakis.client.item.ItemShimmer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Passes submissions on, adding a tinted layer over arm parts and tinting item quads, or both. Anything
 * submitted through {@link #order} goes straight to the real collector, so our own layers are not tinted twice.
 *
 * <p>Custom geometry (a map's sheet and picture) and block models are passed on untinted.
 */
final class TintingCollector implements SubmitNodeCollector {
    private final SubmitNodeCollector out;
    private final InteractionHand hand;
    private final boolean tintArm;
    private final boolean tintItem;
    /** False when something else already draws the original: only the tinted copy is wanted. */
    private final boolean original;
    private final String itemRoute;

    private TintingCollector(SubmitNodeCollector out, InteractionHand hand, boolean tintArm, boolean tintItem,
            boolean original, String itemRoute) {
        this.out = out;
        this.hand = hand;
        this.tintArm = tintArm;
        this.tintItem = tintItem;
        this.original = original;
        this.itemRoute = itemRoute;
    }

    static TintingCollector overVanilla(SubmitNodeCollector out, InteractionHand hand, boolean arm, boolean item) {
        return new TintingCollector(out, hand, arm, item, true, "item-hand");
    }

    static TintingCollector itemCopyOnly(SubmitNodeCollector out, InteractionHand hand) {
        return new TintingCollector(out, hand, false, true, false, "item-layer");
    }

    private static boolean isPlayerArm(ModelPart part) {
        AbstractClientPlayer player = Minecraft.getInstance().player;
        if (player == null) return false;
        PlayerModel model = Minecraft.getInstance().getEntityRenderDispatcher().getPlayerRenderer(player).getModel();
        return part == model.rightArm || part == model.leftArm;
    }

    @Override
    public void submitModelPart(ModelPart modelPart, PoseStack poseStack, RenderType renderType, int lightCoords,
            int overlayCoords, @Nullable TextureAtlasSprite sprite, boolean sheeted, boolean hasFoil, int tintedColor,
            ModelFeatureRenderer.@Nullable CrumblingOverlay crumblingOverlay, int outlineColor) {
        if (original) {
            out.submitModelPart(modelPart, poseStack, renderType, lightCoords, overlayCoords, sprite, sheeted, hasFoil,
                    tintedColor, crumblingOverlay, outlineColor);
        }
        if (tintArm && isPlayerArm(modelPart)) {
            out.order(1).submitModelPart(modelPart, poseStack, RenderTypes.entityTranslucentEmissive(ArmShimmer.WHITE),
                    LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, null, ArmShimmer.overlayColour(), null);
            ArmShimmer.drew(ArmShimmer.Method.HAND.id, hand);
        }
    }

    @Override
    public void submitItem(PoseStack poseStack, ItemDisplayContext displayContext, int lightCoords, int overlayCoords,
            int outlineColor, int[] tintLayers, List<BakedQuad> quads, ItemStackRenderState.FoilType foilType) {
        if (!tintItem || quads.isEmpty()) {
            if (original) {
                out.submitItem(poseStack, displayContext, lightCoords, overlayCoords, outlineColor, tintLayers, quads,
                        foilType);
            }
            return;
        }
        // Over vanilla's hand the item is replaced, not covered: its sheets are fixed buffers, drawn after
        // anything of ours in that pass, so a layer over it would be painted out. In PAL's pass the item is
        // already drawn by then and a layer works.
        Map<Identifier, List<BakedQuad>> byAtlas = new LinkedHashMap<>();
        for (BakedQuad quad : quads) {
            byAtlas.computeIfAbsent(quad.materialInfo().sprite().atlasLocation(), atlas -> new ArrayList<>()).add(quad);
        }
        int colour = original ? ItemShimmer.tintMultiply() : ItemShimmer.tintOverlay();
        byAtlas.forEach((atlas, list) -> (original ? out : out.order(1)).submitCustomGeometry(poseStack,
                original ? RenderTypes.entityCutout(atlas) : RenderTypes.entityTranslucentEmissive(atlas),
                (pose, buffer) -> {
                    QuadInstance instance = new QuadInstance();
                    instance.setColor(colour);
                    instance.setLightCoords(LightCoordsUtil.FULL_BRIGHT);
                    instance.setOverlayCoords(OverlayTexture.NO_OVERLAY);
                    for (BakedQuad quad : list) buffer.putBakedQuad(pose, quad, instance);
                }));
        ItemShimmer.drewTint(itemRoute, hand);
    }

    /** Items with a model of their own (a shield, a trident): their colour is multiplied. */
    @Override
    public <S> void submitModel(Model<? super S> model, S state, PoseStack poseStack, RenderType renderType,
            int lightCoords, int overlayCoords, int tintedColor, @Nullable TextureAtlasSprite sprite, int outlineColor,
            ModelFeatureRenderer.@Nullable CrumblingOverlay crumblingOverlay) {
        if (tintItem) {
            OrderedSubmitNodeCollector target = original ? out : out.order(1);
            target.submitModel(model, state, poseStack, renderType, LightCoordsUtil.FULL_BRIGHT, overlayCoords,
                    ItemShimmer.tintMultiply(), sprite, outlineColor, crumblingOverlay);
            ItemShimmer.drewTint(itemRoute, hand);
        } else if (original) {
            out.submitModel(model, state, poseStack, renderType, lightCoords, overlayCoords, tintedColor, sprite,
                    outlineColor, crumblingOverlay);
        }
    }

    @Override
    public OrderedSubmitNodeCollector order(int order) {
        return out.order(order);
    }

    @Override
    public void submitCustomGeometry(PoseStack poseStack, RenderType renderType, CustomGeometryRenderer renderer) {
        if (original) out.submitCustomGeometry(poseStack, renderType, renderer);
    }

    @Override
    public void submitBlockModel(PoseStack poseStack, RenderType renderType, List<BlockStateModelPart> parts,
            int[] tintLayers, int lightCoords, int overlayCoords, int outlineColor) {
        if (original) {
            out.submitBlockModel(poseStack, renderType, parts, tintLayers, lightCoords, overlayCoords, outlineColor);
        }
    }

    @Override
    public void submitMultiLayerBlockModel(PoseStack poseStack, List<BlockStateModelPart> modelParts, boolean translucent,
            int[] tintLayers, int lightCoords, int overlayCoords, int outlineColor) {
        if (original) {
            out.submitMultiLayerBlockModel(poseStack, modelParts, translucent, tintLayers, lightCoords, overlayCoords,
                    outlineColor);
        }
    }

    @Override
    public void submitShadow(PoseStack poseStack, float radius, List<EntityRenderState.ShadowPiece> pieces) {
        if (original) out.submitShadow(poseStack, radius, pieces);
    }

    @Override
    public void submitNameTag(PoseStack poseStack, @Nullable Vec3 attachment, int offset, Component name,
            boolean seeThrough, int lightCoords, double distanceToCameraSq, CameraRenderState camera) {
        if (original) {
            out.submitNameTag(poseStack, attachment, offset, name, seeThrough, lightCoords, distanceToCameraSq, camera);
        }
    }

    @Override
    public void submitText(PoseStack poseStack, float x, float y, FormattedCharSequence string, boolean dropShadow,
            Font.DisplayMode displayMode, int lightCoords, int color, int backgroundColor, int outlineColor) {
        if (original) {
            out.submitText(poseStack, x, y, string, dropShadow, displayMode, lightCoords, color, backgroundColor,
                    outlineColor);
        }
    }

    @Override
    public void submitFlame(PoseStack poseStack, EntityRenderState renderState, Quaternionf rotation) {
        if (original) out.submitFlame(poseStack, renderState, rotation);
    }

    @Override
    public void submitLeash(PoseStack poseStack, EntityRenderState.LeashState leashState) {
        if (original) out.submitLeash(poseStack, leashState);
    }

    @Override
    public void submitMovingBlock(PoseStack poseStack, MovingBlockRenderState movingBlockRenderState) {
        if (original) out.submitMovingBlock(poseStack, movingBlockRenderState);
    }

    @Override
    public void submitBreakingBlockModel(PoseStack poseStack, BlockStateModel model, long seed, int progress) {
        if (original) out.submitBreakingBlockModel(poseStack, model, seed, progress);
    }

    @Override
    public void submitParticleGroup(ParticleGroupRenderer particleGroupRenderer) {
        if (original) out.submitParticleGroup(particleGroupRenderer);
    }
}

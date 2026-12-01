package com.paulorchard.islandcraft.equipmentofarrakis.client.body;

import com.mojang.blaze3d.vertex.PoseStack;
import com.paulorchard.islandcraft.equipmentofarrakis.client.shimmer.HeldItemGuard;
import com.paulorchard.islandcraft.equipmentofarrakis.client.shimmer.ShieldShimmer;
import com.paulorchard.islandcraft.equipmentofarrakis.client.shimmer.ShimmerDraw;
import com.paulorchard.islandcraft.equipmentofarrakis.client.shimmer.ShimmerTypes;
import net.minecraft.client.gui.Font;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.animal.bee.BeeStingerModel;
import net.minecraft.client.model.animal.parrot.ParrotModel;
import net.minecraft.client.model.effects.SpinAttackEffectModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.object.projectile.ArrowModel;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Quaternionf;
import org.jspecify.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Stands in for the collector while one player is submitted. Everything is passed on unchanged; each model drawn is
 * then drawn once more as shimmer, which covers skin, outer layers, armour, elytra, cape and worn heads, whichever
 * layer submits them. Held items are left to the item shimmer.
 */
final class BodyCollector implements SubmitNodeCollector {
    private final OrderedSubmitNodeCollector out;
    private final SubmitNodeCollector root;
    private final Matrix4fc toBody;
    private final ShieldShimmer.Frame frame;
    /** The body model of an invisible player, which gets nothing though it may be drawn as a ghost. */
    private final @Nullable Model<?> hidden;
    /** Set for an invisible player's arms drawn by another mod: a bare arm is a model part, and gets nothing. */
    private final boolean noParts;
    private final String route;
    /** A model is submitted again, in the same place, for trims, dyes and glint; one shimmer is enough. */
    private final Set<Drawn> seen;

    /** One model or part in one place. */
    private record Drawn(Object what, Matrix4f pose) {
        @Override
        public boolean equals(Object other) {
            return other instanceof Drawn drawn && drawn.what == what && drawn.pose.equals(pose);
        }

        @Override
        public int hashCode() {
            return System.identityHashCode(what);
        }
    }

    BodyCollector(SubmitNodeCollector out, Matrix4fc toBody, ShieldShimmer.Frame frame, @Nullable Model<?> hidden,
            boolean noParts, String route) {
        this(out, out, toBody, frame, hidden, noParts, route, new HashSet<>());
    }

    private BodyCollector(OrderedSubmitNodeCollector out, SubmitNodeCollector root, Matrix4fc toBody,
            ShieldShimmer.Frame frame, @Nullable Model<?> hidden, boolean noParts, String route, Set<Drawn> seen) {
        this.out = out;
        this.root = root;
        this.toBody = toBody;
        this.frame = frame;
        this.hidden = hidden;
        this.noParts = noParts;
        this.route = route;
        this.seen = seen;
    }

    @Override
    public OrderedSubmitNodeCollector order(int order) {
        return new BodyCollector(root.order(order), root, toBody, frame, hidden, noParts, route, seen);
    }

    /** Arrows and stingers stuck in the player, a parrot on a shoulder and the riptide swirl are not the body. */
    private boolean shimmers(Model<?> model) {
        return model != hidden && !HeldItemGuard.submitting() && !(model instanceof ParrotModel)
                && !(model instanceof ArrowModel) && !(model instanceof BeeStingerModel)
                && !(model instanceof SpinAttackEffectModel);
    }

    private boolean first(Object what, PoseStack poseStack) {
        return seen.add(new Drawn(what, new Matrix4f(poseStack.last().pose())));
    }

    @Override
    public <S> void submitModel(Model<? super S> model, S state, PoseStack poseStack, RenderType renderType,
            int lightCoords, int overlayCoords, int tintedColor, @Nullable TextureAtlasSprite sprite, int outlineColor,
            ModelFeatureRenderer.@Nullable CrumblingOverlay crumblingOverlay) {
        out.submitModel(model, state, poseStack, renderType, lightCoords, overlayCoords, tintedColor, sprite,
                outlineColor, crumblingOverlay);
        if (!shimmers(model) || !first(model, poseStack)) return;
        ShimmerDraw.model(out, poseStack, toBody,
                ShieldShimmer.passes(frame, ShieldShimmer.bodyStripe(), ShimmerTypes.over(renderType)), model, state);
        BodyShimmer.log(route, model.getClass().getSimpleName());
    }

    @Override
    public void submitModelPart(ModelPart modelPart, PoseStack poseStack, RenderType renderType, int lightCoords,
            int overlayCoords, @Nullable TextureAtlasSprite sprite, boolean sheeted, boolean hasFoil, int tintedColor,
            ModelFeatureRenderer.@Nullable CrumblingOverlay crumblingOverlay, int outlineColor) {
        out.submitModelPart(modelPart, poseStack, renderType, lightCoords, overlayCoords, sprite, sheeted, hasFoil,
                tintedColor, crumblingOverlay, outlineColor);
        if (noParts || HeldItemGuard.submitting() || !first(modelPart, poseStack)) return;
        ShimmerDraw.part(out, poseStack, toBody,
                ShieldShimmer.passes(frame, ShieldShimmer.bodyStripe(), ShimmerTypes.over(renderType)), modelPart);
        BodyShimmer.log(route, "model-part");
    }

    /** Of the items drawn with a player, only one worn on the head is part of the body. */
    @Override
    public void submitItem(PoseStack poseStack, ItemDisplayContext displayContext, int lightCoords, int overlayCoords,
            int outlineColor, int[] tintLayers, List<BakedQuad> quads, ItemStackRenderState.FoilType foilType) {
        out.submitItem(poseStack, displayContext, lightCoords, overlayCoords, outlineColor, tintLayers, quads, foilType);
        if (displayContext != ItemDisplayContext.HEAD) return;
        ShimmerDraw.quads(out, poseStack, toBody,
                ShieldShimmer.passes(frame, ShieldShimmer.bodyStripe(), ShimmerTypes.PLAIN), quads);
        BodyShimmer.log(route, "head-item");
    }

    @Override
    public void submitCustomGeometry(PoseStack poseStack, RenderType renderType,
            SubmitNodeCollector.CustomGeometryRenderer renderer) {
        out.submitCustomGeometry(poseStack, renderType, renderer);
    }

    @Override
    public void submitShadow(PoseStack poseStack, float radius, List<EntityRenderState.ShadowPiece> pieces) {
        out.submitShadow(poseStack, radius, pieces);
    }

    @Override
    public void submitNameTag(PoseStack poseStack, @Nullable Vec3 attachment, int offset, Component name,
            boolean seeThrough, int lightCoords, double distanceToCameraSq, CameraRenderState camera) {
        out.submitNameTag(poseStack, attachment, offset, name, seeThrough, lightCoords, distanceToCameraSq, camera);
    }

    @Override
    public void submitText(PoseStack poseStack, float x, float y, FormattedCharSequence string, boolean dropShadow,
            Font.DisplayMode displayMode, int lightCoords, int color, int backgroundColor, int outlineColor) {
        out.submitText(poseStack, x, y, string, dropShadow, displayMode, lightCoords, color, backgroundColor,
                outlineColor);
    }

    @Override
    public void submitFlame(PoseStack poseStack, EntityRenderState renderState, Quaternionf rotation) {
        out.submitFlame(poseStack, renderState, rotation);
    }

    @Override
    public void submitLeash(PoseStack poseStack, EntityRenderState.LeashState leashState) {
        out.submitLeash(poseStack, leashState);
    }

    @Override
    public void submitMovingBlock(PoseStack poseStack, MovingBlockRenderState movingBlockRenderState) {
        out.submitMovingBlock(poseStack, movingBlockRenderState);
    }

    @Override
    public void submitBlockModel(PoseStack poseStack, RenderType renderType, List<BlockStateModelPart> parts,
            int[] tintLayers, int lightCoords, int overlayCoords, int outlineColor) {
        out.submitBlockModel(poseStack, renderType, parts, tintLayers, lightCoords, overlayCoords, outlineColor);
    }

    @Override
    public void submitMultiLayerBlockModel(PoseStack poseStack, List<BlockStateModelPart> modelParts, boolean translucent,
            int[] tintLayers, int lightCoords, int overlayCoords, int outlineColor) {
        out.submitMultiLayerBlockModel(poseStack, modelParts, translucent, tintLayers, lightCoords, overlayCoords,
                outlineColor);
    }

    @Override
    public void submitBreakingBlockModel(PoseStack poseStack, BlockStateModel model, long seed, int progress) {
        out.submitBreakingBlockModel(poseStack, model, seed, progress);
    }

    @Override
    public void submitParticleGroup(SubmitNodeCollector.ParticleGroupRenderer particleGroupRenderer) {
        out.submitParticleGroup(particleGroupRenderer);
    }
}

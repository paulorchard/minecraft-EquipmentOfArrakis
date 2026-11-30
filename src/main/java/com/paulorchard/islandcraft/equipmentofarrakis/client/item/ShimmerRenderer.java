package com.paulorchard.islandcraft.equipmentofarrakis.client.item;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.paulorchard.islandcraft.equipmentofarrakis.client.ClientConfig;
import com.paulorchard.islandcraft.equipmentofarrakis.client.arm.OtherMods;
import com.paulorchard.islandcraft.equipmentofarrakis.core.ShimmerLook;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

/**
 * The extra layer put into a held item's render state. Whatever submits that state submits this too, with the same
 * placing as the item's own layer. What to draw is decided here, each time, from the shield state.
 */
final class ShimmerRenderer implements SpecialModelRenderer<ShimmerRenderer.Part> {
    static final ShimmerRenderer INSTANCE = new ShimmerRenderer();

    /** One layer of the item as it was resolved: either quads or a special renderer. */
    record Part(String item, ItemDisplayContext context, boolean playerOwned, List<BakedQuad> quads, int[] tints,
            @Nullable SpecialModelRenderer<Object> special, @Nullable Object argument) {}

    private ShimmerRenderer() {}

    @Override
    public void submit(@Nullable Part part, PoseStack poseStack, SubmitNodeCollector collector, int lightCoords,
            int overlayCoords, boolean hasFoil, int outlineColor) {
        if (part == null || OtherMods.irisShadowPass()) return;
        ItemShimmer.Method method = ItemShimmer.method();
        ShimmerLook look = ItemShimmer.look();
        if (!look.visible()) return;
        if (method == ItemShimmer.Method.SHIMMER && !ShimmerTypes.stripeSafe()) return;
        if (method == ItemShimmer.Method.SHIMMER || method == ItemShimmer.Method.GLINT) {
            overlay(part, poseStack, collector, passes(method, look));
        } else if (method == ItemShimmer.Method.OUTLINE && !part.context().firstPerson()) {
            // Vanilla composes outlines with the world, before the first-person hand is drawn.
            outline(part, poseStack, collector, lightCoords, overlayCoords, ItemShimmer.outlineColour(look));
        } else {
            return;
        }
        ItemShimmer.log("drew", part.item(), part.context(), part.playerOwned());
    }

    private static List<ShimmerPass> passes(ItemShimmer.Method method, ShimmerLook look) {
        float phase = ShimmerLook.sweepPhase(Util.getMillis(), ClientConfig.sweepMillis());
        float spacing = ClientConfig.stripeSpacing();
        if (method == ItemShimmer.Method.GLINT) {
            // The glint format has no vertex colour: brightness is the texture's v.
            float v = (0.5F + 31 * Math.min(1, look.band() * 1.2F)) / 32;
            return List.of(new ShimmerPass(ShimmerTypes.GLINT, Float.NaN, phase, spacing, v, null));
        }
        int stripe = ARGB.color(Math.round(255 * look.band()), ClientConfig.flashColour());
        return List.of(
                new ShimmerPass(ShimmerTypes.STRIPE, 0.5F, phase, spacing, 0.5F, ItemShimmer.washColour(look)),
                new ShimmerPass(ShimmerTypes.STRIPE, Float.NaN, phase, spacing, 0.5F, stripe));
    }

    private static void overlay(Part part, PoseStack poseStack, SubmitNodeCollector collector, List<ShimmerPass> passes) {
        Matrix4f toItem = new Matrix4f(poseStack.last().pose()).invert();
        if (part.special() != null) {
            part.special().submit(part.argument(), poseStack, new ShimmerCollector(collector, toItem, passes),
                    LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, false, 0);
            return;
        }
        for (ShimmerPass pass : passes) {
            collector.submitCustomGeometry(poseStack, pass.type(), (pose, buffer) -> {
                // The same call that puts the item's quads down, so the positions come out the same.
                var consumer = pass.into(buffer, toItem);
                QuadInstance instance = new QuadInstance();
                for (BakedQuad quad : part.quads()) consumer.putBakedQuad(pose, quad, instance);
            });
        }
    }

    /** Draws the item once more, as itself, with an outline colour. */
    private static void outline(Part part, PoseStack poseStack, SubmitNodeCollector collector, int lightCoords,
            int overlayCoords, int colour) {
        if (part.special() != null) {
            part.special().submit(part.argument(), poseStack, collector, lightCoords, overlayCoords, false, colour);
        } else {
            collector.submitItem(poseStack, part.context(), lightCoords, overlayCoords, colour, part.tints(),
                    part.quads(), ItemStackRenderState.FoilType.NONE);
        }
    }

    // Nothing of ours is measured: the item's own layers give its size.
    @Override
    public void getExtents(Consumer<Vector3fc> output) {}

    @Override
    public @Nullable Part extractArgument(ItemStack stack) {
        return null;
    }
}

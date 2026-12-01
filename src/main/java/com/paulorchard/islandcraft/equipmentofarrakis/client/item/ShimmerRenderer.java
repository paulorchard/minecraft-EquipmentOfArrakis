package com.paulorchard.islandcraft.equipmentofarrakis.client.item;

import com.mojang.blaze3d.vertex.PoseStack;
import com.paulorchard.islandcraft.equipmentofarrakis.client.OtherMods;
import com.paulorchard.islandcraft.equipmentofarrakis.client.shimmer.ShieldShimmer;
import com.paulorchard.islandcraft.equipmentofarrakis.client.shimmer.ShimmerDraw;
import com.paulorchard.islandcraft.equipmentofarrakis.client.shimmer.ShimmerPass;
import com.paulorchard.islandcraft.equipmentofarrakis.client.shimmer.ShimmerTypes;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * The extra layer put into a held item's render state. Whatever submits that state submits this too, with the same
 * placing as the item's own layer. What to draw is decided here, each time, from the holder's shield.
 */
final class ShimmerRenderer implements SpecialModelRenderer<ShimmerRenderer.Part> {
    static final ShimmerRenderer INSTANCE = new ShimmerRenderer();

    /** One layer of the item as it was resolved: either quads or a special renderer. */
    record Part(String item, ItemDisplayContext context, UUID holder, boolean named, List<BakedQuad> quads,
            @Nullable SpecialModelRenderer<Object> special, @Nullable Object argument) {}

    private ShimmerRenderer() {}

    @Override
    public void submit(@Nullable Part part, PoseStack poseStack, SubmitNodeCollector collector, int lightCoords,
            int overlayCoords, boolean hasFoil, int outlineColor) {
        if (part == null || OtherMods.irisShadowPass()) return;
        ShieldShimmer.Frame frame = ShieldShimmer.frame(part.holder());
        if (frame == null) return;
        List<ShimmerPass> passes = ShieldShimmer.passes(frame, ShieldShimmer.itemStripe(), ShimmerTypes.PLAIN);
        // The stripe is laid out in the item's own space, so it stays put on the item as the hand moves.
        Matrix4f toItem = new Matrix4f(poseStack.last().pose()).invert();
        if (part.special() != null) {
            part.special().submit(part.argument(), poseStack, new ShimmerCollector(collector, toItem, passes),
                    LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, false, 0);
        } else {
            ShimmerDraw.quads(collector, poseStack, toItem, passes, part.quads());
        }
        ItemShimmer.log("drew", part.item(), part.context(), part.named());
    }

    // Nothing of ours is measured: the item's own layers give its size.
    @Override
    public void getExtents(Consumer<Vector3fc> output) {}

    @Override
    public @Nullable Part extractArgument(ItemStack stack) {
        return null;
    }
}

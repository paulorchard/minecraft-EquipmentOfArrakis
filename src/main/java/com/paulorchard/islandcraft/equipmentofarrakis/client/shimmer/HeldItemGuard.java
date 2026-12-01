package com.paulorchard.islandcraft.equipmentofarrakis.client.shimmer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

import java.util.function.Consumer;

/**
 * Wraps the special renderer of a held item (shield, trident and so on) so that, while it submits its models, the
 * body shimmer can tell they belong to the item. The item has its own shimmer; without this it would get two.
 */
public record HeldItemGuard(SpecialModelRenderer<Object> inner) implements SpecialModelRenderer<Object> {
    private static int depth;

    public static boolean submitting() {
        return depth > 0;
    }

    @Override
    public void submit(@Nullable Object argument, PoseStack poseStack, SubmitNodeCollector collector, int lightCoords,
            int overlayCoords, boolean hasFoil, int outlineColor) {
        depth++;
        try {
            inner.submit(argument, poseStack, collector, lightCoords, overlayCoords, hasFoil, outlineColor);
        } finally {
            depth--;
        }
    }

    @Override
    public void getExtents(Consumer<Vector3fc> output) {
        inner.getExtents(output);
    }

    @Override
    public @Nullable Object extractArgument(ItemStack stack) {
        return inner.extractArgument(stack);
    }
}

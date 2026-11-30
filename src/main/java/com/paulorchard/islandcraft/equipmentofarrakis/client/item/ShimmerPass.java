package com.paulorchard.islandcraft.equipmentofarrakis.client.item;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.joml.Matrix4fc;

/**
 * One drawing of the shimmer over an item.
 *
 * @param flatU  one texture coordinate for every vertex (an even wash), or NaN for the sweeping stripe
 * @param colour vertex colour, or null for a format that has none
 */
record ShimmerPass(RenderType type, float flatU, float phase, float spacing, float v, Integer colour) {
    VertexConsumer into(VertexConsumer buffer, Matrix4fc toItem) {
        return new ShimmerConsumer(buffer, toItem, this);
    }
}

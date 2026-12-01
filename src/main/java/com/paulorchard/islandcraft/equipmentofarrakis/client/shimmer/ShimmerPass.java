package com.paulorchard.islandcraft.equipmentofarrakis.client.shimmer;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.paulorchard.islandcraft.equipmentofarrakis.core.Sweep;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.joml.Matrix4fc;

/** One drawing of the shimmer over something: the even wash, or the stripe. */
public record ShimmerPass(RenderType type, Sweep sweep, int colour) {
    /** @param toLayout from the drawn position into the space the stripe is laid out in */
    public VertexConsumer into(VertexConsumer buffer, Matrix4fc toLayout) {
        return SodiumWriting.wrap(new ShimmerConsumer(buffer, toLayout, this));
    }
}

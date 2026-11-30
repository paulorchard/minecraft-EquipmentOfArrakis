package com.paulorchard.islandcraft.equipmentofarrakis.client.item;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.paulorchard.islandcraft.equipmentofarrakis.core.ShimmerLook;
import org.joml.Matrix4fc;
import org.joml.Vector3f;

/**
 * Takes vertices as the item's own drawing code produces them and writes them on with our texture coordinate and
 * colour. Positions are passed through untouched, so they match the item's exactly.
 *
 * @param toItem from the drawn position back into the item's own space, where the stripe is laid out
 */
record ShimmerConsumer(VertexConsumer out, Matrix4fc toItem, ShimmerPass pass) implements VertexConsumer {
    @Override
    public VertexConsumer addVertex(float x, float y, float z) {
        float u = pass.flatU();
        if (Float.isNaN(u)) {
            Vector3f item = toItem.transformPosition(x, y, z, new Vector3f());
            u = ShimmerLook.sweep(item.x, item.y, item.z, pass.phase(), pass.spacing());
        }
        out.addVertex(x, y, z).setUv(u, pass.v());
        if (pass.colour() != null) out.setColor((int) pass.colour());
        return this;
    }

    // Whatever else the item's drawing sets is not ours to pass on.
    @Override
    public void addVertex(float x, float y, float z, int color, float u, float v, int overlayCoords, int lightCoords,
            float nx, float ny, float nz) {
        addVertex(x, y, z);
    }

    @Override
    public VertexConsumer setColor(int r, int g, int b, int a) {
        return this;
    }

    @Override
    public VertexConsumer setColor(int color) {
        return this;
    }

    @Override
    public VertexConsumer setUv(float u, float v) {
        return this;
    }

    @Override
    public VertexConsumer setUv1(int u, int v) {
        return this;
    }

    @Override
    public VertexConsumer setUv2(int u, int v) {
        return this;
    }

    @Override
    public VertexConsumer setNormal(float x, float y, float z) {
        return this;
    }

    @Override
    public VertexConsumer setLineWidth(float width) {
        return this;
    }
}

package com.paulorchard.islandcraft.equipmentofarrakis.client.shimmer;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4fc;
import org.joml.Vector3f;

/**
 * Takes vertices as the original drawing code produces them and writes them on with our texture coordinate and
 * colour. Positions are passed through untouched, so they match the original's exactly.
 */
record ShimmerConsumer(VertexConsumer out, Matrix4fc toLayout, ShimmerPass pass) implements VertexConsumer {
    @Override
    public VertexConsumer addVertex(float x, float y, float z) {
        Vector3f at = toLayout.transformPosition(x, y, z, new Vector3f());
        out.addVertex(x, y, z).setUv(pass.sweep().u(at.x, at.y, at.z), 0.5F).setColor(pass.colour());
        return this;
    }

    // Whatever else the original drawing sets is not ours to pass on.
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

package com.paulorchard.islandcraft.equipmentofarrakis.client.shimmer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.util.LightCoordsUtil;
import org.joml.Matrix4fc;

import java.util.List;

/** Submits shimmer passes over a model, a model part or a list of quads, with the same placing as the original. */
public final class ShimmerDraw {
    private ShimmerDraw() {}

    public static <S> void model(OrderedSubmitNodeCollector out, PoseStack poseStack, Matrix4fc toLayout,
            List<ShimmerPass> passes, Model<? super S> model, S state) {
        for (ShimmerPass pass : passes) {
            out.submitCustomGeometry(poseStack, pass.type(), (pose, buffer) -> {
                PoseStack stack = new PoseStack();
                stack.last().set(pose);
                model.setupAnim(state);
                model.renderToBuffer(stack, pass.into(buffer, toLayout), LightCoordsUtil.FULL_BRIGHT,
                        OverlayTexture.NO_OVERLAY, -1);
            });
        }
    }

    /** The part is read when it is drawn, as the original is. */
    public static void part(OrderedSubmitNodeCollector out, PoseStack poseStack, Matrix4fc toLayout,
            List<ShimmerPass> passes, ModelPart part) {
        for (ShimmerPass pass : passes) {
            out.submitCustomGeometry(poseStack, pass.type(), (pose, buffer) -> {
                PoseStack stack = new PoseStack();
                stack.last().set(pose);
                part.render(stack, pass.into(buffer, toLayout), LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            });
        }
    }

    public static void quads(OrderedSubmitNodeCollector out, PoseStack poseStack, Matrix4fc toLayout,
            List<ShimmerPass> passes, List<BakedQuad> quads) {
        for (ShimmerPass pass : passes) {
            out.submitCustomGeometry(poseStack, pass.type(), (pose, buffer) -> {
                // The same call that puts an item's quads down, so the positions come out the same.
                VertexConsumer consumer = pass.into(buffer, toLayout);
                QuadInstance instance = new QuadInstance();
                for (BakedQuad quad : quads) consumer.putBakedQuad(pose, quad, instance);
            });
        }
    }
}

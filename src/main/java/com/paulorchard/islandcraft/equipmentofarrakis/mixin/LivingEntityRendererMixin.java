package com.paulorchard.islandcraft.equipmentofarrakis.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.paulorchard.islandcraft.equipmentofarrakis.client.body.BodyShimmer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Swaps the collector a living entity is submitted into, which no event can do. It is only ever a different one for a
 * player carrying a shield (see {@link BodyShimmer#wrap}).
 */
@Mixin(LivingEntityRenderer.class)
abstract class LivingEntityRendererMixin {
    @Shadow
    protected EntityModel<?> model;

    @ModifyVariable(
            method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
            at = @At("HEAD"), argsOnly = true)
    private SubmitNodeCollector arrakis$shimmer(SubmitNodeCollector collector, LivingEntityRenderState state,
            PoseStack poseStack, SubmitNodeCollector original, CameraRenderState camera) {
        return BodyShimmer.wrap(collector, state, poseStack, this.model);
    }
}

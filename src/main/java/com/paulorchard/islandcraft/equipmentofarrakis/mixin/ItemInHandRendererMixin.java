package com.paulorchard.islandcraft.equipmentofarrakis.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.paulorchard.islandcraft.equipmentofarrakis.client.body.FirstPersonArmour;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import org.spongepowered.asm.mixin.Mixin;

/** Marks the drawing of the hands where it is reached without {@code GameRenderer}, as a shader loader may do. */
@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandRendererMixin {
    @WrapMethod(method = "renderHandsWithItems")
    private void islandcraft$markHands(float partialTick, PoseStack poseStack, SubmitNodeCollector collector,
            LocalPlayer player, int light, Operation<Void> original) {
        FirstPersonArmour.enterHands();
        try {
            original.call(partialTick, poseStack, collector, player, light);
        } finally {
            FirstPersonArmour.leaveHands();
        }
    }
}

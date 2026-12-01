package com.paulorchard.islandcraft.equipmentofarrakis.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.paulorchard.islandcraft.equipmentofarrakis.client.body.FirstPersonArmour;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.joml.Matrix4fc;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Marks vanilla's first-person hand pass. The whole method is wrapped, so the mark is cleared even if another mod
 * cancels it or draws the hands itself from inside.
 */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @WrapMethod(method = "renderItemInHand")
    private void islandcraft$markHands(CameraRenderState camera, float partialTick, Matrix4fc modelView,
            Operation<Void> original) {
        FirstPersonArmour.enterHands();
        try {
            original.call(camera, partialTick, modelView);
        } finally {
            FirstPersonArmour.leaveHands();
        }
    }
}

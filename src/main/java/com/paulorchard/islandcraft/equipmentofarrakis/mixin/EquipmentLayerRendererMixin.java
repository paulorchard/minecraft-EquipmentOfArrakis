package com.paulorchard.islandcraft.equipmentofarrakis.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.paulorchard.islandcraft.equipmentofarrakis.client.body.FirstPersonArmour;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Vanilla's armour drawing, for armour drawn on the first-person arms. No event reports it. */
@Mixin(EquipmentLayerRenderer.class)
public abstract class EquipmentLayerRendererMixin {
    // The longest of the renderLayers overloads, which the others call.
    @ModifyVariable(
            method = "renderLayers(Lnet/minecraft/client/resources/model/EquipmentClientInfo$LayerType;"
                    + "Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/client/model/Model;Ljava/lang/Object;"
                    + "Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;"
                    + "Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;II)V",
            at = @At("HEAD"), argsOnly = true)
    private SubmitNodeCollector islandcraft$shimmerFirstPersonArmour(SubmitNodeCollector collector,
            @Local(argsOnly = true) ItemStack stack) {
        return FirstPersonArmour.wrap(collector, stack);
    }
}

package com.paulorchard.islandcraft.equipmentofarrakis.client.item;

import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.paulorchard.islandcraft.equipmentofarrakis.EquipmentOfArrakis;
import com.paulorchard.islandcraft.equipmentofarrakis.client.arm.OtherMods;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterRenderBuffersEvent;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;

/**
 * Two render types that draw over an item exactly where the item was drawn, as the enchantment glint does: the
 * depth test is EQUAL, so only the item's own pixels pass, transparent texels excluded.
 *
 * <p>Both are given fixed buffers. Vanilla's item sheets have fixed buffers too, which are flushed after anything in
 * the shared buffer; ours are registered after them, so they are drawn once the item is there to match.
 */
final class ShimmerTypes {
    /** Our own pipeline over vanilla's textured, vertex-coloured shader: alpha blended, so it shows on any item. */
    private static final RenderPipeline STRIPE_PIPELINE = RenderPipeline.builder(RenderPipelines.GUI_TEXTURED_SNIPPET)
            .withLocation(EquipmentOfArrakis.id("pipeline/shield_stripe"))
            .withCull(false)
            .withDepthStencilState(new DepthStencilState(CompareOp.EQUAL, false))
            .build();

    static final RenderType STRIPE = RenderType.create(EquipmentOfArrakis.MOD_ID + ":shield_stripe",
            RenderSetup.builder(STRIPE_PIPELINE)
                    .withTexture("Sampler0", EquipmentOfArrakis.id("textures/misc/shield_stripe.png"))
                    .createRenderSetup());

    /** Vanilla's own glint pipeline with our texture: additive, and a pipeline other renderers already know. */
    static final RenderType GLINT = RenderType.create(EquipmentOfArrakis.MOD_ID + ":shield_glint",
            RenderSetup.builder(RenderPipelines.GLINT)
                    .withTexture("Sampler0", EquipmentOfArrakis.id("textures/misc/shield_glint.png"))
                    .createRenderSetup());

    private static boolean knownToIris;

    private ShimmerTypes() {}

    /**
     * Under a shader pack Iris has to be told which of the pack's programs draws a pipeline it does not know. Its
     * public API, called by name so that there is no dependency.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    static void tellIris() {
        if (!ModList.get().isLoaded("iris")) return;
        try {
            Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            Class<?> program = Class.forName("net.irisshaders.iris.api.v0.IrisProgram");
            api.getMethod("assignPipeline", RenderPipeline.class, program).invoke(api.getMethod("getInstance").invoke(null),
                    STRIPE_PIPELINE, Enum.valueOf((Class) program, "TEXTURED"));
            knownToIris = true;
            EquipmentOfArrakis.LOGGER.info("ShieldFX item: shimmer pipeline given to Iris");
        } catch (ReflectiveOperationException | RuntimeException e) {
            EquipmentOfArrakis.LOGGER.warn("ShieldFX item: Iris did not take the shimmer pipeline; "
                    + "`shimmer` stays off while a shader pack is in use", e);
        }
    }

    /** Whether the {@code shimmer} method may draw: not under a shader pack that was never told of its pipeline. */
    static boolean stripeSafe() {
        return knownToIris || !OtherMods.irisShaderPack();
    }

    static void register(IEventBus modBus) {
        modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(ShimmerTypes::tellIris));
        modBus.addListener((RegisterRenderPipelinesEvent event) -> event.registerPipeline(STRIPE_PIPELINE));
        modBus.addListener((RegisterRenderBuffersEvent event) -> {
            event.registerRenderBuffer(GLINT);
            event.registerRenderBuffer(STRIPE);
        });
    }
}

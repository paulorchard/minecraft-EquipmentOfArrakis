package com.paulorchard.islandcraft.equipmentofarrakis.client.shimmer;

import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.paulorchard.islandcraft.equipmentofarrakis.EquipmentOfArrakis;
import com.paulorchard.islandcraft.equipmentofarrakis.client.OtherMods;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.LayeringTransform;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterRenderBuffersEvent;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;

/**
 * The render types that draw over something exactly where it was drawn, as the enchantment glint does: the depth test
 * is EQUAL, so only the original's own pixels pass, transparent texels excluded.
 *
 * <p>They are given fixed buffers. Vanilla's item and armour sheets have fixed buffers too, which are flushed after
 * anything in the shared buffer; ours are registered after them, so they are drawn once the original is there to
 * match.
 */
public final class ShimmerTypes {
    /** Our own pipeline over vanilla's textured, vertex-coloured shader: alpha blended, so it shows on anything. */
    private static final RenderPipeline PIPELINE = RenderPipeline.builder(RenderPipelines.GUI_TEXTURED_SNIPPET)
            .withLocation(EquipmentOfArrakis.id("pipeline/shield_stripe"))
            .withCull(false)
            .withDepthStencilState(new DepthStencilState(CompareOp.EQUAL, false))
            .build();

    /** For items, skin and anything else drawn without a depth offset. */
    public static final RenderType PLAIN = type("shield_stripe", LayeringTransform.NO_LAYERING);
    /** Armour, elytra and trims are drawn a little towards the camera; ours has to be moved the same way. */
    private static final RenderType LAYERED = type("shield_stripe_layered", LayeringTransform.VIEW_OFFSET_Z_LAYERING);

    private static boolean knownToIris;

    private ShimmerTypes() {}

    private static RenderType type(String name, LayeringTransform layering) {
        return RenderType.create(EquipmentOfArrakis.MOD_ID + ":" + name, RenderSetup.builder(PIPELINE)
                .withTexture("Sampler0", EquipmentOfArrakis.id("textures/misc/shield_stripe.png"))
                .setLayeringTransform(layering)
                .createRenderSetup());
    }

    /** The type that matches the depth of something drawn with {@code original}. */
    public static RenderType over(RenderType original) {
        return original.state.layeringTransform == LayeringTransform.VIEW_OFFSET_Z_LAYERING ? LAYERED : PLAIN;
    }

    /**
     * Under a shader pack Iris has to be told which of the pack's programs draws a pipeline it does not know. Its
     * public API, called by name so that there is no dependency.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void tellIris() {
        if (!ModList.get().isLoaded("iris")) return;
        try {
            Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            Class<?> program = Class.forName("net.irisshaders.iris.api.v0.IrisProgram");
            api.getMethod("assignPipeline", RenderPipeline.class, program).invoke(api.getMethod("getInstance").invoke(null),
                    PIPELINE, Enum.valueOf((Class) program, "TEXTURED"));
            knownToIris = true;
            EquipmentOfArrakis.LOGGER.info("ShieldFX: shimmer pipeline given to Iris");
        } catch (ReflectiveOperationException | RuntimeException e) {
            EquipmentOfArrakis.LOGGER.warn("ShieldFX: Iris did not take the shimmer pipeline; "
                    + "no shimmer while a shader pack is in use", e);
        }
    }

    /** Whether the shimmer may draw: not under a shader pack that was never told of its pipeline. */
    static boolean safe() {
        return knownToIris || !OtherMods.irisShaderPack();
    }

    static void register(IEventBus modBus) {
        modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(ShimmerTypes::tellIris));
        modBus.addListener((RegisterRenderPipelinesEvent event) -> event.registerPipeline(PIPELINE));
        modBus.addListener((RegisterRenderBuffersEvent event) -> {
            event.registerRenderBuffer(PLAIN);
            event.registerRenderBuffer(LAYERED);
        });
    }
}

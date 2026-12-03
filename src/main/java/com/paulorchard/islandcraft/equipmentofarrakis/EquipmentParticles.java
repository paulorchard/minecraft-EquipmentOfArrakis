package com.paulorchard.islandcraft.equipmentofarrakis;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The Cutter Ray's particle types. Only the types live here; how they move and look is client only
 * ({@code client/effects}), and nothing on the server sends them: every client makes them from the beams it draws.
 */
public final class EquipmentParticles {
    private static final DeferredRegister<ParticleType<?>> TYPES =
            DeferredRegister.create(Registries.PARTICLE_TYPE, EquipmentOfArrakis.MOD_ID);

    /** A spark: a short bright streak that falls, bounces once and fades. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> CUTTER_SPARK =
            TYPES.register("cutter_spark", () -> new SimpleParticleType(false));
    /** A molten blob: a drip on the face, its trail, or a bit flung off by the burst; it cools as it goes. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> CUTTER_MOLTEN =
            TYPES.register("cutter_molten", () -> new SimpleParticleType(false));

    private EquipmentParticles() {}

    public static void register(IEventBus modBus) {
        TYPES.register(modBus);
    }
}

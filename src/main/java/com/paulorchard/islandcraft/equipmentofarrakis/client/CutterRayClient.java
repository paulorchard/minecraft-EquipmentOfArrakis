package com.paulorchard.islandcraft.equipmentofarrakis.client;

import com.paulorchard.islandcraft.equipmentofarrakis.EquipmentOfArrakis;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

import java.util.function.BooleanSupplier;

/**
 * The Cutter Ray on the client: the held pose (Player Animation Library) and Punchy stepping aside for it. Kept apart
 * from the rest so that PAL's classes are only loaded when PAL is there.
 */
final class CutterRayClient {
    private static final String PUNCHY_API = "punchy.api.PunchyApi";

    private CutterRayClient() {}

    static void register(IEventBus modBus, IEventBus gameBus) {
        if (!OtherMods.palPresent()) {
            EquipmentOfArrakis.LOGGER.warn("Player Animation Library is missing: the Cutter Ray gets no held pose");
            return;
        }
        CutterPose.register(modBus, gameBus);
        if (OtherMods.punchyPresent()) {
            modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(() -> punchyStepsAside(CutterPose::onLocalPlayer)));
        }
    }

    /**
     * Punchy!'s publicly documented API (https://wiki.punchymod.com/punchy/api), by name only: step aside while the
     * condition holds.
     */
    private static void punchyStepsAside(BooleanSupplier posing) {
        try {
            Class.forName(PUNCHY_API)
                    .getMethod("disable", String.class, BooleanSupplier.class)
                    .invoke(null, EquipmentOfArrakis.MOD_ID, posing);
            EquipmentOfArrakis.LOGGER.info("Asked Punchy to step aside while the Cutter Ray pose is on screen");
        } catch (Throwable e) {
            EquipmentOfArrakis.LOGGER.warn("Could not ask Punchy to step aside: {}", e.toString());
        }
    }
}

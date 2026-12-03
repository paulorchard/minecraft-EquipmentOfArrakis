package com.paulorchard.islandcraft.equipmentofarrakis.client;

import com.paulorchard.islandcraft.equipmentofarrakis.EquipmentOfArrakis;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

import java.util.function.BooleanSupplier;

/**
 * The Cutter Ray on the client: how it is held (the game's crossbow pose, needing nothing), the beam, the tuning file,
 * Punchy stepping aside, and the optional Player Animation Library pose, kept apart so that its classes are only
 * loaded when the library is there.
 */
final class CutterRayClient {
    private static final String PUNCHY_API = "punchy.api.PunchyApi";

    private CutterRayClient() {}

    static void register(IEventBus modBus, IEventBus gameBus) {
        CutterTuningLoader.register(modBus);
        CutterHold.register(modBus, gameBus);
        BeamRender.register(modBus, gameBus);
        com.paulorchard.islandcraft.equipmentofarrakis.client.effects.CutterEffectsClient.register(modBus, gameBus);
        com.paulorchard.islandcraft.equipmentofarrakis.client.effects.CutterSoundsClient.register(gameBus);
        if (OtherMods.palPresent()) {
            CutterPose.register(modBus, gameBus);
        }
        if (OtherMods.punchyPresent()) {
            modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(() -> punchyStepsAside(CutterHold::posing)));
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

package com.paulorchard.islandcraft.equipmentofarrakis;

import net.minecraft.resources.Identifier;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Common entry point. Everything so far is client side; a dedicated server only loads this. */
@Mod(EquipmentOfArrakis.MOD_ID)
public final class EquipmentOfArrakis {
    public static final String MOD_ID = "islandcraft_equipmentofarrakis";
    public static final Logger LOGGER = LoggerFactory.getLogger("ArrakisEquipment");

    public EquipmentOfArrakis() {
        LOGGER.info("Equipment of Arrakis loaded");
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
}

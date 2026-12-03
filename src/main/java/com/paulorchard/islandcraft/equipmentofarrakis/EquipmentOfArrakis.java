package com.paulorchard.islandcraft.equipmentofarrakis;

import com.paulorchard.islandcraft.equipmentofarrakis.item.EquipmentItems;
import com.paulorchard.islandcraft.equipmentofarrakis.network.ShieldNetwork;
import com.paulorchard.islandcraft.equipmentofarrakis.server.CutterRayServer;
import com.paulorchard.islandcraft.equipmentofarrakis.server.ShieldCommands;
import com.paulorchard.islandcraft.equipmentofarrakis.server.ShieldDamage;
import com.paulorchard.islandcraft.equipmentofarrakis.server.ShieldDrop;
import com.paulorchard.islandcraft.equipmentofarrakis.server.ShieldMarker;
import com.paulorchard.islandcraft.equipmentofarrakis.server.ShieldServer;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Common entry point: the items, the network and the server side of the shield. */
@Mod(EquipmentOfArrakis.MOD_ID)
public final class EquipmentOfArrakis {
    public static final String MOD_ID = "islandcraft_equipmentofarrakis";
    public static final Logger LOGGER = LoggerFactory.getLogger("ArrakisEquipment");

    public EquipmentOfArrakis(IEventBus modBus) {
        EquipmentItems.register(modBus);
        EquipmentParticles.register(modBus);
        ShieldMarker.register(modBus, NeoForge.EVENT_BUS);
        modBus.addListener(ShieldNetwork::register);
        ShieldServer.register(NeoForge.EVENT_BUS);
        ShieldDamage.register(NeoForge.EVENT_BUS);
        ShieldDrop.register(NeoForge.EVENT_BUS);
        ShieldCommands.register(NeoForge.EVENT_BUS);
        CutterRayServer.register(NeoForge.EVENT_BUS);
        LOGGER.info("Equipment of Arrakis loaded");
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
}

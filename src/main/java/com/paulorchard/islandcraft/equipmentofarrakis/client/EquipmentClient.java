package com.paulorchard.islandcraft.equipmentofarrakis.client;

import com.paulorchard.islandcraft.equipmentofarrakis.EquipmentOfArrakis;
import com.paulorchard.islandcraft.equipmentofarrakis.client.body.BodyShimmer;
import com.paulorchard.islandcraft.equipmentofarrakis.client.item.CutterBeam;
import com.paulorchard.islandcraft.equipmentofarrakis.client.item.ItemShimmer;
import com.paulorchard.islandcraft.equipmentofarrakis.client.shimmer.ShieldShimmer;
import com.paulorchard.islandcraft.equipmentofarrakis.client.worm.WormAttack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = EquipmentOfArrakis.MOD_ID, dist = Dist.CLIENT)
public final class EquipmentClient {
    public EquipmentClient(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);
        // NeoForge's own screen, behind the config button in the mod list.
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        MarkerLook.register(modBus);
        CutterRayClient.register(modBus, NeoForge.EVENT_BUS);
        ShieldHud.register(modBus);
        ShieldViews.register(modBus, NeoForge.EVENT_BUS);
        ShieldKey.register(modBus, NeoForge.EVENT_BUS);
        PowerNumber.register(modBus);
        ShieldShimmer.register(modBus, NeoForge.EVENT_BUS);
        ItemShimmer.register(modBus);
        CutterBeam.register(modBus);
        BodyShimmer.register(modBus, NeoForge.EVENT_BUS);
        WormAttack.register(modBus, NeoForge.EVENT_BUS);
    }
}

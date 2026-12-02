package com.paulorchard.islandcraft.equipmentofarrakis.server;

import com.paulorchard.islandcraft.equipmentofarrakis.item.EquipmentItems;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** For now the Cutter Ray does nothing: a left click with it hits and breaks nothing, whatever the client sends. */
public final class CutterRayServer {
    private CutterRayServer() {}

    public static void register(IEventBus bus) {
        bus.addListener((AttackEntityEvent event) -> {
            if (holds(event.getEntity())) event.setCanceled(true);
        });
        bus.addListener((PlayerInteractEvent.LeftClickBlock event) -> {
            if (holds(event.getEntity())) event.setCanceled(true);
        });
    }

    private static boolean holds(Player player) {
        return player.getMainHandItem().is(EquipmentItems.CUTTER_RAY.get());
    }
}

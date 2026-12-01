package com.paulorchard.islandcraft.equipmentofarrakis.client;

import com.paulorchard.islandcraft.equipmentofarrakis.server.ShieldMarker;
import net.minecraft.world.effect.MobEffectInstance;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.extensions.common.IClientMobEffectExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/** The "shield up" marker is for other mods, not for the player: not on the HUD, not in the inventory's list. */
final class MarkerLook {
    private MarkerLook() {}

    static void register(IEventBus modBus) {
        modBus.addListener((RegisterClientExtensionsEvent event) -> event.registerMobEffect(new IClientMobEffectExtensions() {
            @Override
            public boolean isVisibleInInventory(MobEffectInstance instance) {
                return false;
            }

            @Override
            public boolean isVisibleInGui(MobEffectInstance instance) {
                return false;
            }
        }, ShieldMarker.SHIELD_UP));
    }
}

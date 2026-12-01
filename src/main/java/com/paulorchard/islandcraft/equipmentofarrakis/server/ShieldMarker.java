package com.paulorchard.islandcraft.equipmentofarrakis.server;

import com.paulorchard.islandcraft.equipmentofarrakis.EquipmentOfArrakis;
import com.paulorchard.islandcraft.equipmentofarrakis.core.MarkerRule;
import com.paulorchard.islandcraft.equipmentofarrakis.core.ShieldRules;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The mob effect {@code islandcraft_equipmentofarrakis:shield_up}: on a player exactly while their shield protects, so
 * other mods can tell. It is a copy of {@link ShieldRules}'s state, never a second source: {@link #sync} is called on
 * every state change and every tick, and takes it on or off to match.
 */
public final class ShieldMarker {
    private static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(Registries.MOB_EFFECT, EquipmentOfArrakis.MOD_ID);

    /** Does nothing by itself: no attributes, no ticking, no damage. */
    private static final class Marker extends MobEffect {
        Marker() {
            super(MobEffectCategory.NEUTRAL, 0xffb02e);
        }
    }

    public static final DeferredHolder<MobEffect, MobEffect> SHIELD_UP = EFFECTS.register("shield_up", Marker::new);

    /** True while this mod itself is taking the marker off, so the guard below lets it through. */
    private static boolean removing;

    private ShieldMarker() {}

    public static void register(IEventBus modBus, IEventBus gameBus) {
        EFFECTS.register(modBus);
        // Milk, /effect clear, a totem and the rest all go through this event; a shield that is up keeps its marker.
        gameBus.addListener(EventPriority.LOWEST, (MobEffectEvent.Remove event) -> {
            if (!removing && event.getEffect().is(SHIELD_UP.getId()) && event.getEntity() instanceof ServerPlayer player
                    && wanted(player)) event.setCanceled(true);
        });
        // Nothing of the shield survives a restart, so a marker saved with the player is stale.
        gameBus.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player && player.hasEffect(SHIELD_UP)) take(player, "login, stale");
        });
    }

    /** Brings the marker in line with the shield. Cheap enough for every tick. */
    static void sync(ServerPlayer player, String reason) {
        boolean wanted = wanted(player);
        MobEffectInstance current = player.getEffect(SHIELD_UP);
        if (wanted) {
            if (current == null) {
                give(player);
                EquipmentOfArrakis.LOGGER.info("ShieldFX marker {}: added ({})", player.getPlainTextName(), reason);
            } else if (MarkerRule.needsRefresh(current.getDuration())) {
                give(player);
                EquipmentOfArrakis.LOGGER.debug("ShieldFX marker {}: refreshed", player.getPlainTextName());
            }
        } else if (current != null) {
            take(player, reason);
        }
    }

    private static boolean wanted(ServerPlayer player) {
        ShieldRules rules = ShieldServer.rules(player);
        return player.isAlive() && MarkerRule.wanted(rules.mode(), rules.dropped(ShieldServer.now(player)));
    }

    /** Ambient, not visible, no icon: no HUD, no effects list, no particles. */
    private static void give(ServerPlayer player) {
        player.addEffect(new MobEffectInstance(SHIELD_UP, MarkerRule.DURATION_TICKS, 0, true, false, false));
    }

    private static void take(ServerPlayer player, String reason) {
        removing = true;
        try {
            player.removeEffect(SHIELD_UP);
        } finally {
            removing = false;
        }
        EquipmentOfArrakis.LOGGER.info("ShieldFX marker {}: removed ({})", player.getPlainTextName(), reason);
    }
}

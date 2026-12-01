package com.paulorchard.islandcraft.equipmentofarrakis.server;

import com.paulorchard.islandcraft.equipmentofarrakis.core.ShieldRules;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/** A player's own shot, throw or cast drops their shield for a moment. */
public final class ShieldDrop {
    private ShieldDrop() {}

    public static void register(IEventBus bus) {
        // Last, so a projectile something else refuses drops nothing.
        bus.addListener(EventPriority.LOWEST, ShieldDrop::joined);
    }

    private static void joined(EntityJoinLevelEvent event) {
        // The disk check comes first: asking a loading entity for its owner is not safe.
        if (event.loadedFromDisk() || !(event.getEntity() instanceof Projectile projectile)
                || event.getLevel().isClientSide()) return;
        // A pearl arriving from another dimension is not a new throw: its owner is not there.
        if (!(projectile.getOwner() instanceof ServerPlayer player) || player.level() != event.getLevel()) return;
        // A rocket boosting an elytra is attached to its rider.
        if (projectile instanceof FireworkRocketEntity rocket && rocket.isAttachedToEntity()) return;
        long now = ShieldServer.now(player);
        ShieldRules rules = ShieldServer.rules(player);
        // Several projectiles at once (multishot) are one drop.
        if (rules.mode() != ShieldRules.Mode.UP || rules.dropped(now) == ShieldRules.DROP_TICKS) return;
        rules.shot(now, ShieldServer.wearer(player),
                "launched " + BuiltInRegistries.ENTITY_TYPE.getKey(projectile.getType()));
    }
}

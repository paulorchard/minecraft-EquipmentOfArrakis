package com.paulorchard.islandcraft.equipmentofarrakis;

import com.paulorchard.islandcraft.equipmentofarrakis.core.WormSignals;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

/** Reads Worms of Arrakis' freeze from a player, on either side. */
public final class WormFreeze {
    private static final Identifier FREEZE = Identifier.parse(WormSignals.FREEZE_MODIFIER);

    private WormFreeze() {}

    /** The freeze modifier's amount on this player, 0 when there is none. */
    public static double amount(Player player) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        AttributeModifier freeze = speed == null ? null : speed.getModifier(FREEZE);
        return freeze == null ? 0 : freeze.amount();
    }
}

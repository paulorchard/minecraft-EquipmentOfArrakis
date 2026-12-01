package com.paulorchard.islandcraft.equipmentofarrakis;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;

/** What the shield stops, as data: datapacks and other mods add to these. Documented in {@code docs/shield.md}. */
public final class ShieldTags {
    /** Damage the shield takes. Anything not here passes. */
    public static final TagKey<DamageType> STOPPED =
            TagKey.create(Registries.DAMAGE_TYPE, EquipmentOfArrakis.id("shield_stopped"));
    /** Slow enough to pass. Wins over {@link #STOPPED}. */
    public static final TagKey<DamageType> SLOW =
            TagKey.create(Registries.DAMAGE_TYPE, EquipmentOfArrakis.id("shield_slow"));
    /** Entities whose hits all pass, whatever the damage type: the guardian's beam ends in an ordinary mob attack. */
    public static final TagKey<EntityType<?>> PASSING_ATTACKERS =
            TagKey.create(Registries.ENTITY_TYPE, EquipmentOfArrakis.id("shield_passing_attackers"));

    private ShieldTags() {}
}

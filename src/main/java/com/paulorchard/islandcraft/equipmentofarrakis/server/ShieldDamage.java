package com.paulorchard.islandcraft.equipmentofarrakis.server;

import com.paulorchard.islandcraft.equipmentofarrakis.EquipmentOfArrakis;
import com.paulorchard.islandcraft.equipmentofarrakis.ShieldTags;
import com.paulorchard.islandcraft.equipmentofarrakis.core.DamageRules;
import com.paulorchard.islandcraft.equipmentofarrakis.core.ShieldRules;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlocksAttacks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import net.neoforged.neoforge.event.level.ExplosionKnockbackEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * The shield against a hit. The rules are {@link DamageRules}; this applies them to the game's damage events.
 *
 * <p>Vanilla's order is: invulnerability checks, incoming damage, the item block, helmet, invulnerability window,
 * armour, health. The shield decides at incoming damage, at normal priority: after anything that cancels a hit early
 * (a staggered attacker) and before anything that cancels it late (stab wind-up protection).
 */
public final class ShieldDamage {
    /** A covered hit that is going on to the block. */
    private record Pending(DamageContainer container, float amount, boolean inWindow) {}

    private static final Map<UUID, Pending> PENDING = new HashMap<>();
    /** The server tick in which a player's pushes and hurt sound are stopped. */
    private static final Map<UUID, Integer> STILL = new HashMap<>();

    private ShieldDamage() {}

    public static void register(IEventBus bus) {
        bus.addListener(ShieldDamage::incoming);
        bus.addListener(EventPriority.LOWEST, ShieldDamage::block);
        bus.addListener(EventPriority.LOWEST, ShieldDamage::beforeHealth);
        bus.addListener(ShieldDamage::afterwards);
        bus.addListener(ShieldDamage::knockback);
        bus.addListener(ShieldDamage::explosionPush);
        bus.addListener(ShieldDamage::sound);
        bus.addListener((ServerStoppedEvent event) -> {
            PENDING.clear();
            STILL.clear(); // the tick count starts over
        });
    }

    private static void incoming(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        PENDING.remove(player.getUUID());
        STILL.remove(player.getUUID());

        DamageSource source = event.getSource();
        float damage = event.getAmount();
        ShieldRules rules = ShieldServer.rules(player);
        ShieldRules.Wearer wearer = ShieldServer.wearer(player);
        long now = ShieldServer.now(player);
        int charge = rules.protection(now, wearer);
        Entity direct = source.getDirectEntity();
        boolean bypassesWindow = source.is(DamageTypeTags.BYPASSES_COOLDOWN);
        DamageRules.Verdict verdict = DamageRules.judge(new DamageRules.Hit(damage, source.is(ShieldTags.STOPPED),
                source.is(ShieldTags.SLOW), direct != null && direct.is(ShieldTags.PASSING_ATTACKERS), charge,
                player.invulnerableTime, player.lastHurt, bypassesWindow));
        if (verdict.kind() == DamageRules.Kind.PASSES) return;
        if (DamageRules.stopsPush(verdict.kind())) STILL.put(player.getUUID(), tick(player));
        if (verdict.kind() == DamageRules.Kind.IGNORED) return;

        String type = source.typeHolder().getRegisteredName();
        boolean inWindow = player.invulnerableTime > 10 && !bypassesWindow;
        DamageRules.Route route = DamageRules.route(verdict.kind(), blockWouldTakeSome(player, source, damage));
        rules.drain(now, verdict.drain(), wearer, "hit " + type);
        EquipmentOfArrakis.LOGGER.info("ShieldFX hit {}: {}, raw {}, charge {} -> {}, leftover {} ({})",
                player.getPlainTextName(), type, number(damage), charge, charge - verdict.drain(),
                number(verdict.leftover()), ShieldServer.name(route == DamageRules.Route.REDUCE
                        ? verdict.kind() : route));

        switch (route) {
            case CANCEL -> {
                // The same brief invulnerability a taken hit would have given.
                if (!inWindow) player.invulnerableTime = event.getContainer().getPostAttackInvulnerabilityTicks();
                player.lastHurt = damage;
                event.setCanceled(true);
            }
            case AT_BLOCK -> PENDING.put(player.getUUID(), new Pending(event.getContainer(), damage, inWindow));
            case REDUCE -> event.setAmount(verdict.amount());
            case LEAVE -> {}
        }
    }

    /** Vanilla's own sum, from {@code LivingEntity.applyItemBlocking}, made ahead of time. */
    private static boolean blockWouldTakeSome(ServerPlayer player, DamageSource source, float damage) {
        ItemStack blockingWith = player.getItemBlockingWith();
        if (blockingWith == null) return false;
        BlocksAttacks blocks = blockingWith.get(DataComponents.BLOCKS_ATTACKS);
        if (blocks == null) return false;
        if (source.getDirectEntity() instanceof AbstractArrow arrow && arrow.getPierceLevel() > 0) return false;
        if (blocks.bypassedBy().map(types -> types.contains(source.typeHolder())).orElse(false)) return false;
        Vec3 from = source.getSourcePosition();
        double angle = Math.PI;
        if (from != null) {
            Vec3 view = Vec3.directionFromRotation(0, player.getYHeadRot());
            Vec3 to = from.subtract(player.position());
            angle = Math.acos(new Vec3(to.x, 0, to.z).normalize().dot(view));
        }
        return blocks.resolveBlockedDamage(source, damage, angle) > 0;
    }

    /** After the block has had its say (stamina, parry, stagger), the shield takes the rest. */
    private static void block(LivingShieldBlockEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Pending pending = PENDING.get(player.getUUID());
        if (pending == null || pending.container() != event.getDamageContainer()) return;
        // A block that declined (not melee, say) must not wear its item for what the shield takes.
        if (!event.getBlocked() || event.getBlockedDamage() <= 0) event.setShieldDamage(0);
        event.setBlocked(true);
        event.setBlockedDamage(event.getDamageContainer().getNewDamage());
        // Inside a window vanilla stops here, so the amount is recorded now; otherwise afterwards.
        if (pending.inWindow()) player.lastHurt = pending.amount();
    }

    /** A backstop: nothing of a covered hit reaches health, even if something raised it again. */
    private static void beforeHealth(LivingDamageEvent.Pre event) {
        Pending pending = PENDING.get(event.getEntity().getUUID());
        if (pending != null && pending.container() == event.getContainer()) event.setNewDamage(0);
    }

    private static void afterwards(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Pending pending = PENDING.get(player.getUUID());
        if (pending == null) return;
        // Vanilla recorded a hit of nothing; a taken hit would have recorded its strength.
        player.lastHurt = pending.amount();
        PENDING.remove(player.getUUID());
    }

    private static void knockback(LivingKnockBackEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && still(player)) event.setCanceled(true);
    }

    private static void explosionPush(ExplosionKnockbackEvent event) {
        if (event.getAffectedEntity() instanceof ServerPlayer player && still(player)) {
            event.setKnockbackVelocity(Vec3.ZERO);
        }
    }

    /** Vanilla still plays the hurt sound for a hit blocked whole. */
    private static void sound(PlayLevelSoundEvent.AtPosition event) {
        if (STILL.isEmpty() || !(event.getLevel() instanceof ServerLevel level) || event.getSound() == null
                || !event.getSound().value().location().getPath().startsWith("entity.player.hurt")) return;
        for (ServerPlayer player : level.players()) {
            if (still(player) && player.position().distanceToSqr(event.getPosition()) < 0.01) event.setCanceled(true);
        }
    }

    private static boolean still(ServerPlayer player) {
        Integer when = STILL.get(player.getUUID());
        return when != null && when == tick(player);
    }

    private static int tick(ServerPlayer player) {
        return player.level().getServer().getTickCount();
    }

    private static String number(float value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }
}

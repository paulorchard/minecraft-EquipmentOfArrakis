package com.paulorchard.islandcraft.equipmentofarrakis.server;

import com.paulorchard.islandcraft.equipmentofarrakis.EquipmentOfArrakis;
import com.paulorchard.islandcraft.equipmentofarrakis.WormFreeze;
import com.paulorchard.islandcraft.equipmentofarrakis.core.Battery;
import com.paulorchard.islandcraft.equipmentofarrakis.core.BatterySpec;
import com.paulorchard.islandcraft.equipmentofarrakis.core.ShieldRules;
import com.paulorchard.islandcraft.equipmentofarrakis.core.ShieldSignal;
import com.paulorchard.islandcraft.equipmentofarrakis.core.WormRules;
import com.paulorchard.islandcraft.equipmentofarrakis.item.EquipmentItems;
import com.paulorchard.islandcraft.equipmentofarrakis.item.HoltzmanShieldItem;
import com.paulorchard.islandcraft.equipmentofarrakis.item.ShieldBatteryItem;
import com.paulorchard.islandcraft.equipmentofarrakis.network.ShieldSignalPayload;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;
import top.theillusivec4.curios.api.CuriosApi;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * The authority on every player's shield. Nothing here is saved: a shield is off after a restart or a relog, and the
 * charge lives on the battery. The rules are {@link ShieldRules}; this feeds them and passes on what changes.
 */
public final class ShieldServer {
    private static final Map<UUID, Shield> SHIELDS = new HashMap<>();

    private static final class Shield implements ShieldRules.Listener {
        private final ShieldRules rules = new ShieldRules(this);
        private ServerPlayer player;
        /** What was in the two slots when last looked, to notice one swapped for another. */
        private ItemStack lastShield = ItemStack.EMPTY;
        private ItemStack lastBattery = ItemStack.EMPTY;

        private Shield(ServerPlayer player) {
            this.player = player;
        }

        @Override
        public void changed(ShieldSignal signal, ShieldRules.Mode from, ShieldRules.Mode to, int ticks,
                String reason) {
            ItemStack battery = worn(player, EquipmentItems.BATTERY_SLOT);
            String charge = battery.getItem() instanceof ShieldBatteryItem item
                    ? Integer.toString(item.charge(battery)) : "-";
            // A hit that leaves the shield up has its own line, from ShieldDamage.
            if (signal != ShieldSignal.HIT || !reason.startsWith("hit ")) EquipmentOfArrakis.LOGGER.info("ShieldFX server {}: {} -> {} ({}){}, charge {}",
                    player.getPlainTextName(), name(from), name(to), reason,
                    signal == null ? "" : " [" + name(signal) + "]", charge);
            ShieldMarker.sync(player, reason);
            if (signal == null) return;
            send(player, new ShieldSignalPayload(player.getUUID(), signal, ticks));
            if (signal == ShieldSignal.BREAK) ShieldSounds.shatter(player);
            else if (signal == ShieldSignal.HIT) ShieldSounds.hit(player);
            else if (signal == ShieldSignal.UP && from != ShieldRules.Mode.UP) ShieldSounds.on(player);
            // Only a switch by hand or command is heard: death, removal and the rest are quiet.
            else if (signal == ShieldSignal.OFF && bySwitch(reason) && player.isAlive()) ShieldSounds.off(player);
        }

        private static boolean bySwitch(String reason) {
            return reason.startsWith("key") || reason.startsWith("command");
        }
    }

    private ShieldServer() {}

    public static void register(IEventBus bus) {
        bus.addListener(ShieldServer::tick);
        // Last, and not told of cancelled events: a death that something else prevents changes nothing.
        bus.addListener(EventPriority.LOWEST, (LivingDeathEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) reset(player, "death");
        });
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                reset(player, "logout");
                SHIELDS.remove(player.getUUID());
            }
        });
        bus.addListener((PlayerEvent.StartTracking event) -> {
            if (event.getTarget() instanceof ServerPlayer target && event.getEntity() instanceof ServerPlayer watcher) {
                PacketDistributor.sendToPlayer(watcher, snapshot(target));
            }
        });
        bus.addListener((PlayerEvent.PlayerChangedDimensionEvent event) -> resend(event.getEntity()));
        bus.addListener((PlayerEvent.PlayerRespawnEvent event) -> resend(event.getEntity()));
        bus.addListener((ServerStoppedEvent event) -> SHIELDS.clear());
    }

    /** The H key. */
    public static void toggle(ServerPlayer player) {
        if (!player.isAlive()) return;
        Shield shield = shield(player);
        // The ray is firing: the shield stays off until it is let go.
        if (shield.rules.mode() == ShieldRules.Mode.OFF && CutterRayServer.firing(player)) {
            refuse(player, ShieldRules.Refusal.FIRING);
            return;
        }
        ShieldRules.Refusal refusal = shield.rules.toggle(now(player), look(shield), "key");
        if (refusal != null) refuse(player, refusal);
    }

    static ShieldRules rules(ServerPlayer player) {
        return shield(player).rules;
    }

    static ShieldRules.Wearer wearer(ServerPlayer player) {
        return look(shield(player));
    }

    /** The wearer, only read: unlike {@link #wearer} it leaves the swap detection's memory alone. */
    static ShieldRules.Wearer peek(ServerPlayer player) {
        return look(new Shield(player));
    }

    static long now(ServerPlayer player) {
        return player.level().getServer().getTickCount();
    }

    /** Why the shield would not come on, on the action bar. */
    static Component refuse(ServerPlayer player, ShieldRules.Refusal refusal) {
        ItemStack battery = worn(player, EquipmentItems.BATTERY_SLOT);
        String key = "message." + EquipmentOfArrakis.MOD_ID + ".shield." + name(refusal);
        Component message = battery.getItem() instanceof ShieldBatteryItem item
                ? Component.translatable(key, item.charge(battery), item.spec().capacity())
                : Component.translatable(key);
        player.sendOverlayMessage(message);
        EquipmentOfArrakis.LOGGER.info("ShieldFX server {}: refused ({})", player.getPlainTextName(), name(refusal));
        return message;
    }

    private static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.isAlive()) return;
        Shield shield = shield(player);
        shield.rules.tick(now(player), look(shield));
        ShieldMarker.sync(player, "tick check");
    }

    private static Shield shield(ServerPlayer player) {
        Shield shield = SHIELDS.computeIfAbsent(player.getUUID(), id -> new Shield(player));
        shield.player = player; // a new object after a respawn
        return shield;
    }

    private static void reset(ServerPlayer player, String why) {
        Shield shield = SHIELDS.get(player.getUUID());
        if (shield == null) return;
        shield.player = player;
        shield.rules.reset(why);
    }

    private static ShieldRules.Wearer look(Shield shield) {
        ServerPlayer player = shield.player;
        ItemStack generator = worn(player, EquipmentItems.SHIELD_SLOT);
        ItemStack cell = worn(player, EquipmentItems.BATTERY_SLOT);
        boolean hasShield = generator.getItem() instanceof HoltzmanShieldItem;
        Battery battery = cell.getItem() instanceof ShieldBatteryItem item ? battery(item, cell) : null;
        boolean swapped = swapped(shield.lastShield, generator) || swapped(shield.lastBattery, cell);
        shield.lastShield = generator;
        shield.lastBattery = cell;
        return new ShieldRules.Wearer(hasShield, battery, swapped, player.isSpectator(),
                WormRules.slowedToZero(WormFreeze.amount(player)));
    }

    /** Another stack where one was, and not merely an identical copy of it. */
    private static boolean swapped(ItemStack before, ItemStack now) {
        return before != now && !before.isEmpty() && !now.isEmpty() && !ItemStack.matches(before, now);
    }

    private static Battery battery(ShieldBatteryItem item, ItemStack stack) {
        return new Battery() {
            @Override
            public BatterySpec spec() {
                return item.spec();
            }

            @Override
            public int charge() {
                return item.charge(stack);
            }

            @Override
            public void charge(int charge) {
                item.charge(stack, charge);
            }
        };
    }

    /** What is worn in the first place of one of our slots. */
    private static ItemStack worn(ServerPlayer player, String slot) {
        return CuriosApi.getCuriosInventory(player)
                .flatMap(inventory -> inventory.getStacksHandler(slot))
                .map(handler -> handler.getSlots() > 0 ? handler.getStacks().getStackInSlot(0) : ItemStack.EMPTY)
                .orElse(ItemStack.EMPTY);
    }

    /** The shield as it is now, for someone who has not been following it. */
    private static ShieldSignalPayload snapshot(ServerPlayer player) {
        Shield shield = SHIELDS.get(player.getUUID());
        if (shield == null || shield.rules.mode() != ShieldRules.Mode.UP) {
            return new ShieldSignalPayload(player.getUUID(), ShieldSignal.OFF, 0);
        }
        int dropped = shield.rules.dropped(now(player));
        return new ShieldSignalPayload(player.getUUID(), dropped > 0 ? ShieldSignal.DROP : ShieldSignal.UP, dropped);
    }

    private static void resend(Player player) {
        if (player instanceof ServerPlayer server) PacketDistributor.sendToPlayer(server, snapshot(server));
    }

    private static void send(ServerPlayer player, ShieldSignalPayload payload) {
        if (player.connection != null) PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, payload);
    }

    static String name(Enum<?> value) {
        return value.name().toLowerCase(Locale.ROOT);
    }
}

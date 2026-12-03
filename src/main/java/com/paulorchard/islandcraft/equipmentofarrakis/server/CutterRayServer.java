package com.paulorchard.islandcraft.equipmentofarrakis.server;

import com.paulorchard.islandcraft.equipmentofarrakis.EquipmentOfArrakis;
import com.paulorchard.islandcraft.equipmentofarrakis.core.CutterFire;
import com.paulorchard.islandcraft.equipmentofarrakis.core.CutterMining;
import com.paulorchard.islandcraft.equipmentofarrakis.core.CutterPower;
import com.paulorchard.islandcraft.equipmentofarrakis.core.CutterRay;
import com.paulorchard.islandcraft.equipmentofarrakis.item.EquipmentItems;
import com.paulorchard.islandcraft.equipmentofarrakis.item.ShieldBatteryItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockDestructionPacket;
import net.minecraft.network.protocol.game.ClientboundLevelEventPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * The Cutter Ray on the server, which owns all of it. While a player is using the ray (the right-click hold) this
 * takes their power, drops their shield, and mines what the look ray hits with exactly the speed, rule and drops of an
 * iron pickaxe: the pickaxe is put in the main hand for the length of the game's own calls and taken out again, so
 * the game's own formula, harvest check, break event and drops are the ones that run. A left click does nothing.
 * The rules are {@link CutterFire}, {@link CutterPower} and {@link CutterMining}.
 */
public final class CutterRayServer {
    private static final class Firing {
        final CutterFire fire = new CutterFire();
        final CutterPower power = new CutterPower(CutterRay.DRAIN_PER_SECOND);
        final CutterMining<BlockPos> mining = new CutterMining<>();
        ServerLevel level;
        int shownStage = -1;
        BlockPos shownPos;
    }

    private static final Map<UUID, Firing> FIRING = new HashMap<>();
    private static final Map<UUID, Long> LAST_MESSAGE = new HashMap<>();
    /**
     * Test only: break this many times slower, so that the melt can be watched. Set with the system property
     * {@code arrakis.cutter.slowdown} (the development harness sets it in the integrated server's JVM); 1 otherwise.
     */
    private static final String SLOWDOWN = "arrakis.cutter.slowdown";

    private CutterRayServer() {}

    public static void register(IEventBus bus) {
        bus.addListener((AttackEntityEvent event) -> {
            if (holds(event.getEntity())) event.setCanceled(true);
        });
        bus.addListener((PlayerInteractEvent.LeftClickBlock event) -> {
            if (holds(event.getEntity())) event.setCanceled(true);
        });
        bus.addListener(CutterRayServer::tick);
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                stop(player, "logout");
                FIRING.remove(player.getUUID());
                LAST_MESSAGE.remove(player.getUUID());
            }
        });
        bus.addListener((ServerStoppedEvent event) -> {
            FIRING.clear();
            LAST_MESSAGE.clear();
        });
    }

    /** Whether the player's ray is firing now; the H key is refused meanwhile. */
    public static boolean firing(ServerPlayer player) {
        Firing state = FIRING.get(player.getUUID());
        return state != null && state.fire.active();
    }

    private static boolean holds(Player player) {
        return player.getMainHandItem().is(EquipmentItems.CUTTER_RAY.get());
    }

    /** Why a start was refused, on the action bar, but not on every repeat of a held key. */
    public static void refuse(ServerPlayer player, boolean battery, int charge) {
        long now = ShieldServer.now(player);
        Long last = LAST_MESSAGE.get(player.getUUID());
        if (last != null && now >= last && now - last < CutterRay.MESSAGE_GAP_TICKS) return;
        LAST_MESSAGE.put(player.getUUID(), now);
        Component message = battery
                ? Component.translatable("message." + EquipmentOfArrakis.MOD_ID + ".cutter.low", charge,
                        CutterRay.MIN_CHARGE)
                : Component.translatable("message." + EquipmentOfArrakis.MOD_ID + ".cutter.no_battery");
        player.sendOverlayMessage(message);
    }

    private static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Firing state = FIRING.get(player.getUUID());
        boolean using = player.isUsingItem() && player.getUsedItemHand() == InteractionHand.MAIN_HAND
                && player.getUseItem().is(EquipmentItems.CUTTER_RAY.get());
        if (state == null) {
            if (!using) return;
            state = new Firing();
            FIRING.put(player.getUUID(), state);
        }
        state.level = player.level() instanceof ServerLevel level ? level : null;

        // Power first, so that a battery that runs dry stops the ray in this same tick.
        if (state.fire.active()) {
            int points = state.power.tick();
            if (points > 0 && !player.isCreative()) {
                ShieldServer.rules(player).drain(ShieldServer.now(player), points, ShieldServer.wearer(player),
                        "cutter ray", true);
            }
        }
        ItemStack worn = EquipmentItems.worn(player, EquipmentItems.BATTERY_SLOT);
        boolean battery = worn.getItem() instanceof ShieldBatteryItem;
        int charge = worn.getItem() instanceof ShieldBatteryItem item ? item.charge(worn) : 0;
        CutterFire.Step step = state.fire.step(new CutterFire.Input(using, player.isAlive() && !player.isSpectator(),
                holds(player), battery, charge));
        if (step.release() && using) player.stopUsingItem();
        switch (step.event()) {
            case START -> {
                state.power.reset();
                // Quietly: the way of taking it off, with no break, no emptied battery, nothing to come back.
                ShieldServer.rules(player).off(ShieldServer.now(player), ShieldServer.wearer(player), "cutter ray");
                EquipmentOfArrakis.LOGGER.info("CutterRay fire started (battery {}) [{}]", charge,
                        player.getPlainTextName());
            }
            case STOP -> {
                clearCrack(state, player);
                state.mining.reset();
                EquipmentOfArrakis.LOGGER.info("CutterRay fire stopped ({}) [{}]", step.reason(),
                        player.getPlainTextName());
            }
            case NONE -> {}
        }
        if (state.fire.active()) mine(player, state);
        else if (!using) FIRING.remove(player.getUUID());
    }

    private static void stop(ServerPlayer player, String reason) {
        Firing state = FIRING.get(player.getUUID());
        if (state == null || !state.fire.active()) return;
        clearCrack(state, player);
        state.fire.reset();
        EquipmentOfArrakis.LOGGER.info("CutterRay fire stopped ({}) [{}]", reason, player.getPlainTextName());
    }

    // ---- breaking ----

    private static void mine(ServerPlayer player, Firing state) {
        ServerLevel level = state.level;
        BlockPos target = null;
        float perTick = 0;
        BlockState block = null;
        if (level != null && player.gameMode.getGameModeForPlayer() != GameType.ADVENTURE) {
            // The crosshair, not the barrel: the look ray, fluids counted so that water is a target that is refused.
            HitResult hit = player.pick(CutterRay.RANGE, 1.0F, true);
            if (hit instanceof BlockHitResult blockHit && hit.getType() == HitResult.Type.BLOCK) {
                BlockPos pos = blockHit.getBlockPos();
                BlockState candidate = level.getBlockState(pos);
                if (mayMine(player, level, pos, candidate)) {
                    float progress = withIronPickaxe(player, () -> candidate.getDestroyProgress(player, level, pos));
                    boolean right = !candidate.requiresCorrectToolForDrops()
                            || new ItemStack(Items.IRON_PICKAXE).isCorrectToolForDrops(candidate);
                    if (progress > 0 && right) {
                        target = pos.immutable();
                        perTick = progress / Math.max(1, Integer.getInteger(SLOWDOWN, 1));
                        block = candidate;
                    }
                }
            }
        }
        BlockPos previous = state.mining.target();
        boolean broke = state.mining.tick(target, perTick);
        if (broke) {
            int ticks = state.mining.lastTicks();
            BlockState was = block;
            BlockPos pos = target;
            boolean done = withIronPickaxe(player, () -> player.gameMode.destroyBlock(pos));
            clearCrack(state, player);
            if (done) {
                // The game sends the break's sound and crumbs to everyone but the breaker, who would have made them
                // locally; the ray's breaker did not, so they get them too.
                player.connection.send(new ClientboundLevelEventPacket(LevelEvent.PARTICLES_DESTROY_BLOCK, pos,
                        Block.getId(was), false));
                EquipmentOfArrakis.LOGGER.info("CutterRay broke {} at {} {} {} in {} ticks [{}]",
                        BuiltInRegistries.BLOCK.getKey(was.getBlock()), pos.getX(), pos.getY(), pos.getZ(), ticks,
                        player.getPlainTextName());
            } else {
                // Refused by a break event or protection: the block stays, and the client is put right.
                level.sendBlockUpdated(pos, was, level.getBlockState(pos), 3);
            }
            return;
        }
        BlockPos shown = state.mining.target();
        if (state.shownPos != null && !state.shownPos.equals(shown)) clearCrack(state, player);
        if (previous != null && shown == null) clearCrack(state, player);
        int stage = state.mining.stage();
        if (shown != null && stage != state.shownStage) {
            // To every other player near; the game leaves out the one whose id it is, who would draw their own.
            level.destroyBlockProgress(player.getId(), shown, stage);
            player.connection.send(new ClientboundBlockDestructionPacket(player.getId(), shown, stage));
            state.shownStage = stage;
            state.shownPos = shown;
        }
    }

    /** Where an iron pickaxe's player may break: not air or fluid, not in spawn protection or a claim, not in adventure. */
    private static boolean mayMine(ServerPlayer player, ServerLevel level, BlockPos pos, BlockState block) {
        if (block.isAir() || block.getBlock() instanceof LiquidBlock) return false;
        if (level.getServer().isUnderSpawnProtection(level, pos, player)) return false;
        if (!level.mayInteract(player, pos)) return false;
        return !player.blockActionRestricted(level, pos, player.gameMode.getGameModeForPlayer());
    }

    private static void clearCrack(Firing state, ServerPlayer player) {
        if (state.shownPos != null && state.level != null) {
            state.level.destroyBlockProgress(player.getId(), state.shownPos, -1);
            if (!player.hasDisconnected()) {
                player.connection.send(new ClientboundBlockDestructionPacket(player.getId(), state.shownPos, -1));
            }
        }
        state.shownPos = null;
        state.shownStage = -1;
    }

    /** Runs {@code action} with an iron pickaxe in the main hand, then puts the real item back. */
    private static <T> T withIronPickaxe(ServerPlayer player, Supplier<T> action) {
        Inventory inventory = player.getInventory();
        int slot = inventory.getSelectedSlot();
        ItemStack real = inventory.getItem(slot);
        inventory.setItem(slot, new ItemStack(Items.IRON_PICKAXE));
        try {
            return action.get();
        } finally {
            inventory.setItem(slot, real);
        }
    }
}

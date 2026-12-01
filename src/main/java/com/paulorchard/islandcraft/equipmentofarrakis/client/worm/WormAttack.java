package com.paulorchard.islandcraft.equipmentofarrakis.client.worm;

import com.paulorchard.islandcraft.equipmentofarrakis.EquipmentOfArrakis;
import com.paulorchard.islandcraft.equipmentofarrakis.client.ClientConfig;
import com.paulorchard.islandcraft.equipmentofarrakis.client.ShieldControls;
import com.paulorchard.islandcraft.equipmentofarrakis.core.ShieldState;
import com.paulorchard.islandcraft.equipmentofarrakis.core.WormRules;
import com.paulorchard.islandcraft.equipmentofarrakis.core.WormSignals;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.ClientAvatarEntity;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderArmEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.client.renderstate.AvatarRenderStateModifier;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;

/**
 * What a sandworm attack does on this client: the shield shatters when the player is slowed to zero, and the HUD and
 * the player's gear vanish while the view is the death camera's. Read from the signals in {@link WormSignals}; without
 * Worms of Arrakis nothing sends them.
 *
 * <p>What is hidden is decided from the state of the game each time it is asked. The fields here are for the log only.
 */
public final class WormAttack {
    private static final Identifier FREEZE = Identifier.parse(WormSignals.FREEZE_MODIFIER);
    private static final Identifier DEATH_CAMERA = Identifier.parse(WormSignals.DEATH_CAMERA);
    /** Set on the render state of a player whose gear, or all of whom, is not to be drawn. */
    private static final ContextKey<WormRules.Draw> DRAW = new ContextKey<>(EquipmentOfArrakis.id("worm_draw"));

    private static final WormLog log = new WormLog();

    private WormAttack() {}

    public static void register(IEventBus modBus, IEventBus gameBus) {
        modBus.addListener((RegisterRenderStateModifiersEvent event) ->
                event.registerAvatarEntityModifier(new AvatarRenderStateModifier() {
                    @Override
                    public <T extends Avatar & ClientAvatarEntity> void accept(T avatar, AvatarRenderState state) {
                        strip(avatar, state);
                    }
                }));
        gameBus.addListener((ClientTickEvent.Post event) -> tick());
        gameBus.addListener((ClientPlayerNetworkEvent.Clone event) -> respawned(event.getOldPlayer()));
        gameBus.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> log.reset());
        gameBus.addListener(EventPriority.HIGHEST, WormAttack::hudLayer);
        gameBus.addListener(EventPriority.HIGHEST, (RenderHandEvent event) -> {
            if (deathView()) event.setCanceled(true);
        });
        gameBus.addListener(EventPriority.HIGHEST, (RenderArmEvent event) -> {
            if (deathView()) event.setCanceled(true);
        });
        gameBus.addListener(EventPriority.HIGHEST, WormAttack::player);
    }

    /** Whether the camera entity, now, is Worms' death camera. */
    public static boolean deathView() {
        Entity camera = Minecraft.getInstance().getCameraEntity();
        return camera != null && DEATH_CAMERA.equals(BuiltInRegistries.ENTITY_TYPE.getKey(camera.getType()));
    }

    /** The freeze modifier's amount on this player as this client knows it, 0 when there is none. */
    private static double freezeAmount(Player player) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        AttributeModifier freeze = speed == null ? null : speed.getModifier(FREEZE);
        return freeze == null ? 0 : freeze.amount();
    }

    private static void tick() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;
        long now = Util.getMillis();
        ShieldState shield = ShieldControls.STATE;
        boolean dead = player.isDeadOrDying();
        if (dead) turnOff("death");

        double amount = freezeAmount(player);
        ShieldState.Hold hold = shield.hold(!dead && WormRules.slowedToZero(amount), now, ClientConfig.breakMillis());
        log.tick(now, amount, hold, player.isInvisible(), deathView(), dead, ClientConfig.hideBody());
    }

    /** The tick may not see a death that is followed at once by the respawn. */
    private static void respawned(LocalPlayer old) {
        if (old.isDeadOrDying()) turnOff("respawn after death");
    }

    private static void turnOff(String why) {
        long now = Util.getMillis();
        if (ShieldControls.STATE.phase(now) == ShieldState.Phase.OFF) return;
        ShieldControls.STATE.off(now);
        EquipmentOfArrakis.LOGGER.info("ShieldFX shield off: {}", why);
    }

    private static void hudLayer(RenderGuiLayerEvent.Pre event) {
        if (WormRules.hidesHudLayer(deathView(), event.getName().toString())) {
            event.setCanceled(true);
            log.hid("HUD");
        }
    }

    /** Takes everything held and worn out of what is about to be drawn. */
    private static void strip(Avatar avatar, AvatarRenderState state) {
        WormRules.Draw draw = WormRules.Draw.NORMAL;
        if (avatar instanceof Player player) {
            boolean local = player == Minecraft.getInstance().player;
            boolean hides = WormRules.hidesGear(local, local && deathView(), player.isInvisible(), freezeAmount(player));
            draw = WormRules.draw(hides, state.isInvisibleToPlayer, local && ClientConfig.hideBody());
            if (hides) log.hid(local ? "own gear" : "another player's gear");
        }
        state.setRenderData(DRAW, draw == WormRules.Draw.NORMAL ? null : draw);
        if (draw == WormRules.Draw.NORMAL) return;

        state.rightHandItemState.clear();
        state.leftHandItemState.clear();
        state.rightHandItemStack = ItemStack.EMPTY;
        state.leftHandItemStack = ItemStack.EMPTY;
        state.heldOnHead.clear();
        state.headItem.clear();
        state.wornHeadType = null;
        state.headEquipment = ItemStack.EMPTY;
        state.chestEquipment = ItemStack.EMPTY;
        state.legsEquipment = ItemStack.EMPTY;
        state.feetEquipment = ItemStack.EMPTY;
        state.showCape = false;
        state.arrowCount = 0;
        state.stingerCount = 0;
        state.parrotOnLeftShoulder = null;
        state.parrotOnRightShoulder = null;
        state.isAutoSpinAttack = false;
    }

    /** With no body to be seen, drawing nothing also takes whatever other mods add to a player. */
    private static void player(RenderPlayerEvent.Pre<?> event) {
        if (event.getRenderState().getRenderData(DRAW) == WormRules.Draw.NOTHING) event.setCanceled(true);
    }
}

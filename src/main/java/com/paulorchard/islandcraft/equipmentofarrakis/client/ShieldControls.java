package com.paulorchard.islandcraft.equipmentofarrakis.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.paulorchard.islandcraft.equipmentofarrakis.EquipmentOfArrakis;
import com.paulorchard.islandcraft.equipmentofarrakis.client.arm.ArmShimmer;
import com.paulorchard.islandcraft.equipmentofarrakis.client.arm.OtherMods;
import com.paulorchard.islandcraft.equipmentofarrakis.client.item.ItemShimmer;
import com.paulorchard.islandcraft.equipmentofarrakis.core.ShieldState;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;

import java.util.Locale;

/** The test controls: {@code /arrakis-shieldfx} and three unbound keys. */
public final class ShieldControls {
    static final ShieldState STATE = new ShieldState();

    public static ShieldState state() {
        return STATE;
    }

    private enum Action { ON, OFF, HIT, SHOT, BREAK }

    private static final KeyMapping.Category CATEGORY = new KeyMapping.Category(EquipmentOfArrakis.id("shield"));
    private static final KeyMapping HIT_KEY = key("shield_hit");
    private static final KeyMapping SHOT_KEY = key("shield_shot");
    private static final KeyMapping BREAK_KEY = key("shield_break");

    private ShieldControls() {}

    private static KeyMapping key(String name) {
        return new KeyMapping("key." + EquipmentOfArrakis.MOD_ID + "." + name, InputConstants.Type.KEYSYM,
                InputConstants.UNKNOWN.getValue(), CATEGORY);
    }

    static void register(IEventBus modBus, IEventBus gameBus) {
        modBus.addListener((RegisterKeyMappingsEvent event) -> {
            event.registerCategory(CATEGORY);
            event.register(HIT_KEY);
            event.register(SHOT_KEY);
            event.register(BREAK_KEY);
        });
        gameBus.addListener((ClientTickEvent.Post event) -> {
            while (HIT_KEY.consumeClick()) run(Action.HIT);
            while (SHOT_KEY.consumeClick()) run(Action.SHOT);
            while (BREAK_KEY.consumeClick()) run(Action.BREAK);
        });
        gameBus.addListener(ShieldControls::commands);
        gameBus.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> STATE.off(Util.getMillis()));
    }

    /** Whether it did anything. */
    private static boolean run(Action action) {
        long now = Util.getMillis();
        boolean done = switch (action) {
            case ON -> STATE.on(now);
            case OFF -> {
                STATE.off(now);
                yield true;
            }
            case HIT -> STATE.hit(now, ClientConfig.hitMillis());
            case SHOT -> STATE.shot(now, ClientConfig.dropMillis());
            case BREAK -> STATE.breakShield(now, ClientConfig.breakMillis());
        };
        EquipmentOfArrakis.LOGGER.info("ShieldFX {}{}", name(action), done ? "" : " (ignored)");
        return done;
    }

    private static String name(Enum<?> value) {
        return value.name().toLowerCase(Locale.ROOT);
    }

    private static void commands(RegisterClientCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("arrakis-shieldfx");
        for (Action action : Action.values()) {
            root.then(Commands.literal(name(action)).executes(context -> {
                ShieldState.Phase before = STATE.phase(Util.getMillis());
                if (!run(action)) say("Nothing to do: the shield is " + name(before));
                return Command.SINGLE_SUCCESS;
            }));
        }

        LiteralArgumentBuilder<CommandSourceStack> arm = Commands.literal("arm");
        arm.then(Commands.literal("list").executes(context -> {
            for (ArmShimmer.Method method : ArmShimmer.Method.values()) {
                say(method.id + ": " + method.description);
            }
            return Command.SINGLE_SUCCESS;
        }));
        for (ArmShimmer.Method method : ArmShimmer.Method.values()) {
            arm.then(Commands.literal(method.id).executes(context -> {
                ArmShimmer.select(method);
                say("Arm method: " + method.id);
                if (method.needsPunchy() && !OtherMods.punchyPresent()) say("Punchy is not installed: nothing will draw");
                return Command.SINGLE_SUCCESS;
            }));
        }
        root.then(arm);

        LiteralArgumentBuilder<CommandSourceStack> item = Commands.literal("item");
        item.then(Commands.literal("list").executes(context -> {
            for (ItemShimmer.Method method : ItemShimmer.Method.values()) {
                say(method.id + ": " + method.description);
            }
            return Command.SINGLE_SUCCESS;
        }));
        for (ItemShimmer.Method method : ItemShimmer.Method.values()) {
            item.then(Commands.literal(method.id).executes(context -> {
                ItemShimmer.select(method);
                say("Item method: " + method.id);
                if (method != ItemShimmer.Method.OFF && STATE.phase(Util.getMillis()) == ShieldState.Phase.OFF) {
                    say("The shield is off: /arrakis-shieldfx on");
                }
                return Command.SINGLE_SUCCESS;
            }));
        }
        root.then(item);

        root.then(Commands.literal("state").executes(context -> {
            String line = "Shield " + name(STATE.phase(Util.getMillis()))
                    + ", arm method " + ArmShimmer.method().id
                    + ", item method " + ItemShimmer.method().id
                    + ", Punchy " + OtherMods.punchyDescription()
                    + ", PAL " + (OtherMods.palPresent() ? "present" : "absent");
            say(line);
            EquipmentOfArrakis.LOGGER.info("ShieldFX state: {}", line);
            return Command.SINGLE_SUCCESS;
        }));
        event.getDispatcher().register(root);
    }

    private static void say(String message) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null) minecraft.player.sendSystemMessage(Component.literal(message));
    }
}

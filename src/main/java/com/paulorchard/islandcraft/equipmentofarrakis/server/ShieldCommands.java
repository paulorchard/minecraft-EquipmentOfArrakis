package com.paulorchard.islandcraft.equipmentofarrakis.server;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.paulorchard.islandcraft.equipmentofarrakis.EquipmentOfArrakis;
import com.paulorchard.islandcraft.equipmentofarrakis.core.Battery;
import com.paulorchard.islandcraft.equipmentofarrakis.core.ShieldRules;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** {@code /arrakis_shield state | drain | power | shot | on | off [player]}, for operators. */
public final class ShieldCommands {
    private interface Action {
        int run(CommandContext<CommandSourceStack> context, ServerPlayer player) throws CommandSyntaxException;
    }

    private ShieldCommands() {}

    public static void register(IEventBus bus) {
        bus.addListener(ShieldCommands::onRegister);
    }

    private static void onRegister(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("arrakis_shield")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(withPlayer(Commands.literal("state"), ShieldCommands::state))
                .then(amount("drain", ShieldCommands::drain))
                .then(amount("power", ShieldCommands::power))
                .then(withPlayer(Commands.literal("shot"), ShieldCommands::shot))
                .then(withPlayer(Commands.literal("on"), ShieldCommands::on))
                .then(withPlayer(Commands.literal("off"), ShieldCommands::off)));
    }

    /** {@code <name> <amount> [player]} */
    private static LiteralArgumentBuilder<CommandSourceStack> amount(String name, Action action) {
        return Commands.literal(name)
                .then(withPlayer(Commands.argument("amount", IntegerArgumentType.integer(0)), action));
    }

    private static <T extends ArgumentBuilder<CommandSourceStack, T>> T withPlayer(T node, Action action) {
        return node
                .executes(context -> action.run(context, context.getSource().getPlayerOrException()))
                .then(Commands.argument("player", EntityArgument.player())
                        .executes(context -> action.run(context, EntityArgument.getPlayer(context, "player"))));
    }

    private static int state(CommandContext<CommandSourceStack> context, ServerPlayer player) {
        ShieldRules.Wearer wearer = ShieldServer.peek(player);
        ShieldRules rules = ShieldServer.rules(player);
        Battery battery = wearer.battery();
        String phase = rules.dropped(ShieldServer.now(player)) > 0 ? "dropped" : ShieldServer.name(rules.mode());
        String line = "Shield of " + player.getPlainTextName() + ": " + phase
                + ", pending return " + yes(rules.mode() == ShieldRules.Mode.WAITING)
                + ", held " + yes(wearer.held())
                + ", charge " + (battery == null ? "- (no battery)" : battery.charge() + "/" + battery.spec().capacity())
                + ", shield worn " + yes(wearer.shield());
        EquipmentOfArrakis.LOGGER.info("ShieldFX server state: {}", line);
        return say(context, line);
    }

    private static int drain(CommandContext<CommandSourceStack> context, ServerPlayer player) {
        int amount = IntegerArgumentType.getInteger(context, "amount");
        boolean done = ShieldServer.rules(player)
                .drain(ShieldServer.now(player), amount, ShieldServer.wearer(player), "command drain " + amount);
        return charge(context, player, done);
    }

    private static int power(CommandContext<CommandSourceStack> context, ServerPlayer player) {
        int amount = IntegerArgumentType.getInteger(context, "amount");
        boolean done = ShieldServer.rules(player)
                .setCharge(ShieldServer.now(player), amount, ShieldServer.wearer(player), "command power " + amount);
        return charge(context, player, done);
    }

    private static int charge(CommandContext<CommandSourceStack> context, ServerPlayer player, boolean done) {
        Battery battery = ShieldServer.wearer(player).battery();
        if (!done || battery == null) return fail(context, player.getPlainTextName() + " has no battery worn");
        return say(context, "Charge of " + player.getPlainTextName() + ": " + battery.charge());
    }

    private static int shot(CommandContext<CommandSourceStack> context, ServerPlayer player) {
        boolean done = ShieldServer.rules(player)
                .shot(ShieldServer.now(player), ShieldServer.wearer(player), "command shot");
        return done ? say(context, "Shield of " + player.getPlainTextName() + " dropped for 1 s")
                : fail(context, "The shield of " + player.getPlainTextName() + " is not up");
    }

    private static int on(CommandContext<CommandSourceStack> context, ServerPlayer player) {
        ShieldRules.Refusal refusal = ShieldServer.rules(player)
                .on(ShieldServer.now(player), ShieldServer.wearer(player), "command on");
        if (refusal == null) return say(context, "Shield of " + player.getPlainTextName() + " on");
        context.getSource().sendFailure(ShieldServer.refuse(player, refusal));
        return 0;
    }

    private static int off(CommandContext<CommandSourceStack> context, ServerPlayer player) {
        boolean done = ShieldServer.rules(player)
                .off(ShieldServer.now(player), ShieldServer.wearer(player), "command off");
        return done ? say(context, "Shield of " + player.getPlainTextName() + " off")
                : fail(context, "The shield of " + player.getPlainTextName() + " is already off");
    }

    private static String yes(boolean value) {
        return value ? "yes" : "no";
    }

    private static int say(CommandContext<CommandSourceStack> context, String message) {
        context.getSource().sendSuccess(() -> Component.literal(message), false);
        return 1;
    }

    private static int fail(CommandContext<CommandSourceStack> context, String message) {
        context.getSource().sendFailure(Component.literal(message));
        return 0;
    }
}

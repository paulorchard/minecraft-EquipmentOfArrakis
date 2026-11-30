package com.paulorchard.islandcraft.equipmentofarrakis.client.arm;

import com.paulorchard.islandcraft.equipmentofarrakis.EquipmentOfArrakis;
import com.paulorchard.islandcraft.equipmentofarrakis.client.ClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * The first-person shimmer experiment: which route is switched on, its test colour, and one log line each
 * time a route draws something new. A selected method draws whatever the shield state is.
 */
public final class ArmShimmer {
    public enum Method {
        OFF("off", "no arm effect"),
        OVERLAY("overlay", "RenderArmEvent: a glowing layer over vanilla's arm"),
        TINT("tint", "RenderArmEvent: vanilla's arm replaced by a tinted one"),
        HAND("hand", "RenderHandEvent: vanilla's hand drawing replayed with a layer over the arm"),
        LAYER("layer", "render layer on the player model, for PAL's first-person model only"),
        OUTLINE("outline", "vanilla's glowing outline, on PAL's first-person model only"),
        PUNCHY("punchy", "Punchy's API armOverlays: a layer Punchy draws"),
        PUNCHY_DRAW("punchy-draw", "Punchy's API drawOnArm: we draw on Punchy's arm");

        public final String id;
        public final String description;

        Method(String id, String description) {
            this.id = id;
            this.description = description;
        }

        public boolean needsPunchy() {
            return this == PUNCHY || this == PUNCHY_DRAW;
        }
    }

    static final Identifier WHITE = EquipmentOfArrakis.id("textures/misc/white.png");

    private static final Set<String> logged = new HashSet<>();
    private static Method method = Method.OFF;
    private static boolean item;

    private ArmShimmer() {}

    public static void register(IEventBus modBus, IEventBus gameBus) {
        VanillaRoutes.register(gameBus);
        ModelRoutes.register(modBus, gameBus);
        modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(PunchyArms::register));
    }

    public static Method method() {
        return method;
    }

    public static boolean item() {
        return item;
    }

    public static void select(Method next) {
        method = next;
        logged.clear();
        EquipmentOfArrakis.LOGGER.info("ShieldFX arm method selected: {}", next.id);
    }

    public static void setItem(boolean on) {
        item = on;
        logged.clear();
        EquipmentOfArrakis.LOGGER.info("ShieldFX item tint: {}", on ? "on" : "off");
    }

    /** The test colour, with its strength as alpha: for a layer drawn over something. */
    static int overlayColour() {
        return ARGB.color(Math.round(255 * ClientConfig.armStrength()), ClientConfig.armColour());
    }

    /** The test colour mixed into white: for multiplying a texture. */
    static int multiplyColour() {
        return ARGB.srgbLerp(ClientConfig.armStrength(), -1, ARGB.opaque(ClientConfig.armColour()));
    }

    static void drewArm(String route, HumanoidArm arm) {
        AbstractClientPlayer player = Minecraft.getInstance().player;
        if (player == null) return;
        drew(route, arm == player.getMainArm() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND);
    }

    /** Logs a route the first time it draws for this hand, item and PAL state. */
    static void drew(String route, InteractionHand hand) {
        AbstractClientPlayer player = Minecraft.getInstance().player;
        if (player == null) return;
        String held = BuiltInRegistries.ITEM.getKey(player.getItemInHand(hand).getItem()).toString();
        HumanoidArm side = hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        String line = "method=" + route
                + " hand=" + (hand == InteractionHand.MAIN_HAND ? "main" : "off")
                + "(" + side.name().toLowerCase(Locale.ROOT) + ")"
                + " item=" + held
                + " palAnimating=" + OtherMods.palAnimating(player)
                + " punchy=" + (OtherMods.punchyPresent() ? "present" : "absent");
        if (logged.add(line)) EquipmentOfArrakis.LOGGER.info("ShieldFX drew {}", line);
    }
}

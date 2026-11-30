package com.paulorchard.islandcraft.equipmentofarrakis.client;

import com.paulorchard.islandcraft.equipmentofarrakis.core.ShimmerLook;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * {@code config/islandcraft_equipmentofarrakis-client.toml}. Read every time it is used, so a saved file
 * takes effect without a restart.
 */
public final class ClientConfig {
    public static final ModConfigSpec SPEC;

    private static final ModConfigSpec.ConfigValue<String> COLOUR;
    private static final ModConfigSpec.ConfigValue<String> FLASH_COLOUR;
    private static final ModConfigSpec.IntValue THICKNESS;
    private static final ModConfigSpec.DoubleValue OPACITY;
    private static final ModConfigSpec.DoubleValue BREATHE_DEPTH;
    private static final ModConfigSpec.DoubleValue BREATHE_SECONDS;
    private static final ModConfigSpec.DoubleValue HIT_SECONDS;
    private static final ModConfigSpec.DoubleValue DROP_SECONDS;
    private static final ModConfigSpec.DoubleValue BREAK_SECONDS;
    private static final ModConfigSpec.DoubleValue BREAK_FLASH_SECONDS;
    private static final ModConfigSpec.ConfigValue<String> ARM_COLOUR;
    private static final ModConfigSpec.DoubleValue ARM_STRENGTH;

    private static final ModConfigSpec.DoubleValue WASH_OPACITY;
    private static final ModConfigSpec.DoubleValue STRIPE_OPACITY;
    private static final ModConfigSpec.DoubleValue FLASH_OPACITY;
    private static final ModConfigSpec.DoubleValue SWEEP_SECONDS;
    private static final ModConfigSpec.DoubleValue STRIPE_SPACING;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.push("glow");
        COLOUR = builder.comment("Base colour, #rrggbb.").define("colour", "#ffb02e", ClientConfig::isColour);
        FLASH_COLOUR = builder.comment("Colour of the hit and break flashes.")
                .define("flashColour", "#ffe9a8", ClientConfig::isColour);
        THICKNESS = builder.comment("How far the glow reaches from the hotbar, in GUI pixels.")
                .defineInRange("thickness", 7, 1, 16);
        OPACITY = builder.comment("Opacity at the brightest point of the steady glow.")
                .defineInRange("opacity", 0.85, 0.05, 1.0);
        BREATHE_DEPTH = builder.comment("Share of that opacity lost at the dimmest point of the pulse.")
                .defineInRange("breatheDepth", 0.4, 0.0, 1.0);
        BREATHE_SECONDS = builder.comment("Length of one breathing pulse.")
                .defineInRange("breatheSeconds", 3.0, 0.2, 20.0);
        builder.pop();
        builder.push("timing");
        HIT_SECONDS = builder.comment("Length of the hit pulse.").defineInRange("hitSeconds", 0.15, 0.05, 2.0);
        DROP_SECONDS = builder.comment("How long the glow stays out after the last shot.")
                .defineInRange("dropSeconds", 1.0, 0.1, 10.0);
        BREAK_SECONDS = builder.comment("Length of the whole break, flash included.")
                .defineInRange("breakSeconds", 0.6, 0.1, 5.0);
        BREAK_FLASH_SECONDS = builder.comment("The part of breakSeconds before the glow splits.")
                .defineInRange("breakFlashSeconds", 0.12, 0.0, 1.0);
        builder.pop();
        builder.comment("The held-item shimmer. It uses the glow's colours and breathing pulse.").push("item");
        WASH_OPACITY = builder.comment("Even colour over the whole item.")
                .defineInRange("washOpacity", 0.3, 0.0, 1.0);
        STRIPE_OPACITY = builder.comment("The stripe that sweeps along the item.")
                .defineInRange("stripeOpacity", 0.85, 0.0, 1.0);
        FLASH_OPACITY = builder.comment("Even colour at the height of a hit or break flash.")
                .defineInRange("flashOpacity", 0.7, 0.0, 1.0);
        SWEEP_SECONDS = builder.comment("Time for one stripe to reach where the one ahead of it was.")
                .defineInRange("sweepSeconds", 1.6, 0.2, 20.0);
        STRIPE_SPACING = builder.comment("Distance between stripes, in item widths.")
                .defineInRange("stripeSpacing", 1.2, 0.3, 8.0);
        builder.pop();
        builder.push("arm");
        ARM_COLOUR = builder.comment("Test tint for the arm experiment. Not the final look.")
                .define("testColour", "#ff20ff", ClientConfig::isColour);
        ARM_STRENGTH = builder.comment("Strength of that tint.").defineInRange("testStrength", 0.75, 0.05, 1.0);
        builder.pop();
        SPEC = builder.build();
    }

    private ClientConfig() {}

    private static boolean isColour(Object value) {
        return value instanceof String text && text.matches("#[0-9a-fA-F]{6}");
    }

    private static int rgb(ModConfigSpec.ConfigValue<String> value) {
        return Integer.parseInt(value.get().substring(1), 16);
    }

    private static long millis(ModConfigSpec.DoubleValue seconds) {
        return Math.round(seconds.get() * 1000);
    }

    public static int colour() { return rgb(COLOUR); }
    public static int flashColour() { return rgb(FLASH_COLOUR); }
    public static int thickness() { return THICKNESS.get(); }
    public static float opacity() { return OPACITY.get().floatValue(); }
    public static float breatheDepth() { return BREATHE_DEPTH.get().floatValue(); }
    public static float breatheSeconds() { return BREATHE_SECONDS.get().floatValue(); }
    public static long hitMillis() { return millis(HIT_SECONDS); }
    public static long dropMillis() { return millis(DROP_SECONDS); }
    public static long breakMillis() { return millis(BREAK_SECONDS); }
    public static long breakFlashMillis() { return millis(BREAK_FLASH_SECONDS); }
    public static int armColour() { return rgb(ARM_COLOUR); }
    public static float armStrength() { return ARM_STRENGTH.get().floatValue(); }
    public static long sweepMillis() { return millis(SWEEP_SECONDS); }
    public static float stripeSpacing() { return STRIPE_SPACING.get().floatValue(); }

    public static ShimmerLook.Settings shimmer() {
        return new ShimmerLook.Settings(WASH_OPACITY.get().floatValue(), STRIPE_OPACITY.get().floatValue(),
                FLASH_OPACITY.get().floatValue(), breatheSeconds(), breatheDepth(), breakMillis(), breakFlashMillis());
    }
}

package com.paulorchard.islandcraft.equipmentofarrakis.client;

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
        builder.push("arm");
        ARM_COLOUR = builder.comment("Test tint for the arm and item experiment. Not the final look.")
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

    static int colour() { return rgb(COLOUR); }
    static int flashColour() { return rgb(FLASH_COLOUR); }
    static int thickness() { return THICKNESS.get(); }
    static float opacity() { return OPACITY.get().floatValue(); }
    static float breatheDepth() { return BREATHE_DEPTH.get().floatValue(); }
    static float breatheSeconds() { return BREATHE_SECONDS.get().floatValue(); }
    static long hitMillis() { return millis(HIT_SECONDS); }
    static long dropMillis() { return millis(DROP_SECONDS); }
    static long breakMillis() { return millis(BREAK_SECONDS); }
    static long breakFlashMillis() { return millis(BREAK_FLASH_SECONDS); }
    public static int armColour() { return rgb(ARM_COLOUR); }
    public static float armStrength() { return ARM_STRENGTH.get().floatValue(); }
}

package com.paulorchard.islandcraft.equipmentofarrakis.client.arm;

import net.minecraft.client.player.AbstractClientPlayer;
import net.neoforged.fml.ModList;

/**
 * What can be asked of other mods without depending on them: public accessors, found by name. Every answer
 * has a safe fallback when the mod is absent or has changed.
 */
public final class OtherMods {
    private static final String PAL = "com.zigythebird.playeranim.accessors.";

    private OtherMods() {}

    public static boolean punchyPresent() {
        return ModList.get().isLoaded("punchy");
    }

    public static boolean palPresent() {
        return ModList.get().isLoaded("player_animation_library");
    }

    public static String punchyDescription() {
        if (!punchyPresent()) return "absent";
        return "present (API " + PunchyArms.apiVersion() + "; whether it is enabled is unknown)";
    }

    /** "yes", "no" or "unknown". */
    public static String palAnimating(AbstractClientPlayer player) {
        if (!palPresent()) return "no(absent)";
        try {
            Class<?> avatar = Class.forName(PAL + "IAnimatedAvatar");
            Object manager = avatar.getMethod("playerAnimLib$getAnimManager").invoke(player);
            return (boolean) manager.getClass().getMethod("isActive").invoke(manager) ? "yes" : "no";
        } catch (ReflectiveOperationException | RuntimeException e) {
            return "unknown";
        }
    }

    /** Whether this render state is PAL drawing the player model's arms for the first-person view. */
    static boolean palFirstPersonPass(Object renderState) {
        if (!palPresent()) return false;
        try {
            Class<?> type = Class.forName(PAL + "IAvatarAnimationState");
            return type.isInstance(renderState)
                    && (boolean) type.getMethod("playerAnimLib$isFirstPersonPass").invoke(renderState);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
    }

    /** Iris renders the world a second time for shadows; nothing there is on screen. */
    public static boolean irisShadowPass() {
        return irisBoolean("isRenderingShadowPass");
    }

    public static boolean irisShaderPack() {
        return irisBoolean("isShaderPackInUse");
    }

    private static boolean irisBoolean(String method) {
        if (!ModList.get().isLoaded("iris")) return false;
        try {
            Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            Object instance = api.getMethod("getInstance").invoke(null);
            return (boolean) api.getMethod(method).invoke(instance);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
    }
}

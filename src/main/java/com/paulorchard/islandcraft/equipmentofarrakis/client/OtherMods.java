package com.paulorchard.islandcraft.equipmentofarrakis.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;
import org.jspecify.annotations.Nullable;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;

/**
 * What can be asked of other mods without depending on them: public accessors, found by name. Every answer
 * has a safe fallback when the mod is absent or has changed.
 */
public final class OtherMods {
    private static final String PAL = "com.zigythebird.playeranim.accessors.";
    private static final Map<String, Method> IRIS = new HashMap<>();
    private static @Nullable Object irisApi;

    private OtherMods() {}

    public static boolean punchyPresent() {
        return ModList.get().isLoaded("punchy");
    }

    public static boolean palPresent() {
        return ModList.get().isLoaded("player_animation_library");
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
    public static boolean palFirstPersonPass(Object renderState) {
        if (!palPresent()) return false;
        try {
            Class<?> type = Class.forName(PAL + "IAvatarAnimationState");
            return type.isInstance(renderState)
                    && (boolean) type.getMethod("playerAnimLib$isFirstPersonPass").invoke(renderState);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
    }

    private static @Nullable Method movementClimbing;
    private static boolean movementMissing;

    /**
     * Movement of Arrakis has a climb or vault in progress for this player (its public {@code api.Climbing}); it then
     * draws its own arms and hides the hands. On a client it answers only for the local player.
     */
    public static boolean movementClimbing(Player player) {
        if (movementMissing || !ModList.get().isLoaded("islandcraft_movementofarrakis")) return false;
        try {
            if (movementClimbing == null) {
                movementClimbing = Class.forName("com.paulorchard.islandcraft.movementofarrakis.api.Climbing")
                        .getMethod("isClimbing", Player.class);
            }
            return (boolean) movementClimbing.invoke(null, player);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            movementMissing = true;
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

    private static boolean irisBoolean(String name) {
        if (!ModList.get().isLoaded("iris")) return false;
        try {
            // Asked many times a frame, so the lookups are kept.
            Method method = IRIS.get(name);
            if (method == null) {
                Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                irisApi = api.getMethod("getInstance").invoke(null);
                method = api.getMethod(name);
                IRIS.put(name, method);
            }
            return (boolean) method.invoke(irisApi);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
    }

    /** The end of a log line: what the view and the other mods are doing. */
    public static String view(AbstractClientPlayer player) {
        return "camera=" + (Minecraft.getInstance().options.getCameraType().isFirstPerson() ? "first" : "third")
                + " palAnimating=" + palAnimating(player)
                + " punchy=" + (punchyPresent() ? "present" : "absent")
                + " shaders=" + (irisShaderPack() ? "on" : "off");
    }
}

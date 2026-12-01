package com.paulorchard.islandcraft.equipmentofarrakis.client.body;

import com.mojang.blaze3d.vertex.PoseStack;
import com.paulorchard.islandcraft.equipmentofarrakis.EquipmentOfArrakis;
import com.paulorchard.islandcraft.equipmentofarrakis.client.ClientConfig;
import com.paulorchard.islandcraft.equipmentofarrakis.client.OtherMods;
import com.paulorchard.islandcraft.equipmentofarrakis.client.shimmer.ShieldShimmer;
import com.paulorchard.islandcraft.equipmentofarrakis.client.shimmer.ShimmerDraw;
import com.paulorchard.islandcraft.equipmentofarrakis.client.shimmer.ShimmerPass;
import com.paulorchard.islandcraft.equipmentofarrakis.client.shimmer.ShimmerTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.List;

/**
 * Punchy!'s arms, through its publicly documented API (https://wiki.punchymod.com/punchy/api), called by name only.
 * Written from that page; nothing here comes from the mod's files.
 *
 * <p>The wash goes through {@code armOverlays}, a layer Punchy draws itself. That layer cannot scroll, so the moving
 * stripe is drawn by us over the arm part that {@code drawOnArm} hands over.
 */
final class PunchyShimmer {
    private static final String API = "punchy.api.PunchyApi";
    private static final String WHITE = EquipmentOfArrakis.id("textures/misc/white.png").toString();
    private static boolean failed;

    private PunchyShimmer() {}

    static void register() {
        if (!OtherMods.punchyPresent()) return;
        listen("armOverlays", PunchyShimmer::wash);
        listen("drawOnArm", PunchyShimmer::stripe);
    }

    private interface Callback {
        void call(Method declared, Object[] args) throws Exception;
    }

    /** Registers a callback with one of the API's {@code (String modId, SomeInterface)} methods. */
    private static void listen(String name, Callback callback) {
        try {
            Method register = Arrays.stream(Class.forName(API).getMethods())
                    .filter(m -> m.getName().equals(name) && m.getParameterCount() == 2
                            && m.getParameterTypes()[0] == String.class && m.getParameterTypes()[1].isInterface())
                    .findFirst().orElseThrow(() -> new NoSuchMethodException(name));
            Class<?> type = register.getParameterTypes()[1];
            InvocationHandler handler = (proxy, method, args) -> {
                if (method.getDeclaringClass() == Object.class) {
                    return switch (method.getName()) {
                        case "equals" -> proxy == args[0];
                        case "hashCode" -> System.identityHashCode(proxy);
                        default -> EquipmentOfArrakis.MOD_ID + " " + name;
                    };
                }
                if (method.isDefault()) return InvocationHandler.invokeDefault(proxy, method, args);
                if (Modifier.isAbstract(method.getModifiers())) {
                    try {
                        callback.call(method, args);
                    } catch (Exception e) {
                        if (!failed) EquipmentOfArrakis.LOGGER.warn("ShieldFX Punchy {} failed", name, e);
                        failed = true;
                    }
                }
                return null;
            };
            register.invoke(null, EquipmentOfArrakis.MOD_ID,
                    Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, handler));
            EquipmentOfArrakis.LOGGER.info("ShieldFX registered with Punchy's {}", name);
        } catch (Throwable e) {
            EquipmentOfArrakis.LOGGER.warn("ShieldFX could not register with Punchy's {}: {}", name, e.toString());
        }
    }

    /** The shimmer for the local player's arms now, or null. Punchy's first-person arms are always theirs. */
    private static ShieldShimmer.@Nullable Frame frame() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (!BodyShimmer.enabled() || player == null || player.isSpectator()) return null;
        return ShieldShimmer.frame(player.getUUID());
    }

    /** Called every frame as (player, leftArm, out): one layer of the wash colour, at full light. */
    private static void wash(Method declared, Object[] args) throws Exception {
        ShieldShimmer.Frame frame = frame();
        if (frame == null) return;
        Object out = args[2];
        find(declared.getParameterTypes()[2], out, "add", String.class, int.class, boolean.class)
                .invoke(out, WHITE, frame.washColour(), true);
        // All we can know here is that Punchy asked and took the layer.
        BodyShimmer.log("punchy-wash(layer-handed-over)", (boolean) args[1] ? "left_arm" : "right_arm");
    }

    /** Called with an object describing the arm Punchy is drawing. */
    private static void stripe(Method declared, Object[] args) throws Exception {
        ShieldShimmer.Frame frame = frame();
        if (frame == null || !ClientConfig.punchyStripe()) return;
        Class<?> type = declared.getParameterTypes()[0];
        Object arm = args[0];
        PoseStack pose = (PoseStack) find(type, arm, "poseStack").invoke(arm);
        ModelPart part = (ModelPart) find(type, arm, "armPart").invoke(arm);
        SubmitNodeCollector sink = (SubmitNodeCollector) find(type, arm, "sink").invoke(arm);
        boolean left = (boolean) find(type, arm, "leftArm").invoke(arm);
        ShimmerDraw.part(sink.order(1), pose, new Matrix4f(),
                List.of(new ShimmerPass(ShimmerTypes.PLAIN, ShieldShimmer.bodyStripe(), frame.stripeColour())), part);
        BodyShimmer.log("punchy-stripe", left ? "left_arm" : "right_arm");
    }

    /** A public method on the declared parameter type, or failing that on the object passed. */
    private static Method find(Class<?> declared, Object target, String name, Class<?>... parameters)
            throws NoSuchMethodException {
        try {
            return declared.getMethod(name, parameters);
        } catch (NoSuchMethodException e) {
            Method method = target.getClass().getMethod(name, parameters);
            method.setAccessible(true);
            return method;
        }
    }
}

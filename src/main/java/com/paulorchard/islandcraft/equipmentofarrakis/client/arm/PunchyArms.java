package com.paulorchard.islandcraft.equipmentofarrakis.client.arm;

import com.mojang.blaze3d.vertex.PoseStack;
import com.paulorchard.islandcraft.equipmentofarrakis.EquipmentOfArrakis;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.entity.HumanoidArm;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Proxy;
import java.util.Arrays;

/**
 * The two arm routes in Punchy!'s publicly documented API (https://wiki.punchymod.com/punchy/api), called by
 * name only. Written from that page; nothing here comes from the mod's files.
 */
final class PunchyArms {
    private static final String API = "punchy.api.PunchyApi";
    private static boolean failed;

    private PunchyArms() {}

    static String apiVersion() {
        try {
            return String.valueOf(Class.forName(API).getMethod("version").invoke(null));
        } catch (NoSuchMethodException e) {
            return "1";
        } catch (Throwable e) {
            return "unknown";
        }
    }

    static void register() {
        if (!OtherMods.punchyPresent()) return;
        listen("armOverlays", PunchyArms::overlays);
        listen("drawOnArm", PunchyArms::drawOnArm);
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

    /** Called as (player, leftArm, out): we add one layer; Punchy draws it. */
    private static void overlays(Method declared, Object[] args) throws Exception {
        if (ArmShimmer.method() != ArmShimmer.Method.PUNCHY) return;
        Object out = args[2];
        find(declared.getParameterTypes()[2], out, "add", String.class, int.class, boolean.class)
                .invoke(out, ArmShimmer.WHITE.toString(), ArmShimmer.overlayColour(), true);
        // All we can know here is that Punchy asked and took the layer.
        ArmShimmer.drewArm("punchy(layer-handed-over)", (boolean) args[1] ? HumanoidArm.LEFT : HumanoidArm.RIGHT);
    }

    /** Called with an object describing the arm Punchy is drawing. */
    private static void drawOnArm(Method declared, Object[] args) throws Exception {
        if (ArmShimmer.method() != ArmShimmer.Method.PUNCHY_DRAW) return;
        Class<?> type = declared.getParameterTypes()[0];
        Object arm = args[0];
        PoseStack pose = (PoseStack) find(type, arm, "poseStack").invoke(arm);
        ModelPart part = (ModelPart) find(type, arm, "armPart").invoke(arm);
        SubmitNodeCollector sink = (SubmitNodeCollector) find(type, arm, "sink").invoke(arm);
        int overlay = (int) find(type, arm, "overlay").invoke(arm);
        boolean left = (boolean) find(type, arm, "leftArm").invoke(arm);
        sink.order(1).submitModelPart(part, pose, RenderTypes.entityTranslucentEmissive(ArmShimmer.WHITE),
                LightCoordsUtil.FULL_BRIGHT, overlay, null, ArmShimmer.overlayColour(), null);
        ArmShimmer.drewArm(ArmShimmer.Method.PUNCHY_DRAW.id, left ? HumanoidArm.LEFT : HumanoidArm.RIGHT);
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

package com.paulorchard.islandcraft.equipmentofarrakis.client.shimmer;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.paulorchard.islandcraft.equipmentofarrakis.EquipmentOfArrakis;
import org.lwjgl.system.MemoryUtil;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;

/**
 * Sodium draws model parts by computing the vertices itself and handing them over in one block, with arithmetic that
 * differs very slightly from vanilla's. The shimmer's depth test is exact, so its positions have to come the same way
 * or it breaks up into speckles. This makes a consumer that also is a Sodium {@code VertexBufferWriter}, found by
 * name so that there is no dependency.
 */
public final class SodiumWriting {
    private static final String WRITER = "net.caffeinemc.mods.sodium.api.vertex.buffer.VertexBufferWriter";
    /** The interface, or null without Sodium. */
    private static final Class<?> TYPE = find();

    private static boolean failed;

    private SodiumWriting() {}

    private static Class<?> find() {
        try {
            Class<?> type = Class.forName(WRITER, false, SodiumWriting.class.getClassLoader());
            EquipmentOfArrakis.LOGGER.info("ShieldFX: drawing the shimmer through Sodium's vertex writer");
            return type;
        } catch (ClassNotFoundException e) {
            return null;
        }
    }

    /** {@code consumer} itself without Sodium; with it, the same consumer accepting Sodium's blocks too. */
    static VertexConsumer wrap(VertexConsumer consumer) {
        if (TYPE == null || failed) return consumer;
        try {
            return proxy(TYPE, consumer);
        } catch (IllegalArgumentException | LinkageError e) {
            // Speckles are better than a crash.
            failed = true;
            EquipmentOfArrakis.LOGGER.warn("ShieldFX: could not use Sodium's vertex writer", e);
            return consumer;
        }
    }

    static VertexConsumer proxy(Class<?> writer, VertexConsumer consumer) {
        InvocationHandler handler = (self, method, args) -> {
            if (method.getDeclaringClass() == writer) {
                if (!method.getName().equals("push")) return true; // canUseIntrinsics
                // push(stack, address, vertex count, format); a position leads each vertex.
                read(consumer, (long) args[1], (int) args[2], ((VertexFormat) args[3]).getVertexSize());
                return null;
            }
            try {
                return method.invoke(consumer, args);
            } catch (InvocationTargetException e) {
                throw e.getCause();
            }
        };
        return (VertexConsumer) Proxy.newProxyInstance(writer.getClassLoader(),
                new Class<?>[] {VertexConsumer.class, writer}, handler);
    }

    private static void read(VertexConsumer consumer, long address, int count, int stride) {
        for (int i = 0; i < count; i++) {
            long at = address + (long) i * stride;
            consumer.addVertex(MemoryUtil.memGetFloat(at), MemoryUtil.memGetFloat(at + 4), MemoryUtil.memGetFloat(at + 8));
        }
    }
}

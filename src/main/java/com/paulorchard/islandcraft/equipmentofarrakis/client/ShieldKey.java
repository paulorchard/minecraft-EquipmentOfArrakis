package com.paulorchard.islandcraft.equipmentofarrakis.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.paulorchard.islandcraft.equipmentofarrakis.EquipmentOfArrakis;
import com.paulorchard.islandcraft.equipmentofarrakis.network.ShieldTogglePayload;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

/** H asks the server to toggle the shield. */
final class ShieldKey {
    private static final KeyMapping.Category CATEGORY = new KeyMapping.Category(EquipmentOfArrakis.id("shield"));
    private static final KeyMapping TOGGLE = new KeyMapping(
            "key." + EquipmentOfArrakis.MOD_ID + ".shield_toggle", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, CATEGORY);

    private static boolean wasDown;

    private ShieldKey() {}

    static void register(IEventBus modBus, IEventBus gameBus) {
        modBus.addListener((RegisterKeyMappingsEvent event) -> {
            event.registerCategory(CATEGORY);
            event.register(TOGGLE);
        });
        gameBus.addListener((ClientTickEvent.Post event) -> {
            boolean pressed = false;
            while (TOGGLE.consumeClick()) pressed = true;
            // A held key repeats its click; only the first of a press counts.
            if (pressed && !wasDown && Minecraft.getInstance().player != null) {
                ClientPacketDistributor.sendToServer(ShieldTogglePayload.INSTANCE);
            }
            wasDown = TOGGLE.isDown();
        });
    }
}

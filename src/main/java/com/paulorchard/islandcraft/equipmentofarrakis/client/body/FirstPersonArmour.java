package com.paulorchard.islandcraft.equipmentofarrakis.client.body;

import com.paulorchard.islandcraft.equipmentofarrakis.EquipmentOfArrakis;
import com.paulorchard.islandcraft.equipmentofarrakis.client.ClientConfig;
import com.paulorchard.islandcraft.equipmentofarrakis.client.OtherMods;
import com.paulorchard.islandcraft.equipmentofarrakis.client.shimmer.ShieldShimmer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/**
 * Armour on the first-person arms. Vanilla draws none there; this catches armour that something else draws there
 * through vanilla's own equipment renderer, and only that.
 *
 * <p>It applies only while the first-person hands are being drawn, only to a stack equal to one the local player is
 * wearing, and never to what is already drawn through a shimmering collector.
 */
public final class FirstPersonArmour {
    /** Hand frames with a chest piece on, after which silence from the hook is worth a line. */
    private static final int FRAMES_BEFORE_SAYING_NOT = 300;
    private static final EquipmentSlot[] WORN =
            {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    /** How deep inside vanilla's hand drawing we are; zero outside it. */
    private static int depth;
    private static int quietFrames;
    private static boolean saidRan;
    private static boolean saidNot;

    private FirstPersonArmour() {}

    public static void enterHands() {
        if (depth++ > 0 || saidRan || saidNot) return;
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && Minecraft.getInstance().options.getCameraType().isFirstPerson()
                && !player.getItemBySlot(EquipmentSlot.CHEST).isEmpty()
                && ShieldShimmer.frame(player.getUUID()) != null
                && ++quietFrames >= FRAMES_BEFORE_SAYING_NOT) {
            saidNot = true;
            EquipmentOfArrakis.LOGGER.info("ShieldFX armour hook has NOT run in the first-person hand pass (punchy={})",
                    punchy());
        }
    }

    public static void leaveHands() {
        depth--;
    }

    static void logAgain() {
        quietFrames = 0;
        saidRan = false;
        saidNot = false;
    }

    /** Called as vanilla's equipment renderer is asked to draw {@code stack}: the collector it should draw into. */
    public static SubmitNodeCollector wrap(SubmitNodeCollector out, ItemStack stack) {
        // Already shimmering: the player model's own armour, or arms drawn through the API.
        if (depth <= 0 || BodyShimmer.shimmering(out)) return out;
        LocalPlayer player = Minecraft.getInstance().player;
        SubmitNodeCollector result = out;
        if (player != null && ClientConfig.firstPersonArmour() && wearing(player, stack)) {
            result = BodyShimmer.wrapArms(out, "armour-hook");
        }
        if (!saidRan) {
            saidRan = true;
            EquipmentOfArrakis.LOGGER.info("ShieldFX armour hook ran in the first-person hand pass (punchy={}): {}",
                    punchy(), result == out ? "no shimmer added" : "shimmer added");
        }
        return result;
    }

    /** Equality, not identity: what is drawn is often a copy of what is worn. */
    private static boolean wearing(LocalPlayer player, ItemStack stack) {
        if (stack.isEmpty()) return false;
        for (EquipmentSlot slot : WORN) {
            if (ItemStack.matches(player.getItemBySlot(slot), stack)) return true;
        }
        return false;
    }

    private static String punchy() {
        return OtherMods.punchyPresent() ? "present" : "absent";
    }
}

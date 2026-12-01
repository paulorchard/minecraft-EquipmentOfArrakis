package com.paulorchard.islandcraft.equipmentofarrakis.client;

import com.paulorchard.islandcraft.equipmentofarrakis.EquipmentOfArrakis;
import com.paulorchard.islandcraft.equipmentofarrakis.item.EquipmentItems;
import com.paulorchard.islandcraft.equipmentofarrakis.item.ShieldBatteryItem;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import top.theillusivec4.curios.api.CuriosApi;

/** The worn battery's charge, above the XP level. The look is the one Water of Arrakis 0.4.0 had. */
final class PowerNumber {
    private static final int TOP = 48;
    private static final int COLOUR = 0xFF46D6C8;
    private static final int BLACK = 0xFF000000;

    private PowerNumber() {}

    static void register(IEventBus modBus) {
        modBus.addListener((RegisterGuiLayersEvent event) -> event.registerAbove(
                VanillaGuiLayers.EXPERIENCE_LEVEL, EquipmentOfArrakis.id("power_number"), PowerNumber::render));
    }

    private static void render(GuiGraphicsExtractor graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        // Vanilla's condition for the health and food layers: survival or adventure, HUD not hidden.
        if (!ClientConfig.showPowerNumber() || player == null || minecraft.options.hideGui
                || minecraft.gameMode == null || !minecraft.gameMode.canHurtPlayer()) {
            return;
        }
        ItemStack worn = CuriosApi.getCuriosInventory(player)
                .flatMap(inventory -> inventory.getStacksHandler(EquipmentItems.BATTERY_SLOT))
                .map(handler -> handler.getSlots() > 0 ? handler.getStacks().getStackInSlot(0) : ItemStack.EMPTY)
                .orElse(ItemStack.EMPTY);
        if (!(worn.getItem() instanceof ShieldBatteryItem battery)) return;

        Font font = minecraft.font;
        String text = Integer.toString(battery.charge(worn));
        int x = (graphics.guiWidth() - font.width(text)) / 2;
        int y = graphics.guiHeight() - TOP;
        graphics.text(font, text, x + 1, y, BLACK, false);
        graphics.text(font, text, x - 1, y, BLACK, false);
        graphics.text(font, text, x, y + 1, BLACK, false);
        graphics.text(font, text, x, y - 1, BLACK, false);
        graphics.text(font, text, x, y, COLOUR, false);
    }
}

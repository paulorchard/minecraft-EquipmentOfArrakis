package com.paulorchard.islandcraft.equipmentofarrakis.item;

import com.paulorchard.islandcraft.equipmentofarrakis.EquipmentOfArrakis;
import com.paulorchard.islandcraft.equipmentofarrakis.core.BatterySpec;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.function.Consumer;

/** Holds the shield's power. The charge is on the stack; a stack without one is full. */
public class ShieldBatteryItem extends Item {
    private static final int BAR_WIDTH = 13;
    private static final int BAR_COLOUR = 0x46D6C8;

    private final BatterySpec spec;

    public ShieldBatteryItem(Properties properties, BatterySpec spec) {
        super(properties);
        this.spec = spec;
    }

    public BatterySpec spec() {
        return spec;
    }

    public int charge(ItemStack stack) {
        return spec.clamp(stack.getOrDefault(EquipmentItems.CHARGE.get(), spec.capacity()));
    }

    /** Writes only a change. */
    public void charge(ItemStack stack, int charge) {
        int next = spec.clamp(charge);
        if (next != charge(stack)) stack.set(EquipmentItems.CHARGE.get(), next);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(BAR_WIDTH * charge(stack) / (float) spec.capacity());
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return BAR_COLOUR;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
            Consumer<Component> builder, TooltipFlag flag) {
        builder.accept(Component.translatable("item." + EquipmentOfArrakis.MOD_ID + ".arrakis_shield_battery.charge",
                charge(stack), spec.capacity()).withStyle(ChatFormatting.GRAY));
    }
}

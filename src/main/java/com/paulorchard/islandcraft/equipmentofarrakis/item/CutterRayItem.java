package com.paulorchard.islandcraft.equipmentofarrakis.item;

import com.paulorchard.islandcraft.equipmentofarrakis.core.CutterRay;
import com.paulorchard.islandcraft.equipmentofarrakis.server.CutterRayServer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.UseEffects;
import net.minecraft.world.level.Level;

/**
 * The Cutter Ray: a long right-click hold, no use animation. Holding is the use; what it does is in
 * {@link CutterRayServer}, which watches the player's use every tick. Nothing here cuts anything.
 */
public final class CutterRayItem extends Item {
    public CutterRayItem(Properties properties) {
        // Walking and sprinting as normal while it is held down (the default use slows to a fifth).
        super(properties.component(DataComponents.USE_EFFECTS, new UseEffects(true, false, 1.0F)));
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        ItemStack worn = EquipmentItems.worn(player, EquipmentItems.BATTERY_SLOT);
        boolean battery = worn.getItem() instanceof ShieldBatteryItem;
        int charge = worn.getItem() instanceof ShieldBatteryItem item ? item.charge(worn) : 0;
        if (!CutterRay.canStart(battery, charge)) {
            if (player instanceof ServerPlayer server) CutterRayServer.refuse(server, battery, charge);
            return InteractionResult.FAIL;
        }
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity user) {
        return CutterRay.USE_TICKS;
    }
}

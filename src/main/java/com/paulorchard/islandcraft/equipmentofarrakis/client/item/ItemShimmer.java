package com.paulorchard.islandcraft.equipmentofarrakis.client.item;

import com.paulorchard.islandcraft.equipmentofarrakis.EquipmentOfArrakis;
import com.paulorchard.islandcraft.equipmentofarrakis.client.OtherMods;
import com.paulorchard.islandcraft.equipmentofarrakis.client.ShieldControls;
import com.paulorchard.islandcraft.equipmentofarrakis.client.shimmer.ShieldShimmer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ModelEvent;
import org.jspecify.annotations.Nullable;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * The held-item shimmer: whether it is switched on, which resolved items it goes on, and one log line for each new
 * combination.
 */
public final class ItemShimmer {
    /** Items listed here never shimmer. */
    private static final TagKey<Item> NO_SHIMMER =
            TagKey.create(Registries.ITEM, EquipmentOfArrakis.id("no_shield_shimmer"));

    private static final Set<String> logged = new HashSet<>();
    private static boolean enabled = true;

    private ItemShimmer() {}

    public static void register(IEventBus modBus) {
        modBus.addListener((ModelEvent.ModifyBakingResult event) ->
                event.getBakingResult().itemStackModels().replaceAll((id, model) -> new ShimmerModel(model)));
    }

    public static boolean enabled() {
        return enabled;
    }

    public static void setEnabled(boolean on) {
        enabled = on;
        logged.clear();
        EquipmentOfArrakis.LOGGER.info("ShieldFX item {}", on ? "on" : "off");
    }

    static boolean shimmers(ItemStack item) {
        return enabled && !item.is(NO_SHIMMER);
    }

    /**
     * The player with a shield who holds the item a render state is being resolved for, in a hand and in the world;
     * null for anything else.
     */
    static @Nullable UUID holder(ItemStack item, ItemDisplayContext context, @Nullable ItemOwner owner) {
        if (ShieldShimmer.inGui() || item.isEmpty()) return null;
        boolean first = context.firstPerson();
        boolean third = context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND
                || context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
        if (!first && !third) return null;
        Player player;
        if (owner == null) {
            // Only the local view is first person, so a caller that names no owner there means this player.
            player = first ? Minecraft.getInstance().player : null;
        } else {
            player = owner.asLivingEntity() instanceof Player holding ? holding : null;
        }
        if (player == null || player.isSpectator() || ShieldControls.stateOf(player.getUUID()) == null) return null;
        return player.getUUID();
    }

    /** {@code event} is "attached" (a layer went into a render state) or "drew" (it was submitted). */
    static void log(String event, String item, ItemDisplayContext context, boolean named) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;
        HumanoidArm arm = context.leftHand() ? HumanoidArm.LEFT : HumanoidArm.RIGHT;
        InteractionHand hand = arm == player.getMainArm() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        String line = event
                + " hand=" + (hand == InteractionHand.MAIN_HAND ? "main" : "off")
                + "(" + arm.name().toLowerCase(Locale.ROOT) + ")"
                + " item=" + item
                + " context=" + context.name().toLowerCase(Locale.ROOT)
                + " owner=" + (named ? "player" : "none")
                + " " + OtherMods.view(player);
        if (logged.add(line)) EquipmentOfArrakis.LOGGER.info("ShieldFX item {}", line);
    }
}

package com.paulorchard.islandcraft.equipmentofarrakis.item;

import com.paulorchard.islandcraft.equipmentofarrakis.EquipmentOfArrakis;
import com.paulorchard.islandcraft.equipmentofarrakis.core.BatterySpec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import top.theillusivec4.curios.api.CuriosSlotTypes;

import java.util.function.Function;

/** The two items, the battery's charge, and what the two Curios slots accept. */
public final class EquipmentItems {
    /** Curios slot ids. */
    public static final String SHIELD_SLOT = "arrakis_shield";
    public static final String BATTERY_SLOT = "arrakis_battery";

    private static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(Registries.ITEM, EquipmentOfArrakis.MOD_ID);
    private static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, EquipmentOfArrakis.MOD_ID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> CHARGE =
            COMPONENTS.registerComponentType("charge", builder -> builder
                    .persistent(ExtraCodecs.NON_NEGATIVE_INT)
                    .networkSynchronized(ByteBufCodecs.VAR_INT));

    public static final DeferredHolder<Item, HoltzmanShieldItem> SHIELD =
            item("arrakis_holtzman_shield", HoltzmanShieldItem::new);
    public static final DeferredHolder<Item, ShieldBatteryItem> BATTERY =
            item("arrakis_shield_battery", properties -> new ShieldBatteryItem(properties, BatterySpec.SHIELD_BATTERY));

    public static final DeferredHolder<Item, CutterRayItem> CUTTER_RAY =
            item("arrakis_cutter_ray", CutterRayItem::new);

    private EquipmentItems() {}

    /** What is worn in the first place of one of our slots, on either side. */
    public static net.minecraft.world.item.ItemStack worn(net.minecraft.world.entity.player.Player player, String slot) {
        return top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(player)
                .flatMap(inventory -> inventory.getStacksHandler(slot))
                .map(handler -> handler.getSlots() > 0 ? handler.getStacks().getStackInSlot(0)
                        : net.minecraft.world.item.ItemStack.EMPTY)
                .orElse(net.minecraft.world.item.ItemStack.EMPTY);
    }

    private static <T extends Item> DeferredHolder<Item, T> item(String name, Function<Item.Properties, T> make) {
        return ITEMS.register(name, (Identifier id) -> make.apply(
                new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).stacksTo(1)));
    }

    public static void register(IEventBus modBus) {
        COMPONENTS.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() != CreativeModeTabs.COMBAT) return;
            event.accept(SHIELD.get());
            event.accept(BATTERY.get());
            event.accept(CUTTER_RAY.get());
        });
        // The validator of our two slots: only what is tagged curios:<slot id>. The "tag" validator of Curios would
        // also let in anything tagged curios:curio.
        CuriosSlotTypes.registerPredicate(EquipmentOfArrakis.id("own_tag"), (slot, stack) -> stack.is(
                TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("curios", slot.identifier()))));
    }
}

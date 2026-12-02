package com.paulorchard.islandcraft.equipmentofarrakis.client.item;

import com.paulorchard.islandcraft.equipmentofarrakis.EquipmentOfArrakis;
import com.paulorchard.islandcraft.equipmentofarrakis.core.CutterRay;
import com.paulorchard.islandcraft.equipmentofarrakis.item.EquipmentItems;
import com.paulorchard.islandcraft.equipmentofarrakis.item.ShieldBatteryItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ModelEvent;
import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;

/**
 * The beam. It is one more layer of the Cutter Ray's own held model: a 3 pixel white cuboid (its own model, bright by
 * {@code light_emission}) that starts at the end face of the device and runs along the device's long side. It is
 * stretched to the range, and because it is a layer of the item it moves with the pose, in every view and for every
 * player, with no pose maths. It is added while its holder is using the ray, and the held model is not resolved at
 * all when the death view hides the gear, so the beam goes with it. It is outside the shield's shimmer wrapper.
 */
public final class CutterBeam {
    private static final Identifier RAY = EquipmentOfArrakis.id("arrakis_cutter_ray");
    private static final Identifier BEAM = EquipmentOfArrakis.id("arrakis_cutter_beam");
    /** Where the beam model starts and how long it is, in pixels: its model file, {@code arrakis_cutter_beam.json}. */
    private static final float BEAM_START = 17.33F;
    private static final float BEAM_MODEL_LENGTH = 12;

    private static ItemModel rawBeam;

    private CutterBeam() {}

    public static void register(IEventBus modBus) {
        // The beam's own model, before the shimmer wraps every model; then the ray's, after.
        modBus.addListener(EventPriority.HIGHEST, (ModelEvent.ModifyBakingResult event) ->
                rawBeam = event.getBakingResult().itemStackModels().get(BEAM));
        modBus.addListener(EventPriority.LOWEST, (ModelEvent.ModifyBakingResult event) -> {
            var models = event.getBakingResult().itemStackModels();
            ItemModel ray = models.get(RAY);
            if (ray == null || rawBeam == null) {
                EquipmentOfArrakis.LOGGER.warn("Cutter Ray beam: model missing (ray {}, beam {})", ray != null,
                        rawBeam != null);
                return;
            }
            models.put(RAY, new RayModel(ray, rawBeam));
        });
    }

    /** The holder is firing: using the ray, and for the local player, with a battery that has power. */
    private static boolean firing(ItemStack item, ItemDisplayContext context, @Nullable ItemOwner owner) {
        boolean first = context.firstPerson();
        boolean third = context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND
                || context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
        if (!first && !third) return false;
        LivingEntity holder = owner == null ? (first ? Minecraft.getInstance().player : null) : owner.asLivingEntity();
        if (holder == null || !holder.isUsingItem() || holder.getUsedItemHand() != InteractionHand.MAIN_HAND
                || !holder.getUseItem().is(EquipmentItems.CUTTER_RAY.get())) {
            return false;
        }
        if (holder != Minecraft.getInstance().player) return true;
        ItemStack battery = EquipmentItems.worn(Minecraft.getInstance().player, EquipmentItems.BATTERY_SLOT);
        return battery.getItem() instanceof ShieldBatteryItem cell && cell.charge(battery) > 0;
    }

    private record RayModel(ItemModel box, ItemModel beam) implements ItemModel {
        @Override
        public void update(ItemStackRenderState output, ItemStack item, ItemModelResolver resolver,
                ItemDisplayContext context, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
            int first = output.activeLayerCount;
            box.update(output, item, resolver, context, level, owner, seed);
            if (output.activeLayerCount == first) return;
            boolean on = firing(item, context, owner);
            // Part of the render state's identity, or an entity's held item is not resolved again when the beam
            // comes and goes (the first run showed the beam in first person only).
            output.appendModelIdentityElement(on);
            if (!on) return;
            int added = output.activeLayerCount;
            beam.update(output, item, resolver, context, level, owner, seed);
            // The beam is placed like the device, and stretched along the device's long side from its end face.
            Matrix4f stretch = new Matrix4f()
                    .translate(0, BEAM_START / 16, 0)
                    .scale(1, (float) (CutterRay.RANGE * 16 / BEAM_MODEL_LENGTH), 1)
                    .translate(0, -BEAM_START / 16, 0);
            for (int i = added; i < output.activeLayerCount; i++) {
                ItemStackRenderState.LayerRenderState layer = output.layers[i];
                layer.setItemTransform(output.layers[first].itemTransform);
                layer.setLocalTransform(stretch);
            }
        }
    }
}

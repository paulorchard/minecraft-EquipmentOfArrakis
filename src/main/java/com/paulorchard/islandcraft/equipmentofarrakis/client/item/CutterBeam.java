package com.paulorchard.islandcraft.equipmentofarrakis.client.item;

import com.mojang.blaze3d.vertex.PoseStack;
import com.paulorchard.islandcraft.equipmentofarrakis.EquipmentOfArrakis;
import com.paulorchard.islandcraft.equipmentofarrakis.client.BeamRender;
import com.paulorchard.islandcraft.equipmentofarrakis.client.OtherMods;
import com.paulorchard.islandcraft.equipmentofarrakis.core.BeamGeometry.V3;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ModelEvent;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

import java.util.function.Consumer;

/**
 * The beam, drawn with the device. It is one more layer of the Cutter Ray's held model, so it is submitted with the
 * device's own matrix, in the same pass and with the same projection as the device: its start is the barrel end of
 * the model itself, and follows the pose, the camera, the field of view and the view bobbing with no offsets to tune.
 * Its far end is the point the holder's look ray meets a block:
 *
 * <ul>
 * <li>the device drawn in the world (other players, third person, and the Player Animation Library's first person,
 * which draws the player model in the world): the hit point itself, as seen from the camera;</li>
 * <li>the device drawn by the game's own first-person hand renderer (its own projection, the camera at the origin
 * looking down -Z): the point on the view axis at the hit's distance, which is under the crosshair by construction.</li>
 * </ul>
 */
public final class CutterBeam {
    private static final Identifier RAY = EquipmentOfArrakis.id("arrakis_cutter_ray");
    /** The middle of the barrel's end face in the model: {@code arrakis_cutter_ray.json}, in blocks. */
    private static final Vector3fc BARREL_END = new Vector3f(0.5F, 17.33F / 16, 0.5F);

    private CutterBeam() {}

    public static void register(IEventBus modBus) {
        // After the shimmer has wrapped every model: the beam is outside it.
        modBus.addListener(EventPriority.LOWEST, (ModelEvent.ModifyBakingResult event) -> {
            var models = event.getBakingResult().itemStackModels();
            ItemModel ray = models.get(RAY);
            if (ray == null) {
                EquipmentOfArrakis.LOGGER.warn("Cutter Ray beam: the ray's model is missing");
                return;
            }
            models.put(RAY, new RayModel(ray));
        });
    }

    /** Who holds it and how it is being drawn. */
    private record Held(Player holder, boolean handPass) {}

    private record RayModel(ItemModel box) implements ItemModel {
        @Override
        public void update(ItemStackRenderState output, ItemStack item, ItemModelResolver resolver,
                ItemDisplayContext context, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
            int first = output.activeLayerCount;
            box.update(output, item, resolver, context, level, owner, seed);
            if (output.activeLayerCount == first) return;
            boolean hand = context.firstPerson();
            boolean third = context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND
                    || context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
            LivingEntity living = owner == null ? (hand ? Minecraft.getInstance().player : null) : owner.asLivingEntity();
            boolean on = (hand || third) && living instanceof Player player && player.getMainHandItem().is(item.getItem())
                    && (BeamRender.showing(player) || BeamRender.firing(player)
                    || BeamRender.debug() && player == Minecraft.getInstance().player);
            // Part of the render state's identity, or a held item is not resolved again when the beam comes and goes.
            output.appendModelIdentityElement(on);
            if (!on) return;
            output.setAnimated();
            ItemStackRenderState.LayerRenderState layer = output.newLayer();
            layer.setItemTransform(output.layers[first].itemTransform);
            layer.setupSpecialModel(Renderer.INSTANCE, new Held((Player) living, hand));
        }
    }

    private static final class Renderer implements SpecialModelRenderer<Held> {
        private static final Renderer INSTANCE = new Renderer();

        @Override
        public void submit(@Nullable Held held, PoseStack poseStack, SubmitNodeCollector out, int light, int overlay,
                boolean foil, int outline) {
            Minecraft minecraft = Minecraft.getInstance();
            if (held == null || minecraft.level == null || OtherMods.irisShadowPass()) return;
            Player holder = held.holder();
            boolean local = holder == minecraft.player;
            // The inventory's picture of the player is not in the world.
            if (local && minecraft.screen != null) return;
            float partial = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);
            double grown = BeamRender.grown(holder, partial);
            boolean marker = BeamRender.debug() && local;
            if (grown <= 0 && !marker) return;

            Vector3f start = poseStack.last().pose().transformPosition(BARREL_END, new Vector3f());
            V3 muzzle = new V3(start.x, start.y, start.z);
            BeamRender.Aim aim = BeamRender.aim(holder, partial);
            V3 camera = BeamRender.v(minecraft.gameRenderer.getMainCamera().position());
            V3 far = held.handPass()
                    ? new V3(0, 0, -aim.far().sub(camera).length())
                    : aim.far().sub(camera);
            // Drawn from the viewer, who is at the origin in both passes: no matrix of the device's on it.
            BeamRender.beam(out, new PoseStack(), muzzle, far, grown, !held.handPass(), marker);
        }

        @Override
        public void getExtents(Consumer<Vector3fc> output) {}

        @Override
        public @Nullable Held extractArgument(ItemStack stack) {
            return null;
        }
    }
}

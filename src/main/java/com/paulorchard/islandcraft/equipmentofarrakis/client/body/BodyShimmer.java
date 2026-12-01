package com.paulorchard.islandcraft.equipmentofarrakis.client.body;

import com.mojang.blaze3d.vertex.PoseStack;
import com.paulorchard.islandcraft.equipmentofarrakis.EquipmentOfArrakis;
import com.paulorchard.islandcraft.equipmentofarrakis.client.OtherMods;
import com.paulorchard.islandcraft.equipmentofarrakis.client.ShieldControls;
import com.paulorchard.islandcraft.equipmentofarrakis.client.shimmer.ShieldShimmer;
import com.paulorchard.islandcraft.equipmentofarrakis.client.shimmer.ShimmerDraw;
import com.paulorchard.islandcraft.equipmentofarrakis.client.shimmer.ShimmerTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.ClientAvatarEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RenderArmEvent;
import net.neoforged.neoforge.client.renderstate.AvatarRenderStateModifier;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;
import org.joml.Matrix4f;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * The shimmer on a shielded player's body: the whole player model in the world (third person, and the model PAL draws
 * in first person), vanilla's bare arm, and Punchy's arms.
 */
public final class BodyShimmer {
    /** Set on the render state of a player who has a shield and is being drawn in the world. */
    private static final ContextKey<UUID> SHIELDED = new ContextKey<>(EquipmentOfArrakis.id("shielded"));

    private static final Set<String> logged = new HashSet<>();
    private static boolean enabled = true;

    private BodyShimmer() {}

    public static void register(IEventBus modBus, IEventBus gameBus) {
        modBus.addListener((RegisterRenderStateModifiersEvent event) ->
                event.registerAvatarEntityModifier(new AvatarRenderStateModifier() {
                    @Override
                    public <T extends Avatar & ClientAvatarEntity> void accept(T avatar, AvatarRenderState state) {
                        mark(avatar, state);
                    }
                }));
        // Lowest priority, and not told of cancelled events: a mod that draws the arm itself is left alone.
        gameBus.addListener(EventPriority.LOWEST, BodyShimmer::vanillaArm);
        modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(PunchyShimmer::register));
    }

    public static boolean enabled() {
        return enabled;
    }

    public static void setEnabled(boolean on) {
        enabled = on;
        logged.clear();
        FirstPersonArmour.logAgain();
        EquipmentOfArrakis.LOGGER.info("ShieldFX body {}", on ? "on" : "off");
    }

    /** Only real players with a shield: not mannequins, not spectators, and not the picture in a screen. */
    private static void mark(Avatar avatar, AvatarRenderState state) {
        boolean shielded = avatar instanceof Player player && !player.isSpectator() && !ShieldShimmer.inGui()
                && ShieldControls.stateOf(player.getUUID()) != null;
        state.setRenderData(SHIELDED, shielded ? avatar.getUUID() : null);
    }

    /**
     * Called by the mixin as a living entity is submitted. For a shielded player, returns a collector that adds the
     * shimmer to every model drawn through it; otherwise {@code out} itself.
     *
     * @param poseStack placed at the entity, not yet turned or scaled
     */
    public static SubmitNodeCollector wrap(SubmitNodeCollector out, LivingEntityRenderState state, PoseStack poseStack,
            EntityModel<?> body) {
        UUID player = state.getRenderData(SHIELDED);
        if (player == null || !enabled || out instanceof BodyCollector || OtherMods.irisShadowPass()) return out;
        ShieldShimmer.Frame frame = ShieldShimmer.frame(player);
        if (frame == null) return out;
        String route = OtherMods.palFirstPersonPass(state) ? "pal-first-person" : "player-model";
        // Heights are measured from the entity's own position, in blocks, whatever the limbs do.
        Matrix4f toBody = new Matrix4f(poseStack.last().pose()).invert();
        return new BodyCollector(out, toBody, frame, state.isInvisible ? body : null, false, route);
    }

    /**
     * For the local player's arms drawn by someone else: a collector that adds the shimmer to what is drawn through
     * it, or {@code out} itself when there is nothing to add. The stripe travels along +y of the space the given
     * poses are in.
     */
    public static SubmitNodeCollector wrapArms(SubmitNodeCollector out, String route) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (!enabled || out instanceof BodyCollector || ShieldShimmer.inGui() || OtherMods.irisShadowPass()
                || player == null || player.isSpectator()) {
            return out;
        }
        ShieldShimmer.Frame frame = ShieldShimmer.frame(player.getUUID());
        if (frame == null) return out;
        return new BodyCollector(out, new Matrix4f(), frame, null, player.isInvisible(), route);
    }

    /** Whether this collector already adds the shimmer. */
    static boolean shimmering(SubmitNodeCollector out) {
        return out instanceof BodyCollector;
    }

    /** Vanilla draws a bare arm for an empty main hand and for maps. */
    private static void vanillaArm(RenderArmEvent event) {
        if (!enabled || !(event.getPlayer() instanceof LocalPlayer player) || player.isSpectator()) return;
        ShieldShimmer.Frame frame = ShieldShimmer.frame(player.getUUID());
        if (frame == null) return;
        AbstractClientPlayer avatar = player;
        AvatarRenderer<AbstractClientPlayer> renderer =
                Minecraft.getInstance().getEntityRenderDispatcher().getPlayerRenderer(avatar);
        PlayerModel model = renderer.getModel();
        // Posed by vanilla after this event, and read when drawn.
        ModelPart arm = event.getArm() == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
        // The hand is drawn in view space, so "up" is up the screen.
        ShimmerDraw.part(event.getSubmitNodeCollector(), event.getPoseStack(), new Matrix4f(),
                ShieldShimmer.passes(frame, ShieldShimmer.bodyStripe(), ShimmerTypes.PLAIN), arm);
        log("first-person-arm", event.getArm() == HumanoidArm.RIGHT ? "right_arm" : "left_arm");
    }

    /** Logs a route the first time it draws this thing in this view. */
    static void log(String route, String what) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;
        String line = "route=" + route + " what=" + what + " " + OtherMods.view(player);
        if (logged.add(line)) EquipmentOfArrakis.LOGGER.info("ShieldFX body drew {}", line);
    }
}

package com.paulorchard.islandcraft.equipmentofarrakis.client;

import com.paulorchard.islandcraft.equipmentofarrakis.EquipmentOfArrakis;
import com.paulorchard.islandcraft.equipmentofarrakis.client.worm.WormAttack;
import com.paulorchard.islandcraft.equipmentofarrakis.core.HeldPose;
import com.paulorchard.islandcraft.equipmentofarrakis.item.EquipmentItems;
import com.zigythebird.playeranim.animation.PlayerAnimResources;
import com.zigythebird.playeranim.animation.PlayerAnimationController;
import com.zigythebird.playeranim.animation.PlayerRawAnimationBuilder;
import com.zigythebird.playeranim.api.PlayerAnimationAccess;
import com.zigythebird.playeranim.api.PlayerAnimationFactory;
import com.zigythebird.playeranimcore.animation.AnimationData;
import com.zigythebird.playeranimcore.animation.RawAnimation;
import com.zigythebird.playeranimcore.animation.layered.modifier.AbstractModifier;
import com.zigythebird.playeranimcore.animation.layered.modifier.MirrorModifier;
import com.zigythebird.playeranimcore.api.firstPerson.FirstPersonConfiguration;
import com.zigythebird.playeranimcore.api.firstPerson.FirstPersonMode;
import com.zigythebird.playeranimcore.bones.PlayerAnimBone;
import com.zigythebird.playeranimcore.enums.PlayState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.joml.Vector3f;

/**
 * The Cutter Ray's held pose, played on every player who holds it in the main hand, through Player Animation Library.
 * The whole pose is the animation file {@code player_animations/cutter_ray_hold.json}; this only says when it is on
 * and how much of it shows. Loads PAL classes: touch it only when PAL is there.
 */
final class CutterPose {
    /** The name inside the animation file. */
    static final Identifier ANIMATION = EquipmentOfArrakis.id("cutter_ray_hold");
    private static final Identifier LAYER = EquipmentOfArrakis.id("cutter_ray");
    /** Above cosmetic emotes, below Weapons of Arrakis's block and stab (1500). */
    private static final int PRIORITY = 1400;

    private static boolean warnedMissing;

    private CutterPose() {}

    static void register(IEventBus modBus, IEventBus gameBus) {
        modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(
                () -> PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(LAYER, PRIORITY, Layer::new)));
        // Before the player's own tick, in which the library ticks its layers and takes over the first person:
        // a pose started here is on screen from the next frame, with no empty hand before it.
        gameBus.addListener(CutterPose::tick);
        gameBus.addListener(CutterPose::onClick);
        // A respawn is a new player object: the old one's pose goes with it.
        gameBus.addListener((ClientPlayerNetworkEvent.Clone event) -> {
            Layer layer = layer(event.getOldPlayer());
            if (layer != null && layer.state.drawing()) {
                layer.state.reset();
                layer.take();
                EquipmentOfArrakis.LOGGER.info("CutterRay pose stopped (respawn: the old player is gone)");
            }
        });
        gameBus.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> {
            Layer layer = event.getPlayer() == null ? null : layer(event.getPlayer());
            if (layer != null && layer.state.drawing()) {
                layer.state.reset();
                layer.take();
                EquipmentOfArrakis.LOGGER.info("CutterRay pose stopped (logout)");
            }
        });
    }

    private static Layer layer(Avatar avatar) {
        return PlayerAnimationAccess.getPlayerAnimationLayer(avatar, LAYER) instanceof Layer layer ? layer : null;
    }

    /** Whether the pose is on the local player: what Punchy is asked to step aside for. */
    static boolean onLocalPlayer() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return false;
        Layer layer = layer(player);
        return layer != null && layer.state.drawing();
    }

    private static void tick(PlayerTickEvent.Pre event) {
        if (!(event.getEntity() instanceof AbstractClientPlayer player)) return;
        Layer layer = layer(player);
        if (layer != null) layer.update(player);
    }

    static boolean holds(Player player) {
        return player.getMainHandItem().is(EquipmentItems.CUTTER_RAY.get());
    }

    /**
     * A left click with the Cutter Ray does nothing: no swing (which would move the arm out of the pose), no mining,
     * no attack. The server refuses them too. A right click already does nothing: the item has no use.
     */
    private static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!event.isAttack() || minecraft.player == null || !holds(minecraft.player)) return;
        event.setCanceled(true);
        event.setSwingHand(false);
        if (minecraft.gameMode != null) minecraft.gameMode.stopDestroyBlock();
    }

    private static String goneReason(AbstractClientPlayer player) {
        if (!player.isAlive()) return "dead";
        if (player.isRemoved()) return "removed";
        if (player.isSpectator()) return "spectator";
        if (WormAttack.gearHidden(player)) return "gear hidden (worm death view)";
        return null;
    }

    private static final class Layer extends PlayerAnimationController {
        final HeldPose state = new HeldPose();
        private final MirrorModifier mirror = new MirrorModifier();

        Layer(Avatar avatar) {
            super(avatar, (controller, data, setter) -> PlayState.STOP); // only what update() triggers
            // The blend is outermost, so it mixes the finished (mirrored) result with the normal pose.
            addModifierLast(new Blend(state));
            addModifierLast(mirror);
            setFirstPersonMode(FirstPersonMode.THIRD_PERSON_MODEL);
            // Otherwise the arms stay in the world and drop out of view on looking up.
            setFirstPersonFollowsCamera(true);
            setFirstPersonConfigurationHandler(controller -> firstPerson(avatar.getMainArm() == HumanoidArm.LEFT));
        }

        /** Both arms, the device in the main hand and the armour; the other hand's item would be in the way. */
        private static FirstPersonConfiguration firstPerson(boolean left) {
            return new FirstPersonConfiguration()
                    .setShowRightArm(true).setShowLeftArm(true)
                    .setShowRightItem(!left).setShowLeftItem(left)
                    .setShowArmor(true);
        }

        void update(AbstractClientPlayer player) {
            mirror.enabled = player.getMainArm() == HumanoidArm.LEFT;
            String gone = goneReason(player);
            HeldPose.Action action = state.tick(new HeldPose.Input(gone != null, holds(player)));
            boolean local = player instanceof LocalPlayer;
            switch (action) {
                case START -> {
                    if (play() && local) EquipmentOfArrakis.LOGGER.info("CutterRay pose started (held in the main hand)");
                }
                case FINISH -> {
                    take();
                    if (local) {
                        EquipmentOfArrakis.LOGGER.info("CutterRay pose stopped (put away, blend over)");
                        // Vanilla's first-person hand returns by rising into view, rather than appearing.
                        Minecraft.getInstance().gameRenderer.itemInHandRenderer.itemUsed(InteractionHand.MAIN_HAND);
                    }
                }
                case STOP -> {
                    take();
                    if (local) EquipmentOfArrakis.LOGGER.info("CutterRay pose stopped ({})", gone);
                }
                case NONE -> {}
            }
        }

        private boolean play() {
            take();
            // Looked up each time, so that a reloaded file is picked up by the next time the item is raised.
            if (!PlayerAnimResources.hasAnimation(ANIMATION)) {
                if (!warnedMissing) {
                    warnedMissing = true;
                    EquipmentOfArrakis.LOGGER.warn("No animation {}; check the resource packs", ANIMATION);
                }
                state.reset();
                return false;
            }
            warnedMissing = false;
            RawAnimation raw = PlayerRawAnimationBuilder.begin().thenPlayAndHold(ANIMATION).build();
            // One tick back: the library ticks once more before the first frame is drawn.
            triggerAnimation(raw, -1);
            return true;
        }

        void take() {
            stopTriggeredAnimation();
            stop();
        }
    }

    /** Mixes the animation with the pose the model already had, by the state's weight. */
    private static final class Blend extends AbstractModifier {
        private final HeldPose state;
        private float partialTick;

        Blend(HeldPose state) {
            this.state = state;
        }

        @Override
        public void setupAnim(AnimationData data) {
            super.setupAnim(data);
            partialTick = data.getPartialTick();
        }

        @Override
        public void get3DTransform(PlayerAnimBone bone) {
            PlayerAnimBone normal = new PlayerAnimBone(bone);
            super.get3DTransform(bone);
            float weight = state.weight(partialTick);
            if (weight >= 1) return;
            mix(bone.position, normal.position, weight);
            mix(bone.rotation, normal.rotation, weight);
            mix(bone.scale, normal.scale, weight);
        }

        private static void mix(Vector3f animated, Vector3f normal, float weight) {
            animated.set(normal.x + (animated.x - normal.x) * weight,
                    normal.y + (animated.y - normal.y) * weight,
                    normal.z + (animated.z - normal.z) * weight);
        }
    }
}

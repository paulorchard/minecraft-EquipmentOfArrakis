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
import org.joml.Matrix3f;
import org.joml.Vector3f;

/**
 * The Cutter Ray's held pose, played on every player who holds it in the main hand, through Player Animation Library.
 * The whole pose is in two animation files; this says when it is on, which of the two shows, how much of it shows, and
 * turns it with the look angle. Loads PAL classes: touch it only when PAL is there.
 */
final class CutterPose {
    /** The names inside the two animation files: every view but the local first person, and that one. */
    static final Identifier ANIMATION = EquipmentOfArrakis.id("cutter_ray_hold");
    static final Identifier ANIMATION_FIRST_PERSON = EquipmentOfArrakis.id("cutter_ray_hold_first_person");
    /**
     * How far the body is shifted in the first-person view, in pixels (sixteenths of a block, the unit of PAL's bone
     * positions); positive raises the model, so the arms and the device come up into the view (0 leaves them below the frame). The one place for it.
     */
    static float firstPersonOffset = 2;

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
     * no attack. The server refuses them too. The right click is the ray itself, and swings nothing.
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

    /** The local player's own first-person camera sees the first-person animation; everyone else, the other. */
    private static boolean firstPersonView(AbstractClientPlayer player) {
        return player instanceof LocalPlayer && Minecraft.getInstance().options.getCameraType().isFirstPerson();
    }

    private static final class Layer extends PlayerAnimationController {
        final HeldPose state = new HeldPose();
        private final MirrorModifier mirror = new MirrorModifier();
        private Identifier playing;

        Layer(Avatar avatar) {
            super(avatar, (controller, data, setter) -> PlayState.STOP); // only what update() triggers
            // The blend is outermost, so it mixes the finished (mirrored) result with the normal pose.
            addModifierLast(new Blend(avatar, state));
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
                    if (play(player) && local) {
                        EquipmentOfArrakis.LOGGER.info("CutterRay pose started (held in the main hand)");
                    }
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
                case NONE -> {
                    // The camera changed between first and third person: the other animation, blended in.
                    if (state.drawing() && playing != null && !playing.equals(wanted(player)) && holds(player)) {
                        state.restart();
                        if (play(player) && local) {
                            EquipmentOfArrakis.LOGGER.info("CutterRay pose switched to the {} animation",
                                    firstPersonView(player) ? "first-person" : "third-person");
                        }
                    }
                }
            }
        }

        private static Identifier wanted(AbstractClientPlayer player) {
            return firstPersonView(player) && PlayerAnimResources.hasAnimation(ANIMATION_FIRST_PERSON)
                    ? ANIMATION_FIRST_PERSON : ANIMATION;
        }

        private boolean play(AbstractClientPlayer player) {
            take();
            Identifier wanted = wanted(player);
            // Looked up each time, so that a reloaded file is picked up by the next time the item is raised.
            if (!PlayerAnimResources.hasAnimation(wanted)) {
                if (!warnedMissing) {
                    warnedMissing = true;
                    EquipmentOfArrakis.LOGGER.warn("No animation {}; check the resource packs", wanted);
                }
                state.reset();
                return false;
            }
            warnedMissing = false;
            playing = wanted;
            RawAnimation raw = PlayerRawAnimationBuilder.begin().thenPlayAndHold(wanted).build();
            // One tick back: the library ticks once more before the first frame is drawn.
            triggerAnimation(raw, -1);
            return true;
        }

        void take() {
            stopTriggeredAnimation();
            stop();
            playing = null;
        }
    }

    /**
     * Mixes the animation with the pose the model already had, by the state's weight, after turning the arms with the
     * look angle. In the first-person view the library already turns the whole model with the camera (we ask it to), so
     * only the third-person views and other players' poses are turned here.
     */
    private static final class Blend extends AbstractModifier {
        private final Avatar avatar;
        private final HeldPose state;
        private float partialTick;
        private boolean firstPersonPass;

        Blend(Avatar avatar, HeldPose state) {
            this.avatar = avatar;
            this.state = state;
        }

        @Override
        public void setupAnim(AnimationData data) {
            super.setupAnim(data);
            partialTick = data.getPartialTick();
            firstPersonPass = data.isFirstPersonPass();
        }

        @Override
        public void get3DTransform(PlayerAnimBone bone) {
            PlayerAnimBone normal = new PlayerAnimBone(bone);
            super.get3DTransform(bone);
            if (firstPersonPass) {
                // What the library's FirstPersonOffsetModifier does: the body, and with it the arms, moves.
                if ("body".equals(bone.getName())) bone.position.y += firstPersonOffset;
            } else if ("right_arm".equals(bone.getName()) || "left_arm".equals(bone.getName())) {
                pitch(bone, (float) Math.toRadians(avatar.getViewXRot(partialTick)));
            }
            float weight = state.weight(partialTick);
            if (weight >= 1) return;
            mix(bone.position, normal.position, weight);
            mix(bone.rotation, normal.rotation, weight);
            mix(bone.scale, normal.scale, weight);
        }

        /**
         * Turns an arm about the line through both shoulders by the look angle (positive looks down): its position
         * about that line and its own turn after it, so that the arms and what they hold move as one. The shoulders are
         * at 2 pixels below the top of the body, and the model's y points down, a bone's up.
         */
        private static void pitch(PlayerAnimBone bone, float angle) {
            float c = (float) Math.cos(angle);
            float s = (float) Math.sin(angle);
            float y = bone.position.y;
            float z = bone.position.z;
            bone.position.y = y * c + z * s;
            bone.position.z = -y * s + z * c;
            Matrix3f turn = new Matrix3f().rotationX(angle)
                    .mul(new Matrix3f().rotationZYX(bone.rotation.z, bone.rotation.y, bone.rotation.x));
            Vector3f angles = turn.getEulerAnglesZYX(new Vector3f());
            bone.rotation.set(angles);
        }

        private static void mix(Vector3f animated, Vector3f normal, float weight) {
            animated.set(normal.x + (animated.x - normal.x) * weight,
                    normal.y + (animated.y - normal.y) * weight,
                    normal.z + (animated.z - normal.z) * weight);
        }
    }
}

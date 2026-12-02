package com.paulorchard.islandcraft.equipmentofarrakis.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.paulorchard.islandcraft.equipmentofarrakis.EquipmentOfArrakis;
import com.paulorchard.islandcraft.equipmentofarrakis.core.BeamGeometry;
import com.paulorchard.islandcraft.equipmentofarrakis.core.BeamGeometry.V3;
import com.paulorchard.islandcraft.equipmentofarrakis.core.BeamRamp;
import com.paulorchard.islandcraft.equipmentofarrakis.core.CutterRay;
import com.paulorchard.islandcraft.equipmentofarrakis.core.CutterTuning;
import com.paulorchard.islandcraft.equipmentofarrakis.item.EquipmentItems;
import com.paulorchard.islandcraft.equipmentofarrakis.item.ShieldBatteryItem;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import org.joml.Vector3fc;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * The beam, drawn in the world for every player who is using the ray: a white square cuboid from a muzzle point placed
 * from the player (not from the model) to the exact point the look ray meets a block, or 5 blocks out in the air, and a
 * small white square on the face that is hit. Drawn when the level's custom geometry is submitted, in the level's
 * pass, so in first person the hand and the device, drawn after the level, are over it.
 */
final class BeamRender {
    private static final int RED = 0xFFFF0000;
    private static final int YELLOW = 0xFFFFFF00;

    /** The debug view: markers at the muzzle and the hit, and a line of text. */
    private static boolean debug;
    private static String debugLine = "";
    /** Per player: how much of its full thickness the beam has, stepped each client tick. */
    private static final Map<UUID, BeamRamp> RAMPS = new HashMap<>();

    private BeamRender() {}

    static void register(IEventBus modBus, IEventBus gameBus) {
        gameBus.addListener(BeamRender::draw);
        gameBus.addListener(BeamRender::tick);
        gameBus.addListener((RegisterClientCommandsEvent event) -> event.getDispatcher().register(
                Commands.literal("arrakis_cutter").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.literal("debug").then(Commands.argument("on", BoolArgumentType.bool())
                                .executes(context -> {
                                    debug = BoolArgumentType.getBool(context, "on");
                                    return 1;
                                })))));
    }

    /** Debug switch for the test harness. */
    static void debug(boolean on) {
        debug = on;
    }

    private static void tick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            RAMPS.clear();
            return;
        }
        double ramp = CutterTuningLoader.get().rampTicks();
        RAMPS.keySet().removeIf(id -> minecraft.level.getPlayerByUUID(id) == null);
        for (AbstractClientPlayer player : minecraft.level.players()) {
            boolean on = firing(player);
            BeamRamp state = RAMPS.get(player.getUUID());
            if (state == null) {
                if (!on) continue;
                state = new BeamRamp();
                RAMPS.put(player.getUUID(), state);
            }
            state.tick(on, ramp);
        }
        if (debug && minecraft.player != null && CutterHold.holds(minecraft.player) && !debugLine.isEmpty()) {
            minecraft.gui.setOverlayMessage(Component.literal(debugLine), false);
        }
    }

    /** The holder is using the ray, may fire, and its gear is on: the beam is drawn. */
    private static boolean firing(Player player) {
        if (!player.isUsingItem() || player.getUsedItemHand() != InteractionHand.MAIN_HAND
                || !player.getUseItem().is(EquipmentItems.CUTTER_RAY.get()) || CutterHold.goneReason(player) != null) {
            return false;
        }
        if (player != Minecraft.getInstance().player) return true;
        ItemStack battery = EquipmentItems.worn(player, EquipmentItems.BATTERY_SLOT);
        return battery.getItem() instanceof ShieldBatteryItem cell && cell.charge(battery) > 0;
    }

    private static int argb(int rgb, double alpha) {
        return ((int) Math.round(Math.max(0, Math.min(1, alpha)) * 255) << 24) | (rgb & 0xFFFFFF);
    }

    private static V3 v(Vec3 vec) {
        return new V3(vec.x, vec.y, vec.z);
    }

    private static V3 v(Vector3fc vec) {
        return new V3(vec.x(), vec.y(), vec.z());
    }

    private static void draw(SubmitCustomGeometryEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) return;
        Camera camera = minecraft.gameRenderer.getMainCamera();
        float partial = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        CutterTuning tuning = CutterTuningLoader.get();
        for (AbstractClientPlayer player : minecraft.level.players()) {
            boolean local = player == minecraft.player;
            boolean markers = debug && local && CutterHold.holds(player) && CutterHold.goneReason(player) == null;
            BeamRamp ramp = RAMPS.get(player.getUUID());
            double grown = ramp == null ? 0 : ramp.factor(partial);
            if (grown <= 0 && !markers) continue;

            V3 eye = v(player.getEyePosition(partial));
            V3 look = v(player.getViewVector(partial));
            Vec3 end = player.getEyePosition(partial).add(player.getViewVector(partial).scale(CutterRay.RANGE));
            BlockHitResult hit = minecraft.level.clip(new ClipContext(player.getEyePosition(partial), end,
                    ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
            boolean hitBlock = hit.getType() == HitResult.Type.BLOCK;
            V3 far = BeamGeometry.hitEnd(eye, look, CutterRay.RANGE, hitBlock ? v(hit.getLocation()) : null);

            boolean first = local && camera.entity() == player && !camera.isDetached();
            V3 muzzle;
            if (first) {
                V3 right = v(camera.leftVector()).mul(-1);
                muzzle = BeamGeometry.firstPersonMuzzle(v(camera.position()), v(camera.forwardVector()),
                        v(camera.upVector()), right, tuning.firstMuzzle());
            } else {
                double yaw = Mth.rotLerp(partial, player.yBodyRotO, player.yBodyRot);
                muzzle = BeamGeometry.thirdPersonMuzzle(eye, tuning.shoulderDrop(), yaw, player.getViewXRot(partial),
                        tuning.thirdMuzzle(), player.getMainArm() == HumanoidArm.LEFT);
            }

            Vec3 origin = camera.position();
            PoseStack pose = event.getPoseStack();
            SubmitNodeCollector out = event.getSubmitNodeCollector();
            if (grown > 0) {
                int glow = argb(tuning.glowColour(), tuning.glowAlpha());
                int impactGlow = argb(tuning.glowColour(), tuning.impactGlowAlpha());
                int white = argb(tuning.coreColour(), 1);
                V3 viewer = v(camera.position());
                V3 tip = far;
                if (!first) {
                    // The third-person front camera sits on the aim line, inside the tube: stop short of it.
                    tip = BeamGeometry.clipBeforeViewer(muzzle, far, viewer, tuning.glowPixels() / 32.0 + 0.15, 0.6);
                }
                // The glow first, as the shell behind the core, so that the white stays white; the core over it.
                if (tuning.glowPixels() > 0) {
                    quads(out, pose, origin, BeamGeometry.backFaces(
                            BeamGeometry.beam(muzzle, tip, tuning.glowPixels() / 16.0 * grown), viewer), glow);
                }
                if (tuning.muzzleGlowPixels() > 0) {
                    quads(out, pose, origin, BeamGeometry.cube(muzzle, tuning.muzzleGlowPixels() / 16.0 * grown), glow);
                }
                quads(out, pose, origin, BeamGeometry.beam(muzzle, tip, tuning.beamPixels() / 16.0 * grown), white);
                if (hitBlock && tip == far) {
                    V3 normal = new V3(hit.getDirection().getStepX(), hit.getDirection().getStepY(),
                            hit.getDirection().getStepZ());
                    if (tuning.impactGlowPixels() > 0) {
                        // A frame round the white square, so that the glow never covers it.
                        quads(out, pose, origin, BeamGeometry.ring(far, normal, tuning.impactGlowPixels() / 16.0 * grown,
                                tuning.impactPixels() / 16.0 * grown, tuning.impactGlowLift()), impactGlow);
                    }
                    quads(out, pose, origin, new V3[][] {BeamGeometry.impact(far, normal,
                            tuning.impactPixels() / 16.0 * grown, tuning.impactLift())}, white);
                }
            }
            if (markers) {
                quads(out, pose, origin, BeamGeometry.cube(muzzle, 0.08), RED);
                quads(out, pose, origin, BeamGeometry.cube(far, 0.08), YELLOW);
                double[] offset = first ? tuning.firstMuzzle() : tuning.thirdMuzzle();
                debugLine = String.format(Locale.ROOT, "%s view | camera %s | hit %.2f blocks%s | muzzle %.2f %.2f %.2f",
                        first ? "first" : "third", minecraft.options.getCameraType(),
                        far.sub(eye).length(), hitBlock ? "" : " (air)", offset[0], offset[1], offset[2]);
            }
        }
    }

    private static void quads(SubmitNodeCollector out, PoseStack pose, Vec3 origin, V3[][] faces, int colour) {
        out.submitCustomGeometry(pose, RenderTypes.debugQuads(), (last, buffer) -> {
            for (V3[] face : faces) {
                for (V3 p : face) {
                    buffer.addVertex(last, (float) (p.x() - origin.x), (float) (p.y() - origin.y),
                            (float) (p.z() - origin.z)).setColor(colour);
                }
            }
        });
    }

    private static void quads(SubmitNodeCollector out, PoseStack pose, Vec3 origin, V3[] face, int colour) {
        quads(out, pose, origin, new V3[][] {face}, colour);
    }
}

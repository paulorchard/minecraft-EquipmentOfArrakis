package com.paulorchard.islandcraft.equipmentofarrakis.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.paulorchard.islandcraft.equipmentofarrakis.core.BeamGeometry;
import com.paulorchard.islandcraft.equipmentofarrakis.core.BeamGeometry.V3;
import com.paulorchard.islandcraft.equipmentofarrakis.core.BeamRamp;
import com.paulorchard.islandcraft.equipmentofarrakis.client.effects.CutterEffectsClient;
import com.paulorchard.islandcraft.equipmentofarrakis.core.CutterEffects;
import com.paulorchard.islandcraft.equipmentofarrakis.core.CutterRay;
import com.paulorchard.islandcraft.equipmentofarrakis.core.MoltenColours;
import com.paulorchard.islandcraft.equipmentofarrakis.core.CutterTuning;
import com.paulorchard.islandcraft.equipmentofarrakis.item.EquipmentItems;
import com.paulorchard.islandcraft.equipmentofarrakis.item.ShieldBatteryItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.paulorchard.islandcraft.equipmentofarrakis.core.BeamPath;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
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
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * The beam's two halves. The beam itself is drawn with the device, as a layer of its held model
 * ({@code client/item/CutterBeam}): it starts at the device's own barrel end, wherever the pose, the camera, the
 * field of view and the view bobbing have put it, and ends at the point the holder's look ray meets a block. Here
 * are the parts both halves share (who is firing, the ramp, the hit, the drawing), and what stays in the world: the
 * white square and its glow on the face that is hit.
 */
public final class BeamRender {
    private static final int RED = 0xFFFF0000;
    private static final int YELLOW = 0xFFFFFF00;
    /** The heat glow's hot centre, as a share of its width. */
    private static final double HOT_CENTRE = 0.35;
    /** The hot centre's opacity, times the glow's. */
    private static final double HOT_CENTRE_ALPHA = 1.6;

    /** The debug view: markers at the muzzle and the hit, and a line of text. */
    private static boolean debug;
    /** Per player: how much of its full thickness the beam has, stepped each client tick. */
    private static final Map<UUID, BeamRamp> RAMPS = new HashMap<>();

    /** Where a holder's look ray ends, in the world: a block's face, or the range in the air. */
    public record Aim(V3 eye, V3 far, @Nullable V3 normal) {
        public boolean hitBlock() {
            return normal != null;
        }
    }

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

    public static void debug(boolean on) {
        debug = on;
    }

    public static boolean debug() {
        return debug;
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
        if (debug && minecraft.player != null && CutterHold.holds(minecraft.player)) {
            Aim aim = aim(minecraft.player, 1);
            minecraft.gui.setOverlayMessage(Component.literal(String.format(Locale.ROOT,
                    "camera %s | hit %.2f blocks%s | beam %.0f%% | heat %.0f%% | particles %d",
                    minecraft.options.getCameraType(), aim.far().sub(aim.eye()).length(), aim.hitBlock() ? "" : " (air)",
                    grown(minecraft.player, 1) * 100, CutterEffectsClient.heat(minecraft.player, 1) * 100,
                    CutterEffectsClient.live(minecraft.player))), false);
        }
    }

    /** The holder is using the ray, may fire, and its gear is on. */
    public static boolean firing(Player player) {
        if (!player.isUsingItem() || player.getUsedItemHand() != InteractionHand.MAIN_HAND
                || !player.getUseItem().is(EquipmentItems.CUTTER_RAY.get()) || CutterHold.goneReason(player) != null) {
            return false;
        }
        if (player != Minecraft.getInstance().player) return true;
        ItemStack battery = EquipmentItems.worn(player, EquipmentItems.BATTERY_SLOT);
        return battery.getItem() instanceof ShieldBatteryItem cell && cell.charge(battery) > 0;
    }

    /** How much of its full thickness this player's beam has now: 0 is none, 1 is all. */
    public static double grown(Player player, double partial) {
        BeamRamp ramp = RAMPS.get(player.getUUID());
        return ramp == null ? 0 : ramp.factor(partial);
    }

    /** The beam, or its last shrinking ticks, is to be drawn for this player. */
    public static boolean showing(Player player) {
        BeamRamp ramp = RAMPS.get(player.getUUID());
        return ramp != null && ramp.visible();
    }

    public static V3 v(Vec3 vec) {
        return new V3(vec.x, vec.y, vec.z);
    }

    public static Aim aim(Player player, float partial) {
        Vec3 from = player.getEyePosition(partial);
        Vec3 look = player.getViewVector(partial);
        BlockHitResult hit = player.level().clip(new ClipContext(from, from.add(look.scale(CutterRay.RANGE)),
                ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        boolean block = hit.getType() == HitResult.Type.BLOCK;
        V3 far = BeamGeometry.hitEnd(v(from), v(look), CutterRay.RANGE, block ? v(hit.getLocation()) : null);
        V3 normal = block ? new V3(hit.getDirection().getStepX(), hit.getDirection().getStepY(),
                hit.getDirection().getStepZ()) : null;
        return new Aim(v(from), far, normal);
    }

    /**
     * The glow and the core between two points given from the viewer (the viewer is at the origin), full size times
     * {@code grown}.
     *
     * @param clip pull the far end back from a viewer who is on the beam's own line (the third-person front camera)
     */
    public static void beam(SubmitNodeCollector out, PoseStack pose, V3 muzzle, V3 far, double grown, boolean clip,
            boolean marker) {
        CutterTuning tuning = CutterTuningLoader.get();
        V3 viewer = new V3(0, 0, 0);
        if (grown > 0) {
            V3 tip = clip ? BeamGeometry.clipBeforeViewer(muzzle, far, viewer, tuning.glowPixels() / 32.0 + 0.15, 0.6)
                    : far;
            // The glow first, as the shell behind the core, so that the white stays white; the core over it.
            if (tuning.glowPixels() > 0) {
                quads(out, pose, true, BeamGeometry.backFaces(
                        BeamGeometry.beam(muzzle, tip, tuning.glowPixels() / 16.0 * grown), viewer),
                        argb(tuning.glowColour(), tuning.glowAlpha()));
            }
            if (tuning.muzzleGlowPixels() > 0) {
                quads(out, pose, true, BeamGeometry.cube(muzzle, tuning.muzzleGlowPixels() / 16.0 * grown),
                        argb(tuning.glowColour(), tuning.glowAlpha()));
            }
            quads(out, pose, false, BeamGeometry.beam(muzzle, tip, tuning.beamPixels() / 16.0 * grown),
                    argb(tuning.coreColour(), 1));
        }
        if (marker) quads(out, pose, false, BeamGeometry.cube(muzzle, 0.06), RED);
    }

    /** In the world: the white square and its glow on the face each firing player's ray meets. */
    private static void draw(SubmitCustomGeometryEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) return;
        float partial = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        CutterTuning tuning = CutterTuningLoader.get();
        V3 camera = v(minecraft.gameRenderer.getMainCamera().position());
        for (AbstractClientPlayer player : minecraft.level.players()) {
            double grown = grown(player, partial);
            boolean markers = debug && player == minecraft.player && CutterHold.holds(player)
                    && CutterHold.goneReason(player) == null;
            if (grown <= 0 && !markers) continue;
            Aim aim = aim(player, partial);
            V3 far = aim.far().sub(camera);
            PoseStack pose = event.getPoseStack();
            SubmitNodeCollector out = event.getSubmitNodeCollector();
            if (grown > 0 && aim.hitBlock()) {
                // The heat glow: frames round the white square, so that it never covers it; wider and redder as the
                // block nears breaking, with a pale hot centre.
                CutterEffects.HeatGlow heat = CutterTuningLoader.effects().heatGlow();
                double progress = CutterEffectsClient.heat(player, partial);
                double width = MoltenColours.glowWidth(heat, progress) / 16.0 * grown;
                double square = tuning.impactPixels() / 16.0 * grown;
                double centre = Math.max(square, width * HOT_CENTRE);
                if (width > centre) {
                    quads(out, pose, true, BeamGeometry.ring(far, aim.normal(), width, centre, tuning.impactGlowLift()),
                            argb(MoltenColours.glowColour(heat, progress), tuning.impactGlowAlpha()));
                }
                if (heat.colours().length > 2 && centre > square) {
                    quads(out, pose, true, BeamGeometry.ring(far, aim.normal(), centre, square, tuning.impactGlowLift()),
                            argb(heat.colours()[2], tuning.impactGlowAlpha() * HOT_CENTRE_ALPHA));
                }
                quads(out, pose, false, new V3[][] {BeamGeometry.impact(far, aim.normal(),
                        tuning.impactPixels() / 16.0 * grown, tuning.impactLift())}, argb(tuning.coreColour(), 1));
            }
            if (markers) quads(out, pose, false, BeamGeometry.cube(far, 0.06), YELLOW);
        }
    }

    private static int argb(int rgb, double alpha) {
        return ((int) Math.round(Math.max(0, Math.min(1, alpha)) * 255) << 24) | (rgb & 0xFFFFFF);
    }

    /**
     * Full brightness and vertex colour, in the render type for the current path ({@link BeamTypes}). Every attribute
     * is written; a vertex format without one ignores it. Each face is written both ways round, as some of the types
     * cull back faces.
     */
    private static void quads(SubmitNodeCollector out, PoseStack pose, boolean glow, V3[][] faces, int colour) {
        if (faces.length == 0) return;
        RenderType type = glow ? BeamTypes.glow() : BeamTypes.solid();
        BeamPath.Kind kind = BeamTypes.kind();
        if (kind != loggedKind) {
            loggedKind = kind;
            com.paulorchard.islandcraft.equipmentofarrakis.EquipmentOfArrakis.LOGGER.info(
                    "CutterRay beam drawn with the {} render types (shader pack in use: {})", kind,
                    OtherMods.irisShaderPack());
        }
        boolean culls = kind != BeamPath.Kind.DEBUG;
        out.submitCustomGeometry(pose, type, (last, buffer) -> {
            for (V3[] face : faces) {
                vertices(last, buffer, face, colour, false);
                if (culls) vertices(last, buffer, face, colour, true);
            }
        });
    }

    /** The last render path written to the log, so that each change of path is logged once. */
    private static BeamPath.@Nullable Kind loggedKind;

    private static final float[][] UV ={{0, 0}, {1, 0}, {1, 1}, {0, 1}};

    private static void vertices(PoseStack.Pose last, VertexConsumer buffer, V3[] face, int colour, boolean reversed) {
        V3 normal = face[1].sub(face[0]).cross(face[3].sub(face[0])).unit();
        for (int k = 0; k < 4; k++) {
            int n = reversed ? 3 - k : k;
            V3 p = face[n];
            buffer.addVertex(last, (float) p.x(), (float) p.y(), (float) p.z()).setColor(colour)
                    .setUv(UV[n][0], UV[n][1]).setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(LightCoordsUtil.FULL_BRIGHT)
                    .setNormal(last, (float) normal.x(), (float) normal.y(), (float) normal.z());
        }
    }
}

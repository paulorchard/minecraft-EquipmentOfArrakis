package com.paulorchard.islandcraft.equipmentofarrakis.client.effects;

import com.paulorchard.islandcraft.equipmentofarrakis.core.BeamGeometry.V3;
import com.paulorchard.islandcraft.equipmentofarrakis.core.CutterEffects;
import com.paulorchard.islandcraft.equipmentofarrakis.core.DripMotion;
import com.paulorchard.islandcraft.equipmentofarrakis.core.EffectMotion;
import com.paulorchard.islandcraft.equipmentofarrakis.core.MoltenColours;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import org.jspecify.annotations.Nullable;
import org.joml.Quaternionf;

/**
 * A glowing molten blob. Three kinds: a drip on the face (hangs, slides down, falls off), a trail dot it leaves (stays
 * on the face and cools fast), and a bit flung off by the burst (falls from the start). All cool through the drip
 * colours and fade out in the air; one that touches the ground is gone at once, so nothing is left lying.
 */
final class MoltenParticle extends CutterParticle {
    /** The sideways wobble of a sliding drip: how far, in blocks, and how fast, in radians per second. */
    private static final double WOBBLE = 0.004;
    private static final double WOBBLE_RATE = 11;
    /** The soft glow round a hot drip: its size, times the drip's, and its opacity at full heat. */
    private static final float HALO_SIZE = 2.6F;
    private static final float HALO_ALPHA = 0.35F;
    /** Safety: nothing lives longer than this many ticks. */
    private static final int MAX_TICKS = 20 * 12;

    private final CutterEffects.Drips tuning;
    private final @Nullable DripMotion motion;
    private final @Nullable BlockPos block;
    private final V3 normal;
    private final V3 across;
    private final TextureAtlasSprite dotSprite;
    private final Owner owner;
    private final Effects effects;
    /** Only for a trail dot, which has no motion. */
    private double dotTemperature = 1;
    private double wobblePhase;

    /** The ray's effects that make the trail dots, so that they count against its cap. */
    interface Effects {
        boolean room(Owner owner);
    }

    private MoltenParticle(ClientLevel level, V3 at, double size, @Nullable DripMotion motion, @Nullable BlockPos block,
            V3 normal, CutterEffects.Drips tuning, TextureAtlasSprite sprite, Owner owner, Effects effects) {
        super(level, at, sprite, owner);
        this.tuning = tuning;
        this.motion = motion;
        this.block = block;
        this.normal = normal.unit();
        this.across = EffectMotion.tangents(this.normal)[0];
        this.dotSprite = sprite;
        this.owner = owner;
        this.effects = effects;
        quadSize = (float) (size / 2);
        lifetime = MAX_TICKS;
        wobblePhase = random.nextDouble() * Math.PI * 2;
    }

    /** A drip on the face at {@code at}, of the block {@code block}. */
    static MoltenParticle drip(ClientLevel level, V3 at, BlockPos block, V3 normal, double size, double hang,
            CutterEffects.Drips tuning, TextureAtlasSprite sprite, Owner owner, Effects effects) {
        DripMotion.Face face = DripMotion.Face.of(normal.y());
        double toEdge = face == DripMotion.Face.SIDE ? Math.max(0, at.y() - block.getY()) : 0;
        DripMotion motion = new DripMotion(face, hang, toEdge, tuning, false);
        MoltenParticle drip = new MoltenParticle(level, at, size, motion, block, normal, tuning, sprite, owner, effects);
        if (motion.phase() == DripMotion.Phase.FALL) drip.startFalling();
        return drip;
    }

    /** A bit flung off by the burst, with its starting velocity. */
    static MoltenParticle bit(ClientLevel level, V3 at, V3 normal, V3 velocity, double size,
            CutterEffects.Drips tuning, TextureAtlasSprite sprite, Owner owner, Effects effects) {
        DripMotion motion = new DripMotion(DripMotion.Face.of(normal.y()), 0, 0, tuning, true);
        MoltenParticle bit = new MoltenParticle(level, at, size, motion, null, normal, tuning, sprite, owner, effects);
        bit.velocity(velocity);
        return bit;
    }

    @Override
    public void tick() {
        xo = x;
        yo = y;
        zo = z;
        if (age++ >= lifetime) {
            remove();
            return;
        }
        if (motion == null) {
            dotTemperature -= DripMotion.trailCoolPerS(tuning) * DT;
            if (dotTemperature < DripMotion.TRAIL_GONE_BELOW) remove();
            return;
        }
        if (motion.phase() != DripMotion.Phase.FALL && block != null && level.getBlockState(block).isAir()) {
            if (motion.release()) startFalling();
        }
        DripMotion.Step step = motion.tick(DT, random.nextDouble());
        if (motion.gone()) {
            remove();
            return;
        }
        if (motion.phase() == DripMotion.Phase.FALL && !step.startedFalling()) {
            vy -= DripMotion.FALL_GRAVITY * DT;
            Hits hit = travel(DT);
            // It does not land: whatever it touches, it is gone.
            if (hit.x() || hit.y() || hit.z()) remove();
            return;
        }
        if (step.down() > 0) {
            double before = wobble();
            wobblePhase += WOBBLE_RATE * DT;
            double side = wobble() - before;
            V3 from = position();
            for (int k = 1; k <= step.trailDots(); k++) {
                if (!effects.room(owner)) break;
                double f = (double) k / (step.trailDots() + 1);
                V3 at = from.add(new V3(0, -step.down() * f, 0));
                MoltenParticle dot = new MoltenParticle(level, at, quadSize * 2 * DripMotion.TRAIL_SIZE, null, null,
                        normal, tuning, dotSprite, owner, effects);
                // As hot as the drip that left it, and cooling faster from there.
                dot.dotTemperature = motion.temperature();
                net.minecraft.client.Minecraft.getInstance().particleEngine.add(dot);
            }
            place(from.add(new V3(across.x() * side, -step.down(), across.z() * side)));
        }
        if (step.startedFalling()) startFalling();
    }

    private double wobble() {
        return Math.sin(wobblePhase) * WOBBLE;
    }

    /** Off the face: out from it, slowly, and down from here on. */
    private void startFalling() {
        velocity(normal.mul(EffectMotion.drift(random.nextDouble())));
    }

    private double temperature() {
        return motion != null ? motion.temperature() : dotTemperature;
    }

    @Override
    public void extract(QuadParticleRenderState state, Camera camera, float partial) {
        double t = temperature();
        int colour = MoltenColours.overTemperature(tuning.colours(), MoltenColours.STOPS, t);
        float a = (float) (motion != null ? MoltenColours.dripAlpha(t)
                : Math.min(1, (t - DripMotion.TRAIL_GONE_BELOW) / 0.1));
        if (a <= 0) return;
        rCol = ((colour >> 16) & 255) / 255F;
        gCol = ((colour >> 8) & 255) / 255F;
        bCol = (colour & 255) / 255F;
        Quaternionf rotation = new Quaternionf(camera.rotation());
        if (motion != null && t > MoltenColours.HALO_ABOVE) {
            float size = quadSize;
            quadSize = size * HALO_SIZE;
            alpha = a * HALO_ALPHA * (float) Math.min(1, (t - MoltenColours.HALO_ABOVE) / 0.3);
            extractRotatedQuad(state, camera, rotation, partial);
            quadSize = size;
        }
        alpha = a;
        extractRotatedQuad(state, camera, rotation, partial);
    }
}

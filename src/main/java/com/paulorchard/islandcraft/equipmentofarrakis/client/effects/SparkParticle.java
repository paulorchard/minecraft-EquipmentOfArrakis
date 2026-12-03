package com.paulorchard.islandcraft.equipmentofarrakis.client.effects;

import com.paulorchard.islandcraft.equipmentofarrakis.core.BeamGeometry.V3;
import com.paulorchard.islandcraft.equipmentofarrakis.core.CutterEffects;
import com.paulorchard.islandcraft.equipmentofarrakis.core.EffectMotion;
import com.paulorchard.islandcraft.equipmentofarrakis.core.MoltenColours;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/**
 * A spark: thrown out of the hit point, slowed by the air, pulled down, bounces once off the ground and fades. Drawn as
 * a streak along its velocity: a row of small camera-facing squares from where it is back along where it came from,
 * as long as {@code streak_s} of travel and {@code width_px} wide. Its colour runs over its life.
 */
final class SparkParticle extends CutterParticle {
    /** At most this many squares in one streak. */
    private static final int MAX_SEGMENTS = 10;

    private final CutterEffects.Sparks tuning;
    private boolean bounced;
    /** The velocity at the start of this tick, for the streak between ticks. */
    private double ovx;
    private double ovy;
    private double ovz;

    SparkParticle(ClientLevel level, V3 at, V3 velocity, double life, CutterEffects.Sparks tuning,
            TextureAtlasSprite sprite, Owner owner) {
        super(level, at, sprite, owner);
        this.tuning = tuning;
        velocity(velocity);
        ovx = vx;
        ovy = vy;
        ovz = vz;
        lifetime = Math.max(1, (int) Math.round(life / DT));
        quadSize = (float) (tuning.widthPx() / 16 / 2);
    }

    @Override
    public void tick() {
        xo = x;
        yo = y;
        zo = z;
        ovx = vx;
        ovy = vy;
        ovz = vz;
        if (age++ >= lifetime) {
            remove();
            return;
        }
        vy -= tuning.gravity() * DT;
        double keep = EffectMotion.drag(DT);
        vx *= keep;
        vy *= keep;
        vz *= keep;
        double fallingSpeed = vy;
        Hits hit = travel(DT);
        if (hit.y() && fallingSpeed < 0) {
            if (!bounced) {
                V3 b = EffectMotion.bounce(new V3(vx, fallingSpeed, vz), tuning.bounce());
                velocity(b);
                bounced = true;
            } else {
                vy = 0;
                vx *= EffectMotion.BOUNCE_SIDEWAYS;
                vz *= EffectMotion.BOUNCE_SIDEWAYS;
            }
        } else if (hit.y()) {
            vy = 0;
        }
        if (hit.x()) vx = 0;
        if (hit.z()) vz = 0;
    }

    @Override
    public void extract(QuadParticleRenderState state, Camera camera, float partial) {
        double life = Math.min(1, (age + partial) / lifetime);
        int colour = MoltenColours.overLife(tuning.colours(), life);
        rCol = ((colour >> 16) & 255) / 255F;
        gCol = ((colour >> 8) & 255) / 255F;
        bCol = (colour & 255) / 255F;
        alpha = (float) MoltenColours.sparkAlpha(life);
        if (alpha <= 0) return;
        Quaternionf rotation = new Quaternionf(camera.rotation());
        Vec3 cam = camera.position();
        double px = Mth.lerp(partial, xo, x) - cam.x;
        double py = Mth.lerp(partial, yo, y) - cam.y;
        double pz = Mth.lerp(partial, zo, z) - cam.z;
        double svx = Mth.lerp(partial, ovx, vx);
        double svy = Mth.lerp(partial, ovy, vy);
        double svz = Mth.lerp(partial, ovz, vz);
        double speed = Math.sqrt(svx * svx + svy * svy + svz * svz);
        double length = speed * tuning.streakS();
        double width = tuning.widthPx() / 16;
        int segments = speed == 0 ? 1 : Math.max(1, Math.min(MAX_SEGMENTS, (int) Math.ceil(length / (width * 0.75))));
        for (int k = 0; k < segments; k++) {
            double back = segments == 1 ? 0 : length * k / (segments - 1) / speed;
            extractRotatedQuad(state, rotation, (float) (px - svx * back), (float) (py - svy * back),
                    (float) (pz - svz * back), partial);
        }
    }
}

package com.paulorchard.islandcraft.equipmentofarrakis.client.effects;

import com.paulorchard.islandcraft.equipmentofarrakis.core.BeamGeometry.V3;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * What the spark and the molten blob share: full brightness, the translucent particle sheet, a live count per player,
 * and a move that reports what it hit without the game's "stop for good on the first collision".
 */
abstract class CutterParticle extends SingleQuadParticle {
    /** Seconds per tick. */
    static final double DT = 0.05;

    /** How many particles one player's ray has alive. */
    static final class Owner {
        int live;
    }

    private final Owner owner;
    /** Blocks per second. */
    double vx;
    double vy;
    double vz;

    CutterParticle(ClientLevel level, V3 at, TextureAtlasSprite sprite, Owner owner) {
        super(level, at.x(), at.y(), at.z(), sprite);
        this.owner = owner;
        owner.live++;
        setSize(0.02F, 0.02F);
        setPos(at.x(), at.y(), at.z());
        xo = x;
        yo = y;
        zo = z;
        gravity = 0;
        friction = 1;
        hasPhysics = true;
    }

    @Override
    protected Layer getLayer() {
        return Layer.TRANSLUCENT;
    }

    @Override
    protected int getLightCoords(float partial) {
        return LightCoordsUtil.FULL_BRIGHT;
    }

    @Override
    public void remove() {
        if (!removed) owner.live--;
        super.remove();
    }

    void velocity(V3 v) {
        vx = v.x();
        vy = v.y();
        vz = v.z();
    }

    /** What a move ran into. */
    record Hits(boolean x, boolean y, boolean z) {}

    /** Moves by the velocity times {@code dt}, stopped by blocks; says which way it was stopped. */
    Hits travel(double dt) {
        double dx = vx * dt;
        double dy = vy * dt;
        double dz = vz * dt;
        if (dx == 0 && dy == 0 && dz == 0) return new Hits(false, false, false);
        Vec3 moved = Entity.collideBoundingBox(null, new Vec3(dx, dy, dz), getBoundingBox(), level, List.of());
        setBoundingBox(getBoundingBox().move(moved));
        setLocationFromBoundingbox();
        return new Hits(moved.x != dx, moved.y != dy, moved.z != dz);
    }

    /** Moves straight to a point, through anything (along the face it sits on). */
    void place(V3 at) {
        setPos(at.x(), at.y(), at.z());
    }

    V3 position() {
        return new V3(x, y, z);
    }
}

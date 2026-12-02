package com.paulorchard.islandcraft.equipmentofarrakis.core;

/** Where the beam, its muzzle end and its impact square are. Plain numbers; no game types. */
public final class BeamGeometry {
    public record V3(double x, double y, double z) {
        public V3 add(V3 o) { return new V3(x + o.x, y + o.y, z + o.z); }
        public V3 sub(V3 o) { return new V3(x - o.x, y - o.y, z - o.z); }
        public V3 mul(double s) { return new V3(x * s, y * s, z * s); }
        public double dot(V3 o) { return x * o.x + y * o.y + z * o.z; }
        public V3 cross(V3 o) { return new V3(y * o.z - z * o.y, z * o.x - x * o.z, x * o.y - y * o.x); }
        public double length() { return Math.sqrt(dot(this)); }
        public V3 unit() { double l = length(); return l == 0 ? this : mul(1 / l); }
    }

    private BeamGeometry() {}

    /** The muzzle in the first-person view: from the camera, right, down and forward in the camera's own frame. */
    public static V3 firstPersonMuzzle(V3 camera, V3 forward, V3 up, V3 right, double[] rightDownForward) {
        return camera.add(right.mul(rightDownForward[0])).add(up.mul(-rightDownForward[1]))
                .add(forward.mul(rightDownForward[2]));
    }

    /**
     * The muzzle in third person and for other players: from the shoulder (a little below the eye), right, up and
     * forward in the body's frame, the body yaw being the game's (0 faces +z, 90 faces -x). The look pitch (positive
     * looks down) turns the up and forward parts about the shoulder line, as the crossbow pose turns the arms.
     *
     * @param mirror true for a left-handed player: the right offset is on the other side
     */
    public static V3 thirdPersonMuzzle(V3 eye, double shoulderDrop, double bodyYawDegrees, double pitchDegrees,
            double[] rightUpForward, boolean mirror) {
        double yaw = Math.toRadians(bodyYawDegrees);
        double pitch = Math.toRadians(pitchDegrees);
        double side = mirror ? -rightUpForward[0] : rightUpForward[0];
        double up = rightUpForward[1] * Math.cos(pitch) - rightUpForward[2] * Math.sin(pitch);
        double ahead = rightUpForward[1] * Math.sin(pitch) + rightUpForward[2] * Math.cos(pitch);
        V3 forward = new V3(-Math.sin(yaw), 0, Math.cos(yaw));
        V3 right = new V3(-Math.cos(yaw), 0, -Math.sin(yaw));
        V3 shoulder = new V3(eye.x(), eye.y() - shoulderDrop, eye.z());
        return shoulder.add(right.mul(side)).add(new V3(0, up, 0)).add(forward.mul(ahead));
    }

    /** The far end: the hit point, or with no hit the point {@code range} along the look. */
    public static V3 hitEnd(V3 eye, V3 look, double range, V3 hit) {
        return hit != null ? hit : eye.add(look.unit().mul(range));
    }

    /** The six faces of a square cuboid of the given thickness between two points, each as four corners. */
    public static V3[][] beam(V3 from, V3 to, double thickness) {
        V3 axis = to.sub(from).unit();
        V3 reference = Math.abs(axis.y()) > 0.99 ? new V3(1, 0, 0) : new V3(0, 1, 0);
        V3 u = axis.cross(reference).unit().mul(thickness / 2);
        V3 v = axis.cross(u).unit().mul(thickness / 2);
        V3[] a = {from.add(u).add(v), from.sub(u).add(v), from.sub(u).sub(v), from.add(u).sub(v)};
        V3[] b = {to.add(u).add(v), to.sub(u).add(v), to.sub(u).sub(v), to.add(u).sub(v)};
        V3[][] faces = new V3[6][];
        for (int i = 0; i < 4; i++) {
            int j = (i + 1) % 4;
            faces[i] = new V3[] {a[i], a[j], b[j], b[i]};
        }
        faces[4] = a;
        faces[5] = b;
        return faces;
    }

    /** A small cube around a point: the debug markers. */
    public static V3[][] cube(V3 centre, double side) {
        double h = side / 2;
        V3 x = new V3(h, 0, 0);
        return beam(centre.sub(x), centre.add(x), side);
    }

    /** The impact square: flat on the face the beam hits, lifted off it along the normal, {@code side} wide. */
    public static V3[] impact(V3 hit, V3 normal, double side, double lift) {
        V3 n = normal.unit();
        V3 reference = Math.abs(n.y()) > 0.99 ? new V3(1, 0, 0) : new V3(0, 1, 0);
        V3 u = n.cross(reference).unit().mul(side / 2);
        V3 v = n.cross(u).unit().mul(side / 2);
        V3 c = hit.add(n.mul(lift));
        return new V3[] {c.add(u).add(v), c.sub(u).add(v), c.sub(u).sub(v), c.add(u).sub(v)};
    }

    /**
     * The faces turned away from the viewer: for a glow around a core, drawn first, they sit behind the core and never
     * tint it. A face is turned away when its outward normal (outward from the box's centre) points from the viewer.
     */
    public static V3[][] backFaces(V3[][] faces, V3 viewer) {
        V3 sum = new V3(0, 0, 0);
        int n = 0;
        for (V3[] face : faces) {
            for (V3 p : face) {
                sum = sum.add(p);
                n++;
            }
        }
        V3 centre = sum.mul(1.0 / n);
        java.util.List<V3[]> kept = new java.util.ArrayList<>();
        for (V3[] face : faces) {
            V3 middle = new V3(0, 0, 0);
            for (V3 p : face) middle = middle.add(p);
            middle = middle.mul(1.0 / face.length);
            V3 normal = face[1].sub(face[0]).cross(face[3].sub(face[0]));
            if (normal.dot(middle.sub(centre)) < 0) normal = normal.mul(-1);
            if (normal.dot(viewer.sub(middle)) <= 0) kept.add(face);
        }
        return kept.toArray(new V3[0][]);
    }

    /** A square frame on the face: the impact glow with the white square's place left open, so it never tints it. */
    public static V3[][] ring(V3 hit, V3 normal, double outer, double inner, double lift) {
        V3 n = normal.unit();
        V3 reference = Math.abs(n.y()) > 0.99 ? new V3(1, 0, 0) : new V3(0, 1, 0);
        V3 u = n.cross(reference).unit();
        V3 v = n.cross(u).unit();
        V3 c = hit.add(n.mul(lift));
        double o = outer / 2;
        double i = inner / 2;
        V3[][] quads = new V3[4][];
        for (int k = 0; k < 4; k++) {
            double su = k == 0 ? 1 : k == 2 ? -1 : 0;
            double sv = k == 1 ? 1 : k == 3 ? -1 : 0;
            V3 side = u.mul(su).add(v.mul(sv));
            V3 along = u.mul(sv != 0 ? 1 : 0).add(v.mul(su != 0 ? 1 : 0));
            quads[k] = new V3[] {
                c.add(side.mul(o)).add(along.mul(o)), c.add(side.mul(o)).sub(along.mul(o)),
                c.add(side.mul(i)).sub(along.mul(i)), c.add(side.mul(i)).add(along.mul(i))};
        }
        return quads;
    }

    /**
     * A viewer on the beam's own line (the third-person front camera is always on the aim line) would be inside the
     * tube: the far end is pulled back to {@code margin} before the viewer. Otherwise the far end as it was.
     */
    public static V3 clipBeforeViewer(V3 from, V3 to, V3 viewer, double radius, double margin) {
        V3 d = to.sub(from);
        double length = d.length();
        if (length == 0) return to;
        V3 axis = d.mul(1 / length);
        V3 w = viewer.sub(from);
        double t = w.dot(axis);
        if (t <= 0 || t >= length) return to;
        double lateral = w.sub(axis.mul(t)).length();
        if (lateral >= radius) return to;
        return from.add(axis.mul(Math.max(0, t - margin)));
    }
}

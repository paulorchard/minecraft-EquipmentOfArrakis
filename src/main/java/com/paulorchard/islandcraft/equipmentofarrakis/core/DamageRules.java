package com.paulorchard.islandcraft.equipmentofarrakis.core;

/** What the shield does with one hit. Holds no game types. */
public final class DamageRules {
    /** A hit's invulnerability window counts while more than this many ticks of it remain, as vanilla has it. */
    private static final int WINDOW_TICKS = 10;
    /** So that float noise does not cost a point of charge. */
    private static final double NOISE = 1.0e-4;

    public enum Kind {
        /** None of the shield's business: vanilla goes on as if there were no shield. */
        PASSES,
        /** Vanilla will ignore it (inside the window of an earlier hit), so it costs nothing. */
        IGNORED,
        /** The shield takes all of it. */
        COVERED,
        /** The shield takes what charge is left; the rest reaches the wearer. */
        BREAKING
    }

    /** What is then done to the game's hit. */
    public enum Route {
        /** Leave it alone. */
        LEAVE,
        /** Stop it before anything can ride on it. */
        CANCEL,
        /** Let it reach the block, so block and parry happen, and take the rest there. */
        AT_BLOCK,
        /** Hand on a smaller amount. */
        REDUCE
    }

    /**
     * A hit as it arrives, before blocking and armour.
     *
     * @param stopped the damage type is one the shield stops
     * @param slow the damage type is slow enough to pass; wins over {@code stopped}
     * @param exemptAttacker it comes from something whose hits all pass
     * @param charge the charge a shield that is up and not dropped can spend, or a negative number for no protection
     * @param windowTicks ticks left of the invulnerability from an earlier hit
     * @param lastHurt the amount that earlier hit counted for
     */
    public record Hit(float damage, boolean stopped, boolean slow, boolean exemptAttacker, int charge, int windowTicks,
            float lastHurt, boolean bypassesWindow) {}

    /**
     * @param drain whole points of charge to take
     * @param amount the damage vanilla should be given when the hit goes on
     * @param leftover how much of the hit gets past the shield
     */
    public record Verdict(Kind kind, int drain, float amount, float leftover) {}

    private DamageRules() {}

    public static Verdict judge(Hit hit) {
        if (hit.charge() < 0 || hit.slow() || !hit.stopped() || hit.exemptAttacker() || !(hit.damage() > 0)) {
            return new Verdict(Kind.PASSES, 0, hit.damage(), hit.damage());
        }
        // Inside the window vanilla counts only what a hit has over the earlier one.
        boolean inWindow = hit.windowTicks() > WINDOW_TICKS && !hit.bypassesWindow();
        float counted = inWindow ? hit.damage() - hit.lastHurt() : hit.damage();
        if (!(counted > 0)) return new Verdict(Kind.IGNORED, 0, hit.damage(), 0);
        double cost = Math.max(1, Math.ceil(counted - NOISE));
        if (cost <= hit.charge()) return new Verdict(Kind.COVERED, (int) cost, hit.damage(), 0);
        float leftover = counted - hit.charge();
        return new Verdict(Kind.BREAKING, hit.charge(), inWindow ? hit.lastHurt() + leftover : leftover, leftover);
    }

    /** @param blockWouldTakeSome vanilla's own sum says the item in use would take some of this hit */
    public static Route route(Kind kind, boolean blockWouldTakeSome) {
        return switch (kind) {
            case PASSES, IGNORED -> Route.LEAVE;
            case COVERED -> blockWouldTakeSome ? Route.AT_BLOCK : Route.CANCEL;
            case BREAKING -> Route.REDUCE;
        };
    }

    /**
     * Whether pushes arriving with this hit are stopped: knockback, an explosion's push, a block's shove. An ignored
     * hit has them too, because vanilla pushes with an explosion even when it ignores its damage.
     */
    public static boolean stopsPush(Kind kind) {
        return kind == Kind.COVERED || kind == Kind.IGNORED;
    }
}

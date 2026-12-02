package com.paulorchard.islandcraft.equipmentofarrakis.core;

import org.jspecify.annotations.Nullable;

/**
 * One player's shield, as the server owns it: switching, the battery's charge, shattering and the worm's hold.
 * Time is a count of server ticks passed in. Holds no game types.
 */
public final class ShieldRules {
    public static final int DROP_TICKS = 20;
    /** A hold must have been over for this long before a shield returns, so that nothing returns just before a kill. */
    public static final int RELEASE_GRACE_TICKS = 10;
    private static final int TICKS_PER_SECOND = 20;
    private static final long NEVER = Long.MIN_VALUE / 2;

    /** WAITING is shattered and coming back by itself once the battery is full. */
    public enum Mode { OFF, UP, WAITING }

    public enum Refusal { SPECTATOR, NO_SHIELD, NO_BATTERY, HELD, NOT_FULL, WAITING, ALREADY_ON, FIRING }

    /**
     * The wearer at this moment.
     *
     * @param battery the worn battery, or null
     * @param swapped the shield or the battery is not the one worn when last looked
     */
    public record Wearer(boolean shield, @Nullable Battery battery, boolean swapped, boolean spectator, boolean held) {}

    /** Told of everything that changes. */
    public interface Listener {
        /** @param signal what clients should draw, or null when only worth a log line */
        void changed(@Nullable ShieldSignal signal, Mode from, Mode to, int ticks, String reason);
    }

    private final Listener listener;
    private Mode mode = Mode.OFF;
    private long dropUntil = NEVER;
    private long lastDrain = NEVER;
    private long releasedAt = NEVER;
    private boolean held;
    private double fraction;

    public ShieldRules(Listener listener) {
        this.listener = listener;
    }

    public Mode mode() {
        return mode;
    }

    public boolean held() {
        return held;
    }

    /** Ticks left of a drop, 0 when not dropped. */
    public int dropped(long now) {
        return mode == Mode.UP && dropUntil > now ? (int) (dropUntil - now) : 0;
    }

    /** Switches the shield on, or says why not. */
    public @Nullable Refusal on(long now, Wearer wearer, String by) {
        update(now, wearer);
        if (mode == Mode.UP) return Refusal.ALREADY_ON;
        if (wearer.spectator()) return Refusal.SPECTATOR;
        if (!wearer.shield()) return Refusal.NO_SHIELD;
        if (wearer.battery() == null) return Refusal.NO_BATTERY;
        if (held) return Refusal.HELD;
        if (mode == Mode.WAITING) return Refusal.WAITING;
        if (!wearer.battery().full()) return Refusal.NOT_FULL;
        enter(Mode.UP, ShieldSignal.UP, by);
        return null;
    }

    /** Switches off a shield that is on or waiting to return. */
    public boolean off(long now, Wearer wearer, String by) {
        update(now, wearer);
        if (mode == Mode.OFF) return false;
        enter(Mode.OFF, ShieldSignal.OFF, mode == Mode.WAITING ? by + ", return cancelled" : by);
        return true;
    }

    /** The H key: off if on or waiting, otherwise on. */
    public @Nullable Refusal toggle(long now, Wearer wearer, String by) {
        update(now, wearer);
        if (mode == Mode.OFF) return on(now, wearer, by);
        off(now, wearer, by);
        return null;
    }

    /** The charge a hit can be paid from: -1 unless the shield is up and not dropped. */
    public int protection(long now, Wearer wearer) {
        update(now, wearer);
        Battery battery = wearer.battery();
        return mode == Mode.UP && dropped(now) == 0 && battery != null ? battery.charge() : -1;
    }

    /** Takes power as a hit would. False with no battery worn. */
    public boolean drain(long now, int amount, Wearer wearer, String by) {
        return drain(now, amount, wearer, by, false);
    }

    /**
     * Takes power. A steady drain (the Cutter Ray's) is {@code quiet}: with the shield not up it is not reported at all,
     * for it would be a line every few ticks.
     */
    public boolean drain(long now, int amount, Wearer wearer, String by, boolean quiet) {
        update(now, wearer);
        Battery battery = wearer.battery();
        if (battery == null) return false;
        int before = battery.charge();
        int after = battery.spec().clamp(before - Math.max(0, amount));
        battery.charge(after);
        restartRecharge(now);
        String reason = by + ": " + before + " -> " + after;
        if (mode == Mode.UP && after == 0) shatter(now, wearer, reason);
        else if (mode == Mode.UP && dropped(now) == 0) listener.changed(ShieldSignal.HIT, mode, mode, 0, reason);
        else if (!quiet) listener.changed(null, mode, mode, 0, reason);
        return true;
    }

    /** Sets the charge. False with no battery worn. */
    public boolean setCharge(long now, int charge, Wearer wearer, String by) {
        update(now, wearer);
        Battery battery = wearer.battery();
        if (battery == null) return false;
        battery.charge(battery.spec().clamp(charge));
        fraction = 0;
        String reason = by + ": charge " + battery.charge();
        if (mode == Mode.UP && battery.charge() == 0) shatter(now, wearer, reason);
        else listener.changed(null, mode, mode, 0, reason);
        return true;
    }

    /** A shot fired through the shield: it drops, and another shot restarts the wait. */
    public boolean shot(long now, Wearer wearer, String by) {
        update(now, wearer);
        if (mode != Mode.UP) return false;
        dropUntil = now + DROP_TICKS;
        listener.changed(ShieldSignal.DROP, mode, mode, DROP_TICKS, by);
        return true;
    }

    /** Death or logging out: off, nothing pending. The charge stays with the battery. */
    public void reset(String why) {
        if (mode != Mode.OFF) enter(Mode.OFF, ShieldSignal.OFF, why);
        held = false;
        releasedAt = NEVER;
        lastDrain = NEVER;
        fraction = 0;
    }

    /** Once every server tick while the wearer is alive. */
    public void tick(long now, Wearer wearer) {
        update(now, wearer);
        if (mode == Mode.UP && dropUntil != NEVER && now >= dropUntil) {
            dropUntil = NEVER;
            listener.changed(ShieldSignal.UP, mode, mode, 0, "drop over");
        }
        recharge(now, wearer.battery());
        if (mode == Mode.WAITING && !held && now - releasedAt >= RELEASE_GRACE_TICKS
                && wearer.battery() != null && wearer.battery().full()) {
            enter(Mode.UP, ShieldSignal.UP, "battery full, returning");
        }
    }

    /** What follows from the wearer as they are now. Every action starts here, so none acts on stale facts. */
    private void update(long now, Wearer wearer) {
        if (mode != Mode.OFF) {
            if (!wearer.shield()) enter(Mode.OFF, ShieldSignal.OFF, "shield removed");
            else if (wearer.battery() == null) enter(Mode.OFF, ShieldSignal.OFF, "battery removed");
            else if (wearer.swapped()) enter(Mode.OFF, ShieldSignal.OFF, "shield or battery changed");
            else if (wearer.spectator()) enter(Mode.OFF, ShieldSignal.OFF, "spectator");
        }
        if (wearer.held() == held) return;
        held = wearer.held();
        if (!held) {
            releasedAt = now;
            listener.changed(null, mode, mode, 0, "released");
        } else if (mode == Mode.UP) {
            shatter(now, wearer, "held by a worm");
        } else if (mode == Mode.WAITING && wearer.battery() != null) {
            wearer.battery().charge(0);
            restartRecharge(now);
            listener.changed(null, mode, mode, 0, "held by a worm, battery emptied");
        } else {
            listener.changed(null, mode, mode, 0, "held by a worm");
        }
    }

    private void shatter(long now, Wearer wearer, String reason) {
        if (wearer.battery() != null) wearer.battery().charge(0);
        restartRecharge(now);
        enter(Mode.WAITING, ShieldSignal.BREAK, "shattered, " + reason);
    }

    private void restartRecharge(long now) {
        lastDrain = now;
        fraction = 0;
    }

    /** Whole points only, so the battery's item is not rewritten when nothing shows. */
    private void recharge(long now, @Nullable Battery battery) {
        if (battery == null || battery.full() || now - lastDrain <= battery.spec().delayTicks()) return;
        fraction += battery.spec().perSecond() / TICKS_PER_SECOND;
        int whole = (int) (fraction + 1e-9);
        if (whole <= 0) return;
        fraction -= whole;
        battery.charge(battery.spec().clamp(battery.charge() + whole));
        if (battery.full()) {
            fraction = 0;
            listener.changed(null, mode, mode, 0, "battery full");
        }
    }

    private void enter(Mode next, ShieldSignal signal, String reason) {
        Mode from = mode;
        mode = next;
        dropUntil = NEVER;
        listener.changed(signal, from, next, 0, reason);
    }
}

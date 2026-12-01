package com.paulorchard.islandcraft.equipmentofarrakis.client.worm;

import com.paulorchard.islandcraft.equipmentofarrakis.EquipmentOfArrakis;
import com.paulorchard.islandcraft.equipmentofarrakis.core.ShieldState;

import java.util.HashSet;
import java.util.Set;

/**
 * One line for each step of an attack, with the time since its first sign, so the order of the steps can be read from
 * the log. Nothing here changes what happens.
 */
final class WormLog {
    private long start = -1;
    private boolean frozen;
    private boolean invisible;
    private boolean deathView;
    private boolean dead;
    /** When the death view began with the bare body to be seen, or -1. */
    private long bareSince = -1;
    private final Set<String> hidden = new HashSet<>();
    private long now;

    void reset() {
        start = -1;
        frozen = false;
        invisible = false;
        deathView = false;
        dead = false;
        bareSince = -1;
        hidden.clear();
    }

    void tick(long time, double freezeAmount, ShieldState.Hold hold, boolean nowInvisible, boolean nowDeathView,
            boolean nowDead, boolean hideBody) {
        now = time;
        boolean nowFrozen = freezeAmount != 0;
        if (start < 0) {
            if (!nowFrozen && !nowDeathView) {
                invisible = nowInvisible;
                dead = nowDead;
                return;
            }
            start = time;
        }
        if (nowFrozen != frozen) {
            line(nowFrozen ? "freeze modifier seen, amount " + freezeAmount : "freeze modifier gone");
            frozen = nowFrozen;
        }
        switch (hold) {
            case BROKE -> {
                line("slowed to zero");
                line("shield broken");
            }
            case NOTHING_TO_BREAK -> {
                line("slowed to zero");
                line("shield was off, nothing to break");
            }
            case RELEASED -> line("no longer held at zero");
            case UNCHANGED -> {}
        }
        if (nowInvisible != invisible) {
            line("invisible=" + nowInvisible);
            invisible = nowInvisible;
        }
        if (nowDeathView != deathView) {
            line(nowDeathView ? "death camera seen" : "restored: the view has left the death camera, HUD and gear are drawn");
            deathView = nowDeathView;
            if (!nowDeathView) hidden.clear();
        }
        if (nowDead != dead) {
            line(nowDead ? "died" : "alive again");
            dead = nowDead;
        }
        boolean bare = deathView && !invisible && !hideBody;
        if (bare && bareSince < 0) {
            bareSince = time;
            line("bare body visible from now");
        } else if (!bare && bareSince >= 0) {
            line("bare body was visible for " + (time - bareSince) + " ms");
            bareSince = -1;
        }
        if (!frozen && !deathView && !dead) {
            start = -1;
            hidden.clear();
        }
    }

    /** Said once for each thing in one death view or attack. */
    void hid(String what) {
        if (hidden.add(what)) line("hidden: " + what);
    }

    private void line(String text) {
        EquipmentOfArrakis.LOGGER.info("ShieldFX worm {} (+{} ms)", text, start < 0 ? 0 : now - start);
    }
}

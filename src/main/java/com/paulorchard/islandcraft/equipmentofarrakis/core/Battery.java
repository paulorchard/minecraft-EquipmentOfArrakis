package com.paulorchard.islandcraft.equipmentofarrakis.core;

/** The worn battery, as the rules see it. */
public interface Battery {
    BatterySpec spec();

    int charge();

    void charge(int charge);

    default boolean full() {
        return charge() >= spec().capacity();
    }
}

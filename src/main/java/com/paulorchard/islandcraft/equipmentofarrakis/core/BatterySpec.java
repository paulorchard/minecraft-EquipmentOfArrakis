package com.paulorchard.islandcraft.equipmentofarrakis.core;

/**
 * What a kind of battery can do. A property of the battery item.
 *
 * @param delayTicks how long after the last drain recharging starts
 * @param perSecond  charge gained each second after that
 */
public record BatterySpec(int capacity, int delayTicks, double perSecond) {
    public static final BatterySpec SHIELD_BATTERY = new BatterySpec(100, 20, 10);

    public int clamp(int charge) {
        return Math.max(0, Math.min(capacity, charge));
    }
}

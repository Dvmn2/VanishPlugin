package net.dvmn2.vanishplugin.storage;

/** Saved choices of one player. Pickup is remembered separately for each mode. */
public record PlayerState(boolean vanished, boolean pickupVisible, boolean pickupVanished) {

    public static PlayerState defaults() {
        return new PlayerState(false, true, false);
    }

    /** Returns whether pickup is enabled in the current mode. */
    public boolean canPickup() {
        return vanished ? pickupVanished : pickupVisible;
    }

    public PlayerState withVanished(boolean value) {
        return new PlayerState(value, pickupVisible, pickupVanished);
    }

    /** Changes pickup for the current mode only. */
    public PlayerState withPickup(boolean value) {
        return vanished
                ? new PlayerState(true, pickupVisible, value)
                : new PlayerState(false, value, pickupVanished);
    }
}

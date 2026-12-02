package com.maceswap;

import com.natorlib.config.ModConfig;

/**
 * Settings for Mace Swap, stored through natorlib's ModConfig.
 *
 * ModConfig is Properties based, so the file is  config/maceswap.properties
 * (NOT JSON). Every setter writes the file immediately; every getter reads
 * the in-memory copy that ModConfig loaded when {@link ModConfig#of} was called.
 */
public final class SwapConfig {
    private static final ModConfig CFG = ModConfig.of("maceswap");

    public static final int MAX_DELAY = 40;

    private SwapConfig() {}

    // ---- getters (defaults are used when the key is missing from the file) ----
    public static boolean enabled()            { return CFG.getBoolean("enabled", true); }
    public static boolean swords()             { return CFG.getBoolean("swords", true); }
    public static boolean axes()               { return CFG.getBoolean("axes", true); }
    public static int swapBackDelay()          { return clamp(CFG.getInt("swapBackDelay", 0)); }
    public static boolean onlyPlayers()        { return CFG.getBoolean("onlyPlayers", false); }
    public static boolean onlyShielding()      { return CFG.getBoolean("onlyShielding", false); }
    public static boolean ignorePetsVillagers(){ return CFG.getBoolean("ignorePetsVillagers", true); }

    // ---- setters (each one saves the file) ----
    public static void setEnabled(boolean v)            { CFG.setBoolean("enabled", v); }
    public static void setSwords(boolean v)             { CFG.setBoolean("swords", v); }
    public static void setAxes(boolean v)               { CFG.setBoolean("axes", v); }
    public static void setSwapBackDelay(int v)          { CFG.setInt("swapBackDelay", clamp(v)); }
    public static void setOnlyPlayers(boolean v)        { CFG.setBoolean("onlyPlayers", v); }
    public static void setOnlyShielding(boolean v)      { CFG.setBoolean("onlyShielding", v); }
    public static void setIgnorePetsVillagers(boolean v){ CFG.setBoolean("ignorePetsVillagers", v); }

    // ---- extra modules (all off until you switch them on) ----
    public static boolean autoCartBow()        { return CFG.getBoolean("autoCartBow", false); }
    public static boolean autoCartFlint()      { return CFG.getBoolean("autoCartFlint", false); }
    public static boolean stunSlam()           { return CFG.getBoolean("stunSlam", false); }
    public static void setAutoCartBow(boolean v)   { CFG.setBoolean("autoCartBow", v); }
    public static void setAutoCartFlint(boolean v) { CFG.setBoolean("autoCartFlint", v); }
    public static void setStunSlam(boolean v)      { CFG.setBoolean("stunSlam", v); }

    private static int clamp(int v) {
        return Math.max(0, Math.min(MAX_DELAY, v));
    }

    /** One-line summary used by /maceswap and the command replies. */
    public static String summary() {
        return "Mace Swap " + (enabled() ? "ON" : "OFF")
                + " | swords=" + swords() + " axes=" + axes()
                + " | swap back=" + (swapBackDelay() == 0 ? "off" : swapBackDelay() + " ticks")
                + " | onlyPlayers=" + onlyPlayers()
                + " onlyShielding=" + onlyShielding()
                + " ignorePetsVillagers=" + ignorePetsVillagers()
                + " | cartBow=" + autoCartBow() + " cartFlint=" + autoCartFlint()
                + " stunSlam=" + stunSlam();
    }
}

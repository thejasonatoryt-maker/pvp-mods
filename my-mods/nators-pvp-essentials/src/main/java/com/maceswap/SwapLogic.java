package com.maceswap;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * All swap decisions live here. The only thing this class ever does to the
 * game is call Inventory#setSelectedSlot on a HOTBAR index (0-8), which is
 * exactly what scrolling the mouse wheel does. The vanilla client then sends
 * its normal slot-change packet by itself. No custom packets.
 */
public final class SwapLogic {
    private static final int HOTBAR = 9;

    // Swap-back state. swappedTo < 0 means "nothing pending".
    private static int swapBackSlot = -1;
    private static int swappedTo = -1;
    private static int ticksLeft = 0;

    private SwapLogic() {}

    /** Called by AttackEntityCallback when the local player attacks an entity. */
    public static InteractionResult onAttack(Player player, Entity target) {
        // Only ever act for the local player.
        if (!(player instanceof LocalPlayer self)) return InteractionResult.PASS;
        Minecraft mc = Minecraft.getInstance();

        // Stun Slam is running its own axe -> mace sequence; don't interfere with it.
        if (StunSlamLogic.busy()) return InteractionResult.PASS;
        if (!SwapConfig.enabled() || !canSwapNow(mc, self)) return InteractionResult.PASS;

        Inventory inv = self.getInventory();
        int current = inv.getSelectedSlot();

        // Already on the mace we swapped to: just restart the swap-back countdown.
        if (swappedTo >= 0 && current == swappedTo) {
            ticksLeft = SwapConfig.swapBackDelay();
            return InteractionResult.PASS;
        }

        if (!holdsTriggerWeapon(self)) return InteractionResult.PASS;
        if (!targetAllowed(target)) return InteractionResult.PASS;

        int mace = findMaceInHotbar(inv);
        if (mace < 0 || mace == current) return InteractionResult.PASS;

        Hotbar.select(mc, mace);

        int delay = SwapConfig.swapBackDelay();
        if (delay > 0) {
            swapBackSlot = current;
            swappedTo = mace;
            ticksLeft = delay;
        } else {
            reset();
        }
        return InteractionResult.PASS;
    }

    /** Called every END_CLIENT_TICK: handles the optional swap-back. */
    public static void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || !p.isAlive() || p.isSpectator()) {
            reset();
            return;
        }
        if (swappedTo < 0) return;

        Inventory inv = p.getInventory();
        // The player picked another slot themselves: respect that, cancel swap-back.
        if (inv.getSelectedSlot() != swappedTo) {
            reset();
            return;
        }
        if (--ticksLeft > 0) return;

        // Don't yank the slot while a screen is open or an item is being used; try next tick.
        if (mc.gui.screen() != null || p.isUsingItem()) {
            ticksLeft = 1;
            return;
        }
        Hotbar.select(mc, swapBackSlot);
        reset();
    }

    /** Manual "swap to mace" key. Same safety checks, no target/weapon conditions. */
    public static void manualSwap(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || !canSwapNow(mc, p)) return;
        Inventory inv = p.getInventory();
        int mace = findMaceInHotbar(inv);
        if (mace < 0 || mace == inv.getSelectedSlot()) return;
        reset(); // a manual swap never swaps back on its own
        Hotbar.select(mc, mace);
    }

    public static void reset() {
        swapBackSlot = -1;
        swappedTo = -1;
        ticksLeft = 0;
    }

    // ---------------------------------------------------------------- checks

    /** No screen open, alive, not spectating, not using an item (eating / bow / shield). */
    private static boolean canSwapNow(Minecraft mc, LocalPlayer p) {
        return mc.gui.screen() == null && p.isAlive() && !p.isSpectator() && !p.isUsingItem();
    }

    private static boolean holdsTriggerWeapon(LocalPlayer p) {
        ItemStack held = p.getMainHandItem();
        if (SwapConfig.swords() && held.is(ItemTags.SWORDS)) return true;
        return SwapConfig.axes() && held.is(ItemTags.AXES);
    }

    private static boolean targetAllowed(Entity target) {
        // Players and living mobs only. Armor stands are LivingEntity but not mobs.
        if (!(target instanceof LivingEntity living)) return false;
        String typeId = BuiltInRegistries.ENTITY_TYPE.getKey(target.getType()).toString();
        if (typeId.equals("minecraft:armor_stand")) return false;

        if (SwapConfig.onlyPlayers() && !(target instanceof Player)) return false;
        if (SwapConfig.onlyShielding() && !living.isBlocking()) return false;

        if (SwapConfig.ignorePetsVillagers()) {
            if (target instanceof TamableAnimal pet && pet.isTame()) return false;
            if (typeId.equals("minecraft:villager")
                    || typeId.equals("minecraft:wandering_trader")) return false;
        }
        return true;
    }

    /** First mace in hotbar slots 0-8, left to right. Never looks outside the hotbar. */
    private static int findMaceInHotbar(Inventory inv) {
        for (int i = 0; i < HOTBAR; i++) {
            if (inv.getItem(i).is(Items.MACE)) return i;
        }
        return -1;
    }
}

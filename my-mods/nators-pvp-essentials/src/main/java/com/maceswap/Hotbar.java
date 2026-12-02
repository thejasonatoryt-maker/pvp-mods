package com.maceswap;

import java.util.function.Predicate;

import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * Hotbar helpers. select() changes the slot like scrolling AND immediately sends the normal
 * vanilla "held item changed" packet, so the server knows about the new slot BEFORE any attack
 * or item use that follows in the same moment. (Letting the game send it later is why the
 * first hit used to land with the sword.)
 */
public final class Hotbar {
	private Hotbar() {
	}

	/** First hotbar slot (0-8, left to right) whose stack passes the test, or -1. */
	public static int find(Inventory inv, Predicate<ItemStack> test) {
		for (int i = 0; i < 9; i++) {
			if (test.test(inv.getItem(i))) {
				return i;
			}
		}
		return -1;
	}

	public static void select(Minecraft mc, int slot) {
		if (mc.player == null || slot < 0 || slot > 8) {
			return;
		}
		Inventory inv = mc.player.getInventory();
		if (inv.getSelectedSlot() == slot) {
			return;
		}
		inv.setSelectedSlot(slot);
		if (mc.getConnection() != null) {
			mc.getConnection().send(new ServerboundSetCarriedItemPacket(slot));
		}
	}
}

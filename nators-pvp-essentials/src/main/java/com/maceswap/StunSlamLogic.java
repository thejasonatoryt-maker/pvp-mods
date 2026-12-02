package com.maceswap;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;

/**
 * Shield Break + Stun Slam.
 *
 * When your crosshair is already on a player who is blocking with a shield, and they are inside
 * normal reach: swap to an axe from your hotbar and hit (an axe disables the shield), then a
 * couple of ticks later swap to a mace and hit, then go back to the slot you were on.
 *
 * It never aims for you and never reaches further than vanilla does: it only reacts to what the
 * crosshair is already on. Off by default.
 */
public final class StunSlamLogic {
	private static final int MACE_DELAY_TICKS = 2;
	private static final int COOLDOWN_TICKS = 20;

	private static boolean busy = false;
	private static int waitTicks = 0;
	private static int cooldown = 0;
	private static int originalSlot = -1;
	private static Player target = null;

	private StunSlamLogic() {
	}

	/** True while a sequence is running, so Mace Swap leaves the attacks alone. */
	public static boolean busy() {
		return busy;
	}

	public static void tick(Minecraft mc) {
		LocalPlayer p = mc.player;
		if (p == null || mc.level == null || mc.gameMode == null || !p.isAlive() || p.isSpectator()) {
			finish(mc, false);
			return;
		}
		if (cooldown > 0) {
			cooldown--;
		}

		// second half: mace hit
		if (busy) {
			if (--waitTicks > 0) {
				return;
			}
			int mace = Hotbar.find(p.getInventory(), s -> s.is(Items.MACE));
			if (mace >= 0 && target != null && target.isAlive()) {
				Hotbar.select(mc, mace);
				hit(mc, p, target);
			}
			finish(mc, true);
			return;
		}

		// first half: look for a blocking player under the crosshair
		if (!SwapConfig.stunSlam() || cooldown > 0 || mc.gui.screen() != null || p.isUsingItem()) {
			return;
		}
		if (!(mc.hitResult instanceof EntityHitResult entityHit)
				|| !(entityHit.getEntity() instanceof Player other)
				|| other == p || !other.isBlocking()) {
			return;
		}
		if (p.getAttackStrengthScale(0.5F) < 0.9F) {
			return;   // wait until the swing is charged
		}
		Inventory inv = p.getInventory();
		int axe = Hotbar.find(inv, s -> s.is(ItemTags.AXES));
		if (axe < 0) {
			return;
		}

		busy = true;
		target = other;
		originalSlot = inv.getSelectedSlot();
		waitTicks = MACE_DELAY_TICKS;
		Hotbar.select(mc, axe);
		hit(mc, p, other);
	}

	private static void hit(Minecraft mc, LocalPlayer p, Player victim) {
		mc.gameMode.attack(p, victim);
		p.swing(InteractionHand.MAIN_HAND);
	}

	private static void finish(Minecraft mc, boolean restore) {
		if (restore && originalSlot >= 0) {
			Hotbar.select(mc, originalSlot);
		}
		if (busy) {
			cooldown = COOLDOWN_TICKS;
		}
		busy = false;
		target = null;
		originalSlot = -1;
		waitTicks = 0;
	}
}

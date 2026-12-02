package com.maceswap;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Small menu with one button per module: click to switch it ON or OFF. */
public class ModulesScreen extends Screen {
	private static final int W = 220;
	private static final int ROW = 26;

	public ModulesScreen() {
		super(Component.literal("Nator's Pvp Essentials"));
	}

	@Override
	protected void init() {
		int x = (this.width - W) / 2;
		int y = this.height / 2 - 62;

		toggle(x, y, "Mace Swap", SwapConfig::enabled, v -> {
			SwapConfig.setEnabled(v);
			SwapLogic.reset();
		});
		toggle(x, y + ROW, "Auto Cart (bow shot)", SwapConfig::autoCartBow, SwapConfig::setAutoCartBow);
		toggle(x, y + 2 * ROW, "Auto Cart (flint & steel)", SwapConfig::autoCartFlint, SwapConfig::setAutoCartFlint);
		toggle(x, y + 3 * ROW, "Shield Break + Stun Slam", SwapConfig::stunSlam, SwapConfig::setStunSlam);

		this.addRenderableWidget(Button.builder(Component.literal("Done"), b -> this.onClose())
				.bounds(x, y + 4 * ROW + 8, W, 20).build());
	}

	private void toggle(int x, int y, String name, BooleanSupplier get, Consumer<Boolean> set) {
		this.addRenderableWidget(Button.builder(label(name, get.getAsBoolean()), b -> {
			set.accept(!get.getAsBoolean());
			b.setMessage(label(name, get.getAsBoolean()));
		}).bounds(x, y, W, 20).build());
	}

	private static Component label(String name, boolean on) {
		return Component.literal(name + ": " + (on ? "ON" : "OFF"));
	}

	@Override
	public void onClose() {
		this.minecraft.gui.setScreen(null);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		super.extractRenderState(g, mouseX, mouseY, delta);
		String title = "Nator's Pvp Essentials";
		g.text(this.font, title, (this.width - this.font.width(title)) / 2, this.height / 2 - 84, 0xFFFFFFFF, true);
	}
}

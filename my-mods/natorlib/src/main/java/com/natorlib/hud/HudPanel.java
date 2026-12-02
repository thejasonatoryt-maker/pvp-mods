package com.natorlib.hud;

import java.util.List;
import java.util.function.Supplier;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

/**
 * A small text box on the HUD. You give it a supplier that returns the lines to show.
 *
 * Usage: HudPanel p = HudPanel.create("mymod", "overlay", () -> List.of("Hello"));
 */
public final class HudPanel {
	private final Supplier<List<String>> lines;
	private boolean visible = true;
	private int x = 6;
	private int y = 6;

	private HudPanel(Supplier<List<String>> lines) {
		this.lines = lines;
	}

	/** modId and name must be lowercase letters/digits/underscores/dashes and unique per panel. */
	public static HudPanel create(String modId, String name, Supplier<List<String>> lines) {
		HudPanel panel = new HudPanel(lines);
		HudElementRegistry.attachElementBefore(
				VanillaHudElements.CHAT,
				Identifier.fromNamespaceAndPath(modId, name),
				panel::render);
		return panel;
	}

	public void setVisible(boolean visible) {
		this.visible = visible;
	}

	public boolean isVisible() {
		return visible;
	}

	public void setPosition(int x, int y) {
		this.x = x;
		this.y = y;
	}

	private void render(GuiGraphicsExtractor g, DeltaTracker delta) {
		Minecraft mc = Minecraft.getInstance();
		if (!visible || mc.player == null) {
			return;
		}
		List<String> text = lines.get();
		if (text == null || text.isEmpty()) {
			return;
		}

		int lineHeight = 11;
		int width = 0;
		for (String s : text) {
			width = Math.max(width, mc.font.width(s));
		}
		g.fill(x - 3, y - 3, x + width + 3, y + text.size() * lineHeight, 0x90000000);
		for (int i = 0; i < text.size(); i++) {
			g.text(mc.font, text.get(i), x, y + i * lineHeight, 0xFFFFFFFF, true);
		}
	}
}

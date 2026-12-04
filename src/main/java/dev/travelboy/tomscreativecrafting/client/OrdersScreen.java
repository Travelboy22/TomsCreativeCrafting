package dev.travelboy.tomscreativecrafting.client;

import java.util.List;

import com.tom.storagemod.util.IDataReceiver;

import dev.travelboy.tomscreativecrafting.net.Payloads;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.network.PacketDistributor;

/** Lists the orders of the terminal's Create networks, with progress, status and a cancel button. */
public class OrdersScreen extends Screen implements IDataReceiver {
	private static final int W = 276, ROW = 30, ROWS = 6;
	private static final int H = 34 + ROW * ROWS + 30;
	private final Screen parent;
	private int left, top, scroll, refresh;
	private List<Payloads.OrderView> shownFor;
	private int shownScroll = -1;

	public OrdersScreen(Screen parent) {
		super(Component.translatable("tomscreativecrafting.orders.title"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		left = (width - W) / 2;
		top = (height - H) / 2;
		PacketDistributor.sendToServer(new Payloads.OrdersRequest());
		rebuild();
	}

	private void rebuild() {
		clearWidgets();
		List<Payloads.OrderView> orders = ClientState.orders;
		shownFor = orders;
		shownScroll = scroll;
		for (int i = 0; i < ROWS; i++) {
			int idx = scroll + i;
			if (idx >= orders.size())
				break;
			Payloads.OrderView o = orders.get(idx);
			if (o.state() != 0)
				continue;
			int y = top + 30 + i * ROW;
			addRenderableWidget(Button.builder(Component.literal("×"), b -> PacketDistributor.sendToServer(new Payloads.CancelOrder(o.id())))
				.bounds(left + W - 24, y + 5, 16, 16)
				.tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable("tomscreativecrafting.orders.cancel")))
				.build());
		}
		addRenderableWidget(Button.builder(Component.translatable("tomscreativecrafting.order.back"), b -> onClose())
			.bounds(left + W / 2 - 50, top + H - 26, 100, 20).build());
	}

	@Override
	public void tick() {
		if (refresh-- <= 0) {
			refresh = 20;
			PacketDistributor.sendToServer(new Payloads.OrdersRequest());
		}
		int max = Math.max(0, ClientState.orders.size() - ROWS);
		scroll = Math.min(scroll, max);
		if (shownFor != ClientState.orders || shownScroll != scroll)
			rebuild();
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double dx, double dy) {
		int max = Math.max(0, ClientState.orders.size() - ROWS);
		scroll = Math.max(0, Math.min(max, scroll - (int) Math.signum(dy)));
		return true;
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
		super.render(g, mouseX, mouseY, partial);
		g.drawString(font, title, left + 10, top + 10, 0xFFFFFFFF, false);
		List<Payloads.OrderView> orders = ClientState.orders;
		if (orders.isEmpty()) {
			g.drawWordWrap(font, Component.translatable("tomscreativecrafting.orders.none"), left + 10, top + 34, W - 20, 0xFFA0A0A0);
			return;
		}
		for (int i = 0; i < ROWS; i++) {
			int idx = scroll + i;
			if (idx >= orders.size())
				break;
			Payloads.OrderView o = orders.get(idx);
			int y = top + 30 + i * ROW;
			g.fill(left + 6, y, left + W - 6, y + ROW - 2, 0x40FFFFFF);
			g.renderItem(o.item(), left + 10, y + 5);
			Component name = Component.literal(o.amount() + " × ").append(o.item().getHoverName());
			g.drawString(font, trim(name, W - 110), left + 30, y + 3, 0xFFFFFFFF, false);
			int color = o.state() == 1 ? 0xFF7CFC7C : o.state() == 2 ? 0xFFA0A0A0 : 0xFFE0C060;
			g.drawString(font, trim(o.status(), W - 62), left + 30, y + 15, color, false);
			String progress = o.delivered() + "/" + o.amount();
			g.drawString(font, progress, left + W - 30 - font.width(progress), y + 3, 0xFFB0E0FF, false);
			int barX = left + W - 80, barW = 48;
			g.fill(barX, y + 12, barX + barW, y + 14, 0xFF303030);
			g.fill(barX, y + 12, barX + Math.round(barW * Math.min(1f, o.delivered() / (float) Math.max(1, o.amount()))), y + 14, 0xFF4FC3F7);
			if (mouseX >= left + 30 && mouseX < left + W - 30 && mouseY >= y && mouseY < y + ROW - 2)
				g.renderComponentTooltip(font, List.of(
					o.item().getHoverName(),
					Component.translatable("tomscreativecrafting.orders.owner", o.owner()).withStyle(ChatFormatting.GRAY),
					Component.translatable("tomscreativecrafting.orders.batches", o.batchesSent(), o.batchesTotal()).withStyle(ChatFormatting.GRAY),
					o.status()), mouseX, mouseY);
		}
	}

	private FormattedCharSequence trim(Component c, int width) {
		List<FormattedCharSequence> lines = font.split(c, width);
		return lines.isEmpty() ? FormattedCharSequence.EMPTY : lines.get(0);
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partial) {
		super.renderBackground(g, mouseX, mouseY, partial);
		g.fill(left - 1, top - 1, left + W + 1, top + H + 1, 0xFF4FC3F7);
		g.fill(left, top, left + W, top + H, 0xF0181C20);
	}

	@Override
	public void onClose() {
		minecraft.setScreen(parent);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void receive(CompoundTag tag) {
		if (parent instanceof IDataReceiver r)
			r.receive(tag);
	}
}

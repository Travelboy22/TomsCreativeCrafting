package dev.travelboy.tomscreativecrafting.client;

import java.util.ArrayList;
import java.util.List;

import com.tom.storagemod.util.IDataReceiver;

import dev.travelboy.tomscreativecrafting.net.Payloads;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/** Popup over a Tom's terminal: choose an amount, see what it takes, place the order. */
public class OrderScreen extends Screen implements IDataReceiver {
	private static final int W = 236, H = 214;
	private final Screen parent;
	private final ItemStack item;
	private EditBox amountBox;
	private Button orderButton;
	private int amount = 1;
	private int requestedAmount = -1;
	private int requestDelay;
	private int left, top;
	private final List<Hover> hovers = new ArrayList<>();

	private record Hover(int x, int y, ItemStack stack, int count) {}

	public OrderScreen(Screen parent, ItemStack item) {
		super(Component.translatable("tomscreativecrafting.order.title"));
		this.parent = parent;
		this.item = item.copyWithCount(1);
		ClientState.plan = null;
	}

	@Override
	protected void init() {
		left = (width - W) / 2;
		top = (height - H) / 2;
		amountBox = new EditBox(font, left + 58, top + 30, 44, 14, Component.translatable("tomscreativecrafting.order.amount"));
		amountBox.setFilter(s -> s.isEmpty() || s.matches("\\d{1,7}"));
		amountBox.setValue(Integer.toString(amount));
		amountBox.setResponder(s -> {
			try {
				amount = s.isEmpty() ? 0 : Integer.parseInt(s);
			} catch (NumberFormatException e) {
				amount = 0;
			}
			requestDelay = 4;
		});
		addRenderableWidget(amountBox);
		setInitialFocus(amountBox);
		int bx = left + 106;
		for (int delta : new int[] { -16, -1, 1, 16, 64 }) {
			String label = (delta > 0 ? "+" : "") + delta;
			int w = delta == -16 || delta == 16 || delta == 64 ? 24 : 18;
			addRenderableWidget(Button.builder(Component.literal(label), b -> setAmount(amount + delta)).bounds(bx, top + 28, w, 18).build());
			bx += w + 2;
		}
		orderButton = addRenderableWidget(Button.builder(Component.translatable("tomscreativecrafting.order.confirm"), b -> confirm())
			.bounds(left + W / 2 - 104, top + H - 26, 100, 20).build());
		addRenderableWidget(Button.builder(Component.translatable("tomscreativecrafting.order.back"), b -> onClose())
			.bounds(left + W / 2 + 4, top + H - 26, 100, 20).build());
	}

	private void setAmount(int a) {
		amount = Math.max(1, Math.min(a, 1_000_000));
		amountBox.setValue(Integer.toString(amount));
		requestDelay = 0;
	}

	private void confirm() {
		if (amount < 1 || ClientState.plan == null || !ClientState.plan.craftable())
			return;
		PacketDistributor.sendToServer(new Payloads.PlaceOrder(item, amount));
		onClose();
	}

	@Override
	public void tick() {
		if (amount >= 1 && amount != requestedAmount && requestDelay-- <= 0) {
			requestedAmount = amount;
			PacketDistributor.sendToServer(new Payloads.PlanRequest(item, amount));
		}
		Payloads.PlanView plan = ClientState.plan;
		orderButton.active = amount >= 1 && plan != null && plan.craftable() && plan.amount() == amount;
	}

	@Override
	public boolean keyPressed(int key, int scan, int mods) {
		if ((key == 257 || key == 335) && orderButton.active) {
			confirm();
			return true;
		}
		return super.keyPressed(key, scan, mods);
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
		super.render(g, mouseX, mouseY, partial);
		hovers.clear();
		g.drawString(font, Component.translatable("tomscreativecrafting.order.amount"), left + 10, top + 33, 0xFFE0E0E0, false);
		g.renderItem(item, left + 10, top + 8);
		g.drawString(font, Component.translatable("tomscreativecrafting.order.heading", item.getHoverName()), left + 30, top + 12, 0xFFFFFFFF, false);

		int y = top + 54;
		Payloads.PlanView plan = ClientState.plan;
		if (plan == null || plan.amount() != amount) {
			g.drawString(font, Component.translatable("tomscreativecrafting.order.checking"), left + 10, y, 0xFFA0A0A0, false);
		} else if (!plan.craftable()) {
			g.drawWordWrap(font, Component.translatable("tomscreativecrafting.order.not_craftable"), left + 10, y, W - 20, 0xFFFF6060);
		} else {
			y = section(g, Component.translatable("tomscreativecrafting.order.crafts"), plan.crafts(), y, 0xFF4FC3F7);
			y = section(g, Component.translatable("tomscreativecrafting.order.uses"), plan.uses(), y, 0xFFE0E0E0);
			if (!plan.missing().isEmpty()) {
				y = section(g, Component.translatable("tomscreativecrafting.order.missing"), plan.missing(), y, 0xFFFF6060);
				g.drawWordWrap(font, Component.translatable("tomscreativecrafting.order.missing_note").withStyle(ChatFormatting.GRAY),
					left + 10, y, W - 20, 0xFFA0A0A0);
			}
		}
		for (Hover h : hovers) {
			if (mouseX >= h.x && mouseY >= h.y && mouseX < h.x + 16 && mouseY < h.y + 16) {
				List<Component> tip = new ArrayList<>(getTooltipFromItem(minecraft, h.stack));
				tip.add(Component.translatable("tomscreativecrafting.order.count", h.count).withStyle(ChatFormatting.GRAY));
				g.renderComponentTooltip(font, tip, mouseX, mouseY);
			}
		}
	}

	private int section(GuiGraphics g, Component title, List<Payloads.Line> lines, int y, int color) {
		if (lines.isEmpty())
			return y;
		g.drawString(font, title, left + 10, y, color, false);
		y += 11;
		int perRow = (W - 20) / 18;
		int shown = Math.min(lines.size(), perRow * 2);
		for (int i = 0; i < shown; i++) {
			Payloads.Line l = lines.get(i);
			int x = left + 10 + (i % perRow) * 18;
			int iy = y + (i / perRow) * 18;
			g.renderItem(l.stack(), x, iy);
			String count = compact(l.count());
			g.pose().pushPose();
			g.pose().translate(0, 0, 200);
			g.pose().scale(0.6f, 0.6f, 1);
			g.drawString(font, count, (int) ((x + 17 - font.width(count) * 0.6f) / 0.6f), (int) ((iy + 11) / 0.6f), 0xFFFFFFFF, true);
			g.pose().popPose();
			hovers.add(new Hover(x, iy, l.stack(), l.count()));
		}
		return y + ((shown + perRow - 1) / perRow) * 18 + 3;
	}

	private static String compact(int n) {
		if (n < 1000)
			return Integer.toString(n);
		if (n < 1_000_000)
			return (n / 100) / 10f + "k";
		return (n / 100_000) / 10f + "M";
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

	/** Tom's sends terminal updates to the open screen; pass them on so the terminal stays in sync. */
	@Override
	public void receive(CompoundTag tag) {
		if (parent instanceof IDataReceiver r)
			r.receive(tag);
	}
}

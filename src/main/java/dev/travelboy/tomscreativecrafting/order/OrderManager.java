package dev.travelboy.tomscreativecrafting.order;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

import javax.annotation.Nullable;

import com.simibubi.create.Create;
import com.simibubi.create.content.logistics.BigItemStack;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBehaviour;
import com.simibubi.create.content.logistics.packagerLink.RequestPromiseQueue;

import dev.travelboy.tomscreativecrafting.Config;
import dev.travelboy.tomscreativecrafting.logistics.CraftGauges;
import dev.travelboy.tomscreativecrafting.logistics.CraftGauges.FireResult;
import dev.travelboy.tomscreativecrafting.logistics.FactoryLogisticsCompat;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;

/** All orders of the world. Stored with the overworld; ticked from the server tick. */
public class OrderManager extends SavedData {
	private static final String NAME = "tomscreativecrafting_orders";
	@Nullable
	private static OrderManager current;

	private final List<CraftOrder> orders = new ArrayList<>();
	private int nextId = 1;

	public static OrderManager get(MinecraftServer server) {
		ServerLevel overworld = server.overworld();
		OrderManager m = overworld.getDataStorage().computeIfAbsent(
			new SavedData.Factory<>(OrderManager::new, OrderManager::load, null), NAME);
		current = m;
		return m;
	}

	public static void serverStopped() {
		current = null;
	}

	public sealed interface PlaceResult {
		record Placed(CraftOrder order) implements PlaceResult {}
		record Failed(Component reason) implements PlaceResult {}
	}

	public PlaceResult place(UUID owner, String ownerName, Set<UUID> networks, ItemStack item, int amount, long now) {
		if (amount < 1 || amount > Config.MAX_ORDER_AMOUNT.get())
			return new PlaceResult.Failed(Component.translatable("tomscreativecrafting.order.bad_amount", Config.MAX_ORDER_AMOUNT.get()));
		Planner.Plan plan = Planner.plan(networks, item, amount);
		if (!plan.craftable() || plan.steps().isEmpty())
			return new PlaceResult.Failed(Component.translatable("tomscreativecrafting.order.not_craftable"));
		UUID net = plan.steps().get(plan.steps().size() - 1).network;
		long running = orders.stream().filter(o -> o.state == CraftOrder.State.RUNNING && o.top().network.equals(net)).count();
		if (running >= Config.MAX_ORDERS_PER_NETWORK.get())
			return new PlaceResult.Failed(Component.translatable("tomscreativecrafting.order.too_many"));
		Component refused = dev.travelboy.tomscreativecrafting.compat.kubejs.KubeCompat.orderPlaced(owner, ownerName, item, amount);
		if (refused != null)
			return new PlaceResult.Failed(refused);
		CraftOrder order = new CraftOrder(nextId++, owner, ownerName, item, amount, Set.copyOf(networks), plan.steps());
		order.lastProgress = now;
		order.status = Component.translatable("tomscreativecrafting.status.starting");
		orders.add(order);
		setDirty();
		return new PlaceResult.Placed(order);
	}

	public boolean cancel(int id, Collection<UUID> visibleNetworks, long now) {
		for (CraftOrder o : orders) {
			if (o.id == id && o.state == CraftOrder.State.RUNNING && o.networks.stream().anyMatch(visibleNetworks::contains)) {
				o.state = CraftOrder.State.CANCELLED;
				o.finishedAt = now;
				o.status = Component.translatable("tomscreativecrafting.status.cancelled");
				setDirty();
				dev.travelboy.tomscreativecrafting.compat.kubejs.KubeCompat.orderCancelled(o);
				return true;
			}
		}
		return false;
	}

	/** Orders placed from a terminal that sees any of these networks, newest first. */
	public List<CraftOrder> ordersFor(Collection<UUID> networks) {
		List<CraftOrder> out = new ArrayList<>();
		for (int i = orders.size() - 1; i >= 0; i--) {
			CraftOrder o = orders.get(i);
			if (o.networks.stream().anyMatch(networks::contains))
				out.add(o);
		}
		return out;
	}

	public List<CraftOrder> all() {
		return orders;
	}

	public void tick(MinecraftServer server) {
		long now = server.overworld().getGameTime();
		int interval = Config.REQUEST_INTERVAL.get();
		for (Iterator<CraftOrder> it = orders.iterator(); it.hasNext();) {
			CraftOrder o = it.next();
			if (o.state != CraftOrder.State.RUNNING) {
				if (now - o.finishedAt > Config.KEEP_FINISHED_TICKS.get()) {
					it.remove();
					setDirty();
				}
				continue;
			}
			if ((now + o.id) % interval != 0)
				continue;
			update(server, o, now);
		}
	}

	private void update(MinecraftServer server, CraftOrder o, long now) {
		if (o.top().arrived >= o.amount) {
			o.state = CraftOrder.State.DONE;
			o.finishedAt = now;
			o.status = Component.translatable("tomscreativecrafting.status.done");
			setDirty();
			dev.travelboy.tomscreativecrafting.compat.kubejs.KubeCompat.orderFinished(o);
			net.minecraft.server.level.ServerPlayer owner = server.getPlayerList().getPlayer(o.owner);
			dev.travelboy.tomscreativecrafting.book.LogisticsTrigger.fire(owner, "order_done");
			if (o.steps.size() > 1)
				dev.travelboy.tomscreativecrafting.book.LogisticsTrigger.fire(owner, "sub_components");
			return;
		}
		int maxPerRequest = Config.MAX_BATCHES_PER_REQUEST.get();
		int maxInFlight = Config.MAX_BATCHES_IN_FLIGHT.get();
		for (OrderStep step : o.steps) {
			step.waiting = null;
			if (step.allSent())
				continue;
			FactoryPanelBehaviour g = step.gauge.resolve(server);
			if (g == null) {
				step.waiting = Component.translatable("tomscreativecrafting.status.gauge_unloaded", step.output.getHoverName());
				continue;
			}
			if (!CraftGauges.isCraftGauge(g) || !ItemStack.isSameItemSameComponents(g.getFilter(), step.output)) {
				step.waiting = Component.translatable("tomscreativecrafting.status.gauge_changed", step.output.getHoverName());
				continue;
			}
			step.perBatch = Math.max(1, g.recipeOutput);
			int inFlight = (step.inFlightItems() + step.perBatch - 1) / step.perBatch;
			if (inFlight >= maxInFlight) {
				step.waiting = Component.translatable("tomscreativecrafting.status.in_flight", step.output.getHoverName());
				continue;
			}
			int batches = Math.min(step.batchesTotal - step.batchesSent, Math.min(maxPerRequest, maxInFlight - inFlight));
			FireResult r = CraftGauges.fire(g, batches);
			if (r instanceof FireResult.Sent sent) {
				step.batchesSent += sent.batches();
				o.lastProgress = now;
				setDirty();
			} else if (r instanceof FireResult.Missing m) {
				BigItemStack first = m.missing().get(0);
				boolean beingMade = o.steps.stream().anyMatch(s -> s != step && !s.finished()
					&& ItemStack.isSameItemSameComponents(s.output, first.stack));
				step.waiting = Component.translatable(beingMade ? "tomscreativecrafting.status.waiting_component"
					: "tomscreativecrafting.status.missing", first.count, first.stack.getHoverName());
			} else if (r instanceof FireResult.Busy) {
				step.waiting = Component.translatable("tomscreativecrafting.status.busy");
			} else if (r instanceof FireResult.Broken b) {
				step.waiting = Component.translatable("tomscreativecrafting.status.broken_" + b.reason(), step.output.getHoverName());
			}
		}
		o.status = statusOf(o);
	}

	private static Component statusOf(CraftOrder o) {
		for (OrderStep s : o.steps)
			if (s.waiting != null)
				return s.waiting;
		boolean allSent = o.steps.stream().allMatch(OrderStep::allSent);
		if (allSent)
			return Component.translatable("tomscreativecrafting.status.delivering", o.delivered(), o.amount);
		return Component.translatable("tomscreativecrafting.status.crafting", o.batchesSent(), o.batchesTotal());
	}

	/** Called (via mixin) when items enter a Create network's storage while promises are open. */
	public static void onItemEntered(RequestPromiseQueue queue, ItemStack stack, int amount) {
		if (dev.travelboy.tomscreativecrafting.compat.TaeCompat.ACTIVE) {
			if (!FactoryLogisticsCompat.active())
				dev.travelboy.tomscreativecrafting.compat.TaeBridge.itemEntered(queue, stack, amount);
			return;
		}
		// With Create: Factory Logistics, arrivals come from onPackagerArrivals instead (see FactoryLogisticsCompat)
		if (FactoryLogisticsCompat.active())
			return;
		count(amount, s -> ItemStack.isSameItemSameComponents(s.output, stack) && Create.LOGISTICS.getQueuedPromises(s.network) == queue);
	}

	/**
	 * Outputs that running orders still wait for on this network. Used with Create: Factory Logistics, whose
	 * packagers do not report arrivals the way Create's do.
	 */
	public static List<ItemStack> awaited(UUID network) {
		if (dev.travelboy.tomscreativecrafting.compat.TaeCompat.ACTIVE)
			return dev.travelboy.tomscreativecrafting.compat.TaeBridge.awaited(network);
		OrderManager m = current;
		if (m == null)
			return List.of();
		List<ItemStack> out = new ArrayList<>();
		for (CraftOrder o : m.orders) {
			if (o.state != CraftOrder.State.RUNNING)
				continue;
			for (OrderStep s : o.steps)
				if (s.inFlightItems() > 0 && s.network.equals(network)
					&& out.stream().noneMatch(i -> ItemStack.isSameItemSameComponents(i, s.output)))
					out.add(s.output);
		}
		return out;
	}

	/** A packager on this network found more of an awaited item in its inventory than at its last scan. */
	public static void onPackagerArrivals(UUID network, ItemStack stack, int amount) {
		if (dev.travelboy.tomscreativecrafting.compat.TaeCompat.ACTIVE) {
			dev.travelboy.tomscreativecrafting.compat.TaeBridge.packagerArrivals(network, stack, amount);
			return;
		}
		count(amount, s -> s.network.equals(network) && ItemStack.isSameItemSameComponents(s.output, stack));
	}

	private static void count(int amount, Predicate<OrderStep> matches) {
		OrderManager m = current;
		if (m == null || amount <= 0)
			return;
		for (CraftOrder o : m.orders) {
			if (o.state != CraftOrder.State.RUNNING)
				continue;
			for (OrderStep s : o.steps) {
				if (amount <= 0)
					return;
				int open = s.inFlightItems();
				if (open <= 0 || !matches.test(s))
					continue;
				int take = Math.min(open, amount);
				s.arrived += take;
				amount -= take;
				m.setDirty();
			}
		}
	}

	@Override
	public CompoundTag save(CompoundTag tag, HolderLookup.Provider reg) {
		tag.putInt("NextId", nextId);
		ListTag list = new ListTag();
		for (CraftOrder o : orders)
			list.add(o.save(reg));
		tag.put("Orders", list);
		return tag;
	}

	public static OrderManager load(CompoundTag tag, HolderLookup.Provider reg) {
		OrderManager m = new OrderManager();
		m.nextId = Math.max(1, tag.getInt("NextId"));
		for (Tag t : tag.getList("Orders", Tag.TAG_COMPOUND)) {
			CraftOrder o = CraftOrder.load((CompoundTag) t, reg);
			if (o != null)
				m.orders.add(o);
		}
		return m;
	}
}

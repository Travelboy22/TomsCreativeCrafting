package dev.travelboy.tomscreativecrafting.logistics;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import javax.annotation.Nullable;

import org.apache.commons.lang3.mutable.MutableBoolean;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.Create;
import com.simibubi.create.api.packager.InventoryIdentifier;
import com.simibubi.create.content.logistics.BigItemStack;
import com.simibubi.create.content.logistics.box.PackageItem;
import com.simibubi.create.content.logistics.packager.IdentifiedInventory;
import com.simibubi.create.content.logistics.packager.InventorySummary;
import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import com.simibubi.create.content.logistics.packager.PackagingRequest;
import com.simibubi.create.content.logistics.packager.repackager.RepackagerBlockEntity;
import com.simibubi.create.content.logistics.packagerLink.PackagerLinkBlock;
import com.simibubi.create.content.logistics.packagerLink.PackagerLinkBlockEntity;
import com.simibubi.create.content.logistics.packagerLink.RequestPromiseQueue;
import com.simibubi.create.content.logistics.stockTicker.PackageOrderWithCrafts;
import com.tom.storagemod.tile.AbstractInventoryCableConnectorBlockEntity;

import dev.travelboy.tomscreativecrafting.Config;
import dev.travelboy.tomscreativecrafting.TomsCreativeCrafting;

import net.createmod.catnip.data.Pair;
import net.createmod.catnip.math.BlockFace;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;

/**
 * Interface Links: a Create Stock Link placed straight on a Tom's Inventory Cable Connector puts the whole Tom's storage on
 * the link's logistics network, with no packager in between. Its items count as network stock, and when a request
 * for them comes in:
 * <ul>
 * <li>if a Packager somewhere nearby has a sign with the request's address, the items go straight from storage into
 * that packager, which unpacks them into its machine (no sender packager, chute or belt needed);</li>
 * <li>otherwise a Packager on the same interface (if there is one) packs them the normal Create way, so they can
 * travel by chute, belt or Frogport and chain conveyor.</li>
 * </ul>
 * Items arriving in the storage settle Create's promises like a packager's inventory would.
 */
@Mod.EventBusSubscriber(modid = TomsCreativeCrafting.MOD_ID)
public final class InterfaceLinks {
	private InterfaceLinks() {}

	/** Blocks a Stock Link can turn into a storage link (any block with an item handler). Data: {@code tags/blocks/link_hosts.json}. */
	public static final net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block> LINK_HOSTS = net.minecraft.tags.TagKey.create(
		net.minecraft.core.registries.Registries.BLOCK, new net.minecraft.resources.ResourceLocation(TomsCreativeCrafting.MOD_ID, "link_hosts"));

	/**
	 * The storage block this Stock Link is placed on (a block in {@link #LINK_HOSTS} with an item handler, by default
	 * Tom's Inventory Cable Connector), or null: also when the link is switched off by redstone or Interface Links are off.
	 */
	@Nullable
	public static BlockEntity attached(PackagerLinkBlockEntity link) {
		Level level = link.getLevel();
		if (level == null || link.behaviour == null || link.behaviour.redstonePower == 15 || !Config.LINKS_ENABLED.get())
			return null;
		BlockState state = link.getBlockState();
		if (!AllBlocks.STOCK_LINK.has(state))
			return null;
		BlockPos on = link.getBlockPos().relative(PackagerLinkBlock.getConnectedDirection(state).getOpposite());
		if (!level.isLoaded(on) || !level.getBlockState(on).is(LINK_HOSTS))
			return null;
		BlockEntity host = level.getBlockEntity(on);
		return host != null && storage(host) != null ? host : null;
	}

	/** The host's whole storage as one item handler. */
	@Nullable
	static IItemHandler storage(BlockEntity host) {
		return host.getCapability(ForgeCapabilities.ITEM_HANDLER, null).orElse(null);
	}

	/** Tells two links on the same storage apart from different storages, so Create counts each storage once. */
	public record StorageId(Object storage) implements InventoryIdentifier {
		@Override
		public boolean contains(BlockFace face) {
			return false;
		}
	}

	/** Tom's cable connectors of one storage share an identity (their connector); any other host is its own storage. */
	public static InventoryIdentifier identifier(BlockEntity host) {
		Object storage = host instanceof AbstractInventoryCableConnectorBlockEntity cc ? ((dev.travelboy.tomscreativecrafting.mixin.CableConnectorAccessor) cc).tcc$getMaster() : null;
		return new StorageId(storage != null ? storage : host);
	}

	// ------------------------------------------------------------------------------------------- stock

	/** Last summary per link, to see what arrived since. */
	private static final Map<PackagerLinkBlockEntity, InventorySummary> LAST = new WeakHashMap<>();

	/** The storage's items as network stock (empty when the requester is this very storage). */
	public static InventorySummary summary(PackagerLinkBlockEntity link, BlockEntity iface, @Nullable IdentifiedInventory ignored) {
		IItemHandler h = storage(iface);
		if (h == null)
			return InventorySummary.EMPTY;
		InventorySummary now = new InventorySummary();
		for (int i = 0; i < h.getSlots(); i++) {
			ItemStack s = h.getStackInSlot(i);
			if (!s.isEmpty())
				now.add(s);
		}
		reportArrivals(link, now);
		if (ignored != null && (ignored.handler() == h || identifier(iface).equals(ignored.identifier())))
			return InventorySummary.EMPTY;
		return now;
	}

	/** Items that went up since the last look count as arrivals for Create's promises (as a packager reports them). */
	private static void reportArrivals(PackagerLinkBlockEntity link, InventorySummary now) {
		InventorySummary before = LAST.put(link, now);
		if (before == null || link.behaviour.freqId == null || !Create.LOGISTICS.hasQueuedPromises(link.behaviour.freqId))
			return;
		RequestPromiseQueue promises = Create.LOGISTICS.getQueuedPromises(link.behaviour.freqId);
		for (BigItemStack s : now.getStacks()) {
			int gained = s.count - before.getCountOf(s.stack);
			if (gained > 0)
				promises.itemEnteredSystem(s.stack, gained);
		}
	}

	/** Called by an interface now and then, so arrivals are noticed even when nobody asks for the stock. */
	public static void refresh(BlockEntity iface) {
		Level level = iface.getLevel();
		for (Direction d : Direction.values()) {
			BlockPos pos = iface.getBlockPos().relative(d);
			if (!level.isLoaded(pos))
				continue;
			BlockState state = level.getBlockState(pos);
			if (AllBlocks.STOCK_LINK.has(state) && PackagerLinkBlock.getConnectedDirection(state) == d
				&& level.getBlockEntity(pos) instanceof PackagerLinkBlockEntity link && attached(link) == iface)
				summary(link, iface, null);
		}
	}

	// ------------------------------------------------------------------------------------------- requests

	/** Requests to be filled straight from a storage, by the packager they were handed to. */
	private static final Map<PackagingRequest, Source> DIRECT = Collections.synchronizedMap(new IdentityHashMap<>());

	private record Source(Level level, BlockPos iface, long made) {}

	/** Like a packager link: which packager takes this request, and the request itself. Null if none can. */
	@Nullable
	public static Pair<PackagerBlockEntity, PackagingRequest> processRequest(PackagerLinkBlockEntity link, BlockEntity iface,
		ItemStack stack, int amount, String address, int linkIndex, MutableBoolean finalLink, int orderId,
		@Nullable PackageOrderWithCrafts context, @Nullable IdentifiedInventory ignored) {
		int have = summary(link, iface, ignored).getCountOf(stack);
		if (have <= 0)
			return null;
		int count = Math.min(amount, have);
		PackagerBlockEntity receiver = receiver(iface.getLevel(), iface.getBlockPos(), address);
		if (receiver != null) {
			PackagingRequest r = PackagingRequest.create(stack, count, address, linkIndex, finalLink, 0, orderId, context);
			DIRECT.put(r, new Source(iface.getLevel(), iface.getBlockPos(), iface.getLevel().getGameTime()));
			return Pair.of(receiver, r);
		}
		PackagerBlockEntity sender = sender(iface);
		if (sender == null)
			return null;
		return Pair.of(sender, PackagingRequest.create(stack, count, address, linkIndex, finalLink, 0, orderId, context));
	}

	/**
	 * A packager on an Inventory Cable Connector of this storage, packing out of it: Create's usual sender (for example
	 * under a Frogport). The one on this interface first, then the nearest on any other interface of the storage.
	 */
	@Nullable
	static PackagerBlockEntity sender(BlockEntity iface) {
		PackagerBlockEntity own = senderOn(iface);
		if (own != null || !(iface instanceof AbstractInventoryCableConnectorBlockEntity tom))
			return own;
		Object storage = ((dev.travelboy.tomscreativecrafting.mixin.CableConnectorAccessor) tom).tcc$getMaster();
		if (storage == null)
			return null;
		PackagerBlockEntity best = null;
		double bestDist = Double.MAX_VALUE;
		for (AbstractInventoryCableConnectorBlockEntity other : dev.travelboy.tomscreativecrafting.toms.InterfaceRegistry.loaded(iface.getLevel())) {
			if (other == iface || ((dev.travelboy.tomscreativecrafting.mixin.CableConnectorAccessor) other).tcc$getMaster() != storage)
				continue;
			PackagerBlockEntity p = senderOn(other);
			double dist = other.getBlockPos().distSqr(iface.getBlockPos());
			if (p != null && dist < bestDist) {
				best = p;
				bestDist = dist;
			}
		}
		return best;
	}

	@Nullable
	private static PackagerBlockEntity senderOn(BlockEntity iface) {
		Level level = iface.getLevel();
		for (Direction d : Direction.values()) {
			BlockPos pos = iface.getBlockPos().relative(d);
			if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof PackagerBlockEntity p && !(p instanceof RepackagerBlockEntity)
				&& p.targetInventory != null && iface.getBlockPos().equals(p.targetInventory.getTarget().getConnectedPos()))
				return p;
		}
		return null;
	}

	/** Loaded packagers with a sign address, registered as they tick. */
	private static final Set<PackagerBlockEntity> SIGNED = Collections.newSetFromMap(new WeakHashMap<>());

	public static void track(PackagerBlockEntity p) {
		if (p.getLevel() != null && !p.getLevel().isClientSide)
			SIGNED.add(p);
	}

	/** The nearest packager whose sign matches the address and that feeds a machine (not a Tom's storage). */
	@Nullable
	static PackagerBlockEntity receiver(Level level, BlockPos from, String address) {
		if (address == null || address.isBlank() || !Config.DIRECT_DELIVERY.get())
			return null;
		PackagerBlockEntity best = null;
		double bestDist = (double) Config.DIRECT_RANGE.get() * Config.DIRECT_RANGE.get();
		for (PackagerBlockEntity p : new ArrayList<>(SIGNED)) {
			if (p.isRemoved() || p.getLevel() != level || p instanceof RepackagerBlockEntity || p.signBasedAddress == null
				|| p.signBasedAddress.isBlank() || !PackageItem.matchAddress(address, p.signBasedAddress))
				continue;
			if (p.targetInventory == null)
				continue;
			if (level.getBlockState(p.targetInventory.getTarget().getConnectedPos()).is(LINK_HOSTS))
				continue; // a packager on a storage sends, it does not receive
			double dist = p.getBlockPos().distSqr(from);
			if (dist <= bestDist) {
				best = p;
				bestDist = dist;
			}
		}
		return best;
	}

	/**
	 * Run by a packager before it packs: takes out the requests meant to come straight from a storage and delivers
	 * them, returning the rest for the packager's own work.
	 */
	public static List<PackagingRequest> takeDirect(PackagerBlockEntity receiver, @Nullable List<PackagingRequest> requests) {
		if (requests == null || requests.isEmpty() || DIRECT.isEmpty())
			return requests;
		List<PackagingRequest> rest = new ArrayList<>();
		List<PackagingRequest> mine = new ArrayList<>();
		Source source = null;
		for (PackagingRequest r : requests) {
			Source s = DIRECT.remove(r);
			if (s == null) {
				rest.add(r);
			} else {
				mine.add(r);
				source = s;
			}
		}
		if (mine.isEmpty())
			return requests;
		// one package per 9 stacks, like a packager would make
		List<ItemStack> items = new ArrayList<>();
		for (PackagingRequest r : mine) {
			int left = r.getCount();
			while (left > 0) {
				int n = Math.min(left, r.item().getMaxStackSize());
				items.add(r.item().copyWithCount(n));
				left -= n;
			}
		}
		PackagingRequest first = mine.get(0);
		int fragments = (items.size() + PackageItem.SLOTS - 1) / PackageItem.SLOTS;
		for (int f = 0; f < fragments; f++) {
			List<ItemStack> chunk = items.subList(f * PackageItem.SLOTS, Math.min(items.size(), (f + 1) * PackageItem.SLOTS));
			ItemStackHandler contents = new ItemStackHandler(PackageItem.SLOTS);
			for (int i = 0; i < chunk.size(); i++)
				contents.setStackInSlot(i, chunk.get(i).copy());
			ItemStack box = PackageItem.containing(contents);
			PackageItem.addAddress(box, first.address());
			PackageItem.setOrder(box, first.orderId(), first.linkIndex(), first.finalLink().booleanValue(), f, f == fragments - 1,
				first.context());
			PENDING.add(new Delivery(source.level, source.iface, receiver.getBlockPos(), box, new ArrayList<>(chunk),
				source.level.getGameTime()));
		}
		deliverAll();
		return rest;
	}

	// ------------------------------------------------------------------------------------------- delivery

	/** A package on its way from a storage into a packager; retried until the machine has room. */
	private record Delivery(Level level, BlockPos iface, BlockPos packager, ItemStack box, List<ItemStack> items, long made) {}

	private static final List<Delivery> PENDING = new ArrayList<>();

	@SubscribeEvent
	public static void tick(TickEvent.ServerTickEvent event) {
		if (event.phase != TickEvent.Phase.END)
			return;
		if (!PENDING.isEmpty())
			deliverAll();
		if (!DIRECT.isEmpty())
			synchronized (DIRECT) {
				DIRECT.values().removeIf(s -> s.level.getGameTime() - s.made > 200);
			}
	}

	private static void deliverAll() {
		for (Iterator<Delivery> it = PENDING.iterator(); it.hasNext();) {
			Delivery d = it.next();
			if (deliver(d) || d.level.getGameTime() - d.made > Config.DELIVERY_TIMEOUT.get())
				it.remove();
		}
	}

	/** Takes the items out of the storage and unpacks the package into the packager's machine. */
	private static boolean deliver(Delivery d) {
		if (!d.level.isLoaded(d.packager) || !d.level.isLoaded(d.iface))
			return false;
		BlockEntity iface = d.level.getBlockEntity(d.iface);
		if (!(d.level.getBlockEntity(d.packager) instanceof PackagerBlockEntity p) || iface == null)
			return true; // gone: drop the delivery, the items are still in storage
		IItemHandler storage = storage(iface);
		if (storage == null || !p.unwrapBox(d.box.copy(), true))
			return false;
		List<ItemStack> taken = new ArrayList<>();
		for (ItemStack want : d.items) {
			int left = want.getCount();
			for (int i = 0; i < storage.getSlots() && left > 0; i++) {
				ItemStack in = storage.getStackInSlot(i);
				if (in.isEmpty() || !ItemStack.isSameItemSameTags(in, want))
					continue;
				ItemStack got = storage.extractItem(i, left, false);
				if (!got.isEmpty()) {
					taken.add(got);
					left -= got.getCount();
				}
			}
			if (left > 0) {
				giveBack(d, storage, taken);
				return false;
			}
		}
		boolean ok = p.unwrapBox(d.box.copy(), false);
		if (!ok) {
			giveBack(d, storage, taken);
			return false;
		}
		return true;
	}

	/** Puts taken items back; anything that no longer fits drops at the interface rather than vanishing. */
	private static void giveBack(Delivery d, IItemHandler storage, List<ItemStack> taken) {
		for (ItemStack s : taken) {
			ItemStack left = s;
			for (int i = 0; i < storage.getSlots() && !left.isEmpty(); i++)
				left = storage.insertItem(i, left, false);
			if (!left.isEmpty())
				net.minecraft.world.level.block.Block.popResource(d.level, d.iface.above(), left);
		}
	}
}

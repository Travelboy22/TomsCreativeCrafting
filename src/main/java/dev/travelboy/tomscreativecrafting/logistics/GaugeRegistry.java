package dev.travelboy.tomscreativecrafting.logistics;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBehaviour;

/**
 * Create does not index factory gauges by logistics network, so every loaded gauge reports
 * itself here while it ticks (see FactoryPanelBehaviourMixin). Server side only.
 */
public final class GaugeRegistry {
	/** Gauges not seen for this many ticks count as unloaded. */
	private static final int STALE_TICKS = 60;

	private static final Map<GaugeKey, Entry> GAUGES = new HashMap<>();
	private static int serverTick;

	private record Entry(WeakReference<FactoryPanelBehaviour> gauge, int lastSeen) {}

	private GaugeRegistry() {}

	public static synchronized void touch(FactoryPanelBehaviour gauge) {
		GaugeKey key = GaugeKey.of(gauge);
		Entry e = GAUGES.get(key);
		if (e != null && e.gauge.get() == gauge && e.lastSeen > serverTick - 10)
			return;
		GAUGES.put(key, new Entry(new WeakReference<>(gauge), serverTick));
	}

	public static synchronized void tick(int tick) {
		serverTick = tick;
		if (tick % 200 != 0)
			return;
		for (Iterator<Entry> it = GAUGES.values().iterator(); it.hasNext();) {
			Entry e = it.next();
			FactoryPanelBehaviour g = e.gauge.get();
			if (g == null || g.blockEntity.isRemoved() || e.lastSeen < serverTick - STALE_TICKS)
				it.remove();
		}
	}

	public static synchronized void clear() {
		GAUGES.clear();
	}

	/** Loaded gauges on this network that have a recipe and can take orders. */
	public static synchronized List<FactoryPanelBehaviour> craftGauges(UUID network) {
		List<FactoryPanelBehaviour> out = new ArrayList<>();
		for (Entry e : GAUGES.values()) {
			FactoryPanelBehaviour g = e.gauge.get();
			if (g == null || g.blockEntity.isRemoved() || e.lastSeen < serverTick - STALE_TICKS)
				continue;
			if (network.equals(g.network) && CraftGauges.isCraftGauge(g))
				out.add(g);
		}
		out.sort((a, b) -> GaugeOrder.compare(a, b));
		return out;
	}

	/** Stable order so the same gauge is picked every time when several make the same item. */
	private static final class GaugeOrder {
		static int compare(FactoryPanelBehaviour a, FactoryPanelBehaviour b) {
			int c = a.getPanelPosition().pos().compareTo(b.getPanelPosition().pos());
			if (c != 0)
				return c;
			return a.getPanelPosition().slot().compareTo(b.getPanelPosition().slot());
		}
	}
}

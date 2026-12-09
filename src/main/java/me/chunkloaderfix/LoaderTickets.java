package me.chunkloaderfix;

import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.World;
import org.bukkit.plugin.Plugin;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;

/**
 * Временные тикеты загрузки чанков от плагина (аналог ванильных тикетов portal / ender_pearl).
 * Один плагин-тикет держит чанк в состоянии ENTITY_TICKING, соседние чанки получают
 * уровни BLOCK_TICKING и BORDER — так же, как работают ванильные тикеты.
 */
public final class LoaderTickets {

    public enum Source { PEARL, PORTAL }

    private static final class Hold {
        long until;
        Source source;
    }

    private final Plugin plugin;
    private final Map<UUID, Map<Long, Hold>> holds = new HashMap<>();

    public LoaderTickets(Plugin plugin) {
        this.plugin = plugin;
    }

    public static long key(int x, int z) {
        return ((long) x << 32) | (z & 0xFFFFFFFFL);
    }

    public static int keyX(long key) {
        return (int) (key >> 32);
    }

    public static int keyZ(long key) {
        return (int) key;
    }

    /** Держать чанк загруженным минимум {@code ticks} тиков с текущего момента. */
    public void hold(World world, int cx, int cz, int ticks, Source source) {
        long until = (long) Bukkit.getCurrentTick() + ticks;
        Map<Long, Hold> map = holds.computeIfAbsent(world.getUID(), id -> new HashMap<>());
        Hold h = map.get(key(cx, cz));
        if (h == null) {
            h = new Hold();
            h.until = until;
            h.source = source;
            map.put(key(cx, cz), h);
            world.addPluginChunkTicket(cx, cz, plugin);
        } else if (until > h.until) {
            h.until = until;
            h.source = source;
        }
    }

    /** Снимает просроченные тикеты. Вызывается каждый тик. */
    public void tick() {
        long now = Bukkit.getCurrentTick();
        for (Iterator<Map.Entry<UUID, Map<Long, Hold>>> wi = holds.entrySet().iterator(); wi.hasNext(); ) {
            Map.Entry<UUID, Map<Long, Hold>> we = wi.next();
            World world = Bukkit.getWorld(we.getKey());
            if (world == null) {
                wi.remove();
                continue;
            }
            for (Iterator<Map.Entry<Long, Hold>> ci = we.getValue().entrySet().iterator(); ci.hasNext(); ) {
                Map.Entry<Long, Hold> ce = ci.next();
                if (ce.getValue().until < now) {
                    world.removePluginChunkTicket(keyX(ce.getKey()), keyZ(ce.getKey()), plugin);
                    ci.remove();
                }
            }
            if (we.getValue().isEmpty()) {
                wi.remove();
            }
        }
    }

    /** Перебирает все чанки, которые сейчас держит плагин. */
    public void forEach(BiConsumer<World, Long> action) {
        for (Map.Entry<UUID, Map<Long, Hold>> we : holds.entrySet()) {
            World world = Bukkit.getWorld(we.getKey());
            if (world == null) {
                continue;
            }
            for (Long k : we.getValue().keySet()) {
                action.accept(world, k);
            }
        }
    }

    /** Сколько ещё тиков держится чанк (или -1) и чем. */
    public String describe(Chunk chunk, boolean ru) {
        Map<Long, Hold> map = holds.get(chunk.getWorld().getUID());
        if (map == null) {
            return null;
        }
        Hold h = map.get(key(chunk.getX(), chunk.getZ()));
        if (h == null) {
            return null;
        }
        long left = h.until - Bukkit.getCurrentTick();
        long l = Math.max(0, left);
        return ru ? (h.source == Source.PEARL ? "эндер-жемчуг" : "портал") + ", ещё " + l + " тиков"
                : (h.source == Source.PEARL ? "ender pearl" : "portal") + ", " + l + " ticks left";
    }

    public int count(Source source) {
        int n = 0;
        for (Map<Long, Hold> map : holds.values()) {
            for (Hold h : map.values()) {
                if (source == null || h.source == source) {
                    n++;
                }
            }
        }
        return n;
    }

    public void releaseAll() {
        for (World world : Bukkit.getWorlds()) {
            world.removePluginChunkTickets(plugin);
        }
        holds.clear();
    }
}

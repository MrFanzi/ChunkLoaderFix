package me.chunkloaderfix;

import com.destroystokyo.paper.event.entity.EntityAddToWorldEvent;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.EnderPearl;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPortalEvent;
import org.bukkit.event.entity.EntityPortalExitEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;

import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Эндер-жемчуг и порталы: ставит плагин-тикеты так же, как это делает ванильный сервер.
 */
public final class LoaderListener implements Listener {

    private final ChunkLoaderFixPlugin plugin;
    private final LoaderTickets tickets;
    private final Set<EnderPearl> pearls = new LinkedHashSet<>();
    /** Сущности, которые вошли в портал, но ещё не появились в мире назначения. */
    private final Map<UUID, Integer> pendingPortal = new HashMap<>();

    public LoaderListener(ChunkLoaderFixPlugin plugin, LoaderTickets tickets) {
        this.plugin = plugin;
        this.tickets = tickets;
    }

    // ---------------- эндер-жемчуг ----------------

    public void scanExistingPearls() {
        for (World world : Bukkit.getWorlds()) {
            pearls.addAll(world.getEntitiesByClass(EnderPearl.class));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onLaunch(ProjectileLaunchEvent event) {
        if (event.getEntity() instanceof EnderPearl pearl) {
            pearls.add(pearl);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onAddToWorld(EntityAddToWorldEvent event) {
        Entity entity = event.getEntity();
        if (entity instanceof EnderPearl pearl) {
            pearls.add(pearl);
        }
        // Запасной путь для порталов: сущность появилась в новом мире после портала.
        if (!pendingPortal.isEmpty() && pendingPortal.remove(entity.getUniqueId()) != null) {
            holdPortal(entity.getLocation());
        }
    }

    /** Вызывается каждый тик: продлевает тикеты для всех живых жемчужин. */
    public void tickPearls() {
        int ticketTicks = plugin.pearlTicketTicks();
        boolean needOwner = plugin.pearlRequireOwnerOnline();
        for (Iterator<EnderPearl> it = pearls.iterator(); it.hasNext(); ) {
            EnderPearl pearl = it.next();
            if (!pearl.isValid()) {
                // Жемчуг исчез или его чанк выгрузился — при загрузке он придёт снова через EntityAddToWorldEvent.
                it.remove();
                continue;
            }
            if (!plugin.isPearlsEnabled()) {
                continue;
            }
            UUID owner = pearl.getOwnerUniqueId();
            if (owner == null) {
                continue; // как в ванили: жемчуг без владельца-игрока чанки не грузит
            }
            Player player = Bukkit.getPlayer(owner);
            if (needOwner && (player == null || player.isDead())) {
                continue;
            }
            Location loc = pearl.getLocation();
            tickets.hold(pearl.getWorld(), loc.getBlockX() >> 4, loc.getBlockZ() >> 4, ticketTicks,
                    LoaderTickets.Source.PEARL);
        }
        // Старые записи о порталах (сущность так и не появилась за 5 секунд) — выбрасываем.
        if (!pendingPortal.isEmpty()) {
            int now = Bukkit.getCurrentTick();
            pendingPortal.values().removeIf(t -> now - t > 100);
        }
    }

    public int trackedPearls() {
        return pearls.size();
    }

    // ---------------- порталы ----------------

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPortal(EntityPortalEvent event) {
        if (!plugin.isPortalsEnabled() || event.getEntity() instanceof Player) {
            return;
        }
        pendingPortal.put(event.getEntity().getUniqueId(), Bukkit.getCurrentTick());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPortalExit(EntityPortalExitEvent event) {
        if (!plugin.isPortalsEnabled() || event.getEntity() instanceof Player) {
            return;
        }
        pendingPortal.remove(event.getEntity().getUniqueId());
        Location to = event.getTo();
        if (to != null && to.getWorld() != null) {
            holdPortal(to);
        }
    }

    /** Как ванильный тикет "portal": чанки 3x3 полностью работают, дальше — полу-загрузка. */
    private void holdPortal(Location to) {
        if (!plugin.isPortalsEnabled()) {
            return;
        }
        int cx = to.getBlockX() >> 4;
        int cz = to.getBlockZ() >> 4;
        int ticks = plugin.portalTicketTicks();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                tickets.hold(to.getWorld(), cx + dx, cz + dz, ticks, LoaderTickets.Source.PORTAL);
            }
        }
        plugin.countPortalPass();
    }
}

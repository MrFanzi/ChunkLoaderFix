package me.chunkloaderfix;

import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Set;
import java.util.logging.Level;

/**
 * Paper/Spigot не тикают сущности вдали от игроков (entity-activation-range): мобы «засыпают»,
 * поэтому фермы в загруженных чанклоадером чанках стоят. Здесь мы помечаем сущности в таких
 * чанках как активные (поле Entity.activatedTick, которое Paper проверяет перед тиком сущности).
 */
public final class ActivationKeeper {

    /** Запас по времени: сущность считается активной ещё столько тиков после пометки. */
    private static final int KEEP_ACTIVE_TICKS = 20;

    private final ChunkLoaderFixPlugin plugin;
    private final LoaderTickets tickets;
    private Method getHandle;
    private Field activatedTick;
    private boolean available;
    private int lastEntities;
    private int lastChunks;

    public ActivationKeeper(ChunkLoaderFixPlugin plugin, LoaderTickets tickets) {
        this.plugin = plugin;
        this.tickets = tickets;
        try {
            Class<?> craftEntity = Class.forName("org.bukkit.craftbukkit.entity.CraftEntity");
            getHandle = craftEntity.getMethod("getHandle");
            Class<?> nmsEntity = Class.forName("net.minecraft.world.entity.Entity");
            activatedTick = nmsEntity.getField("activatedTick");
            available = activatedTick.getType() == long.class;
        } catch (ReflectiveOperationException | RuntimeException e) {
            available = false;
            plugin.getLogger().log(Level.WARNING,
                    "Activation fix is unavailable on this server build: " + e);
        }
    }

    public boolean isAvailable() {
        return available;
    }

    /** Вызывается раз в 10 тиков. */
    public void tick() {
        lastEntities = 0;
        lastChunks = 0;
        if (!available || !plugin.isActivationEnabled()) {
            return;
        }
        long activeUntil = (long) Bukkit.getCurrentTick() + KEEP_ACTIVE_TICKS;
        Set<Chunk> chunks = new HashSet<>();
        tickets.forEach((world, key) -> {
            int x = LoaderTickets.keyX(key);
            int z = LoaderTickets.keyZ(key);
            if (world.isChunkLoaded(x, z)) {
                chunks.add(world.getChunkAt(x, z));
            }
        });
        if (plugin.activationIncludeForceloaded()) {
            for (World world : Bukkit.getWorlds()) {
                chunks.addAll(world.getForceLoadedChunks());
            }
        }
        for (Chunk chunk : chunks) {
            if (chunk.getLoadLevel() != Chunk.LoadLevel.ENTITY_TICKING) {
                continue;
            }
            lastChunks++;
            for (Entity entity : chunk.getEntities()) {
                if (entity instanceof Player) {
                    continue;
                }
                try {
                    Object handle = getHandle.invoke(entity);
                    if (activatedTick.getLong(handle) < activeUntil) {
                        activatedTick.setLong(handle, activeUntil);
                    }
                    lastEntities++;
                } catch (ReflectiveOperationException | RuntimeException e) {
                    available = false;
                    plugin.getLogger().log(Level.WARNING, "Activation fix disabled after an error", e);
                    return;
                }
            }
        }
    }

    public int lastEntities() {
        return lastEntities;
    }

    public int lastChunks() {
        return lastChunks;
    }
}

package me.chunkloaderfix;

import org.bukkit.plugin.java.JavaPlugin;

/**
 * ChunkLoaderFix — плагин от игрока MrFanzi.
 * Возвращает ванильные чанклоадеры на Paper: эндер-жемчуг, порталы (вагонетки/предметы/мобы)
 * и полноценную работу сущностей в загруженных ими чанках.
 */
public final class ChunkLoaderFixPlugin extends JavaPlugin {

    public static final String AUTHOR = "MrFanzi";

    private LoaderTickets tickets;
    private LoaderListener listener;
    private ActivationKeeper activation;
    private long portalPasses;

    private boolean pearls;
    private boolean pearlRequireOwnerOnline;
    private int pearlTicketTicks;
    private boolean portals;
    private int portalTicketTicks;
    private boolean activationEnabled;
    private boolean activationIncludeForceloaded;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        loadSettings();

        tickets = new LoaderTickets(this);
        listener = new LoaderListener(this, tickets);
        activation = new ActivationKeeper(this, tickets);
        getServer().getPluginManager().registerEvents(listener, this);
        listener.scanExistingPearls();

        getServer().getScheduler().runTaskTimer(this, () -> {
            listener.tickPearls();
            tickets.tick();
        }, 1L, 1L);
        getServer().getScheduler().runTaskTimer(this, activation::tick, 5L, 10L);

        ChunkLoaderFixCommand command = new ChunkLoaderFixCommand(this);
        var pc = getCommand("chunkloaderfix");
        if (pc != null) {
            pc.setExecutor(command);
            pc.setTabCompleter(command);
        }
        getLogger().info("ChunkLoaderFix by " + AUTHOR + " enabled. pearls=" + pearls + ", portals=" + portals
                + ", activation=" + activationEnabled + (activation.isAvailable() ? "" : " (unavailable)"));
    }

    @Override
    public void onDisable() {
        if (tickets != null) {
            tickets.releaseAll();
        }
    }

    public void loadSettings() {
        reloadConfig();
        var c = getConfig();
        pearls = c.getBoolean("ender-pearls.enabled", true);
        pearlRequireOwnerOnline = c.getBoolean("ender-pearls.require-owner-online", true);
        pearlTicketTicks = Math.max(1, c.getInt("ender-pearls.ticket-ticks", 40));
        portals = c.getBoolean("portals.enabled", true);
        portalTicketTicks = Math.max(1, c.getInt("portals.ticket-ticks", 300));
        activationEnabled = c.getBoolean("activation.enabled", true);
        activationIncludeForceloaded = c.getBoolean("activation.include-forceloaded", true);
    }

    public void setOption(String path, boolean value) {
        getConfig().set(path, value);
        saveConfig();
        loadSettings();
    }

    public boolean isPearlsEnabled() { return pearls; }
    public boolean pearlRequireOwnerOnline() { return pearlRequireOwnerOnline; }
    public int pearlTicketTicks() { return pearlTicketTicks; }
    public boolean isPortalsEnabled() { return portals; }
    public int portalTicketTicks() { return portalTicketTicks; }
    public boolean isActivationEnabled() { return activationEnabled; }
    public boolean activationIncludeForceloaded() { return activationIncludeForceloaded; }

    public LoaderTickets tickets() { return tickets; }
    public LoaderListener loaderListener() { return listener; }
    public ActivationKeeper activation() { return activation; }

    public void countPortalPass() { portalPasses++; }
    public long portalPasses() { return portalPasses; }
}

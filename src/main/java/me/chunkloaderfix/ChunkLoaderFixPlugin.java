package me.chunkloaderfix;

import org.bukkit.plugin.java.JavaPlugin;

/**
 * ChunkLoaderFix by MrFanzi.
 * Brings vanilla chunk loaders back to Paper: ender pearls, portals (minecarts/items/mobs)
 * and entities that keep ticking in the chunks those loaders hold.
 */
public final class ChunkLoaderFixPlugin extends JavaPlugin {

    public static final String AUTHOR = "MrFanzi";
    public static final String REPO = "MrFanzi/ChunkLoaderFix";

    private LoaderTickets tickets;
    private LoaderListener listener;
    private ActivationKeeper activation;
    private long portalPasses;
    private Lang lang;
    private UpdateChecker updates;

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
        getConfig().options().copyDefaults(true);
        saveConfig();
        lang = new Lang(this);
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
        updates = new UpdateChecker(this, lang, REPO, "chunkloaderfix.admin");
        updates.start();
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
        lang.reload();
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

    public Lang lang() { return lang; }
    public UpdateChecker updates() { return updates; }

    public void countPortalPass() { portalPasses++; }
    public long portalPasses() { return portalPasses; }
}

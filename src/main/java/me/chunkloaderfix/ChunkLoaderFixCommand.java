package me.chunkloaderfix;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Chunk;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class ChunkLoaderFixCommand implements TabExecutor {

    private static final List<String> SUBS = List.of("status", "info", "pearls", "portals", "activation", "reload", "help");
    private static final List<String> BOOL = List.of("true", "false");
    private static final Map<String, String> OPTION_PATHS = Map.of(
            "pearls", "ender-pearls.enabled",
            "portals", "portals.enabled",
            "activation", "activation.enabled");

    private final ChunkLoaderFixPlugin plugin;

    public ChunkLoaderFixCommand(ChunkLoaderFixPlugin plugin) {
        this.plugin = plugin;
    }

    private static Component prefix() {
        return Component.text("[ChunkLoaderFix] ", NamedTextColor.GOLD);
    }

    private String t(CommandSender s, String en, String ru) {
        return plugin.lang().t(s, en, ru);
    }

    private Component onOff(CommandSender s, boolean on) {
        return on ? Component.text(t(s, "ON", "ВКЛЮЧЕНО"), NamedTextColor.GREEN) : Component.text(t(s, "OFF", "ВЫКЛЮЧЕНО"), NamedTextColor.RED);
    }

    private Component author(CommandSender s) {
        return prefix().append(Component.text(t(s, "Plugin by ", "Плагин от игрока "), NamedTextColor.GRAY))
                .append(Component.text(ChunkLoaderFixPlugin.AUTHOR, NamedTextColor.AQUA));
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        String sub = args.length == 0 ? "help" : args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "status" -> status(sender);
            case "info" -> info(sender);
            case "reload" -> {
                plugin.loadSettings();
                sender.sendMessage(prefix().append(Component.text(t(sender, "Config reloaded.", "Конфиг перезагружен."), NamedTextColor.GREEN)));
            }
            case "pearls", "portals", "activation" -> {
                if (args.length != 2 || !BOOL.contains(args[1].toLowerCase(Locale.ROOT))) {
                    sender.sendMessage(Component.text(t(sender, "Usage: /", "Использование: /") + label + " " + sub + " <true|false>", NamedTextColor.YELLOW));
                    return true;
                }
                boolean on = args[1].equalsIgnoreCase("true");
                plugin.setOption(OPTION_PATHS.get(sub), on);
                sender.sendMessage(prefix().append(Component.text(name(sender, sub) + ": ", NamedTextColor.YELLOW)).append(onOff(sender, on)));
            }
            default -> help(sender, label);
        }
        return true;
    }

    private String name(CommandSender s, String sub) {
        return switch (sub) {
            case "pearls" -> t(s, "Ender pearl chunk loaders", "Чанклоадеры на эндер-жемчуге");
            case "portals" -> t(s, "Portal chunk loaders (minecarts, items, mobs)", "Чанклоадеры на порталах (вагонетки, предметы, мобы)");
            default -> t(s, "Mobs/farms working in loaded chunks", "Работа мобов/ферм в загруженных чанках");
        };
    }

    private void status(CommandSender sender) {
        sender.sendMessage(author(sender));
        sender.sendMessage(Component.text(" " + name(sender, "pearls") + ": ", NamedTextColor.YELLOW).append(onOff(sender, plugin.isPearlsEnabled())));
        sender.sendMessage(Component.text(" " + name(sender, "portals") + ": ", NamedTextColor.YELLOW).append(onOff(sender, plugin.isPortalsEnabled())));
        sender.sendMessage(Component.text(" " + name(sender, "activation") + ": ", NamedTextColor.YELLOW)
                .append(plugin.activation().isAvailable() ? onOff(sender, plugin.isActivationEnabled())
                        : Component.text(t(sender, "UNAVAILABLE on this build", "НЕДОСТУПНО на этой сборке"), NamedTextColor.RED)));
        var tk = plugin.tickets();
        sender.sendMessage(Component.text(t(sender, " Pearls tracked: ", " Жемчужин отслеживается: ") + plugin.loaderListener().trackedPearls()
                + t(sender, ", chunks held by pearls: ", ", чанков держит жемчуг: ") + tk.count(LoaderTickets.Source.PEARL), NamedTextColor.GRAY));
        sender.sendMessage(Component.text(t(sender, " Portal passes: ", " Проходов через портал: ") + plugin.portalPasses()
                + t(sender, ", chunks held by portals: ", ", чанков держат порталы: ") + tk.count(LoaderTickets.Source.PORTAL), NamedTextColor.GRAY));
        sender.sendMessage(Component.text(t(sender, " Entities kept awake: ", " Разбужено сущностей: ") + plugin.activation().lastEntities()
                + t(sender, " in ", " в ") + plugin.activation().lastChunks() + t(sender, " chunks", " чанках"), NamedTextColor.GRAY));
        sender.sendMessage(plugin.updates().statusLine(sender));
    }

    private void info(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.text(t(sender, "Players only.", "Команда только для игрока."), NamedTextColor.RED));
            return;
        }
        Chunk chunk = player.getLocation().getChunk();
        sender.sendMessage(prefix().append(Component.text(t(sender, "Chunk ", "Чанк ") + chunk.getX() + ", " + chunk.getZ(), NamedTextColor.WHITE)));
        sender.sendMessage(Component.text(t(sender, " Load level: ", " Уровень загрузки: ") + chunk.getLoadLevel(), NamedTextColor.GRAY));
        sender.sendMessage(Component.text(" /forceload: " + (chunk.isForceLoaded() ? t(sender, "yes", "да") : t(sender, "no", "нет")), NamedTextColor.GRAY));
        String held = plugin.tickets().describe(chunk, plugin.lang().ru(sender));
        sender.sendMessage(Component.text(t(sender, " Held by a chunk loader: ", " Держит чанклоадер: ") + (held == null ? t(sender, "no", "нет") : held), NamedTextColor.GRAY));
    }

    private void help(CommandSender sender, String label) {
        CommandSender s = sender;
        s.sendMessage(author(s).append(Component.text(t(s, " — commands:", " — команды:"), NamedTextColor.GRAY)));
        line(s, "/" + label + " status", t(s, "status and statistics", "статус и статистика"));
        line(s, "/" + label + " info", t(s, "what keeps the chunk you stand in loaded", "что держит загруженным чанк, где вы стоите"));
        line(s, "/" + label + " pearls <true|false>", t(s, "ender pearl chunk loaders", "чанклоадеры на эндер-жемчуге"));
        line(s, "/" + label + " portals <true|false>", t(s, "portal chunk loaders (minecarts, items, mobs)", "чанклоадеры на порталах (вагонетки, предметы, мобы)"));
        line(s, "/" + label + " activation <true|false>", t(s, "mobs and farms work in loaded chunks", "мобы и фермы работают в загруженных чанках"));
        line(s, "/" + label + " reload", t(s, "reload config.yml", "перезагрузить config.yml"));
    }

    private static void line(CommandSender sender, String cmd, String desc) {
        sender.sendMessage(Component.text(" " + cmd, NamedTextColor.YELLOW).append(Component.text(" — " + desc, NamedTextColor.WHITE)));
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) {
            return filter(SUBS, args[0]);
        }
        if (args.length == 2 && OPTION_PATHS.containsKey(args[0].toLowerCase(Locale.ROOT))) {
            return filter(BOOL, args[1]);
        }
        return List.of();
    }

    private static List<String> filter(List<String> list, String input) {
        String p = input.toLowerCase(Locale.ROOT);
        return list.stream().filter(s -> s.startsWith(p)).toList();
    }
}

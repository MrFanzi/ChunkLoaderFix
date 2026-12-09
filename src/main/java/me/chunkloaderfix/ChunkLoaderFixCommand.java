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

    private static Component onOff(boolean on) {
        return on ? Component.text("ВКЛЮЧЕНО", NamedTextColor.GREEN) : Component.text("ВЫКЛЮЧЕНО", NamedTextColor.RED);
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
                sender.sendMessage(prefix().append(Component.text("Конфиг перезагружен.", NamedTextColor.GREEN)));
            }
            case "pearls", "portals", "activation" -> {
                if (args.length != 2 || !BOOL.contains(args[1].toLowerCase(Locale.ROOT))) {
                    sender.sendMessage(Component.text("Использование: /" + label + " " + sub + " <true|false>", NamedTextColor.YELLOW));
                    return true;
                }
                boolean on = args[1].equalsIgnoreCase("true");
                plugin.setOption(OPTION_PATHS.get(sub), on);
                sender.sendMessage(prefix().append(Component.text(name(sub) + ": ", NamedTextColor.YELLOW)).append(onOff(on)));
            }
            default -> help(sender, label);
        }
        return true;
    }

    private static String name(String sub) {
        return switch (sub) {
            case "pearls" -> "Чанклоадеры на эндер-жемчуге";
            case "portals" -> "Чанклоадеры на порталах (вагонетки, предметы, мобы)";
            default -> "Работа мобов/ферм в загруженных чанках";
        };
    }

    private void status(CommandSender sender) {
        sender.sendMessage(prefix().append(Component.text("Плагин от игрока ", NamedTextColor.GRAY))
                .append(Component.text(ChunkLoaderFixPlugin.AUTHOR, NamedTextColor.AQUA)));
        sender.sendMessage(Component.text(" " + name("pearls") + ": ", NamedTextColor.YELLOW).append(onOff(plugin.isPearlsEnabled())));
        sender.sendMessage(Component.text(" " + name("portals") + ": ", NamedTextColor.YELLOW).append(onOff(plugin.isPortalsEnabled())));
        sender.sendMessage(Component.text(" " + name("activation") + ": ", NamedTextColor.YELLOW)
                .append(plugin.activation().isAvailable() ? onOff(plugin.isActivationEnabled())
                        : Component.text("НЕДОСТУПНО на этой сборке", NamedTextColor.RED)));
        var t = plugin.tickets();
        sender.sendMessage(Component.text(" Жемчужин отслеживается: " + plugin.loaderListener().trackedPearls()
                + ", чанков держит жемчуг: " + t.count(LoaderTickets.Source.PEARL), NamedTextColor.GRAY));
        sender.sendMessage(Component.text(" Проходов через портал: " + plugin.portalPasses()
                + ", чанков держат порталы: " + t.count(LoaderTickets.Source.PORTAL), NamedTextColor.GRAY));
        sender.sendMessage(Component.text(" Разбужено сущностей: " + plugin.activation().lastEntities()
                + " в " + plugin.activation().lastChunks() + " чанках", NamedTextColor.GRAY));
    }

    private void info(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.text("Команда только для игрока.", NamedTextColor.RED));
            return;
        }
        Chunk chunk = player.getLocation().getChunk();
        sender.sendMessage(prefix().append(Component.text("Чанк " + chunk.getX() + ", " + chunk.getZ(), NamedTextColor.WHITE)));
        sender.sendMessage(Component.text(" Уровень загрузки: " + chunk.getLoadLevel(), NamedTextColor.GRAY));
        sender.sendMessage(Component.text(" /forceload: " + (chunk.isForceLoaded() ? "да" : "нет"), NamedTextColor.GRAY));
        String held = plugin.tickets().describe(chunk);
        sender.sendMessage(Component.text(" Держит чанклоадер: " + (held == null ? "нет" : held), NamedTextColor.GRAY));
    }

    private void help(CommandSender sender, String label) {
        sender.sendMessage(prefix().append(Component.text("Плагин от игрока ", NamedTextColor.GRAY))
                .append(Component.text(ChunkLoaderFixPlugin.AUTHOR, NamedTextColor.AQUA))
                .append(Component.text(" — команды:", NamedTextColor.GRAY)));
        line(sender, "/" + label + " status", "статус и статистика");
        line(sender, "/" + label + " info", "что держит загруженным чанк, где вы стоите");
        line(sender, "/" + label + " pearls <true|false>", "чанклоадеры на эндер-жемчуге");
        line(sender, "/" + label + " portals <true|false>", "чанклоадеры на порталах (вагонетки, предметы, мобы)");
        line(sender, "/" + label + " activation <true|false>", "мобы и фермы работают в загруженных чанках");
        line(sender, "/" + label + " reload", "перезагрузить config.yml");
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

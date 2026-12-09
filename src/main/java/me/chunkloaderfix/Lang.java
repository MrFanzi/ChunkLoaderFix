package me.chunkloaderfix;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Locale;
import java.util.Set;

/**
 * English / Russian messages.
 * config.yml: language: auto | en | ru
 * auto — each player gets messages in their game language (Russian for ru/uk/be/kk clients),
 * the console gets English.
 */
public final class Lang {

    private static final Set<String> RUSSIAN = Set.of("ru", "uk", "be", "kk");

    private final JavaPlugin plugin;
    private String mode = "auto";

    public Lang(JavaPlugin plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        mode = plugin.getConfig().getString("language", "auto").toLowerCase(Locale.ROOT);
    }

    public boolean ru(CommandSender sender) {
        return switch (mode) {
            case "ru" -> true;
            case "en" -> false;
            default -> sender instanceof Player p && RUSSIAN.contains(p.locale().getLanguage());
        };
    }

    public String t(CommandSender sender, String en, String ru) {
        return ru(sender) ? ru : en;
    }
}

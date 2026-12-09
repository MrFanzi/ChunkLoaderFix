package me.chunkloaderfix;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Checks GitHub releases for a newer version of the plugin and tells admins about it
 * in chat (on join and right after a check finds a new version) and in the console.
 * config.yml: check-for-updates: true
 */
public final class UpdateChecker implements Listener {

    private static final Pattern TAG = Pattern.compile("\"tag_name\"\\s*:\\s*\"v?([^\"]+)\"");
    private static final long PERIOD_TICKS = 20L * 60 * 60 * 6; // every 6 hours

    private final JavaPlugin plugin;
    private final Lang lang;
    private final String repo;
    private final String permission;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    private volatile String latest;

    public UpdateChecker(JavaPlugin plugin, Lang lang, String repo, String permission) {
        this.plugin = plugin;
        this.lang = lang;
        this.repo = repo;
        this.permission = permission;
    }

    public void start() {
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
        plugin.getServer().getScheduler().runTaskTimerAsynchronously(plugin, this::check, 20L * 5, PERIOD_TICKS);
    }

    private boolean enabled() {
        return plugin.getConfig().getBoolean("check-for-updates", true);
    }

    public String releasesUrl() {
        return "https://github.com/" + repo + "/releases/latest";
    }

    /** Newer version, or null if the plugin is up to date (or the check has not finished). */
    public String newerVersion() {
        String l = latest;
        return l != null && isNewer(l, current()) ? l : null;
    }

    private String current() {
        return plugin.getPluginMeta().getVersion();
    }

    private void check() {
        if (!enabled()) {
            return;
        }
        try {
            HttpRequest req = HttpRequest.newBuilder(URI.create("https://api.github.com/repos/" + repo + "/releases/latest"))
                    .timeout(Duration.ofSeconds(15))
                    .header("Accept", "application/vnd.github+json")
                    .header("User-Agent", plugin.getName() + "-UpdateChecker")
                    .GET().build();
            HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() != 200) {
                return;
            }
            Matcher m = TAG.matcher(resp.body());
            if (!m.find()) {
                return;
            }
            String found = m.group(1).trim();
            boolean announce = isNewer(found, current()) && !found.equals(latest);
            latest = found;
            if (announce) {
                plugin.getLogger().warning("A new version is available: " + found + " (you have " + current()
                        + "). It may contain bug fixes. Download: " + releasesUrl());
                plugin.getServer().getScheduler().runTask(plugin, () -> {
                    for (Player p : plugin.getServer().getOnlinePlayers()) {
                        if (p.hasPermission(permission)) {
                            notify(p);
                        }
                    }
                });
            }
        } catch (Exception e) {
            // No internet or GitHub is unavailable — silently try again later.
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player p = event.getPlayer();
        if (!enabled() || newerVersion() == null || !p.hasPermission(permission)) {
            return;
        }
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (p.isOnline()) {
                notify(p);
            }
        }, 40L);
    }

    public void notify(CommandSender to) {
        String v = newerVersion();
        if (v == null) {
            return;
        }
        Component link = Component.text(lang.t(to, "[Download]", "[Скачать]"), NamedTextColor.AQUA, TextDecoration.UNDERLINED)
                .clickEvent(ClickEvent.openUrl(releasesUrl()))
                .hoverEvent(HoverEvent.showText(Component.text(releasesUrl())));
        to.sendMessage(Component.text("[" + plugin.getName() + "] ", NamedTextColor.GOLD)
                .append(Component.text(lang.t(to,
                        "A new version " + v + " is out (you have " + current() + "). It may fix bugs — please update! ",
                        "Вышла новая версия " + v + " (у вас " + current() + "). В ней могут быть исправления багов — обновитесь! "),
                        NamedTextColor.YELLOW))
                .append(link));
    }

    /** Status line for /... status. */
    public Component statusLine(CommandSender to) {
        String v = newerVersion();
        Component head = Component.text(lang.t(to, " Version: ", " Версия: ") + current() + " — ", NamedTextColor.GRAY);
        if (!enabled()) {
            return head.append(Component.text(lang.t(to, "update check is off", "проверка обновлений выключена"), NamedTextColor.GRAY));
        }
        if (v != null) {
            return head.append(Component.text(lang.t(to, "update available: " + v, "доступно обновление: " + v), NamedTextColor.YELLOW)
                    .clickEvent(ClickEvent.openUrl(releasesUrl())));
        }
        if (latest == null) {
            return head.append(Component.text(lang.t(to, "not checked yet", "ещё не проверено"), NamedTextColor.GRAY));
        }
        return head.append(Component.text(lang.t(to, "up to date", "последняя версия"), NamedTextColor.GREEN));
    }

    static boolean isNewer(String a, String b) {
        String[] x = a.split("[.\\-+]");
        String[] y = b.split("[.\\-+]");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            int xi = i < x.length ? num(x[i]) : 0;
            int yi = i < y.length ? num(y[i]) : 0;
            if (xi != yi) {
                return xi > yi;
            }
        }
        return false;
    }

    private static int num(String s) {
        try {
            return Integer.parseInt(s.replaceAll("\\D", ""));
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}

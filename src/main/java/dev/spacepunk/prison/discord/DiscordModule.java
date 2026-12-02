package dev.spacepunk.prison.discord;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.spacepunk.prison.SpacepunkPrison;
import dev.spacepunk.prison.core.FeatureModule;
import dev.spacepunk.prison.util.Text;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.logging.Level;

/** Discord webhook alerts: a post when a player joins for the first time. See docs/DISCORD.md. */
public final class DiscordModule implements FeatureModule, Listener {
    static final String ENV_URL = "SPACEPUNK_DISCORD_WEBHOOK";
    private static final Gson GSON = new Gson();

    private SpacepunkPrison plugin;
    private YamlConfiguration cfg;
    private HttpClient http;
    private File stateFile;
    /** Players who have ever joined, used for the inmate number. Main thread only. */
    private long inmates;

    @Override public String id() { return "discord"; }

    @Override
    public void enable(SpacepunkPrison plugin) {
        this.plugin = plugin;
        cfg = loadYaml();
        http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(timeout())).build();
        stateFile = new File(plugin.getDataFolder(), "discord.json");
        loadState();
        plugin.getServer().getPluginManager().registerEvents(this, plugin);

        plugin.addCommand("discordadmin", "Admins: Discord webhook tools", List.of(), new BasicCommand() {
            @Override public void execute(CommandSourceStack src, String[] args) { admin(src.getSender(), args); }

            @Override
            public Collection<String> suggest(CommandSourceStack src, String[] args) {
                if (!src.getSender().hasPermission("spacepunk.admin")) return List.of();
                if (args.length <= 1) return List.of("test", "status", "reload");
                return List.of();
            }

            @Override public String permission() { return "spacepunk.admin"; }
        });
        if (webhookUrl() == null) plugin.getLogger().info("Discord webhook not set: first-join posts are off");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        if (p.hasPlayedBefore()) return;
        inmates++;
        saveState();
        if (!cfg.getBoolean("first-join.enabled", true)) return;
        post(p.getName(), p.getUniqueId(), inmates, Bukkit.getOnlinePlayers().size(), false, null);
    }

    // ---------------------------------------------------------------- posting

    /** Builds the embed on the calling (main) thread and sends it off the main thread. */
    private void post(String name, UUID uuid, long number, int online, boolean test, CommandSender reply) {
        String url = webhookUrl();
        if (url == null) {
            if (reply != null) Text.send(reply, "<red>No webhook URL. Set webhook-url in discord.yml or " + ENV_URL + ".");
            return;
        }
        String body = GSON.toJson(payload(name, uuid, number, online, test));
        HttpRequest req = HttpRequest.newBuilder(URI.create(url + (url.contains("?") ? "&" : "?") + "wait=true"))
                .timeout(Duration.ofSeconds(timeout()))
                .header("Content-Type", "application/json")
                .header("User-Agent", "SpacepunkPrison")
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                .build();
        http.sendAsync(req, HttpResponse.BodyHandlers.ofString()).whenComplete((res, err) -> {
            String result;
            if (err != null) {
                result = "failed: " + err.getClass().getSimpleName() + (err.getMessage() == null ? "" : " " + err.getMessage());
                plugin.getLogger().log(Level.WARNING, "Discord webhook post for " + name + " " + result);
            } else if (res.statusCode() / 100 != 2) {
                String text = res.body() == null ? "" : res.body();
                result = "failed: HTTP " + res.statusCode() + " " + text.substring(0, Math.min(200, text.length()));
                plugin.getLogger().warning("Discord webhook post for " + name + " " + result);
            } else {
                result = "sent";
            }
            if (reply != null && plugin.isEnabled()) {
                Bukkit.getScheduler().runTask(plugin, () -> Text.send(reply,
                        (result.equals("sent") ? "<green>Discord test post sent." : "<red>Discord test post " + result)));
            }
        });
    }

    private JsonObject payload(String name, UUID uuid, long number, int online, boolean test) {
        JsonObject root = new JsonObject();
        root.addProperty("username", cfg.getString("first-join.username", "Station Intake"));
        String avatar = cfg.getString("first-join.avatar-url", "");
        if (avatar != null && !avatar.isBlank()) root.addProperty("avatar_url", avatar);
        // Player names never ping anyone.
        JsonObject mentions = new JsonObject();
        mentions.add("parse", new JsonArray());
        root.add("allowed_mentions", mentions);

        String safe = escape(name);
        JsonObject embed = new JsonObject();
        embed.addProperty("title", cfg.getString("first-join.title", "New inmate processed"));
        String desc = fill(cfg.getString("first-join.description", "**{player}** has been processed into the station."),
                safe, number, online);
        if (test) desc += "\n*Test post from /discordadmin test.*";
        embed.addProperty("description", desc);
        embed.addProperty("color", color());
        embed.addProperty("timestamp", Instant.now().toString());
        String head = cfg.getString("first-join.head-url", "");
        if (head != null && !head.isBlank()) {
            JsonObject thumb = new JsonObject();
            thumb.addProperty("url", head.replace("{uuid}", uuid.toString().replace("-", "")).replace("{player}", name));
            embed.add("thumbnail", thumb);
        }
        if (cfg.getBoolean("first-join.show-fields", true)) {
            JsonArray fields = new JsonArray();
            fields.add(field("Inmate no.", test ? "#TEST" : "#" + number));
            fields.add(field("Online now", String.valueOf(online)));
            embed.add("fields", fields);
        }
        String footer = cfg.getString("first-join.footer", "");
        if (footer != null && !footer.isBlank()) {
            JsonObject f = new JsonObject();
            f.addProperty("text", footer);
            embed.add("footer", f);
        }
        JsonArray embeds = new JsonArray();
        embeds.add(embed);
        root.add("embeds", embeds);
        return root;
    }

    private static JsonObject field(String name, String value) {
        JsonObject f = new JsonObject();
        f.addProperty("name", name);
        f.addProperty("value", value);
        f.addProperty("inline", true);
        return f;
    }

    private static String fill(String template, String player, long number, int online) {
        return template.replace("{player}", player).replace("{number}", String.valueOf(number))
                .replace("{online}", String.valueOf(online));
    }

    /** Minecraft names are letters, digits and underscores; an underscore would start Discord italics. */
    static String escape(String name) {
        return name.replace("\\", "\\\\").replace("_", "\\_").replace("*", "\\*").replace("~", "\\~").replace("`", "\\`");
    }

    private int color() {
        String hex = cfg.getString("first-join.color", "#7fd1c7");
        try {
            return Integer.parseInt(hex.replace("#", "").trim(), 16) & 0xFFFFFF;
        } catch (NumberFormatException e) {
            return 0x7fd1c7;
        }
    }

    private int timeout() { return Math.max(1, cfg.getInt("timeout-seconds", 10)); }

    /** The env var wins over discord.yml. Returns null when unset or not a Discord webhook URL. */
    String webhookUrl() {
        String url = System.getenv(ENV_URL);
        if (url == null || url.isBlank()) url = cfg.getString("webhook-url", "");
        if (url == null) return null;
        url = url.trim();
        String lower = url.toLowerCase(Locale.ROOT);
        boolean ok = lower.startsWith("https://discord.com/api/webhooks/")
                || lower.startsWith("https://discordapp.com/api/webhooks/")
                || lower.startsWith("https://ptb.discord.com/api/webhooks/")
                || lower.startsWith("https://canary.discord.com/api/webhooks/");
        return ok ? url : null;
    }

    private String source() {
        String env = System.getenv(ENV_URL);
        if (env != null && !env.isBlank()) return "environment variable " + ENV_URL;
        String yml = cfg.getString("webhook-url", "");
        return yml == null || yml.isBlank() ? "not set" : "discord.yml";
    }

    // ---------------------------------------------------------------- /discordadmin

    private void admin(CommandSender sender, String[] args) {
        if (!sender.hasPermission("spacepunk.admin")) { Text.send(sender, "<red>No permission."); return; }
        String sub = args.length == 0 ? "status" : args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "test" -> {
                String name = sender instanceof Player p ? p.getName() : "Test Inmate";
                UUID uuid = sender instanceof Player p ? p.getUniqueId() : new UUID(0, 0);
                Text.send(sender, "<gray>Sending a test post...");
                post(name, uuid, inmates, Bukkit.getOnlinePlayers().size(), true, sender);
            }
            case "reload" -> {
                cfg = loadYaml();
                Text.send(sender, "<green>discord.yml reloaded. Webhook: " + (webhookUrl() == null ? "<red>off" : "<green>set")
                        + " <gray>(" + source() + ")");
            }
            default -> {
                String url = webhookUrl();
                Text.send(sender, "<gray>Webhook: " + (url == null ? "<red>off" : "<green>set") + " <gray>(" + source()
                        + ")  First-join posts: <white>" + cfg.getBoolean("first-join.enabled", true)
                        + "</white>  Inmates so far: <white>" + inmates);
                if (url == null && !source().equals("not set")) {
                    Text.send(sender, "<red>The URL is set but is not a Discord webhook URL.");
                }
            }
        }
    }

    // ---------------------------------------------------------------- files

    private void loadState() {
        if (stateFile.exists()) {
            try {
                JsonObject o = GSON.fromJson(Files.readString(stateFile.toPath()), JsonObject.class);
                if (o != null && o.has("inmates")) { inmates = o.get("inmates").getAsLong(); return; }
            } catch (Exception e) {
                plugin.getLogger().log(Level.WARNING, "Could not read discord.json, recounting", e);
            }
        }
        // First run: everyone who has joined so far.
        inmates = Bukkit.getOfflinePlayers().length;
        saveState();
    }

    private void saveState() {
        JsonObject o = new JsonObject();
        o.addProperty("inmates", inmates);
        String json = GSON.toJson(o);
        File file = stateFile;
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                Files.writeString(file.toPath(), json, StandardCharsets.UTF_8);
            } catch (IOException e) {
                plugin.getLogger().log(Level.WARNING, "Could not save discord.json", e);
            }
        });
    }

    private YamlConfiguration loadYaml() {
        File file = new File(plugin.getDataFolder(), "discord.yml");
        if (!file.exists()) plugin.saveResource("discord.yml", false);
        return YamlConfiguration.loadConfiguration(file);
    }
}

# Discord alerts (developer note)

Package `discord/`, config `discord.yml`, state `discord.json`. No player-facing features, so no wiki system page.
Admin setup is on `wiki/docs/admin.md`. No service of its own, and it reads nothing from other modules.

- **First join:** on `PlayerJoinEvent` (MONITOR), a player with `hasPlayedBefore() == false` adds 1 to the inmate
  count and posts one embed to the webhook: title, description (`{player}`, `{number}`, `{online}`), the player's
  head from `head-url` as the thumbnail, "Inmate no." and "Online now" fields, footer and timestamp. Discord markdown
  in the name is escaped and `allowed_mentions` is empty, so a post never pings anyone.
- **Off the main thread:** the JSON is built on the main thread, then sent with `java.net.http.HttpClient#sendAsync`.
  A failed or non-2xx post is logged as a warning and never retried.
- **Inmate count:** `discord.json` `{inmates}`. On the first start without it, the count is seeded from
  `Bukkit.getOfflinePlayers().length`. Saved asynchronously on each first join.
- **Webhook URL is a secret.** The repo default `webhook-url` is empty. Set it in the server copy
  `plugins/SpacepunkPrison/discord.yml` or in the environment variable `SPACEPUNK_DISCORD_WEBHOOK`, which wins.
  Only `https://discord.com/api/webhooks/...` (and the discordapp/ptb/canary hosts) are accepted. With no URL the
  module loads and posts nothing.
- Commands: `/discordadmin status | test | reload` (`spacepunk.admin`). `test` sends the embed for the sender (marked
  as a test) and reports the result in chat. `status` never prints the URL.

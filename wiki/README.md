# Server wiki

Player-facing documentation for every system, built with MkDocs Material. Pages live in `docs/`; the
navigation is in `mkdocs.yml`. Update a system's page in the same PR that changes the system, using the real numbers
from its config file. CI runs `mkdocs build --strict`, so broken links fail the build.

Preview locally: `pip install -r requirements.txt && mkdocs serve`.

## Look and writing

- Theme: Material with a custom skin in `docs/stylesheets/station.css` and templates in `overrides/` (the home hero in
  `home.html`, the page nameplate in `partials/content.html`). Dark only.
- Every page starts with front matter: `title`, `art` (an icon under `docs/img/`), `kicker` (its nav section) and a
  one-line `lede`. The nameplate renders the H1 from these, so pages don't have a `# Title` line.
- Item and block icons are copied from the resource pack by `python3 tools/wiki/export_icons.py` into `docs/img/items/`
  and `docs/img/blocks/`. Use them inline with `<img class="px" src="../../img/items/...">`.
- Currencies: `<span class="cur credits">Credits</span>` (also `tokens`, `shards`, `scales`) adds the coin icon.
- Writing follows the `unslop` and `technical-writing` skills from cursor/plugins (pstack). In short:
  - Write to "you" in the present tense. Give instructions as commands, with the condition first.
  - Give the number or the mechanism. Cut sentences that could describe any game.
  - One idea per sentence. Split sentences over about 25 words.
  - No em dashes, en dashes, semicolons or slashes in prose. Don't use parentheses as a sentence aside. Use a colon
    only before a list or an example.
  - No idioms, jokes, metaphors or figurative verbs ("chews through", "pocket change", "expect company").
  - No adverbs where a number fits. No "simply", "easy" or "quickly".
  - One name for each thing. Sentence-case headings that say what the section covers.
  - Introduce every list with a full sentence. Tables can use short phrases.

## Hosting

The wiki runs in its own Docker container on the Unraid server, next to the Minecraft container. It clones `main` on
every start, builds the site and serves it on port 8080 (mapped to 8085 on the host):

```
docker run -d --name spacepunk-wiki --restart unless-stopped -p 8085:8080 \
  -v /mnt/user/appdata/spacepunk-wiki/pip-cache:/root/.cache/pip \
  python:3.12-alpine sh -c "apk add --no-cache git >/dev/null && rm -rf /src && \
  git clone --depth 1 https://github.com/zpdc10/spacepunk-prison /src && exec sh /src/wiki/serve.sh"
```

Players reach it at `https://spacepunk.zandank.com` through a Cloudflare tunnel (container `cloudflared-wiki` on the
Unraid server, host networking, routing the hostname to `http://localhost:8085`; no router port forward needed). In game, `/wiki` links it; the address is `settings.wiki-url` in `guide.yml`.

Deploy a wiki change: merge to `main`, then `docker restart spacepunk-wiki`.

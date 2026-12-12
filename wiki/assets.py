"""Give each revision its own URL, even behind caches that ignore query strings."""

from hashlib import sha256
from pathlib import Path


def on_post_build(*, config):
    site = Path(config.site_dir)
    replacements = {}
    for name in ("stylesheets/station.css", "handbook.js"):
        source = site / name
        content = source.read_bytes()
        digest = sha256(content).hexdigest()[:16]
        target = source.with_name(f"{source.stem}.{digest}{source.suffix}")
        target.write_bytes(content)
        # Retain the original path for clients with an older HTML document.
        replacements[name + '"'] = target.relative_to(site).as_posix() + '"'

    for page in site.rglob("*.html"):
        html = page.read_text(encoding="utf-8")
        for original, versioned in replacements.items():
            html = html.replace(original, versioned)
        page.write_text(html, encoding="utf-8")

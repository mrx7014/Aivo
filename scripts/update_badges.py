#!/usr/bin/env python3
"""Generate Material 3 Expressive split badges (light & dark) for Release and Downloads."""

import os
import sys
import xml.etree.ElementTree as ET
from xml.sax.saxutils import escape

FONT_SANS = "system-ui, -apple-system, 'Segoe UI', Roboto, 'Helvetica Neue', Arial, sans-serif"

THEMES = {
    "light": {
        "surface_card": "#FFFFFF",
        "primary": "#006A64",
        "on_primary": "#FFFFFF",
        "secondary_container": "#CCE8E4",
        "on_secondary_container": "#243C39",
        "tertiary_container": "#CFE5FF",
        "on_tertiary_container": "#233C55",
        "on_surface": "#141D1C",
        "outline": "#B5C7C4",
    },
    "dark": {
        "surface_card": "#1B2827",
        "primary": "#80D5CD",
        "on_primary": "#003734",
        "secondary_container": "#2B4441",
        "on_secondary_container": "#D4EFEA",
        "tertiary_container": "#274159",
        "on_tertiary_container": "#D4E8FF",
        "on_surface": "#E5EEEC",
        "outline": "#324946",
    },
}


def estimate_width(text: str, min_w: int = 56) -> int:
    return max(min_w, int(len(text) * 7.6) + 24)


def make_split_badge(theme_name: str, left: str, right: str, accent: str, left_w: int, right_w: int) -> str:
    t = THEMES[theme_name]
    total_w = left_w + right_w
    if accent == "primary":
        l_bg, l_fg = t["primary"], t["on_primary"]
    elif accent == "tertiary":
        l_bg, l_fg = t["tertiary_container"], t["on_tertiary_container"]
    else:
        l_bg, l_fg = t["secondary_container"], t["on_secondary_container"]

    r_bg, r_fg, border = t["surface_card"], t["on_surface"], t["outline"]
    clip_id = f"sp-{theme_name}-{left.lower()}"

    return (
        f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {total_w} 30" '
        f'width="{total_w}" height="30" role="img" aria-label="{escape(left)}: {escape(right)}">\n'
        f'  <defs>\n'
        f'    <clipPath id="{clip_id}">\n'
        f'      <rect x="1" y="1" width="{total_w - 2}" height="28" rx="14" />\n'
        f'    </clipPath>\n'
        f'  </defs>\n'
        f'  <g clip-path="url(#{clip_id})">\n'
        f'    <rect x="0" y="0" width="{left_w}" height="30" fill="{l_bg}" />\n'
        f'    <rect x="{left_w}" y="0" width="{right_w}" height="30" fill="{r_bg}" />\n'
        f'  </g>\n'
        f'  <rect x="1" y="1" width="{total_w - 2}" height="28" rx="14" '
        f'fill="none" stroke="{border}" stroke-opacity="0.55" stroke-width="1.2" />\n'
        f'  <text x="{left_w / 2:.1f}" y="19.5" text-anchor="middle" fill="{l_fg}" '
        f'font-family="{FONT_SANS}" font-size="11.5" font-weight="700">{escape(left)}</text>\n'
        f'  <text x="{left_w + right_w / 2:.1f}" y="19.5" text-anchor="middle" fill="{r_fg}" '
        f'font-family="{FONT_SANS}" font-size="11.5" font-weight="700">{escape(right)}</text>\n'
        f'</svg>\n'
    )


def format_downloads(count: int) -> str:
    if count >= 1_000_000:
        return f"{count / 1_000_000:.1f}M"
    if count >= 1_000:
        return f"{count / 1_000:.1f}k"
    return str(count)


def main() -> None:
    release_label = sys.argv[1] if len(sys.argv) > 1 and sys.argv[1].strip() else "Soon"
    downloads_raw = sys.argv[2] if len(sys.argv) > 2 and sys.argv[2].strip() else "0"
    downloads_label = format_downloads(int(downloads_raw)) if downloads_raw.isdigit() else downloads_raw

    out_dir = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "docs", "badges", "split")
    os.makedirs(out_dir, exist_ok=True)

    specs = [
        ("release", "Release", release_label, "tertiary", 74, estimate_width(release_label, 62)),
        ("downloads", "Downloads", downloads_label, "primary", 92, estimate_width(downloads_label, 52)),
    ]

    for slug, left, right, accent, lw, rw in specs:
        for mode in ("light", "dark"):
            svg = make_split_badge(mode, left, right, accent, lw, rw)
            ET.fromstring(svg)
            path = os.path.join(out_dir, f"{slug}-{mode}.svg")
            with open(path, "w", encoding="utf-8") as f:
                f.write(svg)
            print(f"Updated {path} ({left}: {right})")


if __name__ == "__main__":
    main()

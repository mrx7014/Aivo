#!/usr/bin/env python3
"""Generate Material 3 Expressive connected split badges (2.5px gap, inner 4px / outer 16px corners) for Aivo."""

import os
import sys
import xml.etree.ElementTree as ET
from xml.sax.saxutils import escape

FONT = "-apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'Noto Sans Arabic', Helvetica, Arial, sans-serif"

ICON_ANDROID = "M17.6 9.48l1.84-3.18c.16-.31.04-.69-.26-.85-.29-.15-.65-.06-.83.22l-1.88 3.24a11.46 11.46 0 00-8.94 0L5.65 5.67c-.19-.28-.54-.37-.83-.22-.3.16-.42.54-.26.85l1.84 3.18C4.08 10.75 2.5 13.09 2.25 15.8h19.5c-.25-2.71-1.83-5.05-4.15-6.32zM8.5 13.5c-.55 0-1-.45-1-1s.45-1 1-1 1 .45 1 1-.45 1-1 1zm7 0c-.55 0-1-.45-1-1s.45-1 1-1 1 .45 1 1-.45 1-1 1z"
ICON_TAG = "M21.41 11.58l-9-9C12.05 2.22 11.55 2 11 2H4c-1.1 0-2 .9-2 2v7c0 .55.22 1.05.59 1.42l9 9c.36.36.86.58 1.41.58s1.05-.22 1.41-.59l7-7c.37-.36.59-.86.59-1.41s-.23-1.06-.59-1.42zM5.5 7C4.67 7 4 6.33 4 5.5S4.67 4 5.5 4 7 4.67 7 5.5 6.33 7 5.5 7z"
ICON_DOWNLOAD = "M5 20h14v-2H5v2zm7-18v10.17l3.59-3.58L17 10l-5 5-5-5 1.41-1.41L11 12.17V2h2z"
ICON_SHIELD = "M12 2L4 5v6.09c0 5.05 3.41 9.76 8 10.91 4.59-1.15 8-5.86 8-10.91V5l-8-3zm-1 14l-3.5-3.5 1.41-1.41L11 13.17l4.59-4.58L17 10l-6 6z"

# Semantic tonal palettes (matching dlpDroid's M3 Expressive connected split badge aesthetics + Aivo's teal identity)
LEFT_SURFACE = {
    "dark": ("#242B2A", "#DFE6E4"),
    "light": ("#E5EEEC", "#171D1C"),
}

RIGHT_PALETTES = {
    "green": {
        "dark": ("#124725", "#C4EED0"),
        "light": ("#C4EED0", "#072711"),
    },
    "teal": {
        "dark": ("#00504B", "#9DF2EA"),
        "light": ("#9DF2EA", "#003734"),
    },
    "blue": {
        "dark": ("#274159", "#CFE5FF"),
        "light": ("#CFE5FF", "#183249"),
    },
    "rose": {
        "dark": ("#633B48", "#FFD8E4"),
        "light": ("#FFD8E4", "#31111D"),
    },
}


def make_connected_split_badge(
    mode: str,
    label: str,
    value: str,
    icon_path: str,
    palette: str,
    left_w: float,
    right_w: float,
) -> str:
    gap = 2.5
    l_bg, l_fg = LEFT_SURFACE[mode]
    r_bg, r_fg = RIGHT_PALETTES[palette][mode]
    r_x0 = left_w + gap
    total_w = int(round(r_x0 + right_w))

    # Left half: 16px outer pill radius, 4px inner corner radius
    left_d = (
        f"M16.0,0.0 H{left_w - 4:.1f} Q{left_w:.1f},0.0 {left_w:.1f},4.0 "
        f"V28.0 Q{left_w:.1f},32.0 {left_w - 4:.1f},32.0 H16.0 "
        f"Q0.0,32.0 0.0,16.0 V16.0 Q0.0,0.0 16.0,0.0 Z"
    )
    # Right half: 4px inner corner radius, 16px outer pill radius
    r_end = r_x0 + right_w
    right_d = (
        f"M{r_x0 + 4:.1f},0.0 H{r_end - 16:.1f} Q{r_end:.1f},0.0 {r_end:.1f},16.0 "
        f"V16.0 Q{r_end:.1f},32.0 {r_end - 16:.1f},32.0 H{r_x0 + 4:.1f} "
        f"Q{r_x0:.1f},32.0 {r_x0:.1f},28.0 V4.0 Q{r_x0:.1f},0.0 {r_x0 + 4:.1f},0.0 Z"
    )
    r_center = r_x0 + right_w / 2.0

    return (
        f'<svg xmlns="http://www.w3.org/2000/svg" width="{total_w}" height="32" '
        f'viewBox="0 0 {total_w} 32" role="img" aria-label="{escape(label)}: {escape(value)}">\n'
        f'  <path d="{left_d}" fill="{l_bg}"/>\n'
        f'  <g transform="translate(10, 9.5) scale(0.54)" fill="{l_fg}" opacity="0.88">\n'
        f'    <path d="{icon_path}"/>\n'
        f'  </g>\n'
        f'  <text x="27" y="20.2" fill="{l_fg}" font-family="{FONT}" font-size="12" font-weight="500">{escape(label)}</text>\n'
        f'  <path d="{right_d}" fill="{r_bg}"/>\n'
        f'  <text x="{r_center:.1f}" y="20.2" text-anchor="middle" fill="{r_fg}" font-family="{FONT}" font-size="12" font-weight="700">{escape(value)}</text>\n'
        f'</svg>\n'
    )


def format_downloads(count: int) -> str:
    if count >= 1_000_000:
        return f"{count / 1_000_000:.1f}M"
    if count >= 1_000:
        return f"{count / 1_000:.1f}k"
    return str(count)


def estimate_right_w(value: str, min_w: float = 54.0) -> float:
    return max(min_w, len(value) * 7.5 + 28.0)


def main() -> None:
    release_label = sys.argv[1] if len(sys.argv) > 1 and sys.argv[1].strip() else "Soon"
    downloads_raw = sys.argv[2] if len(sys.argv) > 2 and sys.argv[2].strip() else "0"
    downloads_label = format_downloads(int(downloads_raw)) if downloads_raw.isdigit() else downloads_raw

    out_dir = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "docs", "badges", "split")
    os.makedirs(out_dir, exist_ok=True)

    specs = [
        ("android", "Android", "8.0+", ICON_ANDROID, "green", 85.0, 54.0),
        ("release", "Release", release_label, ICON_TAG, "teal", 85.0, estimate_right_w(release_label, 58.0)),
        ("downloads", "Downloads", downloads_label, ICON_DOWNLOAD, "blue", 104.0, estimate_right_w(downloads_label, 48.0)),
        ("license", "License", "GPL-3.0", ICON_SHIELD, "rose", 85.0, 76.0),
    ]

    for slug, label, value, icon, palette, lw, rw in specs:
        for mode in ("light", "dark"):
            svg = make_connected_split_badge(mode, label, value, icon, palette, lw, rw)
            ET.fromstring(svg)
            path = os.path.join(out_dir, f"{slug}-{mode}.svg")
            with open(path, "w", encoding="utf-8") as f:
                f.write(svg)
            print(f"Updated {path} ({label}: {value})")


if __name__ == "__main__":
    main()

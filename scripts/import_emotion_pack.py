#!/usr/bin/env python3
"""Import CyberCat_EmotionPack_v0.2.zip into Android app assets.

Usage:
    python3 scripts/import_emotion_pack.py /path/to/CyberCat_EmotionPack_v0.2.zip

The archive supplies emotions 17-32. Emotions 1-16 remain on the renderer's
vector fallback until their separate transparent PNG assets are added.
"""

from __future__ import annotations

import argparse
import sys
import zipfile
from pathlib import Path

EXPECTED = {
    "17_gratitude.png",
    "18_trust.png",
    "19_tenderness.png",
    "20_amusement.png",
    "21_mischief.png",
    "22_shyness.png",
    "23_frustration.png",
    "24_irritation.png",
    "25_uncertainty.png",
    "26_confusion.png",
    "27_focus.png",
    "28_anticipation.png",
    "29_impatience.png",
    "30_relief.png",
    "31_longing.png",
    "32_compassion.png",
}


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("archive", type=Path, help="emotion pack ZIP file")
    parser.add_argument(
        "--root",
        type=Path,
        default=Path(__file__).resolve().parents[1],
        help="repository root (defaults to the parent of scripts/)",
    )
    args = parser.parse_args()

    if not args.archive.is_file():
        print(f"Archive not found: {args.archive}", file=sys.stderr)
        return 2

    target = args.root / "app/src/main/assets/cybercat/emotions"
    target.mkdir(parents=True, exist_ok=True)

    try:
        with zipfile.ZipFile(args.archive) as archive:
            members = {
                Path(name).name: name
                for name in archive.namelist()
                if name.startswith("CyberCat_EmotionPack_v0.2/assets/emotions/")
                and name.lower().endswith(".png")
            }
            missing = sorted(EXPECTED - members.keys())
            if missing:
                print(
                    "The ZIP is missing required emotion images: "
                    + ", ".join(missing),
                    file=sys.stderr,
                )
                return 3

            for filename in sorted(EXPECTED):
                # Use a fixed destination name; archive paths are never extracted
                # directly, so path traversal entries cannot escape the target.
                destination = target / filename
                destination.write_bytes(archive.read(members[filename]))
                print(f"Imported {filename}")

    except (OSError, zipfile.BadZipFile, KeyError) as error:
        print(f"Could not import emotion pack: {error}", file=sys.stderr)
        return 4

    print(f"Imported {len(EXPECTED)} emotion images into: {target}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())

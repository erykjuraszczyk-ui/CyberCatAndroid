# Sprite Emotion Engine v1.1

## Overview
v1.1 introduces an image-based character layer. A validated pack of 16 transparent 320×320 PNG sprites can be imported from a ZIP using Android's Storage Access Framework. The app copies the images to its private files directory.

## Emotion mapping
All 32 canonical CatEmotion values resolve to one of the 16 images through CatSpriteCatalog. Several emotions share the closest available illustration until a complete dedicated art set is supplied.

## Rendering
- Imported sprite is preferred when the pack is installed.
- Emotion changes cross-fade the previous and current sprite.
- The existing time-based pose engine continues to animate body sway, breathing scale and vertical movement for idle/walk/run.
- Existing per-emotion PNG assets remain the second fallback.
- The detailed Canvas cat renderer remains the final fallback.

The current pack consists of 16 expressive sitting poses, not a fully rigged frame-by-frame walking cycle. Independent tail, paw and head rigging is reserved for a later milestone.

## Safe import
- No storage permission is added; the Android document picker grants access to the selected ZIP.
- Only manifest.json and sprite_01.png…sprite_16.png are accepted.
- The manifest must match format version 1 and declare 16 frames.
- Each PNG must decode to 320×320 pixels.
- Per-file and total uncompressed sizes are bounded.
- Files are staged and validated before replacing an older installed pack. A failed import preserves the existing pack.

## Validation
Unit tests verify that all 32 emotion identifiers map into the valid sprite range and that key emotions use their intended variants. GitHub Actions runs JVM tests and builds the debug APK.

Physical REDMAGIC 7 testing remains necessary. CI success confirms compilation and unit tests, not device rendering or performance.

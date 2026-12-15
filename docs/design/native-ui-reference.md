# OPULEApp — professional native UI reference

2026-12-14 JST. Owner liked the generated four-screen dark OPULEApp mockup and asked to use it as guidance for Beechan. This supplements [native roadmap N1–N3](../brainstorm.md#07--native-opuleapp-roadmap-polish-parity-integration); it does not expand the authorized feature scope. Target only android/nativeapp. Preserve the working extension and both wrappers.

## Reference handling

The original concept board shows Galerie, Nahrávání, Upravit fotku and Nastavení plus crop/control/palette details. It was generated using the owner's actual app screenshots, and contains recognizable personal gallery imagery and document content. Keep the original board off the public repository. If the owner supplies it to Beechan, place it in an ignored local directory (verify with git check-ignore), for example .local/design/opule-native-mockup.png. Inspect it directly before UI work when available. Do not commit the board, private gallery screenshots or receipt URLs. This document provides the design direction even if the local image is unavailable. Use synthetic fixtures for comparison screenshots.

## Visual system

Aim for a compact photographic utility rather than stock Material 3. Keep Compose; use a custom design layer with Compose Foundation and selectively restyled Material primitives where their behavior/accessibility is useful. Do not rebuild the transport or image engine for appearance.

| Token | Dark value / guidance |
| --- | --- |
| Background | #101010 |
| Panels | #1D1D1D |
| Neutral controls | #303030 |
| Accent / active | #FF963E |
| Primary text | #E8E8E8 |
| Secondary text | neutral gray, contrast checked |
| Shape | 4–6 dp control radius; approximately 6–8 dp tiles/panels |
| Spacing | 4/8/12/16 dp scale, tight but not cramped |
| Icons | consistent outline family, generally 20–24 dp artwork |
| Touch targets | minimum 48 dp where practical, independent of visible control size |
| Typography | compact clear sans; roughly 14 sp body, 12 sp metadata, 18–20 sp title |

The colors are taken from the reference palette; dp/sp values are proposed implementation targets, not measurements of the generated board. Prefer flat charcoal surfaces and thin separators; avoid excessive cards, elevation, gradients, pills, default purple tints and giant sliders. Orange is reserved for primary action, active navigation, focus and key editing affordances. Primary orange buttons use readable near-black text. Destructive actions are distinguishable by label/icon and red accent where appropriate. Use the existing committed devil icon as the source for branding; the flat orange mascot in the concept is stylistic inspiration, not a new official asset.

Centralize theme tokens and reusable components (toolbar, rectangular action button, outline/quiet button, icon action, tabs, slider, labeled setting row, panel, bottom action bar). Keep platform accessibility semantics, focus, ripple/pressed state, disabled behavior, font scaling and insets. Do not hand-draw all controls merely to avoid Material styling. Prefer thin tracks and compact handles with larger invisible interaction bounds. Verify contrast and light/system theme when those are implemented.

## Screen guidance

### Gallery (N2)
Compact mark/title plus useful actions, a thin underline under the active navigation tab, compact category/density controls when wired. Edge-to-edge photographic grid within safe insets; thumbnails with modest corner rounding and small gaps. Hide generated filenames by default. Preserve ordered selection badges, long-press range and explicit next-page loading. Provide details and native browser fallback according to roadmap. The concept's search icon, list view, category control, page counter/arrows and plus button show layout ideas; do not create nonfunctional controls or invent page totals. Prefer the existing explicit pagination until an alternative is actually implemented.

### Upload (N3)
Compact header and prominent rectangular add-files target; the concept uses a dashed outline with icon. Display queue count and total bytes inline. Flat rows with a generous square preview, readable truncated name, type/size metadata, direct edit action and accessible reorder/remove controls. Use drag handles once implemented and retain an accessible alternative. Anchor the orange Nahrát action to the bottom with safe insets. Separate previous confirmed results from new staging as specified in the roadmap, even though the concept board depicts a small old result section below the queue. The reference is not authority to implement camera capture or unrelated actions.

### Crop and image editor (N1)
Give the image most of the screen. The reference shows a fine orange boundary, strong L-shaped orange corners, middle-edge bars, subtle thirds grid and dimmed exterior. Enlarge effective hit regions to approximately 44–48 dp, allow handles at image boundaries, avoid overlapping-hit ambiguity, and keep source-coordinate math correct. Provide compact tool tabs or a collapsible sheet for crop/size/format, with the crop aspect presets visible when appropriate. Show actual oriented crop dimensions and separately output dimensions if resized. Always keep cancel/apply reachable; strong orange Použít with a neutral Zrušit. Use existing supported operations only. The mockup's rotate tab and 3:2 preset are proposals, not requirements; its dimensions/MP annotation is illustrative, not a calculation to reproduce. Preserve JPEG/PNG/WebP, alpha, animation protection, restore, limits and non-destructive regeneration. Do not expose a toggle that disables required EXIF correction or animation protection.

### Settings (N2 and later)
Grouped flat setting rows with orange outline icons, short labels, right-aligned values and chevrons for drill-down. Separate local appearance/density/intake/defaults from actual OPU account fields. Start with existing settings and approved additions; reference-only controls for defaults and behavior can be omitted until wired. In particular, transparency and animation preservation are current safety behavior rather than arbitrary switches. Native OPU settings saves remain a later verified slice.

## Acceptance

Start N1 with component styling and crop ergonomics; then apply the same components to N2 and N3 progressively. The goal is visual fidelity in hierarchy, density, palette and controls, not a pixel-for-pixel reproduction of the promotional board, device frames, backgrounds or photos. No new framework migration. Use real Compose screenshots on Teneichan and synthetic fixtures in portrait/short landscape. Compare the result to the reference where locally available, inspect crop targets and actual export, and check long Czech labels, font scale, TalkBack, keyboard and navigation. Run native build/lint/device checks and existing shared regression tests. Record actual deviations and test evidence in handoff; no publication or changes to other targets.

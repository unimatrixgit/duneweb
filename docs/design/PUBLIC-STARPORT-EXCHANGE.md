# Public Starport Exchange design

The public Exchange follows the approved exchange-gui-concept-v1 reference:
near-black jade panels, antique gold rules, green buttons, four desktop columns
and a cinematic Minecraft starport header. Clan and user CP retain their existing
layout and palette. The new treatment is scoped to the public context.

Top: Spacing Guild transit reference and existing Guild symbol (Dune lore).
Bottom: Logistics by SPost, part of Corrino Group (DuneRealms lore).
Keep franchise references distinct from original DuneRealms organisations; do not
present the latter as canon or imply official approval.

All public kit browsing is in the central Exchange. Kits shows all published kits.
Clan Kits filters shopType=clan; Office Kits includes official_sale/faction_sale;
Player Kits includes personal_sale outside clan shops; Legendary Kits labels
server_sale without altering item quality. Clicking a category updates the filter
and shareable URL. Existing catalogue, availability checks and authenticated
checkout remain authoritative. This does not implement kit Codex migration.

New systems reuse definition -> unique instance -> action-triggered validation
and execution -> history. Server-issued signing proof is required; a client hash
is not authority. Confirm accepted actions immediately, deferring only suitable
durable follow-up work to the ticker. Never send a private signing key to clients.

## Artwork provenance

website/web/assets/exchange-starport-header-v2.webp was generated with the built-in
image_gen tool and approved by the user. Original PNG remains in the generated
image library. Delivery asset: 1600px WebP, approximately 116 KiB.

Final prompt: Wide panoramic production website background only, no UI, text,
logos or frames. Minecraft voxel desert starport at night, domed transit terminal,
cargo platforms, warm gold guidance lights and a vast cylindrical interstellar
carrier at upper right with tiny cargo shuttles. Quiet dark teal negative space at
left. Near-black emerald and blue-green with antique gold and restrained bronze.
Avoid purple, bright orange, neon, medieval castle halls and movie characters.

leather_chestplate.png and netherite_chestplate.png are unmodified official
Minecraft 1.21.4 textures extracted from the SHA1-verified Mojang client archive
recorded in MINECRAFT-EXCHANGE-TEXTURES.json. Assets belong to Mojang/Microsoft.

Validation: responsive browser checks at 1400/760/390 pixels; five kit categories
filter the existing catalogue and update URLs; no page errors or new write calls.
CI is required before publication.

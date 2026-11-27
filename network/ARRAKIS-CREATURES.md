# Approved Arrakis creature and recipe scope

Implementation remains pending until deployed and verified. Keep terrain separate
and preserve the live 1.0.12-arrakeen1 terrain build when recovering its source.

- Rabbits become Jerboas on Arrakis only; preserve custom worms, raiders and NPCs.
- Hide: Common MK I. Raw meat: Uncommon MK III. Water vial: Rare MK VI, 20% drop.
- Cooked meat: Rare MK VI; fire death and furnace/smoker/campfire use the same item.
- Jerboa stew: Very Rare MK IX. Use Jerboa meat and contaminated spice instead
  of the mushroom in the rabbit stew recipe; retain the remaining ingredients.
- Refined spice breeds Jerboas. Use custom flesh, hide and creature artwork.
- Spice blooms can produce tiny worms represented by retextured wolves.
- Jerboa stew tames them with 100% success and breeds them like native wolves.
  Offspring automatically belong to their owner and follow the native growth cycle.
- Pets are permanently immune to suffocation, independently of water buffs.
- Water vial: +25% attack damage and max health, and regeneration, for 90 seconds.
  Reapplication refreshes the duration rather than stacking modifiers.
- Pet death: spice and one bone, both guaranteed. Bone bears the pet's name,
  Legendary MK XIV; memorial item, no extra combat power.

## Ecology implementation and rollout

`ArrakisEcology` supplies the Arrakis-only spawn filter, Jerboa breeding and custom drops, fire cooking, furnace/smoker/campfire result hook, and native wolf pet flow. Bloom coordinates are recorded in the chunk PDC so revisiting a bloom does not issue another pet. Water applies one named +25% attack/max-health modifier for 90 seconds, plus Regeneration I. Refreshes do not stack modifiers; absolute expiry is checked after entity load and on a one-second maintenance tick. Native wolf AI, ownership, growth and mating remain in use.

`tools/PatchArrakisEcology.java` adds only this class and its item-factory interface to the exact SHA-256-pinned live `1.0.12-arrakeen1` JAR. It injects two calls into the existing startup and bloom methods. All unrelated existing methods and JAR entries are checked byte for byte. Do not deploy the complete older terrain build from this checkout.

Four new behavioural tests cover planet isolation, natural vs custom/tagged mobs, raw vs fire-cooked death drops and the exact 20% vial threshold, and suffocation immunity without a water buff. The terrain suite has 19 passing tests.

Still pending: custom Jerboa/worm textures and the flesh/hide artwork, pet/water runtime verification, and actual rollout. Gold rabbits and native wolves remain visual placeholders until the world-scoped artwork is ready. No texture or real player interaction is claimed as verified.

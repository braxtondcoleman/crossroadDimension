# Architecture Decisions: Crossroad Dimension

This document records the accepted and rejected architectural decisions for the project.

---

## 1. Interaction via Contract Desk vs. Direct Mob Dialogue
- **Date**: 2026-06 / 2026-07
- **Status**: **ACCEPTED**
- **Decision**: Players interact directly with the `ContractDeskBlock`. The `QuartermasterEntity` acts strictly as an outpost presence validator and atmospheric mob.
- **Rationale**:
  - Eliminates clunky villager trade GUI overrides and complex dialogue systems.
  - Keeps the interaction point static, reliable, and predictable.
  - Allows clean state checking (e.g. unstaffed desk, Quartermaster sleeping).

---

## 2. Dynamic Runtime Dimensions via Infiniverse API
- **Date**: 2026-06
- **Status**: **ACCEPTED**
- **Decision**: Use `InfiniverseAPI` to allocate runtime player dimensions (`crossroaddimension:pocket_realm/<uuid>`) on demand rather than static dimension JSONs.
- **Rationale**:
  - Each player can own an isolated, personal pocket realm with its own dimension key.
  - Avoids pre-generating millions of dimensions or packing players into shared dimension space with distance hacks.

---

## 3. Dynamic Enchantment Table Filtering via Mixin
- **Date**: 2026-07
- **Status**: **ACCEPTED**
- **Decision**: Filter available enchantment offers in `EnchantmentMenu` using a mixin (`EnchantmentMenuMixin`) backed by `GuildEnchantmentEligibility`.
- **Rationale**:
  - Players retain the standard vanilla enchanting table workflow.
  - Prevents players from rolling high-tier guild techniques (Tree Feller, Vein Miner II, etc.) without first proving their rank at the guild.
  - Avoids creating an unnecessary separate "guild enchantment table" block.

---

## 4. Dedicated Quartermaster Entity vs. Vanilla Villager
- **Date**: 2026-07
- **Status**: **ACCEPTED**
- **Decision**: Implement `QuartermasterEntity` extending `PathfinderMob` with GeckoLib animations, completely independent of vanilla `Villager`.
- **Rationale**:
  - Vanilla villagers carry heavy AI brains (gossip, panic, breeding, job-site POI claiming, raid behaviors, zombie conversions) that frequently break custom mod behaviors.
  - A lightweight custom entity allows simple, dedicated out-of-the-box behaviors (staying near desk, sleeping at night, taking damage reactions).

---

## 5. Independent Harvester Phantom Spawner
- **Date**: 2026-07
- **Status**: **ACCEPTED**
- **Decision**: Implement `HarvesterPhantomSpawner` as a `CustomSpawner` hooked via `ModifyCustomSpawnersEvent`, leaving vanilla phantom spawning untouched.
- **Rationale**:
  - Guarantees 100% compatibility with vanilla mechanics and other phantom/insomnia mods.
  - Allows dedicated spawning rules (>108,000 insomnia ticks, open sky, 1/20 roll).

---

## 6. Centralized Block Harvest Dispatcher & Recursion Guard
- **Date**: 2026-07
- **Status**: **ACCEPTED**
- **Decision**: Funnel all custom block-breaking techniques through `GuildEnchantmentDispatcher` with a per-player UUID re-entrancy set (`cascading.add(player.getUUID())`).
- **Rationale**:
  - Breaking connected logs or vein ores triggers `BreakBlockEvent`. Without a re-entrancy guard, this causes infinite recursive event cascades and crashes the server.

---

## 7. Single Attunable Wisp Jar vs. Multiple Survey Scopes
- **Date**: 2026-07 (commit `08625ea`)
- **Status**: **ACCEPTED**
- **Decision**: Consolidate individual survey scope items into a single `WispJarItem` utilizing NeoForge `DataComponents` (`WispJarData`) and offhand material attunement.
- **Rationale**:
  - Greatly simplifies item registry and inventory footprint.
  - Enables flexible resource attunement without creating dozens of separate item classes.

---

## 8. Rejection of Generic RPG Quests & Timers
- **Date**: 2026-07
- **Status**: **REJECTED**
- **Decision**: Do NOT implement quest logs, timed missions, escort tasks, or item hand-ins for Guild contracts.
- **Rationale**:
  - The mod's design philosophy is centered around normal Minecraft activities (mining, logging, crafting).
  - Escort missions and timers are notorious for breaking in multiplayer and frustrating players.

---

## 9. Rejection of World-Wide Scanning for Outposts & Portals
- **Date**: 2026-07
- **Status**: **REJECTED**
- **Decision**: Do NOT scan dimensions or loaded chunk sets on ticks to discover or link structures/crystals.
- **Rationale**:
  - Severe performance impact on servers and clients.
  - Instead, `GuildOutpostGenerator` hooks village chunk load events directly, and crystals use Minecraft's persistent `SavedData`.

---

## 10. Terrestrial Biome Tag Restraint for Structure Placement vs. Runtime Scanning
- **Date**: 2026-09
- **Status**: **ACCEPTED**
- **Decision**: Restrict `crossroaddimension:has_structure/tanuki_village` strictly to terrestrial forest/taiga biomes (`#minecraft:is_forest`, `#minecraft:is_taiga`, cherry grove, bamboo jungle, etc.) and configure `terrain_adaptation: beard_thin` with `use_expansion_hack: true`, rejecting `#minecraft:is_overworld`.
- **Rationale**:
  - `#minecraft:is_overworld` includes oceans and aquatic biomes. In ocean biomes, `WORLD_SURFACE_WG` evaluates sea-level water as a non-air surface (Y=63), causing jigsaw structures to float on the water surface.
  - Relying on native datapack biome tagging avoids expensive runtime chunk/world scans or custom structure placement code, maintaining zero tick overhead and standard vanilla worldgen performance.


## 11. Hearth as a Read-Only Guild Projection
- **Date**: 2026-09-20
- **Status**: ACCEPTED for the first playable Hearth breakpoint.
- **Decision**: Server evaluates existing Guild state once when the operator opens Hearth; one clientbound snapshot drives a client-owned positioned graph. Existing eligibility logic is reused, including legacy unlocks/locks. No second progression store or gameplay mutation path.
- **Rationale**: Preserves existing Guild behavior and avoids polling. Explicit hierarchy edges support the tree presentation without imposing new technique prerequisites. Crystal integration and additional branches are deferred until this foundation is tested.


## 12. Hearth Hierarchy and Shared Navigation Actions
- **Date**: 2026-09-20
- **Status**: ACCEPTED for the navigation breakpoint.
- **Decision**: Keep overview, Guild focus, and detail state client-side, with spatial navigation independent of input devices. Screen actions adapt mouse/keyboard now and future controller bindings later. Camera easing runs only while rendering this screen; manual pan/zoom cancels camera travel.
- **Rationale**: Builds on the verified graph and server snapshot without changing progression or adding a controller dependency. Back unwinds details, branch, and overview; direct Overview bypasses intermediate levels.


## 13. Crystal Hearth Entry with Existing Travel Context
- **Date**: 2026-09-20
- **Status**: ACCEPTED for the crystal integration breakpoint.
- **Decision**: Route the owner's realm-side crystal through Hearth, carrying the existing travel-menu payload as an optional handoff. Reuse the current travel screen and server action handler. A screen parent supports Back; travel actions close the UI. Debug Hearth has no fabricated anchor.
- **Rationale**: Hearth owns navigation only. Realm ownership, destinations, persistence, validation, teleportation, and animation remain in the working realm system. Outside and guest entry paths are preserved.


## 14. Guild Independence from Hearth and the Crossroad Realm
- **Date**: 2026-09-20
- **Status**: ACCEPTED.
- **Decision**: The Guild is an external world organization, independent of the player's Crossroad realm and Hearth. Contracts, reputation, ranks, promotions, techniques, and enchantment progression remain Guild-owned systems.
- **Hearth boundary**: Hearth may display the player's Guild relationship/status; it does not currently own or replace Guild progression. Do not add a second Hearth activation requirement to Guild techniques unless this design is intentionally revisited.
- **Rationale**: Convenient access and status display do not transfer progression ownership to Hearth. Future settlement access to Guild services must retain the Guild's external identity and authority.


## 15. First Hearth-Owned Progression: One Free Flag
- **Date**: 2026-09-20
- **Status**: ACCEPTED for the Development prototype.
- **Decision**: Settlement Foundation is a per-player UUID flag in independent server SavedData. An empty, authenticated request can unlock only the sender's flag; the client displays server-confirmed state. Repeated requests are idempotent.
- **Scope**: Exactly one free AVAILABLE/UNLOCKED node. No economy or settlement effects. No Guild activation requirement: the external Guild retains all progression ownership described in decision 14.


## 16. Settlement MVP as an Explicit Owner-Keyed Roster
- **Date**: 2026-09-20
- **Status**: ACCEPTED for the minimal Settlement breakpoint.
- **Decision**: Foundation gates an independent persistent roster tied to the Crossroad owner's UUID. Capacity starts at a constant 4; resident records contain stable ID, name, and optional role/service text. Explicit server APIs enforce Foundation, uniqueness, and capacity. Debug commands create data only.
- **Scope**: No entities, world scans, forced chunks, ticking, housing, jobs, production, or recruitment. Guild remains an external organization and Development unlock behavior is unchanged.


## 17. Encounters as Explicit Ownership Ledgers with Recovery Cleanup
- Accepted: small server-authoritative lifecycle and server-global SavedData, with exact owned block references/entity UUIDs. No encounter tick simulation, world scans, chunk tickets, or settlement coupling.
- COMPLETE/FAIL begin cleanup immediately. Unloaded references persist until their chunk/entity loads; save reload requests cleanup rather than resuming unfinished gameplay. Completed empty ledgers are discarded.
- Initial temporary-block support is deliberately limited to fresh air placement with a block-entity ownership token. Cleanup checks both token and expected block at the exact position; it does not erase surrounding terrain or same-type replacements. Arbitrary prefab ownership is not implied by this marker API.
- Explicit ownership transfer removes an entity UUID from the cleanup ledger before future recruitment/movement. No actual recruitment, Tanuki content, rewards, or Settlement registration at this breakpoint.


## 18. Temporary Tanuki Hamlet Ownership
- Debug-only hamlet reuses two small house_4 templates, leaving the natural jigsaw pools and NBT assets unchanged. Containers/embedded entities are omitted; exactly two existing Tanuki are explicitly registered. Supported local clearings are required rather than overwriting/excavating terrain.
- Ordinary temporary blocks require persisted exact-position ownership plus a block-change hook: block-type replacement relinquishes the claim, including break/rebuild with identical material. State-only interactions remain owned. Cleanup checks the expected block before restoring its saved original state; marker block-entity tokens remain compatible.
- No simulation, tick loop, chunk loading, random triggering, recruitment, rewards, or settlement coupling at this breakpoint.


## 19. Serialized Waiting Residents and Bed-Anchored Homes
- Accepted 2026-09-21: recruitment no longer immediately teleports to the Crossroad. Persist the Tanuki's serialized state and UUID, then remove the physical source after transfer/poof. Independent resident-home SavedData supplements the unchanged capacity roster; entity NBT is never sent to clients. Legacy live/admin residents are left intact.
- Owner/resident-bound Residency Token from Hearth drives one bounded, read-only bed-room flood fill. Persist dimension, bed, footprint/usable area, validation status and feedback. Reject overlapping private claims. Footprints support future possession planning without implementing furniture/projects or permitting structural edits.
- Use vanilla persisted timer callbacks and chunk lifecycle events for brief MOVING_IN delays. No forced chunks, custom per-tick Settlement work or continuous room scans. Recheck bed/landing only; restore the same UUID/state once, then mark MOVED_IN. Waiting source-copy and duplicate-status guards protect normal save/reload.
- Shared MagicalPoof is presentation-only. No staging dimension, follow/home AI, jobs, trading, room upgrades, happiness, relationship/quest progression, or automatic changes to player buildings.

## 2026-09-21 — Partner readiness and home facilities
- Partner Tier is a small persistent value on the existing resident home ledger, separate from Guild and without XP/quests/currency. Player-provided facilities and resident readiness are both required; neither substitutes for the other.
- First capability only: Tanuki Trader II, acknowledged in Hearth, using the existing saved timer and reusable poof. Earned capability is permanent; current requirements gate use, so losing a facility suspends the added service rather than resetting progression.
- Facility snapshots inspect only existing bounded claims, triggered by explicit actions and indexed/coalesced local block changes. New room claims retain encountered interior storage/crafting furniture cells, excluding them from usable space; old claims remain untouched. No world scans, ticking residents, chunk tickets, furniture placement or architecture edits.
- Prototype services use owner-only direct item exchanges (bamboo→sticks; II adds string→scaffolding), not a generic merchant/economy framework. Requirements and amounts are centralized in PartnerService for later tuning.

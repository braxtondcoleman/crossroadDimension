# Backlog: Crossroad Dimension

This document tracks upcoming tasks, deferred ideas, and roadmap features.
New ideas that do not affect the current dependency chain should be recorded here without interrupting current work.

---

## 1. Immediate / Active Priority (Current Milestone)

### Current breakpoint: verify home assignment and move-in
- Previous direct relocation was manually verified and is now superseded by the accepted Needs a Home -> bound token -> validated room -> delayed move-in flow. Build and home codec checks pass; manual full-loop tests are pending in TESTING.md.
- Future resident-owned projects/furniture may use the saved room footprint, plan only their own empty positions, require more space, re-plan obstructions, and unlock through relationship/missions with work/poof presentation. Do not implement these systems now or alter structural/player blocks. Stop for the current manual test.

### Milestone: Minimal Settlement Roster
- [x] User verified Foundation unlock/persistence and Guild/Realm Travel behavior.
- [x] Foundation-gated Settlement branch, capacity 4, resident records, and operator add/remove/list commands; single build and targeted checks pass.
- [ ] Manual roster persistence/removal, capacity, permissions, and other-branch tests per TESTING.md. Stop here.
- Recruitment, NPC entities, upgrades, and simulation remain deferred.


### Milestone: Development / Settlement Foundation
- [x] One free, server-owned persistent player flag and Development detail-panel unlock; single build and targeted checks passed.
- [ ] Manual UI and reopen/travel/relog/world-reload persistence tests per TESTING.md. Stop here.
- No additional Development nodes or settlement/NPC systems are authorized at this breakpoint.


### Milestone: Crystal / Hearth Integration
- [x] Read-only Guild snapshot and positioned progression tree with pan/zoom, hover, and selection; compile/build passed.
- [x] User verified the first Hearth tree in-game: rendering/data, mouse navigation, selection/tooltips, and unchanged Guild gameplay.
- [x] Overview/Guild hierarchy, shared spatial actions, keyboard navigation, and camera easing implemented; builds and navigation-logic checks passed.
- [x] User verified and committed hierarchy and camera behavior.
- [x] Owner realm-side crystal opens Hearth; Realm Travel reuses existing UI/logic; builds and navigation checks pass.
- [ ] Manual crystal entry, travel/back, multiplayer, and animation regression per TESTING.md. Stop here.
- Tanuki village baseline is verified/committed per the user and remains untouched.
- Deferred: actual controller bindings, additional Hearth branches, purchasing/unlocking, and final art.

---

## 2. Near-Term Improvements & Polish

### Performance & Code Quality
- [ ] **Optimize TemplateVoidExcavator**: Replace iteration over `BuiltInRegistries.BLOCK` with palette-based block queries from the `StructureTemplate` to avoid iterating every block in the game during outpost generation.
- [ ] **Quartermaster Sleep Cycle Hardening**: Verify and polish pathfinding edge cases when the outpost bed is obstructed or placed on uneven ground.
- [ ] **Automated GameTests**: Implement GameTest test cases for `CrossroadCrystalBlockEntity`, `GuildManager` commission progression, and `CannonEntity` input.

### Package & Namespace Standardization
- [ ] **Refactor Base Package**: Coordinate a clean migration from boilerplate `com.example.examplemod` to `com.braxtondayne.crossroaddimension` as defined in `gradle.properties`, updating mixin configs, registry IDs, and resource references simultaneously.

---

## 3. Medium-Term Roadmap: Guild Expansion

### Additional Guild Professions (Per Design Specs)
- [ ] **Combat Guild**: Commission pools (hunting hostile mobs, defending outposts), combat techniques, combat outpost generation.
- [ ] **Farming Guild**: Harvest contracts, crop cultivation techniques, farm outposts.
- [ ] **Fishing Guild**: Aquatic contracts, unique catch tables, coastal outposts.
- [ ] **Construction Guild**: Building material contracts, architectural perks.
- [ ] **Alchemy Guild**: Brewing contracts, potion duration/potency techniques.

### Guild Mechanics Refinements
- [ ] **Passive Rank Durability**: Implement passive durability reduction chances for tools matching the player's active profession rank (as outlined in `QuarterMaster_Design.md`).
- [ ] **Guild Ledger**: Personal progression ledger or UI tab reviewing completed contracts and unlocked perks.

---

## 4. Long-Term Concept Ideas
- [ ] **Guild Representative / Liaison (concept only; not implemented)**: A future high-reputation reward may allow an NPC representing the external Guild to establish themselves in the player's settlement. They could offer convenient Guild trades, services, and contracts while remaining an external Guild representative. This must not transfer Guild progression ownership to Hearth or add a second Hearth activation requirement to techniques. Defer implementation and detailed reward/service design until explicitly revisited.
- **Pocket Realm Customization**:
  - Biome attunement / changing the void biome.
  - Template selection upon realm creation.
  - Border expansions or realm unlock tiers.
- **Hearth & Trophy Systems**:
  - Dedicated decorative trophies awarded upon reaching Master rank in professions.
  - Hearth block serving as an anchor point for personal settlements and companion respawns.
- **Tanuki Lore & Interactions**:
  - Villager-form Tanuki unique bartering / trick trades.
  - Special musical or ambient interaction triggers.

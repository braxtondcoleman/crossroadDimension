# Backlog: Crossroad Dimension

This document tracks upcoming tasks, deferred ideas, and roadmap features.
New ideas that do not affect the current dependency chain should be recorded here without interrupting current work.

---

## 1. Immediate / Active Priority (Current Milestone)

### Milestone: Complete Tanuki Village Natural Generation
- [ ] **Create Structure Set**: Add `src/main/resources/data/crossroaddimension/worldgen/structure_set/tanuki_village.json` referencing `crossroaddimension:tanuki_village` with appropriate spacing and separation.
- [ ] **Verify houses.json Pool**: Resolve/verify the uncommitted diff in `src/main/resources/data/crossroaddimension/worldgen/template_pool/tanuki_village/houses.json` (selection of `house_1` vs `house_2`).
- [ ] **In-Game Generation Test**: Verify that `/locate structure crossroaddimension:tanuki_village` finds generated villages and structures assemble correctly in forest biomes.
- [ ] **Tanuki Population Verification**: Verify that naturally generated Tanuki villages spawn Tanuki in their villager/magical disguise forms.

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

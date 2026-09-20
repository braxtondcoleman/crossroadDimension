# Project State: Crossroad Dimension

## Latest milestone: vanilla terrain support test (2026-09-20)
- User verified terrain-matching layout_line_3 follows terrain and rigid house_1 receives local connector elevation; parts of houses still float above falling terrain.
- Changed only structure/tanuki_village.json settings to terrain_adaptation: beard_thin and use_expansion_hack: true. Projections, pools, bamboo-jungle restriction, structure set, radius, NBT, processors, and Java preserved.
- JSON validated; compileJava passed (up-to-date); build passed with resources/jar rebuilt; packaged structure matches source. Used the previously documented process-local Java socket workaround.
- Manual test pending in newly generated villages: terrain must support otherwise floating portions AND intentional below-grade interiors must remain usable and clear of unwanted dirt/stone.
- Stop for manual testing. If the basement check fails, report the result and do not attempt another fix. These settings supersede earlier recovery settings for this experiment.


## Latest milestone: path terrain matching (2026-09-20)
- Changed only start_pool.json projection from rigid to terrain_matching; layout_line_3 remains the sole start and house_1 remains the sole, rigid house.
- All other worldgen settings, NBT templates, processors, and Java code preserved.
- JSON validation passed; compileJava passed (up-to-date); build passed with resources and jar rebuilt. Used the previously documented process-local Java socket workaround.
- Natural bamboo-jungle generation of the recovered baseline was confirmed by the user before this change. Terrain-following behavior after this change remains unverified.
- Current breakpoint: manual testing of several newly generated villages per TESTING.md. Stop here.


## 1. Project Metadata
- **Minecraft Version**: 26.1.2
- **NeoForge Version**: 26.1.2.76
- **Mod ID**: `crossroaddimension`
- **Root Java Package**: `com.example.examplemod` (configured group in gradle.properties: `com.braxtondayne.crossroaddimension`)
- **Java Toolchain**: Java 25
- **ModDev Plugin Version**: 2.0.141
- **Key Dependencies**:
  - `curse.maven:infiniverse-568341:8283158` (Infiniverse 26.1.0.1 for NeoForge 26.1.2)
  - `curse.maven:geckolib-388172:7913641` (GeckoLib for entity/block models & animations)
- **Current Git Branch**: `feature/tanuki-village`
- **Recovery baseline (2026-09-20)**: Restored actual `97209dd` JSON for start pool (`layout_line_3` only), house pool (`house_1` only), and structure radius 48. Historical `element` wrappers and `weight` fields preserved.
- **Preserved fixes**: Bamboo jungle only; natural `random_spread` structure set with spacing 28, separation 8, salt 24861937; terrain adaptation `none`; expansion hack `false`.
- **Preserved assets/code**: All seven Tanuki NBT files unchanged from Git; inactive layouts/houses retained. No Java or excavation changes. Forensic audit unchanged.

---

## 2. Build & Verification Status
- **compileJava**: PASSED on 2026-09-20 (up-to-date).
- **build**: PASSED on 2026-09-20; resources and jar rebuilt. No automated test sources exist.
- Initial Gradle startup failed with a Java Unix-domain loopback socket error. Both successful invocations used process-local `JAVA_TOOL_OPTIONS=-Djdk.net.unixdomain.tmpdir=C:\Windows\Temp`; project build configuration was not changed.
- All mod data JSON parses. Restored JSON matches Git baseline; Tanuki jar resources match source bytes.
- All seven NBT templates match baseline bytes, have no omitted cells or structure_void, and contain explicit air. `house_1` contains 612 air cells and one Tanuki entity.
- Connector inspection: layout's three south-facing connectors target the house name and house pool; house_1 and inactive house_2 have matching north-facing connectors. This is static compatibility evidence, not proof of natural assembly.
- **Natural generation/gameplay: NOT VERIFIED.** Manual testing is the next step, especially below-grade air replacement, actual assembly, terrain footprint, and entity presence.

---

## 3. Detailed Inventory of Existing Systems

### A. Registries & Content
- **Blocks**:
  - `crossroaddimension:example_block`
  - `crossroaddimension:crossroads_gate` (`CrossroadsCrystalBlock` + `CrossroadCrystalBlockEntity`)
  - `crossroaddimension:contract_desk` (`ContractDeskBlock`)
- **Items**:
  - `crossroaddimension:example_block`
  - `crossroaddimension:crossroads_gate`
  - `crossroaddimension:contract_desk`
  - `crossroaddimension:example_item`
  - `crossroaddimension:wisp_jar` (`WispJarItem`)
  - `crossroaddimension:cannon` (`CannonItem`)
  - `crossroaddimension:tanuki_spawn_egg`
  - `crossroaddimension:villager_tanuki_spawn_egg`
- **Entities**:
  - `crossroaddimension:quartermaster` (`QuartermasterEntity`, `MobCategory.MISC`)
  - `crossroaddimension:cannon` (`CannonEntity`, `MobCategory.MISC`)
  - `crossroaddimension:harvester_phantom` (`HarvesterPhantomEntity`, `MobCategory.MONSTER`)
  - `crossroaddimension:tanuki` (`TanukiEntity`, `MobCategory.CREATURE`)
- **Particles**:
  - `crossroaddimension:wisp_breadcrumb` (`SimpleParticleType`)
- **Sounds**:
  - `crystal_idle_loop`, `crystal_reform`, `crystal_slam`, `wisp_attunement`, `entity.tanuki.poof`
- **Data Components**:
  - `crossroaddimension:wisp_jar_data` (`WispJarData`)
- **Creative Tabs**:
  - `crossroaddimension:example_tab`

### B. Pocket Realm / Crossroads Gate System
- **Status**: Implemented & Functional.
- **Components**: `PocketRealmManager`, `PocketRealmService`, `PocketRealmSavedData`, `CrossroadsCrystalBlock`, `CrossroadCrystalBlockEntity`, `RealmCrystalManager`, `RealmCrystalSavedData`.
- **Functionality**:
  - Runtime dimension allocation via `InfiniverseAPI.get().getOrCreateLevel(...)` (`crossroaddimension:pocket_realm/<uuid>`).
  - Spawns a 5x5 smooth stone platform at (0, 80, 0) in the void.
  - Crystal anchoring validated and placed via in-game keybind (`H`) and `PlacementMode`.
  - Block entity runs GeckoLib animations (`slam`, `reform`, `idle`) with audio cues and synchronized client block events.
  - Supports solo and group travel (bringing nearby non-player entities within a 3-block radius).

### C. Guild & Outpost System
- **Status**: Implemented & Functional.
- **Components**: `ContractDeskBlock`, `ContractDeskScreen`, `ContractDeskPage`, `GuildManager`, `GuildPlayerData`, `GuildSavedData`, `GuildOutpostGenerator`, `GuildOutpostSavedData`, `QuartermasterEntity`.
- **Functionality**:
  - Procedural placement of `quartermaster_outpost.nbt` beside vanilla villages detected on chunk load.
  - Spawns `QuartermasterEntity` tied to the outpost Contract Desk; Quartermaster searches for an outpost bed and sleeps when it is dark outside.
  - GUI implemented for First Visit, Commissions, Quest progress, Rewards, Promotions, Day Off, and Closed state.
  - Progression tracked for Logging (Forestry) and Mining across ranks: Recruit (0), Apprentice (100), Journeyman (250), Expert (500), Master (1000).
  - Admin/debug command interface: `/crossroads guild [info|reset|rank|unlock|lock|commission|promote|grant]`.

### D. Custom Gathering Techniques & Enchantments
- **Status**: Implemented & Functional.
- **Components**: `GuildEnchantmentDispatcher`, `GuildEnchantmentEligibility`, `ConnectedHarvest`, `EnchantmentMenuMixin`, individual techniques (`TreeFeller`, `Woodsman`, `Canopy`, `ForestsGrace`, `VeinMinerI`, `VeinMinerII`, `Tunneller`, `RiftBreaker`).
- **Functionality**:
  - Recursive harvest prevention using player UUID set in `GuildEnchantmentDispatcher`.
  - Dynamic table filtering: `EnchantmentMenuMixin` ensures players cannot roll guild enchantments at the enchanting table unless their guild rank qualifies.
  - Direct block harvest logic with tool durability updates and drop doubling (`ForestsGrace`).

### E. Attunable Wisp Jar & Survey Tool
- **Status**: Implemented & Functional.
- **Components**: `WispJarItem`, `WispJarData`, `WispAttunement`, `SurveyScan`, `WispJarRenderer`, `WispSpiritLayer`.
- **Functionality**:
  - Attunes to materials in the offhand (e.g. ores).
  - Uses resonance fuel while active.
  - Finds nearby block targets matching the attunement tag and produces breadcrumb particles guiding the player.
  - GeckoLib renderer with custom procedural spirit layer.

### F. Rideable Cannon
- **Status**: Implemented & Functional.
- **Components**: `CannonEntity`, `CannonItem`, `CannonModel`, `CannonRenderer`, `CannonRenderState`, `CannonInputHandler`, `CannonFirePayload`.
- **Functionality**:
  - Supports 2 seats: driver (controls yaw and barrel pitch) and loaded passenger (loaded inside the barrel, invisible).
  - Fires passengers or loaded TNT at high launch velocity. Prevents voluntary dismount until cooldown expires.

### G. Harvester Phantom
- **Status**: Implemented & Functional.
- **Components**: `HarvesterPhantomEntity`, `HarvesterPhantomSpawner`, `HarvesterPhantomEvents`.
- **Functionality**:
  - Custom spawner targeting players with high insomnia (>108,000 ticks) exposed to the sky.
  - Dedicated AI state machine: `IDLE_PATROL` → `CIRCLE` → `SWOOP` → `CARRY` → `COOLDOWN`.
  - Swoops, mounts the player, carries them toward an obstruction-aware altitude ceiling, and releases them to fall. Prevents passenger dismount during carry.

### H. Tanuki & Tanuki Village
- **Status**: Recovery baseline built; awaiting natural-generation testing.
- **Components**:
  - `TanukiEntity`, `TanukiModel`, `TanukiRenderer`, animations, spawn eggs.
  - Worldgen: `structure_set/tanuki_village.json`, `structure/tanuki_village.json`, `template_pool/tanuki_village/start_pool.json`, `template_pool/tanuki_village/houses.json`, `template_pool/tanuki_village/terminators.json`, `processor_list/tanuki_village.json`, `tags/worldgen/biome/has_structure/tanuki_village.json`.
  - NBT Structures: 3 layout pieces and 4 house pieces preserved; only `layout_line_3` and `house_1` active. House_1, house_2, and house_4 contain Tanuki entities; house_3 does not.
- **Functionality**:
  - Dual form: Animal form and Villager disguise.
  - Shape-shifting on damage with poof particles and sound; safe cooldown return.
  - Natural generation enabled through the preserved structure set, restricted to `minecraft:bamboo_jungle`.
  - Uses a terrain-matching start layout and rigid houses, radius 48, terrain adaptation `none`, and expansion hack `false`. Authored air is retained; no custom processor was added.

---

## 4. Systems Clarification (What Does NOT Exist)
- **Hearth**: Does not exist in the codebase.
- **Guild Master**: Does not exist under that name (implemented as `QuartermasterEntity` and `ContractDeskBlock`).
- **Encounter**: Mod-level encounter system does not exist.
- **Trophy**: Does not exist.
- **Settlement**: Standalone settlement system does not exist (Outposts and Tanuki Village jigsaw are the existing settlement-like structures).

---

## 5. Unfinished, Broken, or Incomplete Work
1. **TemplateVoidExcavator Efficiency**: `excavate()` iterates over every block in `BuiltInRegistries.BLOCK`. Functional but can be optimized to query the palette directly.
2. **In-Game Generation Test Required**: Natural generation files are compiled and packaged into the mod jar, pending human in-game confirmation using `/locate structure crossroaddimension:tanuki_village`.

---

## 6. Current Playable Breakpoint
- **Tanuki Village recovery baseline: manual natural-generation validation.**
- Build artifact: `build/libs/crossroaddimension-0.0.1.jar`.
- Follow TESTING.md in a fresh world/new chunks; verify multiple villages using `/locate structure crossroaddimension:tanuki_village`.
- Stop here. Do not activate other layouts/houses or add excavation unless a reproducible failure is investigated first.
- Earlier forest/taiga and beard_thin guidance is superseded by this recovery and the user's explicit bamboo-jungle-only requirements.

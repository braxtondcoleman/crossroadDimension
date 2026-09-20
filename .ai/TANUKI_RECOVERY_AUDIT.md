# Forensic Recovery Audit: Tanuki Village Worldgen & Excavation System

**Date**: 2026-09-20  
**Target Project**: Crossroad Dimension (Minecraft 26.1.2 / NeoForge 26.1.2.76)  
**Author**: Antigravity Technical Lead  
**Purpose**: Forensic recovery audit for Codex / successor agent to repair Tanuki Village generation and custom excavation.

---

## Known Original Intent

1. **Biome Restriction**:
   - Tanuki Villages are intended to generate **exclusively** in bamboo jungle / bamboo forest biomes (`minecraft:bamboo_jungle`).
   - They must **never** generate in oceans, generic forests, plains, taigas, or other overworld biomes.

2. **Custom Architectural Grounding & Below-Grade Interiors**:
   - Tanuki structures are **not** standard flat vanilla village huts. They feature diverse vertical topography:
     - `house_1` has an authored **sunken interior room / basement** at Local $Y=0$ with its jigsaw connector at Local $Y=1$.
     - `house_2` is an **elevated stilt house** with open undercroft at Local $Y=0..1$ and elevated living quarters at Local $Y=2$.
     - `house_3` has an open lower entrance and terraced farmland at Local $Y=2$.
     - `house_4` is a small surface shrine at Local $Y=0$.
   - Structures intentionally extend below the natural terrain grade.
   - When placed, solid template blocks must replace world terrain, and interior/open portions extending below grade must be excavated into air without leaving natural dirt/grass/stone inside.
   - Surrounding terrain outside the template bounding box must remain intact.
   - The solution must avoid expensive dimension/world scans and per-tick processing.

3. **Custom Terrain Excavation System**:
   - The user authored [TemplateVoidExcavator.java](file:///C:/Users/Braxton%20Coleman/Documents/Work/JavaMods/crossroadDimension/crossroadDimension/src/main/java/com/example/examplemod/worldgen/TemplateVoidExcavator.java) in commit `51da96b` to clear space bounded to structure templates before template placement.
   - The intent was for structures with below-grade elements or omitted/void regions to cleanly carve terrain into air.

---

## Last Known Good / Closest Historical State

- **Branch**: `backup/tanuki-village-working` (and `feature/tanuki-village` at commit `97209dd`).
- **Commit Hash**: `97209dd8dcfaf827e76b1ff8e7a51d5c22fe4927`
- **Commit Date**: Wed Jul 15 23:44:31 2026 -0600
- **Commit Message**: `WIP: working Tanuki village and Tanuki entity`
- **What Existed at `97209dd`**:
  - `structure/tanuki_village.json`: Configured with `"terrain_adaptation": "none"`, `"use_expansion_hack": false`, `"max_distance_from_center": 48`, `"size": 3`, `"start_height": {"absolute": 0}`, `"project_start_to_heightmap": "WORLD_SURFACE_WG"`.
  - `tags/worldgen/biome/has_structure/tanuki_village.json`: Contained generic placeholder `["#minecraft:is_overworld"]`.
  - `worldgen/structure_set/`: **Did not exist**. Natural world generation had not yet been wired via structure sets; structures were placed manually or via test commands.
  - `template_pool/tanuki_village/start_pool.json`: Contained **only** `layout_line_3`.
  - `template_pool/tanuki_village/houses.json`: Contained **only** `house_1` (with fallback to `terminators`).
  - `template_pool/tanuki_village/terminators.json`: Contained `empty_pool_element`.
  - `processor_list/tanuki_village.json`: Contained rule processor replacing `minecraft:yellow_wool` with `minecraft:air`.
  - Structure NBTs: 7 files present (`house_1`..`house_4`, `layout_corner_3`, `layout_line_3`, `layout_main_4`).

---

## Preexisting Uncommitted Work

Immediately prior to Antigravity beginning work (recorded in transcript step 8 & 10 from initial `git status` / `git diff`):
- Exactly **one** tracked file had an uncommitted modification:
  - `src/main/resources/data/crossroaddimension/worldgen/template_pool/tanuki_village/houses.json`:
    Line 6 had been changed from `crossroaddimension:tanuki_village/house_1` to `crossroaddimension:tanuki_village/house_2`:
    ```diff
    - "location": "crossroaddimension:tanuki_village/house_1",
    + "location": "crossroaddimension:tanuki_village/house_2",
    ```
- All other files were clean at commit `97209dd`.

---

## Changes Made By Antigravity

During attempts to enable natural world generation and fix ocean placement, Antigravity made the following changes:

1. **Created `worldgen/structure_set/tanuki_village.json`**:
   - Added a `random_spread` structure set (`spacing: 28`, `separation: 8`, `salt: 24861937`) to enable natural spawning.
2. **Modified `template_pool/tanuki_village/start_pool.json`**:
   - Added `layout_corner_3` and `layout_main_4` to the start pool alongside `layout_line_3`.
3. **Modified `template_pool/tanuki_village/houses.json`**:
   - Added `house_2`, `house_3`, and `house_4` to the pool alongside `house_1` (all weight 1).
4. **Modified `worldgen/structure/tanuki_village.json`**:
   - Changed `max_distance_from_center` from `48` to `80`.
   - Changed `terrain_adaptation` from `"none"` to `"beard_thin"` (later reverted to `"none"`).
   - Changed `use_expansion_hack` from `false` to `true` (later reverted to `false`).
5. **Modified `tags/worldgen/biome/has_structure/tanuki_village.json`**:
   - Replaced `#minecraft:is_overworld` with forest/taiga biomes, and finally restricted it to `["minecraft:bamboo_jungle"]`.
6. **Created Project Documentation**:
   - Created `AGENTS.md`, `.ai/VISION.md`, `.ai/STATE.md`, `.ai/DECISIONS.md`, `.ai/BACKLOG.md`, `.ai/TESTING.md`.

---

## File-by-File Before vs Current

### 1. `src/main/resources/data/crossroaddimension/worldgen/structure_set/tanuki_village.json`
- **Original (`97209dd`)**: Did not exist.
- **Current**:
  ```json
  {
    "placement": {
      "type": "minecraft:random_spread",
      "salt": 24861937,
      "separation": 8,
      "spacing": 28
    },
    "structures": [
      {
        "structure": "crossroaddimension:tanuki_village",
        "weight": 1
      }
    ]
  }
  ```
- **Author of Change**: Antigravity.
- **Symptom Relevance**:
  - Without a structure set, Minecraft will not naturally place the structure in newly generated chunks, nor will `/locate structure` find it.
  - Spacing 28 / separation 8 determines placement frequency.
- **Conflict Risk**: None. A structure set is required for natural world generation, though parameters can be tuned.

---

### 2. `src/main/resources/data/crossroaddimension/tags/worldgen/biome/has_structure/tanuki_village.json`
- **Original (`97209dd`)**:
  ```json
  {
    "values": [
      "#minecraft:is_overworld"
    ]
  }
  ```
- **Current**:
  ```json
  {
    "values": [
      "minecraft:bamboo_jungle"
    ]
  }
  ```
- **Author of Change**: Antigravity.
- **Symptom Relevance**:
  - Directly responsible for fixing the ocean generation bug (preventing ocean candidate chunks).
  - Matches the user's explicit design requirement: generate **only** in bamboo jungle.
- **Conflict Risk**: None. Restoring `#minecraft:is_overworld` will immediately cause villages to spawn floating in oceans again.

---

### 3. `src/main/resources/data/crossroaddimension/worldgen/structure/tanuki_village.json`
- **Original (`97209dd`)**:
  ```json
  {
      "type": "minecraft:jigsaw",
      "biomes": "#crossroaddimension:has_structure/tanuki_village",
      "max_distance_from_center": 48,
      "size": 3,
      "spawn_overrides": {},
      "start_height": {
          "absolute": 0
      },
      "start_pool": "crossroaddimension:tanuki_village/start_pool",
      "step": "surface_structures",
      "terrain_adaptation": "none",
      "use_expansion_hack": false,
      "project_start_to_heightmap": "WORLD_SURFACE_WG"
  }
  ```
- **Current**:
  ```json
  {
    "type": "minecraft:jigsaw",
    "biomes": "#crossroaddimension:has_structure/tanuki_village",
    "max_distance_from_center": 80,
    "project_start_to_heightmap": "WORLD_SURFACE_WG",
    "size": 3,
    "spawn_overrides": {},
    "start_height": {
      "absolute": 0
    },
    "start_pool": "crossroaddimension:tanuki_village/start_pool",
    "step": "surface_structures",
    "terrain_adaptation": "none",
    "use_expansion_hack": false
  }
  ```
- **Author of Change**: Antigravity modified `max_distance_from_center` (48 $\rightarrow$ 80), tested `beard_thin` and `use_expansion_hack: true`, then reverted those two settings to `"none"` and `false`.
- **Symptom Relevance**:
  - `terrain_adaptation: "beard_thin"` was the direct cause of terrain being injected into the lower rooms during noise generation.
  - `max_distance_from_center: 80` expands the radius where jigsaw pieces can connect from chunk center (was 48).
- **Conflict Risk**: `max_distance_from_center` can safely be 48 or 80. `terrain_adaptation` must remain `"none"` or custom.

---

### 4. `src/main/resources/data/crossroaddimension/worldgen/template_pool/tanuki_village/start_pool.json`
- **Original (`97209dd`)**:
  ```json
  {
    "elements": [
      {
        "element_type": "minecraft:single_pool_element",
        "location": "crossroaddimension:tanuki_village/layout_line_3",
        "processors": "minecraft:empty",
        "projection": "rigid"
      }
    ],
    "fallback": "minecraft:empty"
  }
  ```
- **Current**: Contains `layout_line_3`, `layout_corner_3`, and `layout_main_4` (each weight 1).
- **Author of Change**: Antigravity.
- **Symptom Relevance**:
  - **CRITICAL**: `layout_corner_3.nbt` is a massive **25×27 solid rectangular slab** of 666 grass blocks and 671 air blocks, with an embedded structure block in save mode.
  - When `layout_corner_3` is selected as the start piece on a hillside, it projects rigidly into the hill, slicing a massive flat 25×27 horizontal grass shelf into the terrain.
  - If houses fail to connect to its jigsaws (due to terrain collisions or layout geometry), only the bare 25×27 shelf generates—explaining the **giant horizontal terrain shelf** and **missing village at `/locate` coordinates**!
- **Conflict Risk**: **HIGH REVERT PRIORITY**. Revert `start_pool.json` to contain **only** `layout_line_3` until corner and main layouts are completed and tested.

---

### 5. `src/main/resources/data/crossroaddimension/worldgen/template_pool/tanuki_village/houses.json`
- **Original (`97209dd`)**:
  Contained only `house_1` (preexisting uncommitted edit had changed `house_1` to `house_2`).
- **Current**:
  Contained `house_1`, `house_2`, `house_3`, and `house_4` (each weight 1).
- **Author of Change**: Antigravity registered all 4 houses.
- **Symptom Relevance**:
  - `house_3` has no Tanuki entity.
  - `house_1` has a sunken room at Local $Y=0$.
  - `house_2` has stilt undercroft at Local $Y=0..1$.
- **Conflict Risk**: Low, but testing should isolate individual houses.

---

### 6. `src/main/resources/data/crossroaddimension/worldgen/processor_list/tanuki_village.json`
- **Original (`97209dd`)**:
  ```json
  {
    "processors": [
      {
        "processor_type": "minecraft:rule",
        "rules": [
          {
            "input_predicate": {
              "block": "minecraft:yellow_wool",
              "predicate_type": "minecraft:block_match"
            },
            "location_predicate": {
              "predicate_type": "minecraft:always_true"
            },
            "output_state": {
              "Name": "minecraft:air"
            }
          }
        ]
      }
    ]
  }
  ```
- **Current**: Identical. Untouched by Antigravity.
- **Symptom Relevance**: Yellow wool acts as the Tanuki mob spawn position and is replaced with air upon placement.

---

### 7. `src/main/java/com/example/examplemod/worldgen/TemplateVoidExcavator.java`
- **Original (`51da96b`)**: Untouched.
- **Current**: Identical.
- **Author of Change**: None. Antigravity did not modify this file.

---

## TemplateVoidExcavator Original Design

### Source Code Inspection
```java
public final class TemplateVoidExcavator {
    private TemplateVoidExcavator() {}

    public static void excavate(ServerLevel level, StructureTemplate template, BlockPos origin, StructurePlaceSettings settings) {
        Set<BlockPos> represented = new HashSet<>();
        Set<BlockPos> excavation = new HashSet<>();

        for (Block block : BuiltInRegistries.BLOCK) {
            for (StructureTemplate.StructureBlockInfo info : template.filterBlocks(origin, settings, block)) {
                BlockPos pos = info.pos().immutable();
                represented.add(pos);
                if (block == Blocks.STRUCTURE_VOID) excavation.add(pos);
            }
        }

        // Structure Void cells are normally omitted from the serialized palette entirely.
        BoundingBox bounds = template.getBoundingBox(settings, origin);
        for (BlockPos pos : BlockPos.betweenClosed(
                new BlockPos(bounds.minX(), bounds.minY(), bounds.minZ()),
                new BlockPos(bounds.maxX(), bounds.maxY(), bounds.maxZ()))) {
            if (!represented.contains(pos)) excavation.add(pos.immutable());
        }

        excavation.forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2));
    }
}
```

### Forensic Findings on `TemplateVoidExcavator`
1. **What blocks/markers caused excavation?**:
   - Explicit `minecraft:structure_void` blocks.
   - Omitted/unrepresented cells inside the template bounding box (cells omitted when structures are saved without air, as in `quartermaster_outpost.nbt` which has 94 omitted cells).
   - It **does not** treat explicit `minecraft:air` as an excavation trigger.
2. **How tightly was excavation bounded?**:
   - Strictly within `template.getBoundingBox(settings, origin)`.
3. **Where and when was it invoked?**:
   - Invoked **only** in [GuildOutpostGenerator.java:96](file:///C:/Users/Braxton%20Coleman/Documents/Work/JavaMods/crossroadDimension/crossroadDimension/src/main/java/com/example/examplemod/guild/GuildOutpostGenerator.java#L96) during chunk loading of vanilla villages.
   - Requires a live `ServerLevel` reference.
4. **Was it ever connected to natural Jigsaw generation?**:
   - **NO**. Jigsaw generation runs during chunk status `FEATURES` inside `WorldGenLevel` / `WorldGenRegion`, not `ServerLevel`. There is no caller or hook from the Jigsaw system to `TemplateVoidExcavator`.
5. **Palette discrepancy with Tanuki Village NBTs**:
   - Inspection of `house_1`..`house_4` and all `layout_*` NBTs revealed **0 omitted cells and 0 `structure_void` blocks**. All Tanuki templates have 100% defined palettes with interior space authored as **explicit `minecraft:air`**.
   - If `TemplateVoidExcavator.excavate()` were called on `house_1.nbt` as currently written, its `excavation` set would be empty because all positions are already in `represented`.

---

## Current Failure Causes

### Failure 1: Giant Horizontal Terrain Shelves & Missing Houses at `/locate` Coordinates
- **Cause**: In `start_pool.json`, Antigravity added `layout_corner_3.nbt` and `layout_main_4.nbt`.
- `layout_corner_3` is a 25×27 solid horizontal rectangle (666 grass blocks, 671 air blocks).
- Because `"projection": "rigid"`, when this start piece is chosen, it slices horizontally into the hillside.
- When houses fail to connect (due to collision with terrain or bounding boxes), the generator leaves only the bare 25×27 flat grass slab in the hill with no houses.
- The player teleports to `/locate` coordinates and sees a bizarre, giant flat terrain shelf with nothing on it.

### Failure 2: Below-Grade Interiors Retaining Dirt/Grass
- **Primary Cause**: `terrain_adaptation: "beard_thin"` was previously added to `tanuki_village.json`.
  - In Minecraft, `Beardifier` computes `groundY = box.minY() + groundLevelDelta`. For `SinglePoolElement`, `groundLevelDelta` is hardcoded to 1.
  - For `house_1`, `box.minY() = H - 1`, so `groundY = H`.
  - `Beardifier` added positive terrain noise density to all blocks where $Y < H$, actively filling the $H - 1$ basement room with dirt/stone before template placement.
- **Secondary Factor**: In steep slopes, natural terrain above the template bounding box can spill over.

---

## Changes That Should Probably Be Reverted

1. **`template_pool/tanuki_village/start_pool.json`**:
   - **Revert to containing ONLY `layout_line_3`** (matching commit `97209dd`).
   - Remove `layout_corner_3` and `layout_main_4`. This will immediately eliminate the 25×27 solid grass shelf.
2. **`template_pool/tanuki_village/houses.json`**:
   - Restrict to testing `house_1` (or `house_2`) in isolation rather than all 4 houses simultaneously.
3. **`worldgen/structure/tanuki_village.json`**:
   - Ensure `"terrain_adaptation": "none"` and `"use_expansion_hack": false` are strictly preserved (already set in the latest turn).
   - Revert `max_distance_from_center` to `48` if matching `97209dd`.

---

## Changes That Should Probably Be Preserved

1. **`tags/worldgen/biome/has_structure/tanuki_village.json`**:
   - **Preserve** `"values": ["minecraft:bamboo_jungle"]`.
   - Reverting this to `#minecraft:is_overworld` will immediately cause Tanuki Villages to spawn in oceans again.
2. **`worldgen/structure_set/tanuki_village.json`**:
   - **Preserve** (or adjust spacing/separation as desired).
   - Without a structure set, natural world generation cannot occur.

---

## Minimal Recovery Strategy for Codex

Codex should follow this exact sequence without rewriting systems:

1. **Clean Start Pool**:
   - Edit [start_pool.json](file:///C:/Users/Braxton%20Coleman/Documents/Work/JavaMods/crossroadDimension/crossroadDimension/src/main/resources/data/crossroaddimension/worldgen/template_pool/tanuki_village/start_pool.json) to contain **only** `crossroaddimension:tanuki_village/layout_line_3` with `projection: rigid` and `processors: minecraft:empty`.
   - This eliminates the giant 25×27 horizontal terrain shelf caused by `layout_corner_3`.

2. **Verify Structure Settings**:
   - In [tanuki_village.json (structure)](file:///C:/Users/Braxton%20Coleman/Documents/Work/JavaMods/crossroadDimension/crossroadDimension/src/main/resources/data/crossroaddimension/worldgen/structure/tanuki_village.json), verify:
     - `"terrain_adaptation": "none"`
     - `"use_expansion_hack": false`
     - `"biomes": "#crossroaddimension:has_structure/tanuki_village"`
     - `"project_start_to_heightmap": "WORLD_SURFACE_WG"`

3. **Verify Biome Tag**:
   - In [tanuki_village.json (biome tag)](file:///C:/Users/Braxton%20Coleman/Documents/Work/JavaMods/crossroadDimension/crossroadDimension/src/main/resources/data/crossroaddimension/tags/worldgen/biome/has_structure/tanuki_village.json), verify:
     - `"values": ["minecraft:bamboo_jungle"]`

4. **Isolate House Pool for Testing**:
   - In [houses.json](file:///C:/Users/Braxton%20Coleman/Documents/Work/JavaMods/crossroadDimension/crossroadDimension/src/main/resources/data/crossroaddimension/worldgen/template_pool/tanuki_village/houses.json), test with `house_1` first.
   - Verify that `layout_line_3` generates and connects `house_1` along the bamboo path.
   - Confirm that with `terrain_adaptation: "none"`, the basement floor of `house_1` at $H - 1$ is clear of `Beardifier` dirt injection.

5. **If Below-Grade Excavation Beyond Template Air Is Needed**:
   - Do **not** use vanilla `beard_thin`.
   - If terrain clearing is required for slope intrusion, implement a custom `StructureProcessor` registered via `StructureProcessorType` and placed in `processor_list/tanuki_village.json`. Because processors run during `SinglePoolElement.place()` with access to `ServerLevelAccessor`, a processor can cleanly clear terrain within the piece's bounding box without modifying vanilla generation code.

---

## Exact Files Codex Should Inspect

1. `src/main/resources/data/crossroaddimension/worldgen/template_pool/tanuki_village/start_pool.json`
2. `src/main/resources/data/crossroaddimension/worldgen/structure/tanuki_village.json`
3. `src/main/resources/data/crossroaddimension/tags/worldgen/biome/has_structure/tanuki_village.json`
4. `src/main/resources/data/crossroaddimension/worldgen/template_pool/tanuki_village/houses.json`
5. `src/main/resources/data/crossroaddimension/worldgen/structure_set/tanuki_village.json`
6. `src/main/java/com/example/examplemod/worldgen/TemplateVoidExcavator.java`

---

## Git References / Commits / Branches Used

- **Working Branch**: `feature/tanuki-village`
- **Backup Reference Branch**: `backup/tanuki-village-working`
- **Baseline Commit**: `97209dd8dcfaf827e76b1ff8e7a51d5c22fe4927` (`WIP: working Tanuki village and Tanuki entity`)
- **TemplateVoidExcavator Baseline Commit**: `51da96b7ee7ddc118cc51f73e52440ca177fb537` (`comeplete quartermaster npc and contract desk GUI`)
- **Audit File**: `.ai/TANUKI_RECOVERY_AUDIT.md`

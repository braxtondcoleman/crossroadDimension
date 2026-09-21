# Project State: Crossroad Dimension

## Current milestone: partner home capabilities / Tanuki Trader II (2026-09-21)
- User verified the resident home-assignment/move-in baseline. Added optional partner state to the existing home ledger: Partner Tier (default 1), earned Trader I/II, pending work, and bounded facility snapshot. Old home/roster IDs, entity identity and claims are preserved.
- Central prototype requirements in PartnerService: moved in, Partner Tier 2, 20 usable floor spaces, intact assigned bed, chest/barrel and crafting table. Hearth shows facilities, service, availability and unmet requirements; U/Enter starts an available upgrade and R refreshes. Saved vanilla timer performs a short 60-tick working period and existing MagicalPoof on completion; load events resume pending work without spawning residents or forcing chunks.
- Only saved claimed room columns are inspected on assignment, Hearth/actions, relevant load events, or coalesced exact block changes. New claims include recognized interior furniture cells; existing claims are not enlarged. For an old claim, put facilities on floor positions previously claimed as room interior. No player blocks are modified.
- Operator command: `/crossroads settlement tier <1..100> <full resident id>` (resident ID completion). Future quests can advance the same tier; no quests/economy framework added.
- Owner non-sneak/main-hand interaction: hold 16 bamboo for 4 sticks (Trader I); earned, active Trader II also exchanges 3 string for 6 scaffolding. Empty hand explains offers; other items retain normal interaction. Missing II requirements disable its extra trade without erasing earned progress; restoration reactivates it. Each trade rechecks the claimed room server-side.
- One Gradle build including compileJava PASSED. Focused actual-code checks PASSED legacy codec defaults, tier/facility/space/move-in gates, working/earned persistence, suspension/restoration, home identity and owner isolation. In-game interaction, timer/poof, facility changes and relog still require manual testing. STOP here.


## Current milestone: resident home assignment + move-in (2026-09-21)
- New design supersedes immediate recruitment-to-crystal relocation. The user verified the previous recruitment/relocation/admin baseline; new recruits now poof away and persist as NEEDS_HOME with their complete serialized entity state/UUID in independent `crossroaddimension:resident_homes` SavedData. No hidden live resident, staging dimension, forced chunks, or immediate realm arrival.
- Hearth Settlement now contains individual selectable resident nodes. Needs a Home details expose Assign Home (button, U, or Enter again). The authenticated server issues an owner/resident-bound, nonstacking Residency Token. Its bed click is intercepted before vanilla bed behavior. Successful assignment consumes it; invalid use retains it and reports/stores the reason. Repeated requests reuse a matching inventory token.
- One bounded room validation in the owner's Crossroad: canonical intact bed; irregular floor flood-fill; any wall/roof material; doors form boundaries; carpets/thin floor decor are supported. Central RoomValidator constants: minimum 16 usable floor positions excluding beds/furniture, at least 2 blocks headroom (3 recommended), ceiling within 5, radius 10 from bed, max 64 floor positions and 256 interior cells. All touched chunks must already be loaded; floor must be sturdy/safe. Open sky/outdoor escape, void/fluid/fire, insufficient space/headroom, unloaded/boundary space and private-claim overlap reject. No building changes.
- Claim persists dimension, canonical bed, bounded footprint, usable area, validity-at-assignment, status and last feedback. MOVING_IN uses vanilla persisted timer callbacks (60 ticks / about 3 seconds), with chunk-load/unload events to resume/cancel the delay. No custom tick listener, settlement simulation, or repeated room flood-fill. Arrival rechecks only the bed and bounded safe landing cells.
- Move-in recreates the saved Tanuki beside the bed, retaining UUID/form/owner link and resetting movement/fall/navigation; shared MagicalPoof handles recruitment departure and arrival. Status then becomes MOVED_IN. UUID lookups, status guards, scoped arrival allowance and suppression of old waiting source copies prevent normal duplicate arrivals. Ordinary save/reload is supported; no cross-file hard-crash transaction guarantee is claimed.
- Invalid/obstructed arrival returns to NEEDS_HOME with an invalid claim/reason and permits reassignment. Home validity is not continuously monitored after move-in. Admin resident removal releases the claim/pending serialized resident; old tokens/timers then become harmless. Existing live residents and three-field admin roster records remain REGISTERED and are not silently reserialized or respawned.
- Hearth network version 5 adds only resident home presentation/action payloads; entity NBT stays server-side. Matching client/server builds required. Guild, realm travel, Development rules, encounter terrain/cleanup, natural worldgen and Tanuki AI remain unchanged. No jobs, furniture, happiness, relationships, or wandering restrictions.
- Final Gradle build/compileJava PASSED. New item JSON validated. Focused actual-code checks PASSED waiting entity payload/identity, home/status/claim codec persistence, chunk-index rebuild, owner isolation, release of claims/UUID index, and legacy roster compatibility. Bed interaction precedence and carpet handling received corrections before final verification.
- STOP for manual full-loop, room validation, safe arrival, duplicate, unload/relog and protected-system testing. Codec/build checks do not establish gameplay behavior.

## Current milestone: direct recruited Tanuki relocation (2026-09-20)
- Recruitment/transfer/capacity/persistence baseline was manually verified before this change. New successful recruitments now relocate the existing Tanuki through vanilla Entity.teleport/TeleportTransition, the same underlying path used by crystal companion travel.
- Uses RealmCrystalSavedData's existing owner realmAnchor, verifies its dimension against PocketRealmManager's owner record, and ensures that realm exists through the existing API. No second destination registry, crystal/platform edits, or travel/animation changes.
- Landing search is bounded to three blocks horizontally and +/-2 vertically from the anchor; one-time ordinary loads cover at most four chunks (9x9 area). Requires sturdy dry support, two blocks of clear headroom, collision/entity clearance, valid height/world border, and avoids hazardous support/containers. No persistent tickets, polling, following, or world scans.
- Capacity is reserved first; destination-preparation failure rolls back the new resident without transferring encounter ownership. A refused teleport restores ownership and removes the new record. Missing crystal/unsafe arrival produces retry feedback rather than spawning into the void or creating a duplicate.
- Vanilla teleport copies UUID, persistent Settlement-owner tag, appearance/transformation and other saved entity state. Resident ID remains `tanuki:<UUID>`. Movement/fall distance/navigation are reset for landing; existing AI then continues normally. Existing poof sound/particles play at departure/arrival.
- Direct relocation is implemented; deferred relocation is unnecessary. Previously recruited residents are not retroactively moved by this new-success interaction. No encounter cleanup, Guild, Hearth, Realm Travel, crystal, natural worldgen, jobs, or wandering restrictions changed.
- One Gradle build PASSED including compileJava. STOP for manual source disappearance, safe physical arrival, stable resident identity, cleanup survival, unload/reentry/relog persistence, blocked-landing rollback, and duplicate checks. Compilation does not verify gameplay or disk persistence.

## Previous milestone: encounter Tanuki recruitment into Settlement (2026-09-20)
- User verified the temporary hamlet, processor output, terrain restoration, ownership transfer baseline, and Settlement persistence/capacity before this change.
- Sneak + main-hand right-click on a Tanuki triggers one server-authoritative recruitment attempt. Only living Tanuki owned by the player's ACTIVE Tanuki encounter qualify. Checks existing Crossroad ownership through the read-only realm lookup, Settlement Foundation, duplicate ID, and available capacity. Non-encounter Tanuki, another player's encounter, locked/full Settlement, missing realm, and already-recruited Tanuki receive explicit feedback.
- Uses existing Settlement registration with stable resident ID `tanuki:<entity UUID>`, name Tanuki, and role label Tanuki resident. Capacity is reserved before the synchronous ownership transfer; transfer failure rolls back the new record. Success stores the Settlement owner on the persistent live entity and retains normal persistence/AI/transformation behavior.
- Transferred UUIDs are absent from encounter cleanup/recovery; other encounter Tanuki remain owned. Reopen Hearth to refresh the existing Settlement display. No Hearth, Guild, realm travel, crystal, natural worldgen, template, placement, or cleanup code changes.
- Physical relocation is NOT implemented: existing realm arrival APIs can load/create dimensions and spawn platforms. Recruits remain in their current world with existing AI; no following, protection from ordinary damage, jobs, or travel behavior. Relocation is the immediate next breakpoint, not work to begin now.
- Gradle build/compileJava PASSED after correcting one player-message API compile error. Gameplay recruitment, cleanup survival, capacity, and relog/world-reload persistence remain pending manual testing. STOP here.

## Tanuki encounter processor-list fix (2026-09-20)
- Encounter hut cells now pass through vanilla StructureTemplate.processBlockInfos using the registered crossroaddimension:tanuki_village processor list at each selected hut origin. Raw palette/NBT feeds processors; their output feeds the existing reversible placement snapshot. Yellow-wool markers therefore use the existing JSON air-conversion rule, without duplicating it in Java.
- Terrain search/foundations, lifecycle/cleanup, natural worldgen, processor JSON, and NBT assets are unchanged. Existing container/marker suppression remains after processing.
- One Gradle build PASSED including compileJava. STOP for manual normal placement, marker-to-air conversion, and COMPLETE/FAIL terrain-restoration testing; no in-game verification claimed.

## Current milestone: Tanuki encounter terrain adaptation (2026-09-20)
- Placement-only follow-up to the logically working hamlet. Each rigid house_4 now chooses its own median surface height from all 49 footprint columns; no shared player-height constraint or flat-pad requirement.
- Bounded search: eight candidate directions at radii 10/20/30/40 (32 candidates; footprints within 45 blocks), loaded chunks plus a one-block margin only. Cached MOTION_BLOCKING_NO_LEAVES height followed by at most 48 foliage-descending reads per column. Stops after two suitable sites. No polling, chunk forcing, or world-scale search.
- Suitability: maximum six-block surface spread, four-block fill, three-block cut. Accepts the existing soft foliage predicate and an explicit dirt/grass/podzol/rooted-dirt/mud/clay/raw-stone allowlist. Rejects fluids including exposed neighboring fluid boundaries, trunks, crafted blocks, containers/block entities, unbreakable blocks, occupied volumes, and already-owned cells.
- Fills lower columns with temporary coarse dirt and snapshots the top support layer, preventing permanent shaded-grass loss. Clears only the existing 7x4x7 hut/interior cells where permitted earth/foliage intrudes. Every changed cell uses the existing original BlockState/ownership ledger; COMPLETE/FAIL/recovery restore it unless replaced by a player or another external block-type change. No NBT, natural worldgen, entity behavior, gameplay, or encounter lifecycle changes.
- Vanilla BlockStates do not reveal whether ordinary dirt/raw stone was player-placed; those allowed materials can be temporarily adapted and restored. Crafted structures and block entities are not eligible.
- One Gradle build PASSED, including compileJava. STOP for manual normal-jungle placement, independent slope elevations, support/interior usability, restoration, and player-replacement checks. Reliability and visual fit are not verified by compilation.

## Previous milestone: debug Tanuki bamboo hamlet (2026-09-20)
- User verified the generic lifecycle, reversible foliage placement, replacement safety, and transfer baseline before this breakpoint.
- `/crossroads encounter tanuki` requires the triggering player in minecraft:bamboo_jungle. It places two copies of the existing small house_4 (7x4x7) and two persistent villager-form Tanuki. Existing complete/fail commands operate on either the marker or hamlet; one debug encounter per owner prevents ambiguity.
- house_4 is reused without editing NBT or activating it in natural worldgen. Template containers/jigsaws are treated as air, and embedded entities are skipped in favor of two explicitly registered Tanuki. No usable chest, loot, recruitment, rewards, or Settlement integration.
- Placement checks eight fixed nearby offsets at height offsets 0/-1/+1/-2/+2 (within 17 horizontal blocks). Each hut needs a supported 7x7 footprint, clear/soft-foliage 7x4x7 volume, no intersecting entities, and loaded chunks including a one-block margin. No excavation of solid terrain, supports, world scans, chunk forcing, or new tick loop. If two sites do not fit, it refuses before any changes; try a level clearing.
- Ordinary prefab blocks/cleared foliage use persisted original BlockStates and exact-position ownership. A LevelChunk block-change mixin relinquishes ownership on external block-type replacement, preserving even break-and-rebuild with the same material. State-only changes retain ownership. Encounter writes suppress neighbor shape/physics updates; cleanup restores originals only while the expected block still occupies an owned cell. Existing marker tokens and old saved records remain compatible.
- Entity death/discard releases exact UUID claims; unload/dimension change retains them. Loaded owned Tanuki are discarded on complete/fail; unloaded owned entities and blocks clean up on load. World restart retains the existing safe-recovery-to-cleanup policy. No recruitment transfer is exercised by gameplay.
- One Gradle build PASSED, including compileJava. Source/assets were inspected; in-game hut placement, mixin behavior, spawning, cleanup/restoration, and reload remain unverified. Natural Tanuki worldgen, original NBTs, Tanuki AI, Guild, Hearth, Settlement, and realm/crystal code were not changed.
- STOP for manual tests below. No further encounter feature is authorized.

## Current milestone: reversible encounter foliage placement (2026-09-20)
- User verified the encounter lifecycle in-game. This follow-up changes only encounter marker placement/restoration.
- Inspected GuildOutpostGenerator and TemplateVoidExcavator: they use template placement/authored excavation, with no reusable soft-only predicate. Neither was changed. Encounter placement uses vanilla canBeReplaced plus LEAVES and bamboo/bamboo-sapling checks; fluids, existing block entities, and ordinary solid terrain/building blocks are rejected.
- OwnedBlock now persists the original BlockState before replacement. Cleanup restores that exact state only while the expected marker and encounter token still match. Newer replacements are untouched. Legacy air-only records default original_state to air. Existing suppressed neighbor updates remain in place.
- One Gradle invocation: compileJava and build tasks PASSED. The supplemental standalone block-state harness FAILED to initialize because SharedConstants requires a current FML loader; its new foliage/codec assertions did not execute. Do not treat those checks or runtime restoration as verified.
- STOP for manual tall-grass/leaves/bamboo/snow replacement, complete/fail restoration, save/reload recovery, and player-replacement protection. No Guild behavior changes or Tanuki implementation.

## Previous milestone: lightweight encounter lifecycle (2026-09-20)
- User verified the Settlement MVP before this breakpoint. Settlement, Hearth, Guild, realm/crystal behavior, Tanuki, and resources are unchanged.
- Added server-thread EncounterManager and immutable EncounterInstance: id/type, owner UUID, dimension/center, DORMANT -> ACTIVE -> COMPLETED or FAILED -> CLEANUP, explicit block/entity ownership. No simulation, scans, forced chunks, tick listener, random spawning, rewards, recruitment, or encounter UI.
- Operator commands: `/crossroads encounter start`, `complete`, `fail`. Each player may have one debug encounter at a time. Start requires air two blocks ahead and places one inert vanilla structure block; no entity is spawned. Complete/fail immediately clean loaded owned content. Commands report pending unloaded cleanup.
- Server-global SavedData `crossroaddimension:encounters` retains pending references. Reload converts unfinished encounters to cleanup; loaded references are handled at server start, others on indexed chunk/entity load events. Relog on a running server does not end the encounter. Finished empty ledgers are removed. Recovery targets normal save/reload, not a transaction guarantee across abrupt process/disk failure.
- Temporary-block API currently supports air-only block-entity markers. Removal checks exact position, block type, and persisted encounter token, preserving replacements even of the same block type. Marker changes suppress neighbor physics/shape queries. Arbitrary prefab blocks require an explicit replacement-safe ownership policy in a later breakpoint.
- Explicit entity UUID registration and transferEntity are available for future integration; transfer removes the cleanup claim even while unloaded, before any destination registration/move. No current entity/recruitment integration. Missing entity UUIDs remain pending until they load or are explicitly released; no searches/timeouts guess that an unloaded entity is dead.
- Final Gradle build PASSED, including compileJava. Corrected initial Minecraft API naming errors and revalidated a neighbor-update safety correction. Focused actual-code checks PASSED lifecycle legality, completion/failure, immutable ownership transfer, codec roundtrip/recovery, dirty marking, dimension/chunk/UUID indexes, and ledger retirement.
- STOP for manual marker cleanup, replacement safety, unloaded cleanup, reload recovery, operator permissions, and regression testing. No Tanuki encounter implemented. Automated codec checks do not verify in-game chunk ordering or disk behavior.


## Current milestone: minimal Settlement roster (2026-09-20)
- User verified Settlement Foundation server authority, relog/world-reload persistence, and Guild/Realm Travel regressions before this change.
- Settlement is a major overview branch above Hearth. It is locked until Foundation; the existing server-confirmed unlock immediately enables entry. Its Residents node shows count/capacity, stable IDs, names, optional role/service text, and a useful empty state. Reopen Hearth to refresh after debug changes.
- SettlementSavedData is independent server-global SavedData under crossroaddimension:settlements. Entries use the Crossroad owner's UUID (the same identity as PocketRealmData.owner), with persisted capacity and an immutable resident list. DEFAULT_RESIDENT_CAPACITY = 4. Empty unlocked settlements initialize lazily on snapshot/registration; existing Foundation saves require no migration.
- Explicit server-thread SettlementSavedData.register(owner, resident) checks Foundation, duplicate ID, and capacity; remove(owner, id) checks Foundation. Future recruitment can call these APIs without finding entities or loading a realm. No scans, forced chunks, tick loop, NPCs, buildings, jobs, production, or simulation.
- Operator commands apply to the executing player's settlement: `/crossroads settlement add <id> <name> [role/service text]`, `remove <id>`, and `list`. Debug IDs are internally prefixed debug:; remove only addresses those test records. Example: `/crossroads settlement add mira Mira Test trading service`.
- Hearth snapshot now includes capacity and resident records (Hearth network v4, matching client/server builds required). Guild, realm travel, crystals/animations, Development unlock semantics, and all source resources remain unchanged.
- One Gradle build PASSED (including compileJava). Actual roster codec checks passed empty/default state, add/remove, duplicates, full capacity, owner isolation, dirty marking, metadata persistence, removal reload, and reuse of a freed slot. Navigator checks passed Foundation gating/live unlock, roster access, branch isolation, and shuffled node orders.
- Stop for manual UI, command-permission, Hearth reopen, realm travel, relog/world-reload, removal, and other-branch regressions. Codec checks do not establish in-game disk persistence.


## Current milestone: Development / Settlement Foundation (2026-09-20)
- Added Development as a third real overview branch, using the existing hierarchy, spatial navigation, detail panel, and camera behavior. Its only progression node is Settlement Foundation: "The Crossroad is developed enough to support permanent residents and services."
- Foundation has exactly AVAILABLE/UNLOCKED states. Open its details, then press U or click Unlock free [U]. No cost, XP, points, currency, prerequisites, respec, NPC spawning, structures, or service behavior.
- New HearthSavedData follows the existing server-global SavedData pattern, keyed by player UUID, with only a settlement_foundation set under crossroaddimension:hearth_progression. It is independent of Guild and realm saves and marks dirty only on the first unlock.
- The empty client request supplies no target UUID or state. The server unlocks only the sending player's flag, idempotently, and replies with authoritative state. UI does not unlock optimistically. Opening Hearth always reads persisted server state. No tick polling; debug entry also supports the free prototype unlock.
- Hearth network version is now 3; use matching client/server builds. Existing realm travel payloads, screen, handlers, crystal code/animations, Guild progression, and resources remain unchanged.
- One Gradle build invocation PASSED (including compileJava). A temporary harness using the actual SavedData codec passed default state, player isolation, dirty marking, repeated unlock, and encode/decode reload checks. Actual navigator checks passed Development traversal, branch isolation, Back behavior, and shuffled node orders. No source resources changed.
- Manual tests pending: detail panel and unlock input, reopen, realm leave/reentry, relog/full world reload, Guild/Realm Travel regressions. Codec verification does not establish in-game disk persistence. Stop here.


## Design constraint: independent external Guild (2026-09-20)
- The Guild remains independent of the player's Crossroad realm and Hearth. Guild systems own contracts, reputation, ranks, promotions, techniques, and enchantment progression.
- Hearth displays the player's Guild relationship/status; it does not own or replace progression. No second Hearth activation gate for Guild techniques unless intentionally revisited (DECISIONS.md, decision 14).
- Documentation-only clarification; implementation and the current playable breakpoint are unchanged. Future service-access concepts remain in BACKLOG.md.


## Current milestone: crystal -> Hearth -> Realm Travel (2026-09-20)
- User verified and committed the Hearth tree, hierarchy, and camera baseline before this change.
- RealmCrystalManager.openMenu now opens Hearth only when the interacting player owns the linked crystal and is using its realm-side anchor. Outside anchors and guest interactions retain the existing direct travel menu. Crystal block/block entity and animation code are untouched.
- Hearth overview adds Realm Travel to the left of the central Hearth; Guild and its entire subtree retain their positions and behavior. Shared mouse/keyboard activation hands off to the existing CrossroadsCrystalScreen.
- OpenHearthPayload carries an optional existing OpenCrystalMenuPayload using that payload's codec. No duplicated destinations, ownership rules, realm save data, or teleport logic. Hearth payload registration is version 2; client/server need matching builds. Existing travel payloads/handlers are unchanged.
- Travel screen Back/Escape/Backspace returns to its originating Hearth; the direct legacy travel screen still closes normally. Travel actions close all UI and use the unchanged server-authoritative action validation/slam/teleport flow. Initial button focus and W/S support allow keyboard-only use alongside arrows/Tab and Enter/Space.
- `/crossroads hearth` remains the developer entry point. It intentionally has no crystal context: Guild works and Realm Travel shows an instruction to use the owner's inner crystal instead of inventing a remote travel target.
- compileJava and build PASSED; isolated actual-navigator checks passed across 20 shuffled node orders, including travel branch visibility/navigation and unavailable-context details. Diff checks confirm existing travel logic after openMenu, Guild systems, commands, realm services/saves, crystal animation implementation, and all resources unchanged.
- In-game crystal routing, return navigation, actual travel, guest/owner behavior, and animations remain pending manual verification. Stop here; no polish, gamepad API, purchasing, or other branches.


## Camera-follow adjustment (2026-09-20)
- User verified hierarchical Hearth navigation in-game; this is the known-good navigation baseline.
- Changed only HearthScreen camera-follow behavior: branch entry/exit retains smooth framing; same-branch focus preserves zoom and pans only enough to keep the full focused card inside a padded viewport. Oversized cards center without forcing zoom out. Detail activation/closing no longer reframes the camera.
- Mouse wheel, +/- zoom, and Fit Tree remain explicit camera controls. No hierarchy, node layout, snapshot, or gameplay changes.
- compileJava and build PASSED. Stop for manual camera-feel testing per TESTING.md.


## Current milestone: hierarchical Hearth navigation (2026-09-20)
- Previous Hearth tree is the user-verified baseline: rendering, Guild data, mouse pan/zoom, Fit Tree, selection/tooltips, and unchanged Guild gameplay confirmed in-game.
- Added client-only HearthNavigation state (Overview/Guild plus node details). Overview shows only Hearth and the real Guild branch. Entering Guild eases the same graph camera into the branch; no replacement screen or fake branches.
- Shared actions support spatial focus, activation, Back, Overview, zoom, fit, and detail scrolling. Vertical movement prefers progression connections; horizontal movement favors same-row siblings. Focus is highlighted and kept visible by viewport-edge panning. Locked nodes remain inspectable.
- Keyboard: arrows/WASD move; Enter/Space activate; Esc/Backspace closes details, then returns to Overview, then closes screen; Home returns directly to Overview; F fits current view; +/- zoom; PgUp/PgDn scroll details. Mouse drag/scroll/click remain supported. Stationary-pointer tooltips are suppressed during keyboard navigation.
- Only HearthScreen and new HearthNavigation changed in implementation for this breakpoint. Existing snapshot, node data, Guild progression, network behavior, crystal travel, worldgen, and saves preserved; no controller dependency or ticking system added.
- compileJava and build PASSED. Direct Java harness exercised the actual navigator with a minimal node-value stub: hierarchy, details/back, hidden nodes, sibling/progression moves, boundaries, and 20 shuffled list orders passed. This is navigation logic verification, not render/in-game verification.
- Stop for manual tests in TESTING.md: keyboard-only navigation, readable focus/details, smooth camera transitions, and mouse regression. No further integration or polish.


## Verified baseline: Hearth Guild tree foundation (2026-09-20)
- Tanuki village baseline is verified/committed per the user; it is protected and untouched by this breakpoint. Earlier Tanuki test entries below are historical.
- Added `/crossroads hearth` under the existing operator command root (cheats/operator required). It opens a read-only Hearth -> Guild -> Logging/Mining node graph with all eight existing techniques, current ranks/XP, locked states, effect/requirement details, hover, selection, drag panning, pointer-centered zoom, and Fit tree.
- GuildManager/GuildSavedData remain the only progression authority. A server snapshot is sent once per command; technique eligibility uses the existing GuildEnchantmentEligibility check, including legacy aliases and explicit locks. Rank names follow existing Guild command trial/rank semantics. No Hearth saves, mutation packets, tick scans, or polling. Reopen to refresh.
- Client owns positioned nodes/icons, hierarchy edges, rendering, and interaction. Edges express progression order, not additional gameplay prerequisites. Unlock display means Guild eligibility, not that the held tool has the enchantment.
- compileJava and build PASSED; new classes verified in the jar. An initial source-encoding diagnostic was fixed before the final clean compile. Existing process-local Java socket workaround was used. No resources changed; no new resource validation needed. No automated test sources exist.
- Diff review confirms Guild progression, saved data, dispatcher, contracts, Quartermaster, crystal/realm behavior, and all Tanuki/resources unchanged. Runtime rendering, multiplayer delivery, pan/zoom, and progression display still require manual verification.
- Future crystal integration boundary (NOT implemented): CrossroadsCrystalBlock.useWithoutItem resolves the anchor and calls RealmCrystalManager.openMenu. After that method validates the anchor, a future choice/navigation screen can offer Hearth and Realm Travel while preserving the existing OpenCrystalMenuPayload/CrossroadsCrystalScreen and server-validated travel actions. Reuse HearthGuildSnapshot.open for the Hearth branch; do not route it through Contract Desk actions.
- Stop for manual tests in TESTING.md. No purchasing, further branches, art polish, or crystal integration at this breakpoint.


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
- **Hearth**: Read-only Guild tree foundation implemented; in-game verification pending.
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
- Minimal Settlement roster: single build and targeted checks pass; manual testing pending.
- From central Hearth: Up -> Enter enters Settlement after Foundation; Up -> Enter opens Residents details.
- Add/list/remove test records with `/crossroads settlement`; reopen Hearth, travel out/back, relog/reload, and verify removal persistence per TESTING.md.

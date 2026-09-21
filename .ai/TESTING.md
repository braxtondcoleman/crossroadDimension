# Testing Guide: Crossroad Dimension

## Partner capabilities / Trader II — manual breakpoint (2026-09-21)
Build and focused state/codec checks passed; gameplay is not yet verified.
1. Open Hearth → Settlement → a moved-in Tanuki. Check Tier, home, usable space and facilities. Provide at least 20 free floor positions after furniture, the assigned bed, a chest/barrel and crafting table inside its claimed footprint. For existing claims, place furniture on formerly clear claimed floor; refresh with R.
2. At Tier 1, full facilities must still leave II locked. Set `/crossroads settlement tier 2 tanuki:<uuid>` (Tab completes IDs). Without storage/crafting or enough space, II must remain locked with specific reasons.
3. Satisfy all requirements; Hearth must show AVAILABLE. Press U/Enter or click Start Trader II. Check Working… then poof and Trader II after about three loaded seconds. Test keyboard-only refresh/start and mouse buttons.
4. Without sneaking, interact with the owner’s Tanuki holding 16 bamboo: receive 4 sticks. At active Trader II, 3 string gives 6 scaffolding. Insufficient payment must not consume items; empty hand explains offers. Other players must not use this owner-only prototype exchange.
5. Remove storage or crafting: Hearth must report inactive/missing facility and the string trade must fail without consuming payment. Replace it: II reactivates without another upgrade. Also check assigned-bed removal and blocked usable space. Furniture outside the saved claim must not count.
6. Relog/reload with an earned upgrade; verify same home/resident/entity identity, tier, II and facilities. Try unloading/reloading during Working: no forced chunks, duplicate resident or lost pending project. Nearby player architecture, recruitment/cleanup, Guild and realm travel remain unchanged.
STOP after this breakpoint; no further tiers or professions.


This document describes how to verify and test mod features autonomously and in-game.
Always remember: **Never claim something is verified just because it compiles.**

---

## 1. Automated & Build Checks

### Compiling and Building
```powershell
.\gradlew.bat compileJava
.\gradlew.bat build
```

### Launching Test Client
```powershell
.\gradlew.bat runClient
```

### Launching Dedicated Test Server
```powershell
.\gradlew.bat runServer
```

---

## 2. In-Game Testing Procedures

### Resident home assignment + move-in (current breakpoint)
- Final build/compileJava and focused home/serialized-entity/legacy-roster codec checks passed. These do not verify live bed interactions, geometry or disk persistence.
1. With Foundation/capacity and your Crossroad, recruit a NEW encounter Tanuki. It should poof away, not immediately appear at the crystal. Complete/fail the encounter: the waiting resident must remain in Settlement as **Needs a Home** with the same `tanuki:<UUID>` ID.
2. Keyboard-only: enter Hearth Settlement, navigate to the individual resident, Enter for details, then U or Enter again for Assign Home. Mouse button must work too. Receive a bound Residency Token and return to the world; duplicate requests should not fill inventory. Existing previously relocated/admin residents remain Registered; this does not migrate live residents automatically.
3. In your Crossroad, use the token on a bed outdoors, in a tiny room, with no roof/poor headroom, unsafe floor, or overlapping another private claim. Expect a specific rejection and an unconsumed token. Hearth details should retain the failure reason. Wrong owner/dimension/stale token must reject. Token clicks must not activate the bed's normal sleep behavior.
4. Build an enclosed irregular room of any materials with a complete bed, at least 16 clear floor positions excluding beds/furniture, and preferably 3 blocks of interior headroom. Rooms are capped at 64 floor positions/256 interior cells, ceiling within 5, and radius 10. Test carpets and a normal door. Assignment should consume the token and show **Moving In**.
5. After about 3 seconds of natural loading, the same Tanuki should poof beside the bed at a safe empty position and status become **Moved In**, with bed/realm/area shown in Hearth. Player blocks must remain untouched. Tanuki appearance/transformation state and normal AI should remain intact.
6. Assign another room, leave before arrival so its chunks unload, then return/reload: arrival must wait for natural loading and occur once. Test save/reload while Needs a Home, Moving In, and Moved In. Check stable UUID, no encounter copy, no duplicate arrival and no forced chunks.
7. Break the bed or block every safe landing cell during Moving In: expect Needs a Home with a useful reason and reassignment permitted. Remove a waiting resident via admin command: stale tokens/timers must not resurrect it. Try assigning the same room to a second resident: reject overlap.
8. Recheck controller-style navigation/pan/zoom, Foundation/capacity/admin IDs, Guild, Realm Travel/crystal, and natural/temporary Tanuki behavior. No jobs, furniture, relationship systems, or other feature should start.
- Stop for manual results. Immediate crystal relocation tests below describe the superseded historical breakpoint.

### Recruited Tanuki physical relocation (current breakpoint)
- One Gradle build passed including compileJava; gameplay results remain pending. Test with a new encounter recruit (previous recruitments are not automatically migrated).
1. With an anchored Crossroad and unlocked Foundation/capacity, start a bamboo-jungle encounter and sneak-right-click one Tanuki. It should poof away immediately and report arrival. Finish the encounter with COMPLETE, then repeat with FAIL: other Tanuki/huts disappear and terrain restores normally.
2. Enter your Crossroad: find the recruit safely beside its realm-side Hearth/crystal, with unchanged form/name/state. Reopen Settlement and confirm the same `tanuki:<entity UUID>` record and one capacity slot used. Confirm no copy remains in the encounter world.
3. Leave/re-enter, then save/reload/relog: both the physical Tanuki and resident record must persist without duplicates. Test recruitment while the realm is initially unloaded, and with another resident near the crystal (landing must not overlap it).
4. Block all landing spaces within three blocks of the crystal, or remove nearby support in a test world: recruitment should refuse without losing a slot or removing encounter ownership. Restore a safe spot and retry; exactly one recruit should arrive. Missing crystal should similarly refuse safely.
5. Existing Foundation/full-capacity/ownership rejection checks must still work. Confirm Tanuki transformation/normal AI, crystal/player travel, and encounter cleanup remain unchanged. No jobs, following, or roaming restrictions are implemented.
- Stop with manual results. Physical relocation is implemented directly; there is no deferred queue or next automatic feature.

### Tanuki recruitment -> Settlement (previous verified breakpoint)
- Build/compileJava passed after one API correction. In-game results remain pending.
1. With your own Crossroad and unlocked Settlement Foundation, start `/crossroads encounter tanuki`. Sneak + right-click one Tanuki. Expect success feedback; reopen Hearth Settlement and confirm one Tanuki resident with ID `tanuki:<entity UUID>`. Repeating the interaction must not add duplicates.
2. Run `/crossroads encounter complete`: huts/non-recruited Tanuki disappear, recruited Tanuki remains. Repeat with FAIL and with world save/reload recovery. Verify survival on sloped sites after terrain restoration, as well as exclusion from entity cleanup.
3. Relog/reload and reopen Hearth: resident record remains; the surviving live entity retains its identity. It stays in the current world—no following or physical relocation to the Crossroad is implemented.
4. Fill capacity with the existing data-only debug residents, then attempt recruitment: expect Settlement full and no ownership transfer; completing that encounter must remove the rejected Tanuki normally. Remove a debug resident and retry to verify the freed slot can be used.
5. Test locked Foundation, missing Crossroad, a natural/non-encounter Tanuki, and another player's encounter. Each must give feedback without adding a resident or relinquishing encounter ownership. Normal non-sneaking Tanuki interactions/transformation should remain unchanged.
6. Confirm other Hearth branches, realm travel, crystals, Guild, and natural villages remain functional. Stop with manual results; physical Settlement relocation is the next breakpoint.

### Tanuki encounter processor-list fix
- One Gradle build passed, including compileJava. Spawn a new encounter with `/crossroads encounter tanuki`; huts should place normally, with no visible yellow wool and air at its marker positions. Run COMPLETE and repeat with FAIL; confirm original terrain/foliage restores and player replacements survive. Existing active encounters are not retroactively processed.

### Tanuki terrain adaptation (current breakpoint)
- One Gradle build passed, including compileJava; in-game behavior remains pending.
1. Run `/crossroads encounter tanuki` at several ordinary bamboo-jungle sites, including modest slopes. Huts should choose independent local elevations and remain rigid, with supported floors and usable interiors. Search uses loaded sites within 45 blocks; failure must leave the world untouched.
2. Check coarse-dirt support under low sides and clearing on uphill sides. No floating huts, extreme cuts, or excavation beyond each hut footprint; water/cliffs/containers/crafted obstructions should be rejected.
3. Complete, then repeat with fail. Verify original terrain and foliage (including block-state properties) return at the foundation and interior cells. Nearby terrain and unrelated entities must survive.
4. Replace foundation/interior/hut cells manually, including break-and-rebuild with the same material. COMPLETE/FAIL must preserve replacements.
5. Repeat cleanup after unloading the huts and after a save/reload. Check the original debug marker still refuses solid terrain. Natural Tanuki villages and all other gameplay should remain unchanged.
- Stop after manual results; no recruitment, rewards, random triggering, or Settlement integration.

### Tanuki bamboo hamlet (previous breakpoint)
- One Gradle build passed (including compileJava). All gameplay checks below remain pending.
1. As an operator in bamboo_jungle, stand in a roughly level clearing and run `/crossroads encounter tanuki`. Expect two existing small bamboo huts and two villager-form Tanuki. The command checks nearby loaded sites only; rejection should leave the world untouched. Outside bamboo_jungle it must refuse.
2. Put unrelated blocks/entities nearby, then `/crossroads encounter complete`. Only owned Tanuki and unmodified hamlet cells should disappear; replaced foliage should return. Repeat using `/crossroads encounter fail` for immediate loaded cleanup.
3. Break a hut block and replace it with another material; also break/rebuild a second cell using its original material. Both player replacements must survive cleanup. Place a block in a cleared interior foliage cell and confirm cleanup preserves it too.
4. Verify leaves/tall grass/bamboo/snow properties restore at unmodified cells. Solid terrain, existing containers, and unrelated nearby entities must remain untouched. Hut chest/jigsaw cells are intentionally empty; no template entities should duplicate the two Tanuki.
5. Leave until the hamlet unloads, complete/fail, then return: pending content should clean without forced chunks. Save/reload an active hamlet and verify recovery cleanup. Kill an owned Tanuki before completion and confirm it does not leave a permanently pending encounter.
6. Recheck the generic marker start/complete/fail and same-material replacement protection. Confirm natural Tanuki villages, Hearth/Guild/Settlement, and realm/crystal behavior still work. Non-operators must be denied; operators must only finish their own encounter.
- Stop and report placement/visual/cleanup failures. Do not add recruitment, rewards, random triggers, or Settlement integration.

### Reversible encounter foliage placement (previous verified breakpoint)
- compileJava/build tasks passed in one Gradle invocation. Supplemental standalone foliage/BlockState checks could not initialize without the FML game loader; runtime checks below remain pending.
1. Face tall grass two blocks ahead and run `/crossroads encounter start`; marker replaces the targeted foliage. Complete, then repeat with fail: original foliage should return, including its block-state properties.
2. Repeat with leaves, bamboo, flowers/ferns/vines, and snow layers. Confirm nearby foliage is preserved and original snow layer count returns.
3. Replace a marker manually before complete/fail, including with a fresh structure block. Cleanup must preserve your replacement.
4. Target stone/planks, a container, and water: placement must refuse without changing them.
5. Save/reload with a marker replacing foliage, then revisit it: recovery should restore the original foliage. Check unloaded-chunk cleanup similarly. Old air-only markers should still clean up to air.

### Lightweight encounters (previous verified breakpoint)
- Automated: final Gradle build/compileJava passed. Focused lifecycle, invalid-transition, transfer, codec/recovery, exact ownership-index, and retirement checks passed. In-game results are still pending.
1. As an operator, stand facing open air and run `/crossroads encounter start`. One structure-block marker appears two blocks ahead. Repeating start should refuse a second encounter. A blocked position should refuse without replacing terrain.
2. Put unrelated blocks and an entity near the marker. Run `/crossroads encounter complete`: only the marker disappears. Repeat with `/crossroads encounter fail`; cleanup should be immediate for loaded content.
3. Start again, break the marker in Creative, replace it with an ordinary block, then complete. The replacement must survive. Repeat with a newly placed structure block at the exact same position; it must also survive.
4. Start away from spawn, leave until its chunk unloads, then fail. It should report pending cleanup without loading the chunk; return and verify the owned marker disappears while neighboring content survives.
5. Start another marker and save/quit/reopen the world (or restart the server). Recovery should remove it when its chunk loads. Repeat with the marker chunk unloaded at save time. A simple relog on a still-running server should leave an ACTIVE encounter available to complete/fail.
6. Confirm a non-operator cannot use these commands and different operators can only complete/fail their own debug encounter. Check Hearth branches, Settlement roster, Guild, realm travel, and crystal behavior remain functional.
- Ownership transfer is API-only: `EncounterManager.transferEntity(server, encounterId, entityUuid)` removes the saved cleanup claim, including unloaded entities. The focused check proves transfer survives serialization and recovery; actual recruited-NPC behavior is intentionally not implemented or verified.
- Do not build Tanuki encounters or another feature after these checks. Report manual failures first.


### Minimal Settlement MVP (previous verified breakpoint)
1. With a fresh player, open Hearth: Up selects Settlement. Enter must show the Foundation requirement without entering. `/crossroads settlement add mira Mira Test trading service` must also reject registration before Foundation.
2. Unlock Foundation through Development. Without reopening, Home -> Up -> Enter should enter Settlement; Up -> Enter opens Residents. Verify 0 / 4 and the empty-state text. Mouse navigation must also work.
3. As an operator/with cheats, run `/crossroads settlement add mira Mira Test trading service`, then `/crossroads settlement list`. Reopen Hearth and confirm Mira, role/service text, and 1 / 4. No entity should spawn.
4. Repeat the same ID: reject as duplicate. Add three different test IDs to fill 4 / 4; a fifth must be rejected. Verify a second player's roster remains independent, and a non-operator cannot use these commands.
5. Leave/re-enter the realm, relog, and save/quit/reload the world (restart a dedicated server). Reopen Hearth: capacity, records, and metadata must persist.
6. `/crossroads settlement remove mira` removes only that test record. Reopen and verify count/roster; reload again to verify removal persists. Removing an unknown ID must be harmless. Free capacity should accept a replacement record.
7. Regress Guild, actual Realm Travel, Development, Back/Home, mouse controls, and camera zoom preservation. Do not add recruitment, NPCs, upgrades, or any simulation.

One Gradle build and isolated navigation/persistence checks passed; in-game persistence, permissions, and UI remain pending manual verification. Stop here.


### Development / Settlement Foundation (current breakpoint)
1. Use matching client/server builds. Open Hearth through your realm crystal (or `/crossroads hearth` for the prototype). From central Hearth press Right, Enter, Down, Enter: Development -> Settlement Foundation -> details.
2. Confirm AVAILABLE and the stated residents/services meaning. Press U or click Unlock free [U]. Wait for server confirmation: the card/panel must show UNLOCKED and the button becomes inactive. No payment or gameplay effects occur.
3. Close/reopen Hearth; leave and re-enter the realm; relog; then save/quit and fully reload the world (restart the server for dedicated testing). Verify UNLOCKED after every step.
4. With a fresh second player, verify the flag is still AVAILABLE. Unlocking must not affect another player's Hearth or either player's Guild state.
5. Regress Back/Home, mouse navigation, Guild ranks/techniques, and actual Realm Travel. No extra Development nodes or settlement/NPC behavior should appear.

One Gradle build and actual persistence-codec checks passed; the in-game persistence and UI checks above remain pending. Stop after this breakpoint.


### Crystal / Hearth / Realm Travel (current breakpoint)
1. Use matching client/server mod builds. Enter your personal realm using the outside crystal: its existing direct travel menu, slam/transition, and realm arrival should behave as before.
2. Interact with either half of your realm-side crystal as its owner (no operator permission needed). Hearth overview should open and show Guild and Realm Travel.
3. Keyboard only: from central Hearth, Down then Enter opens Guild. Check existing tree navigation, locked states, zoom preservation, and details. Home returns to overview. Select Realm Travel with Left (or return to central Hearth then Left), then Enter; it must open the existing travel menu.
4. In travel UI, use arrows/W/S or Tab and Enter/Space. Escape, Backspace, and Back to Hearth should return to Hearth without traveling. Mouse branch selection and buttons must also work.
5. Reopen Realm Travel and activate Exit Realm: UI closes, the normal slam/disappear/reform flow runs, and you arrive at the original outside anchor. Test Bring Nearby using the existing owner flow as well. Verify idle floating/rotation remains unchanged.
6. Run `/crossroads hearth` with operator/cheats: Guild still works. Realm Travel is unavailable without crystal context and explains how to use the inner crystal; it must not initiate remote travel.
7. If testing multiplayer, confirm a guest's crystal interaction retains the existing direct menu and owner-only options remain unchanged. Existing Guild contracts/techniques/progression must still work.

Compile/build and isolated navigation checks passed. Actual travel, visuals, networking, and the return-to-Hearth path require this manual test. Stop here.


### Camera-follow adjustment (current test)
1. Open `/crossroads hearth`, enter Guild, and set a comfortable zoom using wheel or +/-.
2. Navigate between visible nodes: zoom must stay unchanged and camera should stay still while the whole focused card fits inside the padded viewport. Navigate toward/off an edge: only the necessary smooth pan should occur.
3. Open/close details without moving focus: no zoom/reframing. Try rapid focus changes and both zoomed-in and Fit Tree views.
4. Verify Fit Tree and explicit zoom still work, and Guild entry/Overview return still have smooth branch transitions.

compileJava/build passed; camera feel remains pending manual testing. Hierarchical navigation was already user-verified before this camera-only adjustment.

### Hierarchical Hearth navigation (current breakpoint)
1. Run `/crossroads hearth` with cheats/operator access. Confirm overview shows Hearth and Guild only. Without moving the mouse: press Down, then Enter. The camera should smoothly focus/zoom into the same Guild tree.
2. Use arrows or WASD: Down follows progression, Up returns through parent nodes, Left/Right switches Logging/Mining at matching rows. Visit every technique, including locked nodes. The gold focus and camera should keep the current node readable and visible.
3. Enter/Space opens the focused node's existing information in the side panel. PgUp/PgDn reads all details. No unlock or progression changes occur.
4. Esc/Backspace: details -> Guild tree -> overview -> close. Home goes directly to overview. Reenter Guild and verify the whole tree remains navigable.
5. F fits the current view; +/- zoom without the mouse. Then regress mouse dragging, pointer-centered wheel zoom, node clicks/tooltips, Fit tree/Overview/Back buttons, and another GUI scale/window size. Manual mouse movement should restore pointer tooltips.
6. Confirm Guild data/gameplay is unchanged. Existing snapshot behavior remains: reopen Hearth after progression changes.

Compile/build and a direct navigator harness passed; camera feel, input routing, and rendering remain pending manual verification. No gamepad library/API is included. Stop here.


### Hearth Guild tree foundation (previous verified breakpoint)
1. In a disposable test world with cheats, run `/crossroads guild info`, then `/crossroads hearth`. On a server, use matching mod builds and operator permission.
2. Verify Hearth -> Guild -> Logging/Mining, four techniques per discipline, rank/XP labels, distinct LOCKED/UNLOCKED states, useful effect/requirement tooltips and selected-node details.
3. Drag the graph, scroll to zoom at the pointer, click nodes, scroll the details panel, and use Fit tree. Try a resized window/another GUI scale; Escape/Close should return to gameplay.
4. To exercise state in this disposable world, use existing commands `/crossroads guild rank logging apprentice` and `/crossroads guild rank mining expert`, then reopen Hearth. Check Logging Tree Feller and Mining Vein Miner I/Tunneller/Vein Miner II eligibility. Forest's Grace and Rift Breaker remain locked.
5. Run `/crossroads guild lock vein_miner_i`, reopen, and verify its node locks while later eligible nodes stay unlocked: graph edges must not invent prerequisites. Reopen after each change; snapshots are intentionally not polled.
6. Compare `/crossroads guild info` before/after clicking locked and unlocked nodes: Hearth must not change progression, commissions, or unlocks. On a server repeat with two players with different ranks to check each receives only their own state.
7. Smoke-test existing contracts/promotions, technique enchanting/activation, and crystal realm entry/exit. They must behave as before.

Build and packaging checks passed; these runtime checks remain pending. Do not advance to another branch or crystal integration after this test handoff.


### A. Tanuki Village Path Terrain Matching (Current Breakpoint)
1. Use the rebuilt mod in a fresh test world or newly generated chunks; existing villages will not change.
2. Run `/locate structure crossroaddimension:tanuki_village`. Visit several distinct naturally generated villages, traveling far enough between searches to find new results.
3. Verify:
   - Bamboo jungle only, with an actual village at each result.
   - The layout_line_3 path follows terrain reasonably.
   - Each rigid house_1 is positioned relative to its local path connector; house geometry is not distorted.
   - Intentional below-grade areas remain below grade and interiors remain clear.
   - No floating houses, excessive burial, or giant terrain shelves.
4. Record seed, coordinates, and symptoms if any check fails.

Only the start projection changed to terrain_matching; houses remain rigid. JSON validation, compileJava, and build passed. These gameplay checks remain pending.

### B. Pocket Realm & Crossroads Crystal
1. Give yourself creative or travel materials.
2. Hold the **H** key in the Overworld.
   - Observe gold text `"Crossroads Placement"` and particle indicators.
3. While aiming at the top face of a valid solid block with 2 air blocks above, right-click.
   - Confirm HUD notification: `"Crossroads Crystal anchored. Right-click it to travel."`
4. Right-click the lower crystal block to open `CrossroadsCrystalScreen`.
5. Click **ENTER REALM**.
   - Observe crystal slam animation and audio cue.
   - Confirm arrival on a 5×5 smooth stone platform at (0, 80, 0) in the void pocket realm.
6. Right-click the realm crystal anchor to return to the Overworld.
7. Test Group Travel:
   - Bring a passive mob (e.g. cow or wolf) within 3 blocks of the crystal.
   - Click **BRING NEARBY CREATURES** and verify the mob accompanies you into the realm.

### C. Guild Outposts & Contract Desk
1. Teleport to a village:
   ```minecraft
   /locate structure minecraft:village_plains
   ```
2. Search the perimeter (25–60 blocks out) for a generated `quartermaster_outpost` structure.
3. Check the `QuartermasterEntity`:
   - Verify it is positioned near the Contract Desk.
   - Verify ambient villager sounds and idle animations.
4. Test Night / Sleep Behavior:
   ```minecraft
   /time set 13000
   ```
   - Watch the Quartermaster pathfind to the outpost bed and play the sleeping animation.
   - Right-click the Contract Desk while the Quartermaster sleeps: verify overlay message indicating staff is sleeping.
5. Test Daylight Contracts:
   ```minecraft
   /time set day
   ```
   - Right-click the Contract Desk to open `ContractDeskScreen`.
   - Select **Logging** or **Mining** on the First Visit screen and click **BEGIN TRAINING**.
   - Accept the generated commission.
   - Chop logs or mine target blocks; observe commission counter incrementing.
   - Return to the desk, click **COLLECT**, and verify Emerald reward and Guild XP progress.

### D. Gathering Techniques & Enchanting Table
1. Set rank via admin command:
   ```minecraft
   /crossroads guild rank logging apprentice
   ```
2. Place an Enchanting Table with 15 bookshelves.
3. Insert an iron/diamond axe.
   - Confirm that **Tree Feller I** can now appear as an offer.
4. Reset rank (`/crossroads guild reset logging`) and re-check the table.
   - Confirm **Tree Feller I** is filtered out and no longer offered.
5. In-World Technique Test:
   ```minecraft
   /crossroads guild grant all
   ```
   - Chop the base of a tree with an axe enchanted with Tree Feller: entire tree drops without server lag or cascade crashes.
   - Mine an ore block with a pickaxe enchanted with Vein Miner: connected vein blocks break simultaneously.

### E. Attunable Wisp Jar
1. Obtain a Wisp Jar (`/give @s crossroaddimension:wisp_jar`).
2. Place a raw ore (e.g. `minecraft:raw_iron` or `minecraft:raw_copper`) in your off-hand.
3. Right-click the Wisp Jar:
   - Confirm attunement overlay message and chime sound.
   - Verify tooltip displays the attunement and 100/100 resonance.
4. Hold right-click to survey:
   - Observe purple/colored wisp breadcrumbs leading toward the nearest ore deposit.
   - Observe resonance decrementing every 2 seconds of active surveying.

### F. Rideable Cannon
1. Place a cannon (`/give @s crossroaddimension:cannon`).
2. Right-click the cannon to mount as driver.
   - Move mouse up/down to adjust barrel pitch (-5° to 85°).
   - Use WASD to drive the cannon on land.
3. Load another player or TNT:
   - Have another player right-click the cannon to enter the barrel (or insert TNT).
4. Fire:
   - Press fire payload button.
   - Confirm passenger is propelled forward along the barrel trajectory with high speed.

### G. Harvester Phantom
1. Summon the Harvester Phantom directly:
   ```minecraft
   /summon crossroaddimension:harvester_phantom
   ```
2. Switch to Survival under open sky (`/gamemode survival`).
3. Observe AI behavior:
   - Circles above the player.
   - Swoops down and mounts the player.
   - Carries player upward to ceiling height while preventing dismount.
   - Drops player and enters cooldown.
   - Attack the harvester while being carried: verify immediate release.

### H. Tanuki Entity
1. Spawn an animal Tanuki:
   ```minecraft
   /summon crossroaddimension:tanuki
   ```
   - Observe strolling, curious pauses (head tilt), and sleeping at night.
2. Spawn a villager-disguised Tanuki:
   ```minecraft
   /give @s crossroaddimension:villager_tanuki_spawn_egg
   ```
   - Right-click to spawn: verify villager clothing and wagging tail.
3. Attack the villager Tanuki:
   - Confirm instant poof smoke particles and sound effect.
   - Confirm it instantly transforms into an animal Tanuki and flees at high speed.
   - Wait 13 seconds (8s flee + 5s calm): confirm poof particles and automatic re-transformation back into villager disguise.

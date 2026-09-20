# Project Vision: Crossroad Dimension

## 1. Core Identity & Philosophy
**Crossroad Dimension** is an immersive Minecraft NeoForge mod for Minecraft 26.1.2 targeting deep progression, non-intrusive companion world structures, player-owned personal pocket dimensions, and specialized profession guilds. 

Unlike traditional RPG mods with heavy dialogue trees, intrusive quest menus, or dimension bloat, Crossroad Dimension adheres to:
- **Vanilla-First Design**: UI, worldgen, and mechanics feel like natural extensions of the base game.
- **Normal Gameplay Loop Integration**: Progression comes from playing Minecraft—mining ore, chopping trees, and completing work contracts.
- **Autonomous & Lightweight Systems**: Event-driven hooks over continuous polling, zero dimension-wide scans, and minimal per-tick logic.

---

## 2. Key Pillars & Major Systems

### Pillar I: Crossroads & Personal Pocket Realms
- **Player-Owned Dimensions**: Dynamically created runtime dimensions (`crossroaddimension:pocket_realm/<player_uuid>`) powered by Infiniverse API.
- **Crossroads Crystal Gateway**: Physical 2-block-tall crystal structure (`crossroads_gate`) anchoring the overworld to a player's private void realm.
- **Seamless Travel**: Features synchronized animations (reform, idle, slam), sound effects, and group travel mechanics bringing nearby pets/creatures along.
- **Placement Interface**: In-game keybind (`H`) activating visual placement particles and anchoring verification.

### Pillar II: Guild Outposts & The Quartermaster
- **Village Companion Outposts**: Autonomous camps generated beside vanilla villages without altering village layout.
- **Contract Desk Interaction**: Players interact directly with the Contract Desk block rather than conversing with an NPC.
- **Quartermaster Staffing**: A dedicated, non-villager entity (`QuartermasterEntity`) that staffs the outpost, patrols within a tight radius, and sleeps in an outpost bed at night.
- **Professions & Ranks**: Step-by-step advancement (Recruit → Apprentice → Journeyman → Expert → Master) for **Logging (Forestry)** and **Mining**.

### Pillar III: Guild Gathering Techniques & Progression
- **In-World Technique Unlocks**: Rank progression unlocks access to specialized gathering mechanics:
  - *Logging*: Tree Feller, Woodsman, Canopy, Forest's Grace.
  - *Mining*: Vein Miner I, Tunneller, Vein Miner II, Rift Breaker.
- **Enchanting Table Integration**: Custom enchantments are dynamically gated at the enchanting table via mixin (`EnchantmentMenuMixin`), ensuring players cannot roll high-tier guild techniques without first proving their rank.
- **Safe Block Dispatches**: Centralized recursion-proof gathering dispatcher (`GuildEnchantmentDispatcher`) preventing event cascades and server lag.

### Pillar IV: Specialized Survival Gear & Vehicles
- **Attunable Wisp Jar**: Handheld survey instrument fueled by resonance that senses nearby resource veins or attunement targets, spawning procedural floating wisps and directional breadcrumbs.
- **Rideable Cannon**: Mobile vehicle entity with driver controls (pitch, yaw, movement) capable of loading players or TNT and launching them through the air with high velocity.

### Pillar V: World Inhabitants & Encounters
- **Tanuki & Tanuki Villages**: Forest-dwelling trickster creatures featuring dual forms (wild raccoon dog vs cloaked villager disguise), playful animations, curiosity pauses, and poof-cloud shape-shifting upon taking damage.
- **Harvester Phantoms**: Rare insomnia-triggered aerial threats that track players who avoid sleep, swooping down to grab and carry them into the upper atmosphere before dropping them.

---

## 3. Long-Term Aspirations
- Expand Guild Professions to Combat, Farming, Fishing, Construction, and Alchemy.
- Richer Pocket Realm customization (biome customization, templates, expansion mechanics).
- Formalize Tanuki trading, village generation, and folklore interactions.
- Seamless multiplayer synchronization and high-performance server stability.

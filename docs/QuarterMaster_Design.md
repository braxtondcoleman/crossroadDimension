# Quarter Master MVP

This implementation should ONLY include the Logging and Mining guilds.

Implemented:

✓ Contract Desk GUI
✓ Quarter Master validation
✓ Profession selection
✓ One active contract
✓ Automatic progress tracking
✓ Contract completion
✓ Reward generation
✓ Guild Progress
✓ Promotion contracts
✓ Rank progression
✓ Guild unlock checks for Tree Feller / Vein Miner
✓ Passive durability reduction by guild rank

Do NOT implement:

✗ Combat
✗ Exploration
✗ Farming
✗ Guild Ledger
✗ Additional Outposts
✗ Cosmetic rewards
✗ Additional professions
✗ Dialogue systems
✗ Multiplayer guild sharing

# Quarter Master System Design

## Overview

The Quarter Master is a guild trainer that provides repeatable work contracts.

The system is intended to encourage normal Minecraft gameplay instead of traditional questing. Players are not heroes accepting quests—they are guild members accepting work assignments and proving their skill to the guild.

The player interacts with the **Contract Desk**, not the Quarter Master villager. The Quarter Master simply validates that the guild office is staffed.

---

# Design Goals

- Feel like joining a guild rather than accepting quests.
- Encourage normal Minecraft gameplay.
- Keep the system lightweight and data-driven.
- Avoid expensive tracking systems.
- Expand naturally as additional professions are added.
- Keep the UI minimal and inspired by vanilla Minecraft.
- Promotions should feel meaningful through permanent progression rather than large item rewards.

---

# Current Professions

Implemented

- Logging
- Mining

Future

- Combat
- Exploration
- Farming
- Fishing
- Construction
- Alchemy

---

# Outposts

Every Quarter Master Outpost teaches exactly one profession.

Each Outpost allows the player to advance **one rank only**.

Example

Outpost A

Logging

Recruit → Apprentice

Outpost B

Logging

Apprentice → Journeyman

Outpost C

Logging

Journeyman → Expert

Players must choose which profession to advance at each Outpost.

This encourages exploration while preventing players from mastering every profession from a single location.

---

# Contract Desk

The player always interacts with the Contract Desk.

The Quarter Master villager only determines whether the guild office is staffed.

Rules

- Desk requires a nearby Quarter Master.
- Sleeping Quarter Masters disable the desk until morning.
- Missing Quarter Masters disable the desk.
- The villager never opens menus directly.
- The desk is the primary interaction point.

---

# Contract Flow

Choose Profession

↓

Accept Work

↓

Random Contract Generated

↓

Progress Tracked Automatically

↓

Return to Contract Desk

↓

Collect Payment

↓

Receive Guild Progress

↓

Repeat

---

# Promotion Flow

Earn enough Guild Progress

↓

Promotion becomes available

↓

Complete Guild Evaluation

↓

Receive Promotion Rewards

↓

Rank increases

↓

Continue Contracts

---

# Contract Rules

- One active contract.
- Progress tracked automatically.
- No item turn-ins.
- No timers.
- No dialogue trees.
- No escort missions.
- No survival requirements.
- No travel distance requirements.

Contracts should simply encourage normal Minecraft gameplay.

---

# Mission Generation

Contracts are selected from weighted mission pools.

Rules

- Weighted random selection.
- Prevent immediate repeats.
- Recently completed contracts have reduced weight.
- Biome weighting may be used whenever practical.
- Promotion contracts are fixed and never random.

---

# Mission Philosophy

Contracts should only require lightweight tracking.

Preferred tracking

- Break Block
- Place Block
- Strip Log
- Craft Item
- Kill Entity
- Smelt Item
- Use Item

Avoid

- Distance tracking
- Time tracking
- Multi-step objectives
- Escort missions
- Complex persistent state

---

# Logging Contracts

Examples

Harvest

- Chop Oak Logs
- Chop Birch Logs
- Chop Spruce Logs
- Chop Dark Oak Logs
- Chop Any Logs
- Break Leaves
- Strip Logs

Crafting

- Craft Planks
- Craft Chests
- Craft Barrels
- Craft Campfires
- Craft Sticks

Forestry

- Plant Saplings
- Bone Meal Saplings

Guild Duties

- Craft Iron Axe
- Repair Axe
- Craft Torches
- Place Torches
- Place Lanterns

Guild Duties award less Guild Progress than standard contracts.

---

# Mining Contracts

Examples

Mining

- Mine Stone
- Mine Deepslate
- Mine Andesite
- Mine Granite
- Mine Diorite

Ore

- Mine Coal Ore
- Mine Copper Ore
- Mine Iron Ore
- Mine Gold Ore
- Mine Diamond Ore

Crafting

- Craft Stone Bricks
- Craft Furnaces
- Craft Stone Tools
- Craft Smooth Stone

Surveying (future)

- Locate Copper
- Locate Iron
- Find Ore Veins

Guild Duties

- Craft Iron Pickaxe
- Repair Pickaxe
- Craft Torches
- Place Torches

Guild Duties award less Guild Progress than standard contracts.

---

# Contract Rewards

Contract rewards should provide useful resources but should never become the fastest progression path.

The reward is hidden until the player completes the contract.

Possible rewards

Common

- Emeralds
- Coal
- Iron
- Food
- Torches
- Lanterns

Uncommon

- Iron Tools
- Vanilla Enchanted Books

Rare

- Small chance at future profession items

Contract rewards should remain intentionally modest.

---

# Promotion Rewards

Promotions are the primary source of meaningful progression.

Promotion rewards should permanently improve the player's profession rather than simply granting items.

Examples

- Unlock profession enchantments in enchantment pools.
- Unlock higher enchantment levels.
- Unlock new reward pools.
- Unlock future profession mechanics.
- Unlock future cosmetic guild rewards.

Promotions should always feel memorable.

---

# Guild Perks

Guild rank grants permanent passive bonuses while using that profession.

Examples

Logging

- Chance to preserve axe durability.

Mining

- Chance to preserve pickaxe durability.

Durability conservation is tied to guild rank, not the enchantment.

Future guild perks may be added for additional professions.

---

# Profession Enchantments

Profession enchantments are never awarded directly.

Guild promotions unlock the ability for those enchantments to naturally appear in enchantment pools.

Logging

Recruit

- Tree Feller unavailable.

Apprentice

- Tree Feller I may appear.

Journeyman

- Tree Feller II may appear.

Expert

- Tree Feller III may appear.

Master

- Highest Tree Feller level available.

Mining

Recruit

- Vein Miner unavailable.

Apprentice

- Vein Miner I may appear.

Journeyman

- Vein Miner II may appear.

Expert

- Vein Miner III may appear.

Master

- Highest Vein Miner level available.

Enchantments must always verify that the player has earned the required guild rank before activating.

Simply possessing an enchanted tool is never sufficient.

---

# Guild Progress

Guild Progress replaces traditional XP.

Guild Progress requirements increase each rank.

Example progression

Recruit → Apprentice

100

Apprentice → Journeyman

250

Journeyman → Expert

500

Expert → Master

1000

Exact values are balancing data and may change.

Players should see progress bars rather than raw experience values whenever possible.

Ranks

- Recruit
- Apprentice
- Journeyman
- Expert
- Master

---

# No Work Days

Occasionally the Quarter Master has no available contracts.

Example

"No work available today.
Check back tomorrow."

Purpose

- Make the guild feel alive.
- Encourage other gameplay.
- Prevent the system from feeling infinite.

This should be uncommon.

---

# User Interface

The Contract Desk uses a custom GUI.

Primary Screens

- Profession Selection
- Current Contract
- Contract Complete
- Reward Collection
- Promotion Evaluation
- No Work Available

The GUI should remain minimal and closely resemble vanilla Minecraft.

---

# Assets

Completed

- Contract Desk block
- Contract Desk texture
- Quarter Master villager
- Quarter Master structure
- Guild banner
- Profession icons
- GUI background

Future

- Additional profession icons
- Additional Outposts
- Additional structures

---

# Technical Goals

The system should be completely data-driven.

The following should be expandable without changing core logic

- Professions
- Missions
- Reward pools
- Promotion rewards
- Guild perks
- Rank progression

Adding a new profession should primarily require

- Mission definitions
- Reward pools
- Profession icons
- Profession-specific perks

The core contract framework should remain unchanged.
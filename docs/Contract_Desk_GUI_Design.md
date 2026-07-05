# Contract Desk GUI Design

This document is the source of truth for the Contract Desk interface.

------------------------------------------------------------------------

# General Style

-   Keep text concise and Minecraft-like.
-   Avoid paragraphs and popups.
-   Use the artwork to communicate layout and progression.
-   Dynamic text only where required.
-   Buttons use ALL CAPS.
-   GUI title remains **Contract Desk** on every page.

------------------------------------------------------------------------

# First Visit

## GUI Title

Contract Desk

## Page Title

-   Choose a Discipline
-   Logging
-   Mining

## Description

-   (None Selected) Choose what this Outpost will teach.
-   (Logging) Learn techniques for harvesting trees.
-   (Mining) Learn techniques for mining ore.

## Button

BEGIN TRAINING

## Flow

Disabled until a Discipline is selected.

Selecting a Discipline updates the page title and description.

Pressing BEGIN TRAINING starts the first Commission.

------------------------------------------------------------------------

# Commission

## GUI Title

Contract Desk

## Page Title

Current Commission title.

## Description

-   Guild XP: +X
-   Reward: Common / Uncommon / Rare / etc.

## Button

ACCEPT

## Flow

Accepts the Commission and closes the GUI.

The left panel continues to visually represent Guild XP progress.

------------------------------------------------------------------------

# Quest

## GUI Title

Contract Desk

## Page Title

Current Commission title.

## Description

-   Progress: X / Y
-   Guild XP: +X
-   Reward: Common / Uncommon / Rare / etc.

## Button

DONE

## Flow

Displays active Commission progress.

At 100% completion this page is skipped in favor of the Reward page.

------------------------------------------------------------------------

# Reward

## GUI Title

Contract Desk

## Page Title

Commission Complete

## Description

-   Guild XP: +X
-   Reward: Common / Uncommon / Rare / etc.
-   Emeralds: +X

## Button

COLLECT

## Flow

Only appears after returning to the same Contract Desk with a completed
Commission.

COLLECT grants rewards and returns to the Commission screen with updated
Guild XP progress.

------------------------------------------------------------------------

# Promotion

## GUI Title

Contract Desk

## Page Title

Promotion

## Description

Displays: - Next Guild Rank - Promotion rewards

## Button

ACCEPT

## Flow

Appears when Guild progress reaches 100%.

ACCEPT begins the Promotion Commission.

The Promotion Commission uses the normal Quest screen.

Completion uses the normal Reward screen.

------------------------------------------------------------------------

# Close

## GUI Title

Contract Desk

## Page Title

Training Complete

## Description

This Outpost has nothing more to teach.

## Button

DONE

## Flow

Appears after the final Promotion Reward.

From this point onward, interacting with this Contract Desk always opens
this page.

------------------------------------------------------------------------

# Day Off

## GUI Title

Contract Desk

## Page Title

Day Off

## Description

Come back tomorrow.

## Button

DONE

## Flow

May appear during the day instead of offering a normal Commission.

------------------------------------------------------------------------

# Night

No GUI opens.

Interacting with the Contract Desk at night displays a small overlay
message indicating the Quartermaster is unavailable.

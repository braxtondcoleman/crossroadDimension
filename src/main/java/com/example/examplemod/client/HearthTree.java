package com.example.examplemod.client;

import com.example.examplemod.guild.GuildManager;
import com.example.examplemod.network.OpenHearthPayload;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Client presentation only. Edges show hierarchy/rank order, not new unlock rules. */
final class HearthTree {
    record Node(String id, String parent, int x, int y, String title, String subtitle,
                ItemStack icon, boolean unlocked, String details) {}
    private HearthTree() {}

    static List<Node> nodes(OpenHearthPayload p) {
        List<Node> nodes = new ArrayList<>();
        nodes.add(node("hearth", "", 0, 0, "HEARTH", "Your progression", Items.CAMPFIRE, true,
                "Explore Development and Settlement, view your Guild relationship, or open Realm Travel."));
        nodes.add(node("guild", "hearth", 0, 90, "GUILD", "Logging / Mining", Items.BOOK, true,
                "Existing Guild ranks and techniques. Continue training through Contract Desks. Connections show progression order; they do not add prerequisites."));
        nodes.add(node("realm_travel", "hearth", -240, 0, "REALM TRAVEL", "Crossroad crystal", Items.ENDER_PEARL,
                p.travelMenu().isPresent(), p.travelMenu().isPresent()
                        ? "Open the existing realm travel menu for this crystal. Back returns to Hearth."
                        : "Interact with your crystal inside your personal Crossroad realm to access travel. The debug Hearth has no linked crystal."));
        nodes.add(node("development", "hearth", 240, 0, "DEVELOPMENT", "Your Crossroad", Items.BRICKS, true,
                "Develop your Crossroad independently of the external Guild."));
        nodes.add(node("settlement_foundation", "development", 240, 90, "Settlement Foundation", "Free prototype unlock",
                Items.CAMPFIRE, p.settlementFoundation(),
                "The Crossroad is developed enough to support permanent residents and services. This prototype records only a progression flag; it does not create residents, buildings, or services."));
        String count = p.residents().size() + " / " + p.residentCapacity() + " residents";
        String roster = p.residents().isEmpty()
                ? "Nobody lives here yet. Your settlement has room for future residents. No residents are simulated or spawned by this roster."
                : p.residents().stream().map(r -> r.name() + " [" + r.id() + "]"
                        + (r.service().isBlank() ? "" : "\nRole / service: " + r.service()))
                        .collect(java.util.stream.Collectors.joining("\n\n"));
        nodes.add(node("settlement", "hearth", 0, -90, "SETTLEMENT", count, Items.BELL, p.settlementFoundation(),
                "Your Crossroad's registered residents and capacity. Open Residents to inspect the roster. Records are data only."));
        nodes.add(node("residents", "settlement", 0, -180, "RESIDENTS", count, Items.WRITABLE_BOOK, true,
                "Resident count / capacity: " + count + "\n\n" + roster));
        nodes.add(node("logging", "guild", -120, 180, "LOGGING", p.loggingRank() + " / " + p.loggingProgress() + " XP", Items.IRON_AXE, true,
                "Current rank: " + p.loggingRank() + ". Guild XP: " + p.loggingProgress() + ". Earn progression through Logging contracts and the existing promotion trial."));
        nodes.add(node("mining", "guild", 120, 180, "MINING", p.miningRank() + " / " + p.miningProgress() + " XP", Items.IRON_PICKAXE, true,
                "Current rank: " + p.miningRank() + ". Guild XP: " + p.miningProgress() + ". Earn progression through Mining contracts and the existing promotion trial."));
        List<String> ids = OpenHearthPayload.TECHNIQUES;
        String[] titles = {"Tree Feller", "Woodsman", "Canopy", "Forest's Grace", "Vein Miner I", "Tunneller", "Vein Miner II", "Rift Breaker"};
        String[] ranks = {"Apprentice", "Journeyman", "Expert", "Master"};
        int[] xp = {GuildManager.TRIAL_PROGRESS, GuildManager.JOURNEYMAN_PROGRESS, GuildManager.EXPERT_PROGRESS, GuildManager.MASTER_PROGRESS};
        Item[] icons = {Items.IRON_AXE, Items.DIAMOND_AXE, Items.OAK_LEAVES, Items.OAK_SAPLING,
                Items.IRON_PICKAXE, Items.STONE, Items.DIAMOND_PICKAXE, Items.AMETHYST_SHARD};
        String[] effects = {"Harvest connected logs.", "Harvest connected Nether stems and mushroom blocks.",
                "Harvest connected leaves and foliage attached to felled trees.", "A 20% chance to duplicate each eligible tree drop stack.",
                "Harvest connected ore veins, up to 16 blocks.", "Mine a 3x3 area aligned to the mined face.",
                "Harvest connected ore veins, up to 32 blocks.", "Harvest connected obsidian or crying obsidian, up to 8 blocks."};
        for (int i = 0; i < ids.size(); i++) {
            int tier = i % 4;
            String parent = tier == 0 ? (i < 4 ? "logging" : "mining") : ids.get(i - 1);
            String details = effects[i] + "\n\nGuild requirement: " + ranks[tier] + " tier (" + xp[tier] + " XP) and the existing technique unlock rules. "
                    + (p.eligible(i) ? "Your Guild progression permits this technique. The matching tool enchantment is still required to use it."
                    : "Currently locked by Guild progression or an explicit technique lock. Continue training at a Contract Desk.");
            nodes.add(node(ids.get(i), parent, i < 4 ? -120 : 120, 270 + tier * 90, titles[i], ranks[tier] + " / " + xp[tier] + " XP", icons[i], p.eligible(i), details));
        }
        return List.copyOf(nodes);
    }

    private static Node node(String id, String parent, int x, int y, String title, String subtitle, Item icon, boolean unlocked, String details) {
        return new Node(id, parent, x, y, title, subtitle, new ItemStack(icon), unlocked, details);
    }
}

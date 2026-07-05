package com.example.examplemod.guild;

import com.example.examplemod.network.OpenGuildDeskPayload;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.network.PacketDistributor;

public final class GuildManager {
    public static final int TRIAL_PROGRESS = 100;
    public static final int JOURNEYMAN_PROGRESS = 250;
    public static final int EXPERT_PROGRESS = 500;
    public static final int MASTER_PROGRESS = 1000;
    private static final Random RANDOM = new Random();

    public void open(ServerPlayer player, BlockPos desk) {
        GuildPlayerData data = data(player);
        String outpost = outpostId(player, desk);
        ActiveCommission active = data.activeCommission().orElse(null);
        PacketDistributor.sendToPlayer(player, new OpenGuildDeskPayload(desk, completed(data, outpost),
                data.unlockedTechniques().contains("vein_miner"), data.unlockedTechniques().contains("tree_capacitor"),
                data.miningProgress(), data.forestryProgress(), outpostDiscipline(data, outpost),
                active == null ? "" : active.id(), active == null ? "" : active.discipline().dataId(),
                active == null ? 0 : active.progress(), active == null ? 0 : active.required(),
                active == null ? 0 : active.guildProgress(), active != null && active.complete(), active != null && active.trial(),
                active == null || active.sourceOutpost().isEmpty() || active.sourceOutpost().equals(outpost)));
    }

    public void action(ServerPlayer player, BlockPos desk, String action) {
        if (!player.blockPosition().closerThan(desk, 10.0)) return;
        GuildPlayerData current = data(player);
        String outpost = outpostId(player, desk);
        if (action.startsWith("choose_")) {
            if (!completed(current, outpost)) {
                GuildDiscipline discipline = action.endsWith("forestry") ? GuildDiscipline.FORESTRY : GuildDiscipline.MINING;
                List<String> completed = new ArrayList<>(current.completedOutposts());
                completed.add(outpost + "=" + discipline.dataId());
                current = new GuildPlayerData(current.playerId(), List.copyOf(completed), current.unlockedTechniques(),
                        current.miningProgress(), current.forestryProgress(), current.activeCommission());
                save(player, current);
                startCommission(player, discipline, outpost);
            }
        } else if ("accept_mining".equals(action)) startCommission(player, GuildDiscipline.MINING, outpost);
        else if ("accept_forestry".equals(action)) startCommission(player, GuildDiscipline.FORESTRY, outpost);
        else if ("collect".equals(action)) collect(player);
        else if ("abandon".equals(action)) abandon(player);
        open(player, desk);
    }

    private void startCommission(ServerPlayer player, GuildDiscipline discipline, String sourceOutpost) {
        GuildPlayerData current = data(player);
        if (current.activeCommission().isPresent()) return;
        boolean unlocked = current.unlockedTechniques().contains(technique(discipline));
        GuildDefinitions.CommissionDefinition definition;
        boolean trial = !unlocked && hasChosen(current, discipline) && current.progress(discipline) >= TRIAL_PROGRESS;
        if (trial) definition = GuildDefinitions.trial(discipline);
        else {
            List<GuildDefinitions.CommissionDefinition> options = GuildDefinitions.commissions(discipline);
            if (options.isEmpty()) return;
            int total = options.stream().mapToInt(GuildDefinitions.CommissionDefinition::weight).sum();
            int roll = RANDOM.nextInt(Math.max(1, total));
            definition = options.getFirst();
            for (GuildDefinitions.CommissionDefinition option : options) {
                roll -= option.weight();
                if (roll < 0) { definition = option; break; }
            }
        }
        ActiveCommission active = new ActiveCommission(definition.id(), discipline, definition.event(), definition.target(),
                definition.amount(), 0, definition.guildProgress(), trial, sourceOutpost);
        save(player, new GuildPlayerData(current.playerId(), current.completedOutposts(), current.unlockedTechniques(),
                current.miningProgress(), current.forestryProgress(), Optional.of(active)));
    }

    public void trackBlock(ServerPlayer player, BlockState state) {
        GuildPlayerData current = data(player);
        if (current.activeCommission().isEmpty()) return;
        ActiveCommission active = current.activeCommission().get();
        if (!"break_block".equals(active.event()) || !matches(state, active.target())) return;
        replaceCommission(player, current, active.advance(1));
    }

    public void trackCraft(ServerPlayer player, ItemStack stack) {
        GuildPlayerData current = data(player);
        if (current.activeCommission().isEmpty()) return;
        ActiveCommission active = current.activeCommission().get();
        if (!"craft_item".equals(active.event())) return;
        if (!matches(stack, active.target())) return;
        replaceCommission(player, current, active.advance(stack.getCount()));
    }

    private void collect(ServerPlayer player) {
        GuildPlayerData current = data(player);
        if (current.activeCommission().isEmpty() || !current.activeCommission().get().complete()) return;
        ActiveCommission active = current.activeCommission().get();
        List<String> unlocks = new ArrayList<>(current.unlockedTechniques());
        int mining = current.miningProgress(), forestry = current.forestryProgress();
        if (active.trial()) {
            if (!unlocks.contains(technique(active.discipline()))) unlocks.add(technique(active.discipline()));
        } else {
            if (active.discipline() == GuildDiscipline.MINING) mining += active.guildProgress(); else forestry += active.guildProgress();
            ItemStack reward = new ItemStack(Items.EMERALD, 3 + RANDOM.nextInt(6));
            if (!player.getInventory().add(reward)) player.drop(reward, false);
        }
        save(player, new GuildPlayerData(current.playerId(), current.completedOutposts(), List.copyOf(unlocks),
                mining, forestry, Optional.empty()));
    }

    private void abandon(ServerPlayer player) {
        GuildPlayerData current = data(player);
        if (current.activeCommission().isEmpty()) return;
        save(player, new GuildPlayerData(current.playerId(), current.completedOutposts(), current.unlockedTechniques(),
                current.miningProgress(), current.forestryProgress(), Optional.empty()));
    }

    public boolean unlocked(ServerPlayer player, String technique) { return data(player).unlockedTechniques().contains(technique); }
    public int progress(ServerPlayer player, GuildDiscipline discipline) { return data(player).progress(discipline); }
    public boolean canUseTechnique(ServerPlayer player, String technique, GuildDiscipline discipline, int requiredProgress) {
        GuildPlayerData current = data(player);
        if (current.progress(discipline) < requiredProgress) return false;
        if (current.unlockedTechniques().contains("locked:" + technique)) return false;
        if ("forests_grace".equals(technique) && current.unlockedTechniques().contains("locked:reforestation")) return false;
        if (current.unlockedTechniques().contains(technique)) return true;
        if ("forests_grace".equals(technique)) return current.unlockedTechniques().contains("reforestation");
        if ("tree_feller".equals(technique)) return current.unlockedTechniques().contains("tree_capacitor");
        if ("vein_miner_i".equals(technique)) return current.unlockedTechniques().contains("vein_miner")
                || current.unlockedTechniques().contains("vein_miner_1");
        if ("vein_miner_ii".equals(technique)) return current.unlockedTechniques().contains("vein_miner_2");
        // Existing progression saves stored one discipline unlock and derived later techniques from rank.
        return current.unlockedTechniques().contains(discipline == GuildDiscipline.MINING ? "vein_miner" : "tree_capacitor");
    }
    public GuildPlayerData playerData(ServerPlayer player) { return data(player); }

    public void resetAll(ServerPlayer player) {
        save(player, GuildPlayerData.empty(player.getUUID()));
    }

    public void reset(ServerPlayer player, GuildDiscipline discipline) {
        GuildPlayerData current = data(player);
        List<String> unlocks = current.unlockedTechniques().stream()
                .filter(id -> !belongsToDiscipline(id, discipline)).toList();
        List<String> outposts = current.completedOutposts().stream()
                .filter(entry -> !entry.endsWith("=" + discipline.dataId())).toList();
        Optional<ActiveCommission> commission = current.activeCommission()
                .filter(active -> active.discipline() != discipline);
        save(player, new GuildPlayerData(current.playerId(), outposts, unlocks,
                discipline == GuildDiscipline.MINING ? 0 : current.miningProgress(),
                discipline == GuildDiscipline.FORESTRY ? 0 : current.forestryProgress(), commission));
    }

    public void setRank(ServerPlayer player, GuildDiscipline discipline, int progress) {
        GuildPlayerData current = data(player);
        List<String> unlocks = new ArrayList<>(current.unlockedTechniques());
        String legacyUnlock = technique(discipline);
        if (progress >= TRIAL_PROGRESS) {
            if (!unlocks.contains(legacyUnlock)) unlocks.add(legacyUnlock);
        } else {
            unlocks.removeIf(id -> belongsToDiscipline(id, discipline));
        }
        save(player, new GuildPlayerData(current.playerId(), current.completedOutposts(), List.copyOf(unlocks),
                discipline == GuildDiscipline.MINING ? progress : current.miningProgress(),
                discipline == GuildDiscipline.FORESTRY ? progress : current.forestryProgress(), current.activeCommission()));
    }

    public boolean unlockTechnique(ServerPlayer player, String technique) {
        GuildPlayerData current = data(player);
        List<String> unlocks = new ArrayList<>(current.unlockedTechniques());
        boolean changed = unlocks.remove("locked:" + technique);
        if ("forests_grace".equals(technique)) changed |= unlocks.remove("locked:reforestation");
        if (!unlocks.contains(technique)) { unlocks.add(technique); changed = true; }
        if (!changed) return false;
        save(player, new GuildPlayerData(current.playerId(), current.completedOutposts(), List.copyOf(unlocks),
                current.miningProgress(), current.forestryProgress(), current.activeCommission()));
        return true;
    }

    public boolean unlockTechniqueForAdmin(ServerPlayer player, String technique) {
        boolean changed = unlockTechnique(player, technique);
        GuildDiscipline discipline = loggingTechnique(technique) ? GuildDiscipline.FORESTRY : GuildDiscipline.MINING;
        int required = switch (technique) {
            case "tree_feller", "vein_miner_i" -> TRIAL_PROGRESS;
            case "woodsman", "tunneller" -> JOURNEYMAN_PROGRESS;
            case "canopy", "vein_miner_ii" -> EXPERT_PROGRESS;
            case "forests_grace", "rift_breaker" -> MASTER_PROGRESS;
            default -> 0;
        };
        if (progress(player, discipline) < required) {
            setRank(player, discipline, required);
            changed = true;
        }
        return changed;
    }

    private static boolean loggingTechnique(String technique) {
        return "tree_feller".equals(technique) || "woodsman".equals(technique)
                || "canopy".equals(technique) || "forests_grace".equals(technique);
    }

    public boolean lockTechnique(ServerPlayer player, String technique) {
        GuildPlayerData current = data(player);
        List<String> unlocks = new ArrayList<>(current.unlockedTechniques());
        boolean changed = unlocks.remove(technique);
        String marker = "locked:" + technique;
        if (!unlocks.contains(marker)) { unlocks.add(marker); changed = true; }
        save(player, new GuildPlayerData(current.playerId(), current.completedOutposts(), List.copyOf(unlocks),
                current.miningProgress(), current.forestryProgress(), current.activeCommission()));
        return true;
    }

    public boolean completeCommission(ServerPlayer player) {
        GuildPlayerData current = data(player);
        if (current.activeCommission().isEmpty()) return false;
        ActiveCommission active = current.activeCommission().get();
        replaceCommission(player, current, active.advance(active.required()));
        return true;
    }

    public boolean abandonCommission(ServerPlayer player) {
        if (data(player).activeCommission().isEmpty()) return false;
        abandon(player);
        return true;
    }

    public GuildDiscipline promote(ServerPlayer player) {
        GuildPlayerData current = data(player);
        GuildDiscipline discipline = current.activeCommission().map(ActiveCommission::discipline)
                .orElse(current.miningProgress() <= current.forestryProgress() ? GuildDiscipline.MINING : GuildDiscipline.FORESTRY);
        int progress = current.progress(discipline);
        int next = progress < TRIAL_PROGRESS ? TRIAL_PROGRESS : progress < JOURNEYMAN_PROGRESS ? JOURNEYMAN_PROGRESS
                : progress < EXPERT_PROGRESS ? EXPERT_PROGRESS : MASTER_PROGRESS;
        setRank(player, discipline, next);
        return discipline;
    }

    public void grantAll(ServerPlayer player) {
        GuildPlayerData current = data(player);
        Set<String> unlocks = new LinkedHashSet<>(current.unlockedTechniques());
        unlocks.removeIf(id -> id.startsWith("locked:"));
        unlocks.addAll(techniques(GuildDiscipline.FORESTRY));
        unlocks.addAll(techniques(GuildDiscipline.MINING));
        save(player, new GuildPlayerData(current.playerId(), current.completedOutposts(), List.copyOf(unlocks),
                MASTER_PROGRESS, MASTER_PROGRESS, current.activeCommission()));
    }

    public static List<String> techniques(GuildDiscipline discipline) {
        return discipline == GuildDiscipline.FORESTRY
                ? List.of("tree_capacitor", "tree_feller", "woodsman", "canopy", "reforestation", "forests_grace")
                : List.of("vein_miner", "vein_miner_1", "vein_miner_i", "tunneller", "vein_miner_2", "vein_miner_ii", "rift_breaker");
    }

    private static boolean belongsToDiscipline(String id, GuildDiscipline discipline) {
        String plain = id.startsWith("locked:") ? id.substring("locked:".length()) : id;
        return techniques(discipline).contains(plain);
    }
    private void replaceCommission(ServerPlayer p, GuildPlayerData d, ActiveCommission a) {
        save(p, new GuildPlayerData(d.playerId(), d.completedOutposts(), d.unlockedTechniques(), d.miningProgress(), d.forestryProgress(), Optional.of(a)));
    }
    private GuildPlayerData data(ServerPlayer p) { return saved(p.level().getServer()).get(p.getUUID()); }
    private void save(ServerPlayer p, GuildPlayerData d) { saved(p.level().getServer()).put(d); }
    private GuildSavedData saved(MinecraftServer server) { return server.getDataStorage().computeIfAbsent(GuildSavedData.TYPE); }
    private String outpostId(ServerPlayer p, BlockPos pos) { return p.level().dimension().identifier() + ":" + pos.asLong(); }
    private static String technique(GuildDiscipline d) { return d == GuildDiscipline.MINING ? "vein_miner" : "tree_capacitor"; }
    private static boolean completed(GuildPlayerData data, String outpost) {
        return data.completedOutposts().stream().anyMatch(entry -> entry.equals(outpost) || entry.startsWith(outpost + "="));
    }
    private static boolean hasChosen(GuildPlayerData data, GuildDiscipline discipline) {
        return data.completedOutposts().stream().anyMatch(entry -> entry.endsWith("=" + discipline.dataId()));
    }
    private static String outpostDiscipline(GuildPlayerData data, String outpost) {
        return data.completedOutposts().stream().filter(entry -> entry.startsWith(outpost + "="))
                .map(entry -> entry.substring(entry.indexOf('=') + 1)).findFirst().orElse("");
    }
    private static boolean matches(BlockState state, String target) {
        target = target.replace("crossroadscore:", "crossroaddimension:");
        Identifier id = Identifier.parse(target.startsWith("#") ? target.substring(1) : target);
        return target.startsWith("#") ? state.is(TagKey.create(Registries.BLOCK, id))
                : state.getBlock().builtInRegistryHolder().key().identifier().equals(id);
    }
    private static boolean matches(ItemStack stack, String target) {
        target = target.replace("crossroadscore:", "crossroaddimension:");
        Identifier id = Identifier.parse(target.startsWith("#") ? target.substring(1) : target);
        return target.startsWith("#") ? stack.is(TagKey.create(Registries.ITEM, id))
                : stack.getItem().builtInRegistryHolder().key().identifier().equals(id);
    }
}

package com.example.examplemod.encounter;

import com.example.examplemod.hearth.HearthSavedData;
import com.example.examplemod.realm.PocketRealmManager;
import com.example.examplemod.settlement.SettlementResident;
import com.example.examplemod.settlement.SettlementSavedData;
import com.example.examplemod.tanuki.TanukiEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** A single server-thread registration, ownership transfer, and serialized waiting state. */
final class TanukiRecruitment {
    private static final String RESIDENT_OWNER = "crossroaddimension:settlement_owner";
    private TanukiRecruitment() {}

    static void recruit(ServerPlayer player, TanukiEntity tanuki) {
        var server = player.level().getServer();
        var encounters = EncounterSavedData.get(server);
        if (tanuki.getPersistentData().getString(RESIDENT_OWNER).isPresent()) {
            feedback(player, "This Tanuki is already registered with a Settlement."); return;
        }
        var id = encounters.entityOwner(tanuki.getUUID());
        var encounter = id == null ? null : encounters.find(id);
        if (!tanuki.isAlive() || encounter == null || !encounter.type().equals(TanukiEncounter.TYPE)
                || encounter.state() != EncounterInstance.State.ACTIVE) {
            feedback(player, "Only Tanuki from an active bamboo encounter can be recruited."); return;
        }
        if (!encounter.owner().equals(player.getUUID())) {
            feedback(player, "Only the player who started this encounter can recruit its Tanuki."); return;
        }
        if (new PocketRealmManager().findRealm(player).isEmpty()) {
            feedback(player, "Settlement unavailable: establish your own Crossroad first."); return;
        }
        if (!HearthSavedData.get(player).foundationUnlocked(player.getUUID())) {
            feedback(player, "Settlement locked: unlock Settlement Foundation in Hearth Development."); return;
        }
        String residentId = "tanuki:" + tanuki.getUUID();
        var result = SettlementSavedData.register(player, new SettlementResident(residentId, "Tanuki", "Tanuki resident"));
        switch (result) {
            case FOUNDATION_LOCKED -> { feedback(player, "Settlement locked: unlock Settlement Foundation first."); return; }
            case FULL -> { feedback(player, "Settlement full: no resident capacity available."); return; }
            case DUPLICATE -> { feedback(player, "This Tanuki is already registered with your Settlement."); return; }
            case ADDED -> { }
        }
        com.example.examplemod.settlement.ResidentHomes.Home home;
        try {
            tanuki.setPersistenceRequired();
            tanuki.getPersistentData().putString(RESIDENT_OWNER, player.getUUID().toString());
            home = com.example.examplemod.settlement.ResidentHomeService.capture(player,tanuki,residentId);
        } catch (RuntimeException error) {
            tanuki.getPersistentData().remove(RESIDENT_OWNER);
            SettlementSavedData.remove(player,residentId);
            feedback(player,"Recruitment not completed: " + error.getMessage()); return;
        }
        // Store the complete identity/state before removing the physical source entity.
        com.example.examplemod.settlement.ResidentHomes.get(server).put(home);
        if (!EncounterManager.transferEntity(server,id,tanuki.getUUID())) {
            tanuki.getPersistentData().remove(RESIDENT_OWNER);
            SettlementSavedData.remove(player,residentId);
            feedback(player,"Recruitment could not complete; no resident was added.");return;
        }
        com.example.examplemod.util.MagicalPoof.play(player.level(),tanuki.position());
        tanuki.discard();
        feedback(player,"Tanuki recruited! Needs a Home: select this resident in Hearth Settlement, choose Assign Home, and use the token on a bed.");
    }
    private static void feedback(ServerPlayer player, String message) {
        player.sendSystemMessage(Component.literal(message));
    }
}

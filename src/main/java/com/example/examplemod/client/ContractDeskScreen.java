package com.example.examplemod.client;

import com.example.examplemod.CrossroadDimension;
import com.example.examplemod.network.GuildDeskActionPayload;
import com.example.examplemod.network.OpenGuildDeskPayload;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

public final class ContractDeskScreen extends Screen {
    private static final int GUI_WIDTH = 176;
    private static final int GUI_HEIGHT = 166;
    private static final int TEXT_COLOR = 0xFF3F321F;
    private static final int DISABLED_COLOR = 0xFF7A746B;
    private static final int TITLE_X = 34, TITLE_Y = 4, TITLE_WIDTH = 108, TITLE_HEIGHT = 23;
    private static final int PAGE_X = 58, PAGE_Y = 46, PAGE_WIDTH = 110, PAGE_HEIGHT = 21;
    private static final int DESCRIPTION_X = 58, DESCRIPTION_Y = 71, DESCRIPTION_WIDTH = 110, DESCRIPTION_HEIGHT = 43;
    private static final int BUTTON_X = 58, BUTTON_Y = 121, BUTTON_WIDTH = 110, BUTTON_HEIGHT = 30;
    private static final int LOGGING_X = 16, LOGGING_Y = 47, PROFESSION_SIZE = 30;
    private static final int MINING_X = 16, MINING_Y = 82;

    private final OpenGuildDeskPayload payload;
    private ContractDeskPage page;
    private String selectedDiscipline;

    public ContractDeskScreen(OpenGuildDeskPayload payload) {
        super(Component.translatable("screen.crossroaddimension.contract_desk"));
        this.payload = payload;
        this.selectedDiscipline = payload.outpostDiscipline();
        this.page = determinePage(payload);
    }

    private static ContractDeskPage determinePage(OpenGuildDeskPayload payload) {
        if (payload.hasCommission()) {
            if (payload.commissionComplete()) return ContractDeskPage.REWARD;
            return payload.activeAtThisOutpost() ? ContractDeskPage.QUEST : ContractDeskPage.ABANDON;
        }
        if (!payload.completedOutpost()) return ContractDeskPage.FIRST_VISIT;
        if (payload.veinMiner() && payload.treeCapacitor()) return ContractDeskPage.CLOSE;
        return ContractDeskPage.COMMISSION;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        extractTransparentBackground(graphics);
        int left = (width - GUI_WIDTH) / 2;
        int top = (height - GUI_HEIGHT) / 2;
        renderArtwork(graphics, left, top);
        renderCentered(graphics, Component.translatable("screen.crossroaddimension.contract_desk"), left + TITLE_X, top + TITLE_Y, TITLE_WIDTH, TITLE_HEIGHT, TEXT_COLOR);
        renderCentered(graphics, pageTitle(), left + PAGE_X, top + PAGE_Y, PAGE_WIDTH, PAGE_HEIGHT, TEXT_COLOR);
        renderDescription(graphics, description(), left + DESCRIPTION_X, top + DESCRIPTION_Y, DESCRIPTION_WIDTH, DESCRIPTION_HEIGHT);
        renderCentered(graphics, buttonLabel(), left + BUTTON_X, top + BUTTON_Y, BUTTON_WIDTH, BUTTON_HEIGHT,
                actionEnabled() ? TEXT_COLOR : DISABLED_COLOR);
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    private void renderArtwork(GuiGraphicsExtractor graphics, int left, int top) {
        switch (page) {
            case FIRST_VISIT -> {
                blit(graphics, "first_visit/first_visit", left, top);
                if (!selectedDiscipline.isEmpty()) blit(graphics, "first_visit/first_visit_" + artworkDiscipline(), left, top);
            }
            case COMMISSION -> {
                blit(graphics, "commission/base_lvl/commission_logging_" + commissionLevel(), left, top);
                if (isMining()) blit(graphics, "commission/commission_mining", left, top);
            }
            case QUEST, ABANDON -> {
                blit(graphics, "quest/level/quest_" + questLevel(), left, top);
                blit(graphics, "quest/head/quest_" + artworkDiscipline(), left, top);
            }
            case REWARD -> blit(graphics, "reward/quest_complete", left, top);
            case PROMOTION -> blit(graphics, "promotion/promotion", left, top);
            case CLOSE -> blit(graphics, "close/base", left, top);
            case DAY_OFF -> blit(graphics, "day_off/day_off", left, top);
        }
    }

    private void blit(GuiGraphicsExtractor graphics, String path, int left, int top) {
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED,
                Identifier.fromNamespaceAndPath(CrossroadDimension.MODID, "gui/contract_desk/" + path),
                left, top, GUI_WIDTH, GUI_HEIGHT);
    }

    private void renderCentered(GuiGraphicsExtractor graphics, Component text, int x, int y, int boxWidth, int boxHeight, int color) {
        int textY = y + (boxHeight - font.lineHeight) / 2;
        graphics.centeredText(font, text, x + boxWidth / 2, textY, color);
    }

    private void renderDescription(GuiGraphicsExtractor graphics, Component text, int x, int y, int boxWidth, int boxHeight) {
        List<net.minecraft.util.FormattedCharSequence> lines = font.split(text, boxWidth);
        int maxLines = Math.max(1, boxHeight / font.lineHeight);
        if (lines.size() > maxLines) lines = lines.subList(0, maxLines);
        int startY = y + Math.max(0, (boxHeight - lines.size() * font.lineHeight) / 2);
        for (int i = 0; i < lines.size(); i++) {
            graphics.centeredText(font, lines.get(i), x + boxWidth / 2, startY + i * font.lineHeight, TEXT_COLOR);
        }
    }

    private Component pageTitle() {
        return switch (page) {
            case FIRST_VISIT -> Component.literal(selectedDiscipline.isEmpty() ? "Choose Discipline" : disciplineName());
            case COMMISSION -> Component.literal(disciplineName());
            case QUEST, ABANDON -> Component.literal("Current Commission");
            case REWARD -> Component.literal("Quest Complete");
            case PROMOTION -> Component.literal("Promotion");
            case DAY_OFF -> Component.literal("Day Off");
            case CLOSE -> Component.literal("Training Complete");
        };
    }

    private Component description() {
        return switch (page) {
            case FIRST_VISIT -> Component.literal(selectedDiscipline.isEmpty()
                    ? "Choose the discipline this Outpost will teach you. This choice is permanent."
                    : isMining() ? "Train with the Mining Guild and work toward the Vein Miner technique."
                    : "Train with the Forestry Guild and work toward the Tree Capacitor technique.");
            case COMMISSION -> Component.literal("New " + disciplineName() + " work is available. Complete it to earn emeralds and Guild XP.");
            case QUEST -> questDescription();
            case ABANDON -> Component.literal("This commission belongs to another Outpost. Abandon it without losing Guild XP or learned techniques?");
            case REWARD -> payload.trial()
                    ? Component.literal("Trial complete. Collect your permanent technique unlock.")
                    : Component.literal("Reward: 3-8 Emeralds\nGuild XP: +" + payload.commissionGuildProgress());
            case PROMOTION -> Component.literal("Your Guild rank has increased. New training is now available.");
            case CLOSE -> Component.literal("You have learned everything available from this Quartermaster. Seek another Guild Outpost.");
            case DAY_OFF -> Component.literal("No work is available today. Return on the next Minecraft day.");
        };
    }

    private Component buttonLabel() {
        return Component.literal(switch (page) {
            case FIRST_VISIT -> "Accept";
            case COMMISSION -> "Accept Commission";
            case QUEST, DAY_OFF -> "Close";
            case ABANDON -> "Abandon Commission";
            case REWARD -> "Collect Reward";
            case PROMOTION -> "Continue";
            case CLOSE -> "OK";
        });
    }

    private boolean actionEnabled() {
        return page != ContractDeskPage.FIRST_VISIT || !selectedDiscipline.isEmpty();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() != 0) return super.mouseClicked(event, doubleClick);
        int left = (width - GUI_WIDTH) / 2;
        int top = (height - GUI_HEIGHT) / 2;
        double localX = event.x() - left;
        double localY = event.y() - top;
        if (page == ContractDeskPage.FIRST_VISIT) {
            if (inside(localX, localY, LOGGING_X, LOGGING_Y, PROFESSION_SIZE, PROFESSION_SIZE)) {
                selectedDiscipline = "mining";
                return true;
            }
            if (inside(localX, localY, MINING_X, MINING_Y, PROFESSION_SIZE, PROFESSION_SIZE)) {
                selectedDiscipline = "logging";
                return true;
            }
        }
        if (inside(localX, localY, BUTTON_X, BUTTON_Y, BUTTON_WIDTH, BUTTON_HEIGHT) && actionEnabled()) {
            performAction();
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    private void performAction() {
        switch (page) {
            case FIRST_VISIT -> send("choose_" + (isMining() ? "mining" : "forestry"));
            case COMMISSION -> send("accept_" + (isMining() ? "mining" : "forestry"));
            case QUEST, DAY_OFF, CLOSE -> onClose();
            case ABANDON -> send("abandon");
            case REWARD -> send("collect");
            case PROMOTION -> {
                if (canLearnAnotherDiscipline()) {
                    selectedDiscipline = "";
                    page = ContractDeskPage.FIRST_VISIT;
                } else {
                    page = ContractDeskPage.CLOSE;
                }
            }
        }
    }

    private void send(String action) {
        ClientPacketDistributor.sendToServer(new GuildDeskActionPayload(payload.desk(), action));
    }

    private String artworkDiscipline() { return isMining() ? "mining" : "logging"; }
    private boolean isMining() { return "mining".equals(activeDiscipline()); }
    private String activeDiscipline() {
        if (!selectedDiscipline.isEmpty()) return selectedDiscipline;
        if (!payload.commissionDiscipline().isEmpty()) return payload.commissionDiscipline();
        if (!payload.outpostDiscipline().isEmpty()) return payload.outpostDiscipline();
        return payload.miningProgress() >= payload.forestryProgress() ? "mining" : "logging";
    }
    private String disciplineName() { return isMining() ? "Mining" : "Logging"; }
    private int disciplineProgress() { return isMining() ? payload.miningProgress() : payload.forestryProgress(); }
    private String commissionLevel() {
        int progress = disciplineProgress();
        int rankStart;
        int nextPromotion;
        if (progress < 100) { rankStart = 0; nextPromotion = 100; }
        else if (progress < 250) { rankStart = 100; nextPromotion = 250; }
        else if (progress < 500) { rankStart = 250; nextPromotion = 500; }
        else if (progress < 1000) { rankStart = 500; nextPromotion = 1000; }
        else { rankStart = 1000; nextPromotion = 1000; }
        double percent = nextPromotion == rankStart ? 100.0
                : Mth.clamp((progress - rankStart) * 100.0 / (nextPromotion - rankStart), 0.0, 100.0);
        String[] names = {"0", "12.5", "25", "37.5", "50", "62.5", "75", "87.5", "100"};
        int index = Math.min(names.length - 1, (int)Math.floor(percent / 12.5));
        return names[index];
    }
    private boolean canLearnAnotherDiscipline() {
        return isMining() ? !payload.treeCapacitor() : !payload.veinMiner();
    }
    private int questLevel() {
        if (payload.commissionRequired() <= 0) return 0;
        int percent = payload.commissionProgress() * 100 / payload.commissionRequired();
        return Mth.clamp((percent / 10) * 10, 0, 90);
    }
    private String objectiveName() {
        String id = payload.commissionId().replace('_', ' ');
        if (id.startsWith("trial ")) return disciplineName() + " Trial";
        String[] words = id.split(" ");
        StringBuilder result = new StringBuilder();
        for (String word : words) {
            if (word.chars().allMatch(Character::isDigit)) continue;
            if (!result.isEmpty()) result.append(' ');
            result.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return result.toString();
    }
    private Component questDescription() {
        String objective;
        if (payload.trial()) {
            objective = isMining() ? "Mine stone, deepslate, or ore." : "Chop logs of any kind.";
        } else {
            objective = objectiveName() + ".";
        }
        return Component.literal(objective + "\nProgress: " + payload.commissionProgress() + " / " + payload.commissionRequired());
    }
    private static boolean inside(double x, double y, int left, int top, int width, int height) {
        return x >= left && x < left + width && y >= top && y < top + height;
    }
    @Override public boolean isPauseScreen() { return false; }
    @Override public boolean isInGameUi() { return true; }
}

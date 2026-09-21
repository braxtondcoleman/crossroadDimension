package com.example.examplemod.client;

import com.example.examplemod.network.OpenHearthPayload;

import java.util.List;

import net.minecraft.client.gui.GuiGraphicsExtractor;

import net.minecraft.client.gui.components.Button;

import net.minecraft.client.gui.screens.Screen;

import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;

import net.minecraft.network.chat.Component;

import net.minecraft.util.Mth;

/** Client graph navigation; the single free Development unlock is confirmed by the server. */

public final class HearthScreen extends Screen {

    private static final int CARD_W = 168, CARD_H = 56;

    private static final int GOLD = 0xFFE4C36A, GREEN = 0xFF84CBA4, MUTED = 0xFF9DA9B8;

    private final List<HearthTree.Node> nodes;

    private final HearthNavigation navigation;
    private boolean foundationUnlocked, unlockPending;
    private Button unlockButton, assignHomeButton, partnerButton, refreshButton;
    private final java.util.List<com.example.examplemod.settlement.SettlementResident> residents;
    // Opaque handoff to the existing travel UI; Hearth does not interpret realm state.
    private final java.util.Optional<com.example.examplemod.network.OpenCrystalMenuPayload> travelMenu;

    private double panX, panY, zoom = 1;
    private double targetX, targetY, targetZoom = 1;
    private long lastFrame;
    private boolean initialized;

    private int graphRight, graphBottom, panelLeft, detailScroll;

    private boolean panning, moved;
    private boolean pointerMode = true;

    private double pressX, pressY, startPanX, startPanY;

    public HearthScreen(OpenHearthPayload snapshot) {

        super(Component.literal("Hearth"));

        nodes = new java.util.ArrayList<>(HearthTree.nodes(snapshot));
        residents = new java.util.ArrayList<>(snapshot.residents());
        travelMenu = snapshot.travelMenu();
        foundationUnlocked = snapshot.settlementFoundation();

        navigation = new HearthNavigation(nodes);

    }

    @Override protected void init() {

        panelLeft = width - Math.min(200, Math.max(130, width / 3));

        graphRight = panelLeft - 10;

        graphBottom = height - 36;

        addRenderableWidget(Button.builder(Component.literal("Fit tree"), b -> fitTree()).bounds(12, height - 26, 66, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Overview"), b -> overview()).bounds(82, height - 26, 70, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Back"), b -> back()).bounds(width - 66, height - 26, 54, 20).build());

        unlockButton = addRenderableWidget(Button.builder(Component.literal("Unlock free [U]"), b -> unlockFoundation())
                .bounds(panelLeft + 8, graphBottom - 24, width - panelLeft - 26, 20).build());
        unlockButton.visible = false;
        assignHomeButton = addRenderableWidget(Button.builder(Component.literal("Assign Home [U]"), b -> assignHome())
                .bounds(panelLeft + 8, graphBottom - 24, width - panelLeft - 26, 20).build());
        assignHomeButton.visible = false;
        partnerButton = addRenderableWidget(Button.builder(Component.literal("Start Trader II [U]"), b -> partnerAction(true))
                .bounds(panelLeft + 8, graphBottom - 24, width - panelLeft - 26, 20).build());
        refreshButton = addRenderableWidget(Button.builder(Component.literal("Refresh room [R]"), b -> partnerAction(false))
                .bounds(panelLeft + 8, graphBottom - 48, width - panelLeft - 26, 20).build());
        partnerButton.visible=false;refreshButton.visible=false;
        fitTree();
        if (!initialized) { panX = targetX; panY = targetY; zoom = targetZoom; initialized = true; }
        lastFrame = System.nanoTime();

    }

    public void fitTree() {
        boolean overview = navigation.view() == HearthNavigation.View.OVERVIEW;
        boolean development = navigation.view() == HearthNavigation.View.DEVELOPMENT;
        boolean settlement = navigation.view() == HearthNavigation.View.SETTLEMENT;
        if (settlement) {
            var visible = nodes.stream().filter(navigation::visible).toList();
            int minX=visible.stream().mapToInt(HearthTree.Node::x).min().orElse(0)-90;
            int maxX=visible.stream().mapToInt(HearthTree.Node::x).max().orElse(0)+90;
            int minY=visible.stream().mapToInt(HearthTree.Node::y).min().orElse(-180)-35;
            int maxY=visible.stream().mapToInt(HearthTree.Node::y).max().orElse(-90)+35;
            targetZoom=Math.max(0.2,Math.min(1,Math.min((graphRight-36.0)/(maxX-minX),(graphBottom-66.0)/(maxY-minY))));
            targetX=(12+graphRight)/2.0-(minX+maxX)/2.0*targetZoom;
            targetY=(44+graphBottom)/2.0-(minY+maxY)/2.0*targetZoom;
            panning=false;return;
        }
        targetZoom = Math.max(0.20, Math.min(overview ? 0.8 : 1,
                Math.min((graphRight - 36) / (overview ? 680.0 : development || settlement ? 200.0 : 432.0),
                        (graphBottom - 66) / (overview ? 260.0 : development || settlement ? 170.0 : 530.0))));
        targetX = (12 + graphRight) / 2.0 - (development ? 240 * targetZoom : 0);
        targetY = (44 + graphBottom) / 2.0 - (overview ? 0 : settlement ? -135 : development ? 45 : 315) * targetZoom;
        panning = false;
    }

    /** Shared actions used by pointer, keyboard, and future controller bindings. */
    public void moveFocus(int dx, int dy) {
        if (navigation.move(dx, dy)) { detailScroll = 0; revealFocus(); }
    }

    public void activate() {
        if (homeDetails()) { assignHome(); return; }
        if (upgradeAvailable()) { partnerAction(true); return; }
        if (navigation.view() == HearthNavigation.View.OVERVIEW
                && navigation.focused().id().equals("realm_travel") && travelMenu.isPresent()) {
            minecraft.setScreen(new CrossroadsCrystalScreen(travelMenu.get(), this));
            return;
        }
        var oldView = navigation.view();
        navigation.activate();
        detailScroll = 0;
        if (oldView != navigation.view()) focusBranch();
    }

    private boolean foundationDetails() {
        return navigation.detailsOpen() && navigation.focused().id().equals("settlement_foundation");
    }

    /** Shared keyboard/button action. No optimistic unlock or client-supplied progression state. */
    public void unlockFoundation() {
        if (homeDetails()) { assignHome(); return; }
        if (upgradeAvailable()) { partnerAction(true); return; }
        if (!foundationDetails() || foundationUnlocked || unlockPending) return;
        unlockPending = true;
        net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(
                new com.example.examplemod.network.UnlockSettlementFoundationPayload());
    }

    private com.example.examplemod.settlement.SettlementResident residentDetails() {
        if(!navigation.detailsOpen())return null;
        return residents.stream().filter(r -> ("resident:"+r.id()).equals(navigation.focused().id())).findFirst().orElse(null);
    }
    private boolean upgradeAvailable() { var r=residentDetails();return r!=null && r.partnerAction().equals("AVAILABLE"); }
    public void partnerAction(boolean start) {
        var r=residentDetails();if(r==null || r.partnerAction().equals("NONE") || (start && !upgradeAvailable()))return;
        net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(new com.example.examplemod.network.PartnerActionPayload(r.id(),start));
    }
    private boolean homeDetails() {
        return navigation.detailsOpen() && residents.stream().anyMatch(r -> ("resident:"+r.id()).equals(navigation.focused().id()) && r.homeStatus().equals("NEEDS_HOME"));
    }
    public void assignHome() {
        if (!homeDetails()) return;
        String id=navigation.focused().id().substring("resident:".length());
        net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(new com.example.examplemod.network.AssignResidentHomePayload(id));
        onClose();
    }
    public void updateHome(com.example.examplemod.network.ResidentHomeStatePayload payload) {
        for(int i=0;i<residents.size();i++) if(residents.get(i).id().equals(payload.resident())) {
            var r=residents.get(i);
            var updated=new com.example.examplemod.settlement.SettlementResident(r.id(),r.name(),r.service(),payload.status(),payload.info(),payload.action());
            residents.set(i,updated);var node=HearthTree.residentNode(updated,i);
            for(int j=0;j<nodes.size();j++) if(nodes.get(j).id().equals(node.id())) nodes.set(j,node);
            navigation.updateNode(node);break;
        }
    }
    public void updateFoundation(boolean unlocked) {
        foundationUnlocked = unlocked;
        navigation.setSettlementUnlocked(unlocked);
        unlockPending = false;
    }

    private boolean unlocked(HearthTree.Node node) {
        return node.id().equals("settlement_foundation") || node.id().equals("settlement") ? foundationUnlocked : node.unlocked();
    }

    private String details(HearthTree.Node node) {
        if (node.id().equals("settlement") && !foundationUnlocked)
            return "Unlock Settlement Foundation in Development to access your settlement.";
        return node.details();
    }

    public void back() {
        var oldView = navigation.view();
        if (navigation.back()) { onClose(); return; }
        detailScroll = 0;
        if (oldView != navigation.view()) fitTree();
    }

    public void overview() { navigation.overview(); detailScroll = 0; fitTree(); }
    public void scrollDetails(int amount) { detailScroll = Math.max(0, detailScroll + amount); }
    public void zoomBy(double steps) { zoomAt(steps, (12 + graphRight) / 2.0, (44 + graphBottom) / 2.0); }

    private void focusBranch() {
        panning = false;
        targetZoom = Math.max(0.25, Math.min(1.15, Math.min((graphRight - 36) / 200.0, (graphBottom - 66) / 90.0)));
        targetX = (12 + graphRight) / 2.0 - navigation.focused().x() * targetZoom;
        targetY = (44 + graphBottom) / 2.0 - navigation.focused().y() * targetZoom;
    }

    /** Follow only outside a comfortable viewport region; keep explicit/transition zoom intact. */
    private void revealFocus() {
        panning = false;
        targetX = visibleOffset(targetX, navigation.focused().x(), CARD_W / 2.0 + 4,
                12, graphRight, targetZoom);
        targetY = visibleOffset(targetY, navigation.focused().y(), CARD_H / 2.0 + 4,
                44, graphBottom, targetZoom);
    }

    private static double visibleOffset(double offset, double position, double halfSize,
                                        double low, double high, double scale) {
        double margin = Math.min(24, (high - low) * 0.1);
        double minCenter = low + margin + halfSize * scale;
        double maxCenter = high - margin - halfSize * scale;
        double center = offset + position * scale;
        // An oversized card cannot fit at this zoom: center it without overriding the user's zoom.
        double desired = minCenter > maxCenter ? (low + high) / 2
                : Mth.clamp(center, minCenter, maxCenter);
        return offset + desired - center;
    }

    private void zoomAt(double steps, double x, double y) {
        double next = Mth.clamp(zoom * Math.pow(1.15, steps), 0.20, 2.0);
        panX = x - (x - panX) * next / zoom;
        panY = y - (y - panY) * next / zoom;
        zoom = next;
        stopCamera();
    }

    private void stopCamera() { targetX = panX; targetY = panY; targetZoom = zoom; }

    private void easeCamera() {
        long now = System.nanoTime();
        double dt = Math.min(0.05, Math.max(0, (now - lastFrame) / 1_000_000_000.0));
        lastFrame = now;
        double amount = 1 - Math.exp(-12 * dt);
        panX += (targetX - panX) * amount;
        panY += (targetY - panY) * amount;
        zoom += (targetZoom - zoom) * amount;
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {

        easeCamera();
        g.fill(0, 0, width, height, 0xF2101721);

        g.text(font, "HEARTH", 14, 10, GOLD);

        g.text(font, navigation.view() == HearthNavigation.View.OVERVIEW ? "Overview / Select a branch"
                : navigation.view() == HearthNavigation.View.SETTLEMENT ? "Hearth > Settlement"
                : navigation.view() == HearthNavigation.View.DEVELOPMENT ? "Hearth > Development" : "Hearth > Guild", 14, 25, MUTED);

        g.fill(12, 43, graphRight, graphBottom, 0xFF161F2A);

        g.enableScissor(12, 44, graphRight, graphBottom);

        g.pose().pushMatrix();

        g.pose().translate((float) panX, (float) panY);

        g.pose().scale((float) zoom, (float) zoom);

        for (var node : nodes) {

            if (!navigation.visible(node) || node.parent().isEmpty()) continue;

            var parent = nodes.stream().filter(n -> n.id().equals(node.parent())).findFirst().orElseThrow();

            if (!navigation.visible(parent)) continue;
            int color = unlocked(node) ? 0xFF568C77 : 0xFF465264;

            if (parent.y() == node.y()) {
                g.fill(Math.min(parent.x(), node.x()) + CARD_W / 2, node.y() - 1,
                        Math.max(parent.x(), node.x()) - CARD_W / 2, node.y() + 1, color);
                continue;
            }
            int direction = node.y() > parent.y() ? 1 : -1;
            int y1 = parent.y() + direction * CARD_H / 2, y2 = node.y() - direction * CARD_H / 2;

            int middle = (y1 + y2) / 2;

            g.fill(parent.x() - 1, Math.min(y1, middle), parent.x() + 1, Math.max(y1, middle) + 1, color);

            g.fill(Math.min(parent.x(), node.x()) - 1, middle - 1, Math.max(parent.x(), node.x()) + 1, middle + 1, color);

            g.fill(node.x() - 1, Math.min(middle, y2), node.x() + 1, Math.max(middle, y2) + 1, color);

        }

        HearthTree.Node hover = pointerMode && insideGraph(mouseX, mouseY) ? hit(mouseX, mouseY) : null;

        for (var node : nodes) {

            if (!navigation.visible(node)) continue;
            int x = node.x() - CARD_W / 2, y = node.y() - CARD_H / 2;

            int edge = node == navigation.focused() ? GOLD : node == hover ? 0xFFDCE6F2 : unlocked(node) ? GREEN : 0xFF637086;

            if (node == navigation.focused()) {
                g.fill(x - 4, y - 4, x + CARD_W + 4, y + CARD_H + 4, GOLD);
                g.fill(x - 2, y - 2, x + CARD_W + 2, y + CARD_H + 2, 0xFF101721);
            }
            g.fill(x - 1, y - 1, x + CARD_W + 1, y + CARD_H + 1, edge);

            g.fill(x + 1, y + 1, x + CARD_W - 1, y + CARD_H - 1, unlocked(node) ? 0xFF203A37 : 0xFF222B39);

            g.item(node.icon(), x + 8, y + 9);

            g.text(font, node.title(), x + 30, y + 9, unlocked(node) ? 0xFFF0E8D6 : 0xFFB6BECC);

            g.text(font, node.subtitle(), x + 8, y + 27, MUTED);

            g.text(font, node.id().equals("settlement") ? (foundationUnlocked ? "BRANCH" : "LOCKED") : node.id().equals("settlement_foundation") ? (foundationUnlocked ? "UNLOCKED" : "AVAILABLE") : node.parent().isEmpty() || node.id().equals("guild") || node.id().equals("realm_travel") || node.id().equals("development") || node.id().equals("logging") || node.id().equals("mining")

                    ? "BRANCH" : unlocked(node) ? "UNLOCKED" : "LOCKED", x + 8, y + 41, unlocked(node) ? GREEN : MUTED);

        }

        g.pose().popMatrix();

        g.disableScissor();

        drawDetails(g);



        super.extractRenderState(g, mouseX, mouseY, partialTick);

        if (hover != null && !panning) {

            String text = hover.title() + " - " + hover.subtitle() + "\n" + details(hover);

            g.setTooltipForNextFrame(font, font.split(Component.literal(text), Math.min(240, width - 24)), mouseX, mouseY);

        }

    }

    private void drawDetails(GuiGraphicsExtractor g) {

        int right = width - 10, textWidth = right - panelLeft - 16;

        g.fill(panelLeft, 43, right, graphBottom, 0xFF1D2734);

        unlockButton.visible = foundationDetails();
        unlockButton.active = !foundationUnlocked && !unlockPending;
        unlockButton.setMessage(Component.literal(foundationUnlocked ? "UNLOCKED" : "Unlock free [U]"));
        assignHomeButton.visible = homeDetails();
        var resident=residentDetails();
        boolean partner=resident!=null && !resident.partnerAction().equals("NONE");
        refreshButton.visible=partner;
        partnerButton.visible=partner && !homeDetails() && !resident.partnerAction().equals("ACTIVE") && !resident.partnerAction().equals("INACTIVE");
        partnerButton.active=upgradeAvailable();
        partnerButton.setMessage(Component.literal(resident!=null && resident.partnerAction().equals("WORKING")?"Working...":"Start Trader II [U]"));
        int detailBottom = partner ? graphBottom - 54 : foundationDetails() || homeDetails() ? graphBottom - 30 : graphBottom;
        g.enableScissor(panelLeft, 44, right, detailBottom);

        var selected = navigation.focused();
        String status = selected.id().equals("settlement_foundation")
                ? (foundationUnlocked ? "UNLOCKED" : "AVAILABLE") : unlocked(selected) ? "Available" : "Locked";

        String text = selected.title() + "\n" + selected.subtitle() + "\n\n"
                + (navigation.detailsOpen() ? status + "\n" + details(selected)
                    : navigation.view() == HearthNavigation.View.OVERVIEW
                        ? "Select a branch, then press Enter. Settlement requires Settlement Foundation."
                        : status + "\nPress Enter / Space for details.")
                + "\n\nArrows / WASD: focus\nEnter / Space: activate\nEsc / Backspace: back\nHome: overview\nF: fit tree\n+ / -: zoom\nPgUp / PgDn: read more"
                + "\n\nDrag: pan / Scroll: zoom\nClick node: activate\nReopen Hearth to refresh the roster.";

        var lines = font.split(Component.literal(text), textWidth);

        int maxScroll = Math.max(0, lines.size() * 11 - (detailBottom - 63));

        detailScroll = Mth.clamp(detailScroll, 0, maxScroll);

        int y = 53 - detailScroll;

        for (var line : lines) { g.text(font, line, panelLeft + 8, y, 0xFFE0E6ED); y += 11; }

        g.disableScissor();

    }

    private boolean insideGraph(double x, double y) { return x >= 12 && x < graphRight && y >= 44 && y < graphBottom; }

    private HearthTree.Node hit(double x, double y) {

        double localX = (x - panX) / zoom, localY = (y - panY) / zoom;

        for (var node : nodes) if (navigation.visible(node) && Math.abs(localX - node.x()) <= CARD_W / 2.0 && Math.abs(localY - node.y()) <= CARD_H / 2.0) return node;

        return null;

    }

    @Override public void mouseMoved(double x, double y) { pointerMode = true; super.mouseMoved(x, y); }

    @Override public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        pointerMode = true;

        if (event.button() == 0 && insideGraph(event.x(), event.y())) {

            stopCamera();
            panning = true; moved = false;

            pressX = event.x(); pressY = event.y(); startPanX = panX; startPanY = panY;

            return true;

        }

        return super.mouseClicked(event, doubleClick);

    }

    @Override public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {

        if (panning && event.button() == 0) {

            double x = event.x() - pressX, y = event.y() - pressY;

            if (x * x + y * y > 9) moved = true;

            if (moved) { panX = startPanX + x; panY = startPanY + y; stopCamera(); }

            return true;

        }

        return super.mouseDragged(event, dx, dy);

    }

    @Override public boolean mouseReleased(MouseButtonEvent event) {

        if (panning && event.button() == 0) {

            panning = false;

            if (!moved && insideGraph(event.x(), event.y())) {

                var node = hit(event.x(), event.y());

                if (node != null && navigation.focus(node.id())) { revealFocus(); activate(); }

            }

            return true;

        }

        return super.mouseReleased(event);

    }

    @Override public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {

        if (insideGraph(x, y)) {

            zoomAt(scrollY, x, y);

            return true;

        }

        if (x >= panelLeft && y >= 44 && y < graphBottom) { scrollDetails(-(int) (scrollY * 22)); return true; }

        return super.mouseScrolled(x, y, scrollX, scrollY);

    }

    @Override public boolean keyPressed(KeyEvent event) {
        pointerMode = false;
        switch (event.key()) {
            case GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_W -> moveFocus(0, -1);
            case GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_S -> moveFocus(0, 1);
            case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_A -> moveFocus(-1, 0);
            case GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_D -> moveFocus(1, 0);
            case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER, GLFW.GLFW_KEY_SPACE -> activate();
            case GLFW.GLFW_KEY_ESCAPE, GLFW.GLFW_KEY_BACKSPACE -> back();
            case GLFW.GLFW_KEY_HOME -> overview();
            case GLFW.GLFW_KEY_F -> fitTree();
            case GLFW.GLFW_KEY_U -> unlockFoundation();
            case GLFW.GLFW_KEY_R -> partnerAction(false);
            case GLFW.GLFW_KEY_EQUAL, GLFW.GLFW_KEY_KP_ADD -> zoomBy(1);
            case GLFW.GLFW_KEY_MINUS, GLFW.GLFW_KEY_KP_SUBTRACT -> zoomBy(-1);
            case GLFW.GLFW_KEY_PAGE_UP -> scrollDetails(-66);
            case GLFW.GLFW_KEY_PAGE_DOWN -> scrollDetails(66);
            default -> { return super.keyPressed(event); }
        }
        return true;
    }

    @Override public boolean isPauseScreen() { return false; }

    @Override public boolean isInGameUi() { return true; }

}


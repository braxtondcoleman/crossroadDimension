package com.example.examplemod.client;

import java.util.List;

/** Device-independent, client-only hierarchy and spatial focus. No progression writes. */
final class HearthNavigation {
    enum View { OVERVIEW, GUILD, DEVELOPMENT, SETTLEMENT }
    private List<HearthTree.Node> nodes;
    private View view = View.OVERVIEW;
    private HearthTree.Node focused;
    private boolean detailsOpen;
    private boolean settlementUnlocked;

    HearthNavigation(List<HearthTree.Node> nodes) {
        this.nodes = List.copyOf(nodes);
        focused = find("hearth");
        settlementUnlocked = nodes.stream().anyMatch(n -> n.id().equals("settlement") && n.unlocked());
    }

    void updateNode(HearthTree.Node replacement) {
        nodes = nodes.stream().map(n -> n.id().equals(replacement.id()) ? replacement : n).toList();
        if (focused.id().equals(replacement.id())) focused = replacement;
    }
    void setSettlementUnlocked(boolean unlocked) { settlementUnlocked = unlocked; }

    View view() { return view; }
    HearthTree.Node focused() { return focused; }
    boolean detailsOpen() { return detailsOpen; }
    boolean visible(HearthTree.Node node) {
        return switch (view) {
            case OVERVIEW -> node.id().equals("hearth") || node.id().equals("guild")
                    || node.id().equals("realm_travel") || node.id().equals("development") || node.id().equals("settlement");
            case SETTLEMENT -> node.id().equals("settlement") || node.id().equals("residents") || node.id().startsWith("resident:");
            case DEVELOPMENT -> node.id().equals("development") || node.id().equals("settlement_foundation");
            case GUILD -> !node.id().equals("hearth") && !node.id().equals("realm_travel")
                    && !node.id().equals("development") && !node.id().equals("settlement_foundation")
                    && !node.id().equals("settlement") && !node.id().equals("residents") && !node.id().startsWith("resident:");
        };
    }

    boolean focus(String id) {
        HearthTree.Node next = find(id);
        if (!visible(next)) return false;
        focused = next;
        detailsOpen = false;
        return true;
    }

    void activate() {
        if (view == View.OVERVIEW) {
            if (focused.id().equals("guild")) { view = View.GUILD; detailsOpen = false; }
            else if (focused.id().equals("development")) { view = View.DEVELOPMENT; detailsOpen = false; }
            else if (focused.id().equals("settlement")) {
                if (settlementUnlocked) { view = View.SETTLEMENT; detailsOpen = false; }
                else detailsOpen = true;
            }
            else if (focused.id().equals("realm_travel")) detailsOpen = true;
        } else detailsOpen = true;
    }

    /** True when Back at the outermost level should close the screen. */
    boolean back() {
        if (detailsOpen) { detailsOpen = false; return false; }
        if (view != View.OVERVIEW) { overview(); return false; }
        return true;
    }

    void overview() {
        String branch = view == View.SETTLEMENT ? "settlement" : view == View.DEVELOPMENT ? "development" : "guild";
        view = View.OVERVIEW; focused = find(branch); detailsOpen = false;
    }

    boolean move(int dx, int dy) {
        if (Math.abs(dx) + Math.abs(dy) != 1) return false;
        HearthTree.Node best = null;
        double bestScore = Double.POSITIVE_INFINITY;
        for (var candidate : nodes) {
            if (candidate == focused || !visible(candidate)) continue;
            int x = candidate.x() - focused.x(), y = candidate.y() - focused.y();
            int forward = x * dx + y * dy;
            int sideways = Math.abs(x * dy - y * dx);
            if (forward <= 0 || sideways > forward * 2) continue;
            boolean connected = candidate.parent().equals(focused.id()) || focused.parent().equals(candidate.id());
            // Vertical movement follows progression edges; horizontal movement favors the same row.
            double score = forward + sideways * 4.0 - (dy != 0 && connected ? 10000 : 0);
            if (score < bestScore || (score == bestScore && best != null && candidate.id().compareTo(best.id()) < 0)) {
                best = candidate; bestScore = score;
            }
        }
        return best != null && focus(best.id());
    }

    private HearthTree.Node find(String id) {
        return nodes.stream().filter(n -> n.id().equals(id)).findFirst().orElseThrow();
    }
}

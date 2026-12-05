package dev.chatgiveaway;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

public final class Widget {
    private Widget() {}

    public static void render(GuiGraphics g, Giveaway game) {
        if (!game.running) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui) return;
        Font font = mc.font;

        int w = 196, h = 72;
        int x = (g.guiWidth() - w) / 2, y = 6;
        int mid = x + w / 2;

        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFFB060FF);
        g.fill(x, y, x + w, y + h, 0xF0140A24);
        g.fill(x, y, x + w, y + 13, 0xFF4B1D7A);
        center(g, font, "§lGIVEAWAY  §e§lWIN " + Parse.format(game.prize), mid, y + 3, 0xFFFFFFFF);

        if (game.winner == null) {
            center(g, font, "Type in TikTok chat:", mid, y + 16, 0xFFCFC4E0);
            center(g, font, "§l!join YourName", mid, y + 26, 0xFFFFFF55);
            g.drawString(font, "Entries: " + game.size(), x + 5, y + 38, 0xFFFFFFFF, true);
            if (game.viewers >= 0) center(g, font, game.viewers + " watching", mid + 8, y + 38, 0xFFAAAAAA);
            center(g, font, game.notice, mid, y + 49, 0xFF55FF88);
        } else {
            center(g, font, "§lWINNER", mid, y + 17, 0xFF55FF88);
            center(g, font, "§l" + game.winner, mid, y + 30, 0xFFFFFF55);
            center(g, font, "Waiting for " + Parse.format(game.prize) + " payment...", mid, y + 45, 0xFFCFC4E0);
        }
        if (!game.lastPaid.isEmpty()) center(g, font, "✔ " + game.lastPaid, mid, y + 61, 0xFFFFAA33);
    }

    private static void center(GuiGraphics g, Font font, String s, int cx, int y, int color) {
        g.drawString(font, s, cx - font.width(s) / 2, y, color, true);
    }
}

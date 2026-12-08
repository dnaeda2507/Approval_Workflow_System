package com.cse351.workflow.gui;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.border.Border;
import javax.swing.border.TitledBorder;
import java.awt.Color;
import java.awt.Font;

/** Colors and small helpers shared by the GUI classes. */
final class Theme {

    static final Color HEADER_BG = new Color(0x1F2A44);
    static final Color HEADER_FG = Color.WHITE;
    static final Color HEADER_SUB = new Color(0xAAB4C8);
    static final Color HINT = new Color(0x7A8394);

    static final Color GREEN = new Color(0x2E7D32);
    static final Color GREEN_BG = new Color(0xE6F4EA);
    static final Color RED = new Color(0xC62828);
    static final Color RED_BG = new Color(0xFDE7E9);
    static final Color AMBER = new Color(0xA15C00);
    static final Color AMBER_BG = new Color(0xFFF4DC);
    static final Color BLUE = new Color(0x1A56A8);
    static final Color BLUE_BG = new Color(0xE5EEFB);
    static final Color GRAY = new Color(0x55606E);
    static final Color GRAY_BG = new Color(0xEEF0F3);

    private Theme() { }

    static Color statusFg(String status) {
        return switch (status) {
            case "APPROVED" -> GREEN;
            case "REJECTED" -> RED;
            case "SUBMITTED", "IN_REVIEW" -> AMBER;
            default -> GRAY;
        };
    }

    static Color statusBg(String status) {
        return switch (status) {
            case "APPROVED" -> GREEN_BG;
            case "REJECTED" -> RED_BG;
            case "SUBMITTED", "IN_REVIEW" -> AMBER_BG;
            default -> GRAY_BG;
        };
    }

    /** Titled border with a small grey hint naming the design pattern shown in that panel. */
    static void titled(JComponent c, String title, String patternHint) {
        String text = patternHint == null ? title : title + "   \u00b7  " + patternHint;
        TitledBorder tb = BorderFactory.createTitledBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(0xD0D5DD)), text);
        tb.setTitleFont(c.getFont().deriveFont(Font.BOLD, 13f));
        Border padding = BorderFactory.createEmptyBorder(6, 8, 8, 8);
        c.setBorder(BorderFactory.createCompoundBorder(tb, padding));
    }
}

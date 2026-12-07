package com.esisar.smartbuilding.bms.ui;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;

/**
 * Consistent industrial BMS color palette and card factory.
 */
public final class BmsTheme {
    public static final Color BG_APP = new Color(0xF1, 0xF5, 0xF9);
    public static final Color BG_CARD = Color.WHITE;
    public static final Color BORDER_CARD = new Color(0xCB, 0xD5, 0xE1);
    public static final Color TEXT_PRIMARY = new Color(0x0F, 0x17, 0x2A);
    public static final Color TEXT_MUTED = new Color(0x64, 0x74, 0x8B);

    // Required AC/DC & Status colors
    public static final Color AC_ORANGE = new Color(0xEA, 0x58, 0x0C);
    public static final Color DC_BLUE = new Color(0x25, 0x63, 0xEB);
    public static final Color STATUS_GREEN = new Color(0x16, 0xA3, 0x4A);
    public static final Color STATUS_WARNING = new Color(0xD9, 0x77, 0x06);
    public static final Color STATUS_CRITICAL = new Color(0xDC, 0x26, 0x26);
    public static final Color STATUS_OFFLINE = new Color(0x6B, 0x72, 0x80);
    public static final Color INFO_BLUE = new Color(0x02, 0x84, 0xC7);

    public static final Font FONT_SECTION = new Font(Font.SANS_SERIF, Font.BOLD, 14);
    public static final Font FONT_CARD_TITLE = new Font(Font.SANS_SERIF, Font.PLAIN, 11);
    public static final Font FONT_CARD_VAL = new Font(Font.SANS_SERIF, Font.BOLD, 20);

    private BmsTheme() { }

    public static JPanel createKpiCard(String title, JLabel valueLabel, Color accentColor) {
        JPanel card = new JPanel(new BorderLayout(4, 4));
        card.setBackground(BG_CARD);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(3, 1, 1, 1, accentColor),
            BorderFactory.createEmptyBorder(8, 10, 8, 10)
        ));
        JLabel lblTitle = new JLabel(title);
        lblTitle.setFont(FONT_CARD_TITLE);
        lblTitle.setForeground(TEXT_MUTED);
        valueLabel.setFont(FONT_CARD_VAL);
        valueLabel.setForeground(TEXT_PRIMARY);
        card.add(lblTitle, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        return card;
    }
}

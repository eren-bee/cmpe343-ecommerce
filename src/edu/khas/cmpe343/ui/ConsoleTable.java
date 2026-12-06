package edu.khas.cmpe343.ui;

import java.text.Normalizer;

/** Prints bounded, aligned tables in the store console. */
public final class ConsoleTable {
    private final int[] widths;
    private final String border;

    /**
     * Opens a table and prints its header. Positive widths align left and
     * negative widths align right.
     *
     * @param widths signed widths in terminal columns
     * @param headings one heading per column
     */
    public ConsoleTable(int[] widths, String... headings) {
        this.widths = widths.clone();
        StringBuilder line = new StringBuilder("+");
        for (int width : widths) {
            line.append("-".repeat(Math.abs(width) + 2)).append('+');
        }
        border = line.toString();
        System.out.println(border);
        row((Object[]) headings);
        System.out.println(border);
    }

    /**
     * Prints a single data row, ending overlong cells with an ellipsis.
     *
     * @param cells one value per column
     */
    public void row(Object... cells) {
        if (cells.length != widths.length) {
            throw new IllegalArgumentException("A table row must have one value per column.");
        }
        StringBuilder row = new StringBuilder("|");
        for (int i = 0; i < widths.length; i++) {
            int width = Math.abs(widths[i]);
            String value = cells[i] == null ? "-" : cells[i].toString();
            int[] chars = Normalizer.normalize(value, Normalizer.Form.NFC)
                    .replaceAll("[\\p{Cntrl}\\p{Cf}\\p{Zl}\\p{Zp}]", " ").codePoints().toArray();
            int used = 0;
            for (int ch : chars) {
                used += columnWidth(ch);
            }
            if (used > width) {
                used = 0;
                int end = 0;
                while (end < chars.length && used + columnWidth(chars[end]) < width) {
                    used += columnWidth(chars[end++]);
                }
                value = new String(chars, 0, end) + "…";
                used++;
            } else {
                value = new String(chars, 0, chars.length);
            }
            String padding = " ".repeat(width - used);
            row.append(' ').append(widths[i] < 0 ? padding + value : value + padding)
                    .append(" |");
        }
        System.out.println(row);
    }

    private static int columnWidth(int codePoint) {
        int type = Character.getType(codePoint);
        if (type == Character.NON_SPACING_MARK || type == Character.ENCLOSING_MARK) {
            return 0;
        }
        // East Asian wide/fullwidth characters and common wide emoji.
        boolean wide = (codePoint >= 0x1100 && codePoint <= 0x115f)
                || (codePoint >= 0x2e80 && codePoint <= 0xa4cf && codePoint != 0x303f)
                || (codePoint >= 0xac00 && codePoint <= 0xd7a3)
                || (codePoint >= 0xf900 && codePoint <= 0xfaff)
                || (codePoint >= 0xfe10 && codePoint <= 0xfe6f)
                || (codePoint >= 0xff01 && codePoint <= 0xff60)
                || (codePoint >= 0xffe0 && codePoint <= 0xffe6)
                || (codePoint >= 0x1f300 && codePoint <= 0x1faff)
                || (codePoint >= 0x20000 && codePoint <= 0x3fffd);
        return wide ? 2 : 1;
    }

    /** Prints the closing border. */
    public void end() {
        System.out.println(border);
    }
}

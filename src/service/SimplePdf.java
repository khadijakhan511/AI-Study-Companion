package service;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.zip.Deflater;
import java.util.zip.DeflaterOutputStream;

/**
 * Tiny dependency-free PDF writer (A4, Helvetica, rectangles, lines, one optional logo image).
 * Coordinates are in points measured from the TOP-LEFT corner of the page.
 */
final class SimplePdf {
    static final float WIDTH = 595.28f, HEIGHT = 841.89f;

    // Helvetica / Helvetica-Bold advance widths (per 1000 units) for ASCII 32..126
    private static final int[] REG = {278, 278, 355, 556, 556, 889, 667, 191, 333, 333, 389, 584, 278, 333, 278, 278,
        556, 556, 556, 556, 556, 556, 556, 556, 556, 556, 278, 278, 584, 584, 584, 556, 1015, 667, 667, 722, 722, 667,
        611, 778, 722, 278, 500, 667, 556, 833, 722, 778, 667, 778, 722, 667, 611, 722, 667, 944, 667, 667, 611, 278,
        278, 278, 469, 556, 333, 556, 556, 500, 556, 556, 278, 556, 556, 222, 222, 500, 222, 833, 556, 556, 556, 556,
        333, 500, 278, 556, 500, 722, 500, 500, 500, 334, 260, 334, 584};
    private static final int[] BOLD = {278, 333, 474, 556, 556, 889, 722, 238, 333, 333, 389, 584, 278, 333, 278, 278,
        556, 556, 556, 556, 556, 556, 556, 556, 556, 556, 333, 333, 584, 584, 584, 611, 975, 722, 722, 722, 722, 667,
        611, 778, 722, 278, 556, 722, 611, 833, 722, 778, 667, 778, 722, 667, 611, 722, 667, 944, 667, 667, 611, 333,
        278, 333, 584, 556, 333, 556, 611, 556, 611, 556, 333, 611, 611, 278, 278, 556, 278, 889, 611, 611, 611, 611,
        389, 556, 333, 611, 556, 778, 556, 556, 500, 389, 280, 389, 584};

    private final List<StringBuilder> pages = new ArrayList<>();
    private StringBuilder cur;
    private byte[] logoRgb, logoAlpha;
    private int logoW, logoH;

    SimplePdf() { newPage(); }

    void newPage() {
        cur = new StringBuilder();
        pages.add(cur);
    }

    int pageCount() { return pages.size(); }

    void selectPage(int index) { cur = pages.get(index); }

    void setLogo(BufferedImage img) {
        if (img == null) return;
        logoW = img.getWidth();
        logoH = img.getHeight();
        logoRgb = new byte[logoW * logoH * 3];
        logoAlpha = new byte[logoW * logoH];
        int i = 0, a = 0;
        for (int y = 0; y < logoH; y++) {
            for (int x = 0; x < logoW; x++) {
                int argb = img.getRGB(x, y);
                logoAlpha[a++] = (byte) (argb >>> 24);
                logoRgb[i++] = (byte) (argb >> 16);
                logoRgb[i++] = (byte) (argb >> 8);
                logoRgb[i++] = (byte) argb;
            }
        }
    }

    // ---------- drawing ----------

    private static String n(double v) { return String.format(Locale.ROOT, "%.2f", v); }

    private static String rgb(Color c) {
        return n(c.getRed() / 255.0) + " " + n(c.getGreen() / 255.0) + " " + n(c.getBlue() / 255.0);
    }

    void fillRect(float x, float y, float w, float h, Color c) {
        cur.append(rgb(c)).append(" rg ").append(n(x)).append(' ').append(n(HEIGHT - y - h)).append(' ')
                .append(n(w)).append(' ').append(n(h)).append(" re f\n");
    }

    void line(float x1, float y1, float x2, float y2, Color c, float width) {
        cur.append(rgb(c)).append(" RG ").append(n(width)).append(" w ")
                .append(n(x1)).append(' ').append(n(HEIGHT - y1)).append(" m ")
                .append(n(x2)).append(' ').append(n(HEIGHT - y2)).append(" l S\n");
    }

    /** Draws text with its baseline at y. */
    void text(String s, float x, float y, float size, boolean bold, Color c) {
        cur.append("BT /").append(bold ? "F2 " : "F1 ").append(n(size)).append(" Tf ").append(rgb(c)).append(" rg ")
                .append(n(x)).append(' ').append(n(HEIGHT - y)).append(" Td (").append(escape(s)).append(") Tj ET\n");
    }

    void textRight(String s, float xRight, float y, float size, boolean bold, Color c) {
        text(s, xRight - width(s, size, bold), y, size, bold, c);
    }

    void logo(float x, float y, float w, float h) {
        if (logoRgb == null) return;
        cur.append("q ").append(n(w)).append(" 0 0 ").append(n(h)).append(' ').append(n(x)).append(' ')
                .append(n(HEIGHT - y - h)).append(" cm /Im1 Do Q\n");
    }

    float width(String s, float size, boolean bold) {
        int[] t = bold ? BOLD : REG;
        float w = 0;
        for (char ch : sanitize(s).toCharArray()) w += t[ch - 32];
        return w * size / 1000f;
    }

    /** Cuts the text with "..." so it fits into maxWidth. */
    String fit(String s, float maxWidth, float size, boolean bold) {
        s = sanitize(s);
        if (width(s, size, bold) <= maxWidth) return s;
        while (s.length() > 1 && width(s + "...", size, bold) > maxWidth) s = s.substring(0, s.length() - 1);
        return s + "...";
    }

    List<String> wrap(String s, float maxWidth, float size, boolean bold) {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : sanitize(s).split(" ")) {
            String trial = line.length() == 0 ? word : line + " " + word;
            if (width(trial, size, bold) <= maxWidth || line.length() == 0) {
                line = new StringBuilder(trial);
            } else {
                lines.add(line.toString());
                line = new StringBuilder(word);
            }
        }
        if (line.length() > 0) lines.add(line.toString());
        return lines;
    }

    /** Keeps printable ASCII only (typographic punctuation is mapped to its plain form). */
    static String sanitize(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder(s.length());
        for (char c : s.toCharArray()) {
            if (c >= 32 && c <= 126) b.append(c);
            else if (c == '–' || c == '—') b.append('-');
            else if (c == '‘' || c == '’') b.append('\'');
            else if (c == '“' || c == '”') b.append('"');
            else if (c == '\t' || c == '\n' || c == '\r') b.append(' ');
            else if (c >= 0xA0) b.append('?');
        }
        return b.toString();
    }

    private static String escape(String s) {
        return sanitize(s).replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)");
    }

    // ---------- file ----------

    byte[] build() throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        List<Integer> offsets = new ArrayList<>();
        boolean hasLogo = logoRgb != null;
        int firstPageObj = hasLogo ? 7 : 5;
        write(out, "%PDF-1.4\n%âãÏÓ\n");

        StringBuilder kids = new StringBuilder();
        for (int i = 0; i < pages.size(); i++) kids.append(firstPageObj + 2 * i).append(" 0 R ");

        obj(out, offsets, "<< /Type /Catalog /Pages 2 0 R >>");
        obj(out, offsets, "<< /Type /Pages /Kids [" + kids + "] /Count " + pages.size() + " >>");
        obj(out, offsets, "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>");
        obj(out, offsets, "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold /Encoding /WinAnsiEncoding >>");
        if (hasLogo) {
            stream(out, offsets, "<< /Type /XObject /Subtype /Image /Width " + logoW + " /Height " + logoH
                    + " /ColorSpace /DeviceRGB /BitsPerComponent 8 /SMask 6 0 R /Filter /FlateDecode /Length %d >>",
                    deflate(logoRgb));
            stream(out, offsets, "<< /Type /XObject /Subtype /Image /Width " + logoW + " /Height " + logoH
                    + " /ColorSpace /DeviceGray /BitsPerComponent 8 /Filter /FlateDecode /Length %d >>",
                    deflate(logoAlpha));
        }
        String xobj = hasLogo ? " /XObject << /Im1 5 0 R >>" : "";
        for (int i = 0; i < pages.size(); i++) {
            int contentObj = firstPageObj + 2 * i + 1;
            obj(out, offsets, "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 " + n(WIDTH) + " " + n(HEIGHT)
                    + "] /Resources << /Font << /F1 3 0 R /F2 4 0 R >>" + xobj + " >> /Contents " + contentObj + " 0 R >>");
            stream(out, offsets, "<< /Filter /FlateDecode /Length %d >>",
                    deflate(pages.get(i).toString().getBytes(StandardCharsets.ISO_8859_1)));
        }
        int xref = out.size();
        write(out, "xref\n0 " + (offsets.size() + 1) + "\n0000000000 65535 f \n");
        for (int off : offsets) write(out, String.format(Locale.ROOT, "%010d 00000 n \n", off));
        write(out, "trailer\n<< /Size " + (offsets.size() + 1) + " /Root 1 0 R /Info << /Title (Performance Report) "
                + "/Producer (AI Study Companion) >> >>\nstartxref\n" + xref + "\n%%EOF\n");
        return out.toByteArray();
    }

    private static void write(ByteArrayOutputStream out, String s) throws IOException {
        out.write(s.getBytes(StandardCharsets.ISO_8859_1));
    }

    private static void obj(ByteArrayOutputStream out, List<Integer> offsets, String body) throws IOException {
        offsets.add(out.size());
        write(out, offsets.size() + " 0 obj\n" + body + "\nendobj\n");
    }

    private static void stream(ByteArrayOutputStream out, List<Integer> offsets, String dict, byte[] data)
            throws IOException {
        offsets.add(out.size());
        write(out, offsets.size() + " 0 obj\n" + String.format(Locale.ROOT, dict, data.length) + "\nstream\n");
        out.write(data);
        write(out, "\nendstream\nendobj\n");
    }

    private static byte[] deflate(byte[] raw) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try (DeflaterOutputStream d = new DeflaterOutputStream(bos, new Deflater(Deflater.BEST_COMPRESSION))) {
            d.write(raw);
        }
        return bos.toByteArray();
    }
}

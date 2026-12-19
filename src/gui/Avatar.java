package gui;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

/**
 * Circular avatar. Shows the student's own picture when one was uploaded (see {@link #setPhoto}),
 * otherwise the initials on a gradient.
 */
public final class Avatar {
    private static BufferedImage photo;
    private static final Map<Integer, BufferedImage> SCALED = new HashMap<>();

    private Avatar() { }

    /** Sets (or clears, with null) the picture of the signed-in student. */
    public static void setPhoto(BufferedImage image) {
        photo = image;
        SCALED.clear();
    }

    public static boolean hasPhoto() { return photo != null; }

    public static void paint(Graphics2D g0, int x, int y, int size, String name) {
        Graphics2D g = (Graphics2D) g0.create();
        Fx.quality(g);
        BufferedImage pic = scaled(size);
        if (pic != null) {
            g.setClip(new Ellipse2D.Float(x, y, size, size));
            g.drawImage(pic, x, y, size, size, null);
            g.setClip(null);
        } else {
            g.setPaint(new java.awt.GradientPaint(x, y, UIStyle.BLUE, x + size, y + size, UIStyle.PURPLE));
            g.fillOval(x, y, size, size);
            g.setColor(Color.WHITE);
            g.setFont(Fx.font(Font.BOLD, size / 2 - 2));
            String ini = initials(name);
            int w = g.getFontMetrics().stringWidth(ini);
            g.drawString(ini, x + (size - w) / 2, y + size / 2 + size / 6);
        }
        g.setColor(new Color(255, 255, 255, 90));
        g.setStroke(new java.awt.BasicStroke(2f));
        g.drawOval(x + 1, y + 1, size - 2, size - 2);
        g.dispose();
    }

    /** The picture reduced (step-wise, so it stays smooth) to size x size; cached per size. */
    private static BufferedImage scaled(int size) {
        if (photo == null) return null;
        BufferedImage cached = SCALED.get(size);
        if (cached != null) return cached;
        BufferedImage out = photo;
        int cur = Math.min(photo.getWidth(), photo.getHeight());
        while (cur / 2 >= size) {
            cur /= 2;
            out = resample(out, cur);
        }
        if (cur != size) out = resample(out, size);
        SCALED.put(size, out);
        return out;
    }

    private static BufferedImage resample(BufferedImage src, int size) {
        BufferedImage dst = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = dst.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(src, 0, 0, size, size, null);
        g.dispose();
        return dst;
    }

    public static String initials(String name) {
        if (name == null || name.trim().isEmpty()) return "S";
        String[] p = name.trim().split("\\s+");
        String s = p[0].substring(0, 1);
        if (p.length > 1) s += p[p.length - 1].substring(0, 1);
        return s.toUpperCase();
    }
}

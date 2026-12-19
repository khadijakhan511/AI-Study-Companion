package gui;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.imageio.ImageIO;
import javax.swing.Timer;

/** Small animation / image / font toolkit shared by every custom-painted component. */
public final class Fx {
    private Fx() { }

    // ---------- animation ----------

    public interface Tick { void run(float t); }

    public static float easeInOut(float t) {
        return t < 0.5f ? 4 * t * t * t : 1 - (float) Math.pow(-2 * t + 2, 3) / 2;
    }

    public static float easeOut(float t) {
        return 1 - (float) Math.pow(1 - t, 3);
    }

    /** Runs tick(0..1) for durationMs at ~60fps on the EDT (eased); done runs once at the end. */
    public static Timer animate(int durationMs, Tick tick, Runnable done) {
        final long start = System.nanoTime();
        final Timer[] holder = new Timer[1];
        holder[0] = new Timer(15, e -> {
            float raw = Math.min(1f, (System.nanoTime() - start) / (durationMs * 1_000_000f));
            tick.run(easeInOut(raw));
            if (raw >= 1f) {
                holder[0].stop();
                if (done != null) done.run();
            }
        });
        holder[0].setCoalesce(true);
        holder[0].start();
        return holder[0];
    }

    // ---------- colours ----------

    public static Color alpha(Color c, int a) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.max(0, Math.min(255, a)));
    }

    public static Color mix(Color a, Color b, float t) {
        t = Math.max(0, Math.min(1, t));
        return new Color(
                (int) (a.getRed() + (b.getRed() - a.getRed()) * t),
                (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }

    public static void quality(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
    }

    public static void composite(Graphics2D g, float alpha) {
        g.setComposite(AlphaComposite.SrcOver.derive(Math.max(0f, Math.min(1f, alpha))));
    }

    // ---------- fonts ----------

    private static String family;

    public static Font font(int style, int size) {
        if (family == null) {
            Set<String> have = new HashSet<>();
            for (String f : GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()) have.add(f);
            family = "SansSerif";
            for (String f : new String[] {"Segoe UI", "Inter", "SF Pro Text", "Roboto", "Helvetica Neue", "Poppins"}) {
                if (have.contains(f)) {
                    family = f;
                    break;
                }
            }
        }
        return new Font(family, style, size);
    }

    // ---------- images ----------

    private static final Map<String, BufferedImage> CACHE = new HashMap<>();

    /**
     * Loads an image from the classpath (/images/&lt;name&gt;) or from a resources/images folder.
     * The folder is searched relative to the working directory, its AI_Study_Companion sub-folder
     * (IDE run from the project root) and the folders around the compiled classes, so the logo
     * is found no matter where the app is started from. Null if missing.
     */
    public static BufferedImage image(String name) {
        if (CACHE.containsKey(name)) return CACHE.get(name);
        BufferedImage img = null;
        try {
            try (InputStream in = Fx.class.getResourceAsStream("/images/" + name)) {
                if (in != null) img = ImageIO.read(in);
            }
            if (img == null) {
                for (File dir : imageDirs()) {
                    File f = new File(dir, name);
                    if (f.isFile()) {
                        img = ImageIO.read(f);
                        if (img != null) break;
                    }
                }
            }
        } catch (IOException | RuntimeException ignored) {
            img = null;
        }
        if (img == null && "logo.png".equals(name)) img = embeddedLogo();
        CACHE.put(name, img);
        return img;
    }

    private static BufferedImage embeddedLogo() {
        try {
            byte[] data = java.util.Base64.getDecoder().decode(EmbeddedLogo.PNG_BASE64);
            return ImageIO.read(new java.io.ByteArrayInputStream(data));
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    private static List<File> imageDirs() {
        List<File> bases = new ArrayList<>();
        bases.add(new File("."));
        try {
            java.net.URL loc = Fx.class.getProtectionDomain().getCodeSource().getLocation();
            File f = new File(loc.toURI());
            for (int i = 0; i < 6 && f != null; i++, f = f.getParentFile()) bases.add(f);
        } catch (Exception ignored) {
            // code source not available - the working directory is enough then
        }
        List<File> dirs = new ArrayList<>();
        for (File b : bases) {
            dirs.add(new File(b, "resources/images"));
            dirs.add(new File(b, "AI_Study_Companion/resources/images"));
        }
        return dirs;
    }

    private static final Map<String, BufferedImage> SCALED = new HashMap<>();

    /** High-quality (stepwise) downscale of a bundled image to a square of size px. Null if the image is missing. */
    public static BufferedImage scaledImage(String name, int size) {
        size = Math.max(1, size);
        String key = name + "@" + size;
        if (SCALED.containsKey(key)) return SCALED.get(key);
        BufferedImage src = image(name);
        BufferedImage out = null;
        if (src != null) {
            out = src;
            int w = src.getWidth(), h = src.getHeight();
            int tw = size, th = Math.max(1, Math.round(size * (h / (float) w)));
            while (w > tw * 2 || h > th * 2) {
                w = Math.max(tw, w / 2);
                h = Math.max(th, h / 2);
                out = resample(out, w, h);
            }
            if (out.getWidth() != tw || out.getHeight() != th) out = resample(out, tw, th);
        }
        SCALED.put(key, out);
        return out;
    }

    private static BufferedImage resample(BufferedImage src, int w, int h) {
        BufferedImage dst = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = dst.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(src, 0, 0, w, h, null);
        g.dispose();
        return dst;
    }

    /** Paints the app logo as a crisp size x size square at (x,y); draws a plain badge if logo.png is missing. */
    public static void drawLogo(Graphics2D g0, int x, int y, int size) {
        Graphics2D g = (Graphics2D) g0.create();
        quality(g);
        double scale = Math.max(1.0, g.getTransform().getScaleX());   // HiDPI screens
        BufferedImage img = scaledImage("logo.png", (int) Math.round(size * scale));
        if (img != null) {
            g.drawImage(img, x, y, size, size, null);
        } else {
            g.setColor(UIStyle.BLUE);
            g.fill(new java.awt.geom.RoundRectangle2D.Float(x, y, size, size, size * 0.27f, size * 0.27f));
        }
        g.dispose();
    }

    /** Title-bar / task-bar icon for a window: several sizes so the OS picks a sharp one. */
    public static void applyWindowIcon(java.awt.Window w) {
        List<java.awt.Image> icons = new ArrayList<>();
        for (int s : new int[] {16, 20, 24, 32, 40, 48, 64, 128, 256}) {
            BufferedImage i = scaledImage("logo.png", s);
            if (i != null) icons.add(i);
        }
        if (icons.isEmpty()) return;
        w.setIconImages(icons);
        try {
            if (java.awt.Taskbar.isTaskbarSupported()
                    && java.awt.Taskbar.getTaskbar().isSupported(java.awt.Taskbar.Feature.ICON_IMAGE)) {
                java.awt.Taskbar.getTaskbar().setIconImage(scaledImage("logo.png", 256));
            }
        } catch (Exception | LinkageError ignored) {
            // task-bar icon is optional
        }
    }

    /** Draws img to fill (x,y,w,h) like CSS background-size: cover, with an extra zoom factor. */
    public static void drawCover(Graphics2D g, BufferedImage img, int x, int y, int w, int h, double zoom) {
        if (img == null) return;
        double s = Math.max(w / (double) img.getWidth(), h / (double) img.getHeight()) * zoom;
        int dw = (int) Math.ceil(img.getWidth() * s), dh = (int) Math.ceil(img.getHeight() * s);
        g.drawImage(img, x + (w - dw) / 2, y + (h - dh) / 2, dw, dh, null);
    }

    public static BufferedImage snapshot(Component c) {
        int w = Math.max(1, c.getWidth()), h = Math.max(1, c.getHeight());
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        c.printAll(g);
        g.dispose();
        return img;
    }
}

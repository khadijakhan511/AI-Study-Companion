package storage;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.imageio.ImageIO;

/** Keeps one profile picture per student as data/&lt;studentId&gt;/profile.png (square, 400 x 400). */
public final class ProfilePhotoStore {
    public static final String FILE_NAME = "profile.png";
    private static final int SIZE = 400;
    private static final long MAX_BYTES = 15L * 1024 * 1024;

    private ProfilePhotoStore() { }

    /** The saved picture, or null when the student has none (or the file is unreadable). */
    public static BufferedImage load(Path dir) {
        try {
            File f = dir.resolve(FILE_NAME).toFile();
            return f.isFile() ? ImageIO.read(f) : null;
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    /** Reads the chosen image, crops it to a centred square, scales it and stores it. Returns the stored picture. */
    public static BufferedImage save(Path dir, File source) throws IOException {
        if (source == null || !source.isFile()) throw new IOException("The selected file does not exist.");
        if (source.length() > MAX_BYTES) throw new IOException("The image is larger than 15 MB.");
        BufferedImage src = ImageIO.read(source);
        if (src == null) throw new IOException("This file is not a supported image (use JPG, PNG, GIF or BMP).");
        int side = Math.min(src.getWidth(), src.getHeight());
        BufferedImage square = src.getSubimage((src.getWidth() - side) / 2, (src.getHeight() - side) / 2, side, side);
        BufferedImage out = square;
        int cur = side;
        while (cur / 2 >= SIZE) {          // step-wise halving keeps big photos sharp
            cur /= 2;
            out = resample(out, cur);
        }
        if (cur != SIZE) out = resample(out, SIZE);
        Files.createDirectories(dir);
        if (!ImageIO.write(out, "png", dir.resolve(FILE_NAME).toFile())) {
            throw new IOException("Could not store the image.");
        }
        return out;
    }

    public static void delete(Path dir) throws IOException {
        Files.deleteIfExists(dir.resolve(FILE_NAME));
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
}

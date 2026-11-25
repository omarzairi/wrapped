import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Cuts a ChatGPT parts sheet into its pieces: every island of opaque pixels separated by transparent gaps
 * becomes its own trimmed PNG. Islands are found on a 4x coarser mask so small detached bits (drips, sparks)
 * stay with the piece they belong to. Pieces are numbered in reading order (top to bottom, then left to right).
 *
 * Usage: java tools/SliceSheet.java <sheet.png> <outDir> <name>
 */
public final class SliceSheet {
    private static final int CELL = 4, ALPHA = 24, MIN_CELLS = 25, PAD = 4;

    private record Box(int x0, int y0, int x1, int y1) {
    }

    public static void main(String[] args) throws IOException {
        BufferedImage sheet = ImageIO.read(new File(args[0]));
        File out = new File(args[1]);
        out.mkdirs();
        if (!sheet.getColorModel().hasAlpha()) {
            System.out.println("NO ALPHA: " + args[0] + " has no transparency; ask ChatGPT for a transparent background");
            return;
        }
        int cw = (sheet.getWidth() + CELL - 1) / CELL, ch = (sheet.getHeight() + CELL - 1) / CELL;
        boolean[] on = new boolean[cw * ch];
        for (int y = 0; y < sheet.getHeight(); y++) {
            for (int x = 0; x < sheet.getWidth(); x++) {
                if ((sheet.getRGB(x, y) >>> 24) > ALPHA) on[(y / CELL) * cw + x / CELL] = true;
            }
        }
        List<Box> boxes = islands(on, cw, ch);
        boxes.sort(Comparator.comparingInt((Box b) -> b.y0 / 64).thenComparingInt(b -> b.x0));
        int n = 0;
        for (Box b : boxes) {
            int x0 = Math.max(0, b.x0 * CELL - PAD), y0 = Math.max(0, b.y0 * CELL - PAD);
            int x1 = Math.min(sheet.getWidth(), (b.x1 + 1) * CELL + PAD), y1 = Math.min(sheet.getHeight(), (b.y1 + 1) * CELL + PAD);
            File file = new File(out, String.format("%s_%02d.png", args[2], n++));
            ImageIO.write(sheet.getSubimage(x0, y0, x1 - x0, y1 - y0), "png", file);
            System.out.println(file.getName() + " " + (x1 - x0) + "x" + (y1 - y0) + " at " + x0 + "," + y0);
        }
    }

    private static List<Box> islands(boolean[] on, int w, int h) {
        boolean[] seen = new boolean[on.length];
        List<Box> boxes = new ArrayList<>();
        ArrayDeque<Integer> queue = new ArrayDeque<>();
        for (int start = 0; start < on.length; start++) {
            if (!on[start] || seen[start]) continue;
            int x0 = w, y0 = h, x1 = 0, y1 = 0, cells = 0;
            queue.add(start);
            seen[start] = true;
            while (!queue.isEmpty()) {
                int i = queue.poll(), x = i % w, y = i / w;
                cells++;
                x0 = Math.min(x0, x);
                y0 = Math.min(y0, y);
                x1 = Math.max(x1, x);
                y1 = Math.max(y1, y);
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dx = -1; dx <= 1; dx++) {
                        int nx = x + dx, ny = y + dy;
                        if (nx < 0 || ny < 0 || nx >= w || ny >= h) continue;
                        int j = ny * w + nx;
                        if (on[j] && !seen[j]) {
                            seen[j] = true;
                            queue.add(j);
                        }
                    }
                }
            }
            if (cells >= MIN_CELLS) boxes.add(new Box(x0, y0, x1, y1));
        }
        return boxes;
    }
}

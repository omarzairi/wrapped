import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayDeque;

/** Placeholder art: cuts Sobek from the ChatGPT asset sheet into head / body / legs puppet pieces. Usage: java CutSobek.java <sheet.png> <outDir> */
public class CutSobek {
    static final int X0 = 228, Y0 = 28, X1 = 557, Y1 = 546;

    public static void main(String[] args) throws Exception {
        BufferedImage sheet = ImageIO.read(new File(args[0]));
        File out = new File(args[1]);
        out.mkdirs();
        save(sheet, out, "sobek_head", (x, y) -> y < 186 || (y < 236 && x < 420), Y0, 236);
        save(sheet, out, "sobek_body", (x, y) -> y >= 176 && y < 464, 176, 464);
        save(sheet, out, "sobek_legs", (x, y) -> y >= 452 && x >= 258, 452, Y1);
    }

    interface Mask {
        boolean in(int x, int y);
    }

    static void save(BufferedImage sheet, File out, String name, Mask mask, int top, int bottom) throws Exception {
        int w = X1 - X0, h = bottom - top;
        int[] px = new int[w * h];
        for (int y = top; y < bottom; y++)
            for (int x = X0; x < X1; x++)
                if (mask.in(x, y)) px[(y - top) * w + (x - X0)] = sheet.getRGB(x, y);
        keepBig(px, w, h);
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        img.setRGB(0, 0, w, h, px, 0, w);
        ImageIO.write(img, "png", new File(out, name + ".png"));
        System.out.println(name + " rect [" + X0 + ", " + top + ", " + w + ", " + h + "]");
    }

    /** Drops specks and neighbouring art smaller than 5% of the largest connected blob. */
    static void keepBig(int[] px, int w, int h) {
        int[] comp = new int[w * h];
        java.util.List<Integer> sizes = new java.util.ArrayList<>(java.util.List.of(0));
        ArrayDeque<Integer> q = new ArrayDeque<>();
        for (int s = 0; s < w * h; s++) {
            if ((px[s] >>> 24) < 20 || comp[s] != 0) continue;
            int id = sizes.size(), n = 0;
            comp[s] = id;
            q.add(s);
            while (!q.isEmpty()) {
                int i = q.poll();
                n++;
                int cx = i % w, cy = i / w;
                for (int dy = -1; dy <= 1; dy++)
                    for (int dx = -1; dx <= 1; dx++) {
                        int xx = cx + dx, yy = cy + dy;
                        if (xx < 0 || yy < 0 || xx >= w || yy >= h) continue;
                        int j = yy * w + xx;
                        if (comp[j] == 0 && (px[j] >>> 24) >= 20) {
                            comp[j] = id;
                            q.add(j);
                        }
                    }
            }
            sizes.add(n);
        }
        int max = sizes.stream().mapToInt(Integer::intValue).max().orElse(0);
        for (int i = 0; i < w * h; i++) if (comp[i] == 0 || sizes.get(comp[i]) < max * 0.05) px[i] = 0;
    }
}

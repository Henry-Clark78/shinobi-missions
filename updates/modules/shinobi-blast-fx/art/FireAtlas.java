import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;

/**
 * Original pixel art generator. From the project root: java art/FireAtlas.java
 * Each strip wraps along the direction of flow. The last row is for tinted sparks.
 */
public class FireAtlas {
    static final int WIDTH = 128;
    static final int[] COLORS = {
            0, 0xee7d191c, 0xffbb2412, 0xffed3e0e, 0xffff6309, 0xffff9110,
            0xffffbd26, 0xffffe766, 0xfffff6b5
    };

    static double fade(double x) { return x*x*(3-2*x); }
    static double lerp(double a, double b, double k) { return a + k*(b-a); }
    static double hash(int i, int j, int seed) {
        int n = i * 0x25d2b4f3 + j * 0x1745d73d + seed * 34373;
        n = (n ^ n >>> 16) * 0x7feb352d;
        n = (n ^ n >>> 15) * 0x846ca68b;
        return ((n ^ n >>> 16) & 0xffff)/32767.5-1;
    }
    static double noise(double x, double y, int count, int seed) {
        x = x * count / WIDTH;
        int i = (int)Math.floor(x), j = (int)Math.floor(y);
        double tx = fade(x-i), ty = fade(y-j);
        int x0 = Math.floorMod(i, count), x1 = (x0 + 1) % count;
        return lerp(lerp(hash(x0,j,seed),hash(x1,j,seed),tx),
                    lerp(hash(x0,j+1,seed),hash(x1,j+1,seed),tx), ty);
    }
    static int pixel(int x, int y, int band) {
        int seed = 87 + band*121;
        double v = y/31.0;
        double warp = noise(x+0.85*y,y*0.11,6,seed)*2.3;
        double u = x + y*1.37 + warp;
        double broad = noise(u,y*0.07,7,seed+1);
        double curl = noise(u+0.25*y, y*0.16,15,seed+2);
        double detail = noise(u, y*0.27,30,seed+3);
        double grain = noise(u, y*0.46,52,seed+4);
        double f = broad*.45 + curl*.30 + detail*.17 + grain*.08;
        double t = switch (band) {
            case 0 -> 1.0 - Math.abs(v-.23)*1.84 + f*.97;
            case 1 -> 0.94 - Math.abs(v-.52)*1.29 + f*.80;
            case 2 -> 1.02 - Math.abs(v-.29)*1.79 + f*.86;
            default -> 0.72 - Math.abs(v-.4)*2.18 + f*.97;
        };
        if (band != 1) {
            // A scalloped, broken edge opposite the long tongues of flame.
            if (v < .09 + .12*noise(x,0,8,seed+13) + .07*curl + .035*detail) return 0;
            t = Math.min(t, .36 + 4.05*v - .38*broad);
        }
        if (t <= 0 || (v > .51 && curl + detail*.72 < -1.09 && band != 1)) return 0;
        if (t < .11 && v > .5 && curl > .38) return COLORS[4];
        double heat = Math.min(1, t*.84 + .05*grain + .09*detail);
        if (band == 1) heat+=.065;
        if (band == 3) heat*=.96;
        return COLORS[Math.clamp((int)(heat*8.0)+1,1,8)];
    }
    public static void main(String[] args) throws Exception {
        BufferedImage image = new BufferedImage(WIDTH,128,BufferedImage.TYPE_INT_ARGB);
        for (int x=0;x<WIDTH;x++) for (int y=0;y<128;y++) {
            image.setRGB(x,y,y>=126 ? 0xffffffff : pixel(x,y%32,y/32));
        }
        Path out = Path.of("src/main/resources/assets/shinobi_blast_fx/textures/entity/vortex.png");
        Files.createDirectories(out.getParent());
        ImageIO.write(image, "png", out.toFile());
    }
}

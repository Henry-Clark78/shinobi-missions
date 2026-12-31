import java.awt.image.BufferedImage;
import java.nio.file.Path;
import javax.imageio.ImageIO;

/** Original palette and pixel art for the quickbar and the moving flame. */
class Embers {
    static final int[] FIRE = {0, 0x82d62d0d, 0xcafa3909, 0xfff45c0b, 0xffff8609,
                              0xffffb620, 0xffffe04d, 0xfffff39a, 0xffffffe1};
    static final Path DIR = Path.of("src/main/resources/assets/shinobi_fire/textures");
    static BufferedImage icon = new BufferedImage(32,32,BufferedImage.TYPE_INT_ARGB);
    static BufferedImage atlas = new BufferedImage(128,128,BufferedImage.TYPE_INT_ARGB);
    static BufferedImage inferno = new BufferedImage(128,128,BufferedImage.TYPE_INT_ARGB);
    static double noise(int x,int y,int frame) {
        int t = x * 7919 + y * 92639 + frame * 14197;
        t = (t ^ (t >>> 13)) * 0x5bd1e995;
        return ((t ^ (t >>> 15)) & 255) / 255.0;
    }
    static void glyph(double x0,double y0,double x1,double y1,double size) {
        double dx=x1-x0, dy=y1-y0, l=Math.hypot(dx,dy);
        for(int y=1;y<31;y++) for(int x=1;x<31;x++) {
            double u=((x-x0)*dx+(y-y0)*dy)/l;
            double v=Math.abs(((x-x0)*dy-(y-y0)*dx)/l);
            double t=Math.clamp(u/l,0,1);
            double d=u<0 ? Math.hypot(x-x0,y-y0)/size : v/(size*(1-.84*t));
            d+=.095*noise(x,y,6);
            if(d>1.1 || u>l)continue;
            int color=d>.92?0xffa52c13:d>.74?0xfff04a08:d>.54?0xffff8110:
                    d>.34||u>size*1.55?0xffffbf25:d>.12?0xffffec66:0xffffffe1;
            icon.setRGB(x,y,color);
        }
    }
    static void icon() {
        for(int y=0;y<32;y++)for(int x=0;x<32;x++){
            double t=(31-y+x)*.016;
            double n=noise(x/2,y/2,0);
            int c=t<.28?0xff22131f:t<.43?0xff361321:t<.65?0xff531323:0xff731e1c;
            if(n>.65)c+=0x090200;
            icon.setRGB(x,y,c);
        }
        glyph(10,6,5,24,4.32);
        glyph(20,12,6,25,5.12);
        glyph(25,23,6,26,4.5);
        for(int[] p:new int[][]{{3,9},{14,2},{27,6},{27,14},{17,21},{18,28},{11,29},{8,15},{2,24},{14,13},{6,28}}){
            icon.setRGB(p[0],p[1],0xffffb52d);
            icon.setRGB(p[0]-1,p[1]+1,0xffe4500e);
        }
    }
    static void atlas() {
        for(int f=0;f<8;f++){
            // Crossed, uneven tapering wakes. Each frame occupies a separate 16px strip.
            for(int y=0;y<16;y++)for(int x=0;x<48;x++){
                double t=x/47.0, phase=f*Math.PI/4.;
                double w = 7.3*Math.pow(1-t,1.28);
                double centre=7.5+.44*Math.sin(phase+.41*x)+1.55*t*Math.cos(.27*x-phase);
                double n=noise((x+f*3)%24/3,y,0);
                double edge=Math.abs(y-centre)-w-(n-.5)*2.1;
                if(edge>0 || x>19+n*29 && t>.68) continue;
                double heat=1.02-.82*t+.37*edge/Math.max(1,w)+.18*n;
                int idx=(int)Math.round(Math.clamp(heat*6-2.65,1,7));
                if(Math.abs(y-centre)<w*.50)idx+=2;
                if(t>.52)idx=Math.min(idx,2);
                if(t>.82)idx=1;
                atlas.setRGB(x,16*f+y,FIRE[Math.min(7,idx)]);
            }
            for(int y=0;y<16;y++)for(int x=0;x<16;x++){
                double r=Math.hypot(x-7.5,y-7.5);
                double n=noise(x,y,f);
                if(r<7.6+n*.37){
                    double v=r+.8*n+.35*Math.sin(x+.785*f);
                    int c=v<2.3?8:v<3.6?7:v<5.1?6:v<6.1?5:v<7.3?4:3;
                    atlas.setRGB(48+x,16*f+y,FIRE[c]);
                }
                if(r<7.8){
                    int alpha=(int)(84*Math.pow(1-r/8.0,1.65));
                    atlas.setRGB(64+x,16*f+y,(alpha<<24)|0xff8b04);
                }
            }
        }
        atlas.setRGB(126,126,0xffffffff);
    }
    // Four by four frames. Continually rising tongues near the outside and
    // broader eddies in the hot interior share the same periodic phase.
    static void greatBall() {
        int[] palette = {0xacc42706,0xf4dc2d04,0xfff74a06,0xffff6707,0xffff8a0b,
                0xffffac13,0xffffcc21,0xffffe253,0xfffff58a,0xffffffc4,0xffffffe2};
        for (int f=0;f<16;f++) {
            double phase=f*Math.PI/8;
            for (int y=0;y<32;y++) for (int x=0;x<32;x++) {
                double u=(x-15.5)/13.,v=(y-15.5)/13.;
                double r=Math.hypot(u,v), a=Math.atan2(v,u);
                double wind=Math.sin(4*a + 5*r + phase)*.36
                        + Math.cos(8*a - 4*r - 2*phase)*.25
                        + Math.sin(16*a + 4*r - phase)*.15;
                double curl=Math.sin(12*u + 3*v + phase + 1.6*Math.sin(5*v+phase))
                        * Math.sin(8*v+2*phase+2*u);
                double flicker=Math.cos(22*u + 8*v + phase + Math.sin(11*v + 2*phase));
                double n=noise(x,y,44)-.5;
                double edge=r-.10*wind-.054*curl-.03*flicker-.045*n;
                if (edge>1.04) {
                    int alpha=(int)(72*Math.clamp(1-(edge-1.04)*5,0,1));
                    if(alpha>0 && r<1.21)inferno.setRGB((f%4)*32+x,(f/4)*32+y,(alpha<<24)|0xff6a05);
                    continue;
                }
                double heat=9.1-8.4*Math.pow(r,1.7)+1.3*curl+.75*flicker+1.2*n+wind*r*4;
                double shell= Math.sin(16*r+1.7*wind+1.3*curl+phase);
                if(shell>.28 && r>.45)heat+=1.8;
                if(edge>.945)heat=Math.min(2+curl,heat);
                inferno.setRGB((f%4)*32+x,(f/4)*32+y,palette[Math.clamp((int)Math.round(heat),0,10)]);
            }
        }
    }
    public static void main(String[] args) throws Exception {
        icon(); atlas(); greatBall();
        ImageIO.write(icon,"PNG",DIR.resolve("gui/phoenix_fire.png").toFile());
        ImageIO.write(atlas,"PNG",DIR.resolve("entity/embers.png").toFile());
        ImageIO.write(inferno,"PNG",DIR.resolve("entity/inferno.png").toFile());
    }
}

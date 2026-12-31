import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.StringJoiner;
import javax.imageio.ImageIO;

/** Procedural, hard-edged sprites. Run with java art/Ink.java in the project root. */
class Ink {
    static final Path ROOT = Path.of("src/main/resources/assets/shinobi_clone");
    static BufferedImage sprite;
    static void box(int x,int y,int w,int h,int color) {
        for(int i=x;i<x+w;i++) for(int j=y;j<y+h;j++)
            if(i>=0 && i<sprite.getWidth() && j>=0 && j<sprite.getHeight()) sprite.setRGB(i,j,0xff000000|color);
    }
    static void save(String file) throws Exception {
        Path path=ROOT.resolve("textures/"+file+".png");
        Files.createDirectories(path.getParent());
        ImageIO.write(sprite,"PNG",path.toFile());
    }
    static void figure(int x,int y,int w,int dark,int light,int band) {
        box(x-w-1,y+w*2+1,w*2+2,10,light);
        box(x-w-3,y+w*2+3,w*2+6,8,light);
        box(x-w-2,y+w*2+3,w*2+4,8,dark);
        box(x-w-1,y-1,w*2+2,w*2+2,light);
        box(x-w,y,w*2,w*2,dark);
        box(x-w,y+w-1,w*2,2,band);
        box(x-w+1,y+w+1,2,1,0xf8faff);
        box(x+w-3,y+w+1,2,1,0xf8faff);
        box(x-2,y+w-1,4,2,0xe9fcff);
        box(x-1,y+w-1,2,1,0x4797b7);
    }
    static void icon() throws Exception {
        sprite=new BufferedImage(32,32,2);
        for (int y=0;y<32;y++) for(int x=0;x<32;x++){
            int d=Math.abs(16-x)+Math.abs(16-y);
            box(x,y,1,1,d<18?0x327a99:d<23?0x235172:0x142b45);
        }
        figure(7,7,3,0x183050,0x82dfed,0x5bb3cc);
        figure(25,7,3,0x183050,0x82dfed,0x5bb3cc);
        figure(16,10,5,0x0b162a,0xe6ffff,0x5495b5);
        for (int s:new int[]{-1,1}) {
            for (int i=0;i<4;i++) {
                box(15+s*(1+i),22+i,3,3,0xa8d2de);
                box(15+s*(1+i),22+i,2,2,0xedfaff);
                box(14+s*(11+i),24-i,5,5,0x99bbce);
                box(14+s*(11+i),23-i,5,4,0xf0fbff);
            }
            box(14+s*13,17,3,2,0xd9faff);
            box(15+s*6,4,2,2,0x9acbdf);
        }
        save("gui/shadow_clone");
    }
    static void cloud(int frame) throws Exception {
        sprite=new BufferedImage(24,24,2);
        double t=frame/8.;
        for(int x=0;x<24;x++)for(int y=0;y<24;y++){
            double v=50,lit=50;
            for(int k=0;k<8;k++){
                double a=k*.785398+.5*t, r=4.6+4*t;
                double size=(5.45+.62*Math.sin(1.9*k))*(1-t*t) + .26;
                if(t>.52 && k%2==0) size-=2.6*(t-.52);
                double dx=x-11.5-r*Math.cos(a),dy=y-11.5-r*Math.sin(a)*.87;
                v=Math.min(v,Math.hypot(dx,dy)-size);
                lit=Math.min(lit,Math.hypot(dx+1.1,dy+1.82)-size);
            }
            if(v<0)box(x,y,1,1,lit>.5?0x9eb3bc:lit>-.8?0xd3dce1:0xfafcfa);
        }
        save("particle/puff_"+frame);
    }
    public static void main(String[] args)throws Exception{
        icon();
        var textures=new StringJoiner(", ","{\"textures\":[","]}\n");
        for(int i=0;i<9;i++) {
            cloud(i);
            textures.add("\"shinobi_clone:puff_"+i+"\"");
        }
        Files.createDirectories(ROOT.resolve("particles"));
        Files.writeString(ROOT.resolve("particles/puff.json"),textures.toString());
        Files.writeString(ROOT.resolve("particles/mist.json"),textures.toString());
    }
}

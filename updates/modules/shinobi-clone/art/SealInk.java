import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;
import javax.imageio.ImageIO;

/** Rebuild the 16-frame, hard-edged ink sheet and the 32px wheel icon with java art/SealInk.java. */
class SealInk {
    static final Path ROOT = Path.of("src/main/resources/assets/shinobi_clone/textures");
    static final int SIZE=192;
    static final double HALF=SIZE/2., ARC=Math.PI/4, R=54;
    static final int BLACK=0xff100e15, GREY=0xff201d22;
    final BufferedImage sheet = new BufferedImage(4*SIZE,4*SIZE,BufferedImage.TYPE_INT_ARGB);

    // Write a stroke once into all subsequent frames. Earlier ink never flickers.
    void dot(double x,double z,double width,int color,double t) {
        int first=Math.clamp((int)(16*t),0,15);
        double cx=x+HALF, cz=z+HALF, radius=Math.max(.65,width/2);
        for (int i=(int)(cx-radius); i<=cx+radius; i++)
            for (int j=(int)(cz-radius); j<=cz+radius; j++) {
                if (Math.hypot(i+.5-cx,j+.5-cz)>radius) continue;
                for (int f=first; f<16; f++) sheet.setRGB(i+SIZE*(f%4),j+SIZE*(f/4),color);
            }
    }

    record Brush(double x, double z, double yaw, double time) {}

    void stroke(Brush b,double start,double end,int color,double... xy) {
        double c=Math.cos(b.yaw),s=Math.sin(b.yaw);
        for (int k=2;k<xy.length;k+=2) {
            double dx=xy[k]-xy[k-2], dz=xy[k+1]-xy[k-1];
            int n=(int)Math.ceil(Math.hypot(dx,dz)*3);
            for (int i=0;i<=n;i++) {
                double u=i/(double)n, f=(k/2.-1+u)/(xy.length/2.-1);
                double x=xy[k-2]+dx*u, z=xy[k-1]+dz*u;
                dot(b.x+c*x-s*z,b.z+c*z+s*x,start+(end-start)*f,color,b.time+f*.026);
            }
        }
    }

    void script(Brush b, int sign, int glyph) {
        // Short cuts, hooks and open loops in the direction of the moving brush.
        double h=sign;
        switch (glyph) {
            case 0 -> {
                stroke(b,2.5,.8,BLACK,-2,-h,1,3*h,0,h,3,4*h,2,0);
                stroke(b,1.4,.7,GREY,2,-h,4,-3*h);
            }
            case 1 -> {
                stroke(b,1.9,.9,BLACK,-2,0,2,-3*h,0,0,3,h,1,4*h,4,2*h);
                stroke(b,1.5,.5,BLACK,-1,h,1,3*h);
            }
            case 2 -> {
                stroke(b,2.2,1.0,BLACK,-2,-h,1,-4*h,0,h,2,3*h,5,h,3,0);
                stroke(b,1.5,.7,GREY,3,-2*h,5,-3*h);
            }
            case 3 -> {
                stroke(b,2.1,.6,BLACK,-1,2*h,3,-3*h,2,0,5,-2*h);
                stroke(b,1.9,.8,BLACK,0,2*h,4,3*h,2,h);
            }
            case 4 -> stroke(b,2.6,.9,BLACK,-2,2*h,1,-h,0,2*h,3,0,2,3*h,5,h);
            case 5 -> {
                stroke(b,2.2,.8,BLACK,-2,0,2,4*h,5,3*h,4,h,2,h,3,2*h);
                stroke(b,1.5,.6,GREY,0,-h,3,-3*h);
            }
        }
    }

    void rays(Random rnd) {
        for(int k=0;k<8;k++) {
            double yaw=k*ARC+.08, length=91-rnd.nextDouble()*4;
            double c=Math.cos(yaw),s=Math.sin(yaw);
            for (double d=3; d<length; d+=.25) {
                double wobble=.4*Math.sin(.52*d+k)+.27*Math.sin(.98*d-3*k);
                double w=1.55+.35*Math.cos(d*.76)+.33*Math.cos(d*1.18+k);
                dot(d*c-s*wobble, d*s+c*wobble,d<11?2.7:w, BLACK,d/length*.94);
            }
            for(double d=10+rnd.nextDouble()*4;d<length-3;d+=7+rnd.nextDouble()*5) {
                var b=new Brush(c*d,s*d,yaw,d/length*.94);
                script(b,rnd.nextBoolean()?1:-1,rnd.nextInt(6));
            }
            stroke(new Brush(length*c,length*s,yaw,.94),2.6,.3,BLACK,-3,0,0,-1,3,-1);
        }
    }

    void circle(Random rnd) {
        // The ring writes outward from each intersection, closing as the last tips reach the perimeter.
        for (int k=0;k<8;k++) {
            double start=k*ARC+.08;
            for (double a=0;a<ARC;a+=.004) {
                double r=R+.5*Math.sin((start+a)*37)+.32*Math.sin((start+a)*68);
                double t=.54+.40*(1-Math.abs(2*a/ARC-1));
                double width=1.7+.40*Math.cos((start+a)*52);
                dot(r*Math.cos(start+a),r*Math.sin(start+a),width,BLACK,t);
            }
            for(double a=.042; a<ARC-.025; a+=.124+.054*rnd.nextDouble()) {
                double x=Math.cos(start+a),z=Math.sin(start+a);
                var b = new Brush(R*x,R*z,start+a+Math.PI/2,.54+.4*(1-Math.abs(2*a/ARC-1)));
                script(b,rnd.nextBoolean()?1:-1,rnd.nextInt(6));
            }
        }
    }

    static void save(BufferedImage image,String path) throws Exception {
        var output=ROOT.resolve(path);
        Files.createDirectories(output.getParent());
        ImageIO.write(image,"PNG",output.toFile());
    }

    static void icon() throws Exception {
        var icon = new BufferedImage(32,32,BufferedImage.TYPE_INT_ARGB);
        for(int i=0;i<32;i++) for(int j=0;j<32;j++) {
            double x=i-15.5,z=j-15.5,d=Math.hypot(x,z);
            double sp=Math.min(Math.min(Math.abs(x),Math.abs(z)),Math.abs(Math.abs(x)-Math.abs(z))*.70);
            int paper=(d<9.5?0xffffe7ad:d<15?0xffe9b978:0xffb76e46);
            if (sp<1.08 && d>9.2 || d>10.5 && d<12.6) paper=0xff42242a;
            if (d>8.8 && d<10.7) paper=0xffae3726;
            double ax=Math.abs(x);
            boolean toe = Math.hypot(ax-5,z+1.8)<2.15 || Math.hypot(ax-2,z+5.1)<1.9;
            boolean pad = ax<=5 && z>=0 && z<7 && ax<2.8+z && z-ax<5;
            if (toe || pad) paper=0xff231622;
            icon.setRGB(i,j,paper);
        }
        save(icon,"gui/summoning.png");
    }

    public static void main(String[] args) throws Exception {
        var ink=new SealInk();
        var rnd=new Random(1482);
        ink.rays(rnd);
        ink.circle(rnd);
        save(ink.sheet,"entity/summoning_mark.png");
        icon();
    }
}

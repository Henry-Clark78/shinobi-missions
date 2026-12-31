package dev.shinobi.clone;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

final class Smoke {
    private Smoke() {}
    static void wolf(PactWolf wolf, boolean arriving) {
        if (!(wolf.level() instanceof ServerLevel level)) return;
        double x = wolf.getX(), y = wolf.getY(), z = wolf.getZ();
        // A compact core breaks outward, with a few low curls trailing the initial puff.
        int count = arriving ? 13 : 8;
        for (int i=0; i<count; i++) {
            double a = i*2.39996;
            double r = i < 4 ? .12 : i < 9 ? .33 : .46;
            double height = i < 4 ? .45+.14*i : .29+.13*(i%4);
            double drift = (i < 4 ? .079 : .119)*(arriving ? 1 : .65);
            double dx = Math.cos(a), dz = Math.sin(a);
            level.sendParticles(ShinobiClone.MIST.get(),x+r*dx,y+height,z+r*dz,0,
                    dx*drift, i < 4 ? .071 : .008+.009*(i%3), dz*drift,1);
        }
        level.sendParticles(ParticleTypes.POOF, x,y+.48,z, 4, .16,.19,.16, .031);
        level.playSound(null,x,y+.45,z,SoundEvents.BREEZE_SHOOT,SoundSource.PLAYERS,
                arriving ? .55f : .36f, arriving ? 1.09f : 1.54f);
        level.playSound(null,x,y+.1,z,SoundEvents.WOOL_HIT,SoundSource.PLAYERS,.85f,.61f);
    }

    static void burst(Shadow s, boolean appearing) {
        if (!(s.level() instanceof ServerLevel level)) return;
        double x = s.getX(), y = s.getY(), z = s.getZ();
        // Keep the face clear first. A low skirt and a higher, breaking ring.
        for (int i = 0; i < 10; i++) {
            double a = i * 2.39996 + .24*s.side();
            double dx = Math.cos(a), dz = Math.sin(a);
            double h = i < 5 ? .28 + .09*i : .84 + .19*(i-5);
            double radius = (i < 5 ? .34 : .22) * (appearing ? 1 : .66);
            double push = appearing ? .094 : .061;
            level.sendParticles(ShinobiClone.PUFF.get(), x+dx*radius, y+h, z+dz*radius,
                    0, dx*push, .012+.012*(i%4), dz*push, 1);
        }
        level.sendParticles(ParticleTypes.POOF, x,y+.87,z, 7, .29,.50,.29, .052);
        level.playSound(null,x,y+.85,z,SoundEvents.BREEZE_SHOOT,SoundSource.PLAYERS,
                appearing ? .38f : .25f, appearing ? 1.42f : 1.71f);
        level.playSound(null,x,y+.4,z,SoundEvents.WOOL_HIT,SoundSource.PLAYERS,.66f,.77f);
    }
}

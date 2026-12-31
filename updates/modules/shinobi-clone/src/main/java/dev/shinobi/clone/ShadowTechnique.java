package dev.shinobi.clone;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import shinobi.jutsu.Jutsu;

final class ShadowTechnique extends Jutsu {
    ShadowTechnique() { super(Rules.TECHNIQUE, "影分身之术", Rules.COST, Rules.COOLDOWN); }

    @Override
    public void windup(ServerPlayer player, int tick) {
        if (tick == 8) player.serverLevel().playSound(null, player.blockPosition(),
                SoundEvents.WOOL_HIT, SoundSource.PLAYERS, .48f, 1.45f);
    }

    @Override public boolean cast(ServerPlayer player) { return Clones.summon(player); }
}

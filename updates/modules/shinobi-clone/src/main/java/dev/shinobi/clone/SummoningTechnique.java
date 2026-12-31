package dev.shinobi.clone;

import dev.shinobi.motion.SummonContact;
import net.minecraft.server.level.ServerPlayer;
import shinobi.jutsu.Jutsu;

final class SummoningTechnique extends Jutsu {
    SummoningTechnique() { super(SummonContact.ID, "通灵之术", 0, Summons.COOLDOWN); }

    @Override public void windup(ServerPlayer player, int tick) {
        if (tick >= SummonContact.TOUCH) Summons.contact(player);
    }

    @Override public boolean cast(ServerPlayer player) { return Summons.release(player); }
}

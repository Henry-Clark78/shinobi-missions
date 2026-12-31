package dev.shinobi.tools;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;

public enum ToolKind {
    SHURIKEN(4, 2.2f, 10),
    KUNAI(6, 1.95f, 14);

    public final int damage;
    public final float speed;
    public final int cooldown;

    ToolKind(int damage, float speed, int cooldown) {
        this.damage = damage;
        this.speed = speed;
        this.cooldown = cooldown;
    }

    public Item item() {
        return this == SHURIKEN ? NinjaTools.SHURIKEN.get() : NinjaTools.KUNAI.get();
    }

    public EntityType<ThrownTool> projectile() {
        return this == SHURIKEN ? NinjaTools.THROWN_SHURIKEN.get() : NinjaTools.THROWN_KUNAI.get();
    }
}

package dev.shinobi.tools;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

public final class ThrowingItem extends Item {
    private final ToolKind kind;

    ThrowingItem(Properties properties, ToolKind kind) {
        super(properties);
        this.kind = kind;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.is(this) || player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }
        if (!level.isClientSide) {
            var projectile = new ThrownTool(kind, player, stack);
            projectile.shootFromRotation(player, player.getXRot(), player.getYRot(), 0, kind.speed, .28f);
            // Do not charge a player for a spawn cancelled by the server.
            if (!level.addFreshEntity(projectile)) return InteractionResultHolder.fail(stack);
            boolean star = kind == ToolKind.SHURIKEN;
            level.playSound(null, player.getX(), player.getEyeY(), player.getZ(),
                    star ? SoundEvents.SNOWBALL_THROW : SoundEvents.TRIDENT_THROW.value(),
                    SoundSource.PLAYERS, star ? .6f : .48f,
                    (star ? 1.57f : 1.36f) + level.random.nextFloat() * .08f);
            player.awardStat(Stats.ITEM_USED.get(this));
            stack.consume(1, player);
        }
        player.getCooldowns().addCooldown(this, kind.cooldown);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.shinobi_tools.throw", kind.damage, kind.cooldown / 20f)
                .withStyle(ChatFormatting.AQUA));
        lines.add(Component.translatable("tooltip.shinobi_tools.pickup").withStyle(ChatFormatting.GRAY));
        if (kind == ToolKind.KUNAI) {
            lines.add(Component.translatable("tooltip.shinobi_tools.raijin",
                    Component.keybind("key.shinobi_tools.raijin")).withStyle(ChatFormatting.YELLOW));
            lines.add(Component.translatable("tooltip.shinobi_tools.mark").withStyle(ChatFormatting.GRAY));
        }
    }
}

package dev.shinobi.blastfx;

import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = BlastFx.ID, dist = Dist.CLIENT)
public final class BlastFx {
    public static final String ID = "shinobi_blast_fx";
    private static final ModConfigSpec.BooleanValue ENABLED;
    private static final ModConfigSpec CONFIG;
    static {
        var builder = new ModConfigSpec.Builder();
        ENABLED = builder.comment("true 启用新版爆风乱舞，false 使用原版。游戏内可用 /blastfx 切换。")
                .define("enabled", true);
        CONFIG = builder.build();
    }

    public BlastFx(ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, CONFIG);
        NeoForge.EVENT_BUS.addListener(BlastFx::registerCommands);
    }

    public static boolean enabled() {
        return ENABLED.get();
    }

    private static void registerCommands(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("blastfx")
                .executes(c -> select(c.getSource(), !enabled()))
                .then(Commands.literal("old").executes(c -> select(c.getSource(), false)))
                .then(Commands.literal("new").executes(c -> select(c.getSource(), true))));
    }

    private static int select(net.minecraft.commands.CommandSourceStack source, boolean enabled) {
        ENABLED.set(enabled);
        CONFIG.save();
        source.sendSuccess(() -> Component.literal("爆风乱舞特效已切换为" + (enabled ? "新版" : "原版")), false);
        return 1;
    }
}

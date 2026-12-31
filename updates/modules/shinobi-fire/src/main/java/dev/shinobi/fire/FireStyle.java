package dev.shinobi.fire;

import dev.shinobi.fire.mixin.RegistryAccess;
import java.util.Arrays;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import shinobi.jutsu.JutsuNetwork;
import shinobi.jutsu.JutsuPlayerData;
import shinobi.jutsu.JutsuRegistry;

@Mod(FireStyle.ID)
public final class FireStyle {
    public static final String ID = "shinobi_fire";
    public static final String PHOENIX = "phoenix_fire";
    private static final String GRANTED = "shinobi_fire_granted";
    private static final DeferredRegister<EntityType<?>> TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, ID);
    public static final Supplier<EntityType<PhoenixSpark>> SPARK = TYPES.register("phoenix_spark",
            () -> EntityType.Builder.<PhoenixSpark>of(PhoenixSpark::new, MobCategory.MISC)
                    .sized(PhoenixSpark.SIZE, PhoenixSpark.SIZE).fireImmune().noSave().noSummon()
                    .clientTrackingRange(6).updateInterval(3).build(ID + ":phoenix_spark"));

    public FireStyle(IEventBus bus) {
        TYPES.register(bus);
        bus.addListener(this::setup);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, FireStyle::onLogin);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, PhoenixFire::tick);
        NeoForge.EVENT_BUS.addListener(PhoenixFire::logout);
        NeoForge.EVENT_BUS.addListener(PhoenixFire::changeDimension);
    }

    private void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            if (!JutsuRegistry.exists(PHOENIX)) RegistryAccess.fire$register(new PhoenixFire());
        });
    }

    private static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        CompoundTag data = player.getPersistentData();
        CompoundTag kept = data.getCompound(Player.PERSISTED_NBT_TAG);
        if (kept.getBoolean(GRANTED)) return;
        String[] slots = JutsuPlayerData.slots(player);
        if (!JutsuPlayerData.isLearned(player, PHOENIX)) JutsuPlayerData.learn(player, PHOENIX);
        if (!Arrays.asList(slots).contains(PHOENIX)) {
            int index = slots[4].isEmpty() ? 4 : Arrays.asList(slots).indexOf("");
            if (index >= 0) {
                slots[index] = PHOENIX;
                JutsuPlayerData.writeSlots(player, slots);
                player.sendSystemMessage(Component.literal("已习得火遁·凤仙火术 · 忍术栏 " + (index + 1)));
            } else {
                player.sendSystemMessage(Component.literal("已习得凤仙火术，忍术栏已满。可用 /jutsu bind 5 phoenix_fire 替换第 5 格。"));
            }
        }
        kept.putBoolean(GRANTED, true);
        data.put(Player.PERSISTED_NBT_TAG, kept);
        JutsuNetwork.sync(player);
    }
}

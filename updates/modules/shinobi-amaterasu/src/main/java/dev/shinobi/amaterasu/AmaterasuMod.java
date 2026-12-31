package dev.shinobi.amaterasu;

import dev.shinobi.amaterasu.mixin.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.core.UUIDUtil;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import shinobi.jutsu.JutsuNetwork;
import shinobi.jutsu.JutsuPlayerData;
import shinobi.jutsu.JutsuRegistry;
import shinobi.jutsu.JutsuService;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Arrays;
import java.util.function.Supplier;

@Mod(AmaterasuMod.ID)
public final class AmaterasuMod {
    public static final String ID = "shinobi_amaterasu";
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, ID);
    static final Supplier<SoundEvent> AMATERASU_SOUND = SOUNDS.register(
            "amaterasu", SoundEvent::createVariableRangeEvent);
    public static final String TECHNIQUE = "amaterasu";
    public static final int WINDUP_TICKS = 20;

    public static int windupTicks(String technique, int base) {
        return TECHNIQUE.equals(technique) ? WINDUP_TICKS : base;
    }

    private static final String GRANTED = ID + "_granted";
    private static final DeferredRegister<AttachmentType<?>> DATA = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, ID);
    public static final Supplier<AttachmentType<UUID>> BURN = DATA.register("burn", () ->
            AttachmentType.builder(() -> new UUID(0, 0)).serialize(UUIDUtil.CODEC).sync(UUIDUtil.STREAM_CODEC).build());
    private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, ID);
    public static final Supplier<EntityType<BlackFlame>> FLAME = TYPES.register("black_flame",
            () -> EntityType.Builder.<BlackFlame>of(BlackFlame::new, MobCategory.MISC)
                    .sized(0.6f, 1f).fireImmune().noSummon().clientTrackingRange(8)
                    .updateInterval(2).build(ID + ":black_flame"));

    public AmaterasuMod(IEventBus bus, ModContainer container) {
        SOUNDS.register(bus);
        container.registerConfig(ModConfig.Type.CLIENT, EyeConfig.SPEC);
        TYPES.register(bus);
        DATA.register(bus);
        NeoForge.EVENT_BUS.addListener(Burn::tick);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, AmaterasuMod::checkInterrupt);
        bus.addListener(this::setup);
        bus.addListener(this::packets);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, this::onLogin);
    }

    private void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            if (!JutsuRegistry.exists(TECHNIQUE)) RegistryAccess.register(new Amaterasu());
        });
    }

    public record Focus() implements CustomPacketPayload {
        public static final Type<Focus> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(ID, "focus"));
        public Type<Focus> type() { return TYPE; }
    }

    public record CancelFocus() implements CustomPacketPayload {
        public static final Type<CancelFocus> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(ID, "cancel_focus"));
        public Type<CancelFocus> type() { return TYPE; }
    }

    private static final java.util.Set<ServerPlayer> focusing =
            java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());

    static void beginFocus(ServerPlayer player) {
        focusing.add(player);
        PacketDistributor.sendToPlayer(player, new Focus());
    }

    static void releaseFocus(ServerPlayer player) {
        focusing.remove(player);
    }

    private static void checkInterrupt(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer p && focusing.contains(p) && !JutsuService.isCasting(p)) {
            focusing.remove(p);
            PacketDistributor.sendToPlayer(p, new CancelFocus());
        }
    }

    private void packets(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(CancelFocus.TYPE, StreamCodec.unit(new CancelFocus()),
                (message, context) -> dev.shinobi.amaterasu.client.EyeStrain.interrupt());
        event.registrar("1").playToClient(Focus.TYPE, StreamCodec.unit(new Focus()),
                (message, context) -> dev.shinobi.amaterasu.client.EyeStrain.begin());
    }

    // Keep the starter grant across respawns, including after an explicit /jutsu forget.
    private void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        CompoundTag data = player.getPersistentData();
        CompoundTag kept = data.getCompound(Player.PERSISTED_NBT_TAG);
        if (kept.getBoolean(GRANTED)) return;
        String[] slots = JutsuPlayerData.slots(player);
        if (!JutsuPlayerData.isLearned(player, TECHNIQUE)) JutsuPlayerData.learn(player, TECHNIQUE);
        if (!Arrays.asList(slots).contains(TECHNIQUE)) {
            int empty = slots[3].isEmpty() ? 3 : Arrays.asList(slots).indexOf("");
            if (empty >= 0) {
                slots[empty] = TECHNIQUE;
                JutsuPlayerData.writeSlots(player, slots);
                player.sendSystemMessage(Component.literal("已习得天照 · 忍术栏 " + (empty + 1)));
            } else {
                player.sendSystemMessage(Component.literal("已习得天照，忍术栏已满。可用 /jutsu bind <槽位> amaterasu 装备。"));
            }
        }
        kept.putBoolean(GRANTED, true);
        data.put(Player.PERSISTED_NBT_TAG, kept);
        JutsuNetwork.sync(player);
    }
}

package dev.shinobi.clone;

import dev.shinobi.clone.mixin.RegistryAccess;
import dev.shinobi.motion.SummonContact;
import java.util.Arrays;
import java.util.function.Supplier;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.animal.Wolf;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import shinobi.jutsu.JutsuNetwork;
import shinobi.jutsu.JutsuPlayerData;
import shinobi.jutsu.JutsuRegistry;

@Mod(ShinobiClone.ID)
public final class ShinobiClone {
    public static final String ID = "shinobi_clone";
    private static final String GRANT = "shinobi_clone_granted";
    private static final String SUMMON_GRANT = "shinobi_summoning_granted";
    private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, ID);
    private static final DeferredRegister<AttachmentType<?>> DATA = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, ID);
    private static final DeferredRegister<net.minecraft.core.particles.ParticleType<?>> PARTICLES =
            DeferredRegister.create(Registries.PARTICLE_TYPE, ID);
    public static final Supplier<SimpleParticleType> PUFF = PARTICLES.register("puff", () -> new SimpleParticleType(false));
    public static final Supplier<SimpleParticleType> MIST = PARTICLES.register("mist", () -> new SimpleParticleType(false));
    public static final Supplier<EntityType<Shadow>> SHADOW = TYPES.register(Rules.TECHNIQUE,
            () -> EntityType.Builder.<Shadow>of(Shadow::new, MobCategory.MISC)
                    .sized(.6f, 1.8f).eyeHeight(1.62f).noSave().noSummon()
                    .clientTrackingRange(8).updateInterval(2).build(ID + ":" + Rules.TECHNIQUE));
    public static final Supplier<EntityType<PactWolf>> WOLF = TYPES.register("summoned_wolf",
            () -> EntityType.Builder.<PactWolf>of(PactWolf::new, MobCategory.MISC)
                    .sized(.6f, .85f).eyeHeight(.68f).noSave().noSummon()
                    .clientTrackingRange(10).updateInterval(2).build(ID + ":summoned_wolf"));
    public static final Supplier<EntityType<SummoningMark>> MARK = TYPES.register("summoning_mark",
            () -> EntityType.Builder.<SummoningMark>of(SummoningMark::new, MobCategory.MISC)
                    .sized(SummoningMark.SIZE, .03f).noSave().noSummon()
                    .clientTrackingRange(8).updateInterval(1).build(ID + ":summoning_mark"));
    // The contract itself stays transient and server-side. Only its expiry goes to the caster.
    static final Supplier<AttachmentType<Summons>> CONTRACT = DATA.register("contract", () ->
            AttachmentType.builder(Summons::new).build());
    public static final Supplier<AttachmentType<Long>> UNTIL = DATA.register("until", () ->
            AttachmentType.builder(() -> 0L).sync((holder, to) -> holder == to, ByteBufCodecs.VAR_LONG).build());
    public static final Supplier<AttachmentType<Integer>> COUNT = DATA.register("count", () ->
            AttachmentType.builder(() -> 0).sync((holder, to) -> holder == to, ByteBufCodecs.VAR_INT).build());

    public ShinobiClone(IEventBus bus) {
        TYPES.register(bus);
        DATA.register(bus);
        PARTICLES.register(bus);
        bus.addListener(this::attributes);
        bus.addListener(this::setup);
        var game = NeoForge.EVENT_BUS;
        game.addListener(EventPriority.LOWEST, ShinobiClone::login);
        game.addListener(EventPriority.LOWEST, ShinobiClone::death);
        game.addListener(EventPriority.LOWEST, EchoTool::impact);
        game.addListener(Summons::tick);
        game.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> close(e.getEntity()));
        game.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> close(e.getEntity()));
        game.addListener((PlayerEvent.PlayerRespawnEvent e) -> close(e.getEntity()));
        game.addListener((ServerStoppingEvent e) -> {
            Clones.stop(e.getServer());
            e.getServer().getPlayerList().getPlayers().forEach(Summons::close);
        });
    }

    private void attributes(EntityAttributeCreationEvent event) {
        event.put(SHADOW.get(), Shadow.attributes().build());
        event.put(WOLF.get(), Wolf.createAttributes().build());
    }

    private void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            if (!JutsuRegistry.exists(Rules.TECHNIQUE)) RegistryAccess.shadow$register(new ShadowTechnique());
            if (!JutsuRegistry.exists(SummonContact.ID)) RegistryAccess.shadow$register(new SummoningTechnique());
        });
    }

    private static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        var data = player.getPersistentData();
        var persistent = data.getCompound(Player.PERSISTED_NBT_TAG);
        if (persistent.getBoolean(GRANT) && persistent.getBoolean(SUMMON_GRANT)) return;
        var slots = JutsuPlayerData.slots(player);
        if (!persistent.getBoolean(GRANT)) {
            grant(player, slots, Rules.TECHNIQUE, 5, "影分身之术", "每次召唤 1 个，消耗 "
                    + Rules.COST + " 点查克拉 · 潜行时施术可全部收回");
            persistent.putBoolean(GRANT, true);
        }
        if (!persistent.getBoolean(SUMMON_GRANT)) {
            grant(player, slots, SummonContact.ID, 6, "通灵之术", "通灵狼助战 60 秒 · 潜行时施术可送回");
            persistent.putBoolean(SUMMON_GRANT, true);
        }
        JutsuPlayerData.writeSlots(player, slots);
        data.put(Player.PERSISTED_NBT_TAG, persistent);
        JutsuNetwork.sync(player);
    }

    private static void grant(ServerPlayer player, String[] slots, String id, int preferred, String name, String tip) {
        JutsuPlayerData.learn(player, id);
        if (Arrays.asList(slots).contains(id)) return;
        int slot = slots[preferred].isEmpty() ? preferred : Arrays.asList(slots).indexOf("");
        if (slot >= 0) slots[slot] = id;
        String message = slot < 0 ? "，忍术栏已满。" : " · 忍术栏 " + (slot+1) + " · " + tip;
        player.sendSystemMessage(Component.literal("已习得" + name + message));
    }

    private static void close(Player player) {
        Clones.close(player);
        if (player instanceof ServerPlayer owner) Summons.close(owner);
    }

    private static void death(LivingDeathEvent e) {
        if (!e.isCanceled() && e.getEntity() instanceof ServerPlayer p) close(p);
    }
}

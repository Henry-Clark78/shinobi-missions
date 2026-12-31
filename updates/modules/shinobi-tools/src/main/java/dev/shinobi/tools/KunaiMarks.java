package dev.shinobi.tools;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Each target saves its throwers, never an item or a global Glowing effect. */
public final class KunaiMarks {
    private static final DeferredRegister<AttachmentType<?>> TYPES =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, NinjaTools.ID);
    private static final Supplier<AttachmentType<List<UUID>>> OWNERS = TYPES.register("kunai_marks",
            () -> AttachmentType.builder(() -> List.<UUID>of()).serialize(UUIDUtil.CODEC.listOf()).build());

    private KunaiMarks() {}

    static void register(IEventBus bus) {
        TYPES.register(bus);
        NeoForge.EVENT_BUS.addListener(KunaiMarks::startTracking);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, KunaiMarks::death);
    }

    public static boolean has(ServerPlayer owner, LivingEntity target) {
        return target.isAlive() && target != owner && owner.level() == target.level()
                && target.hasData(OWNERS.get()) && target.getData(OWNERS.get()).contains(owner.getUUID());
    }

    static void add(ServerPlayer owner, LivingEntity target) {
        if (target == owner || !target.isAlive() || target.isSpectator() || owner.level() != target.level()) return;
        var owners = new ArrayList<>(target.getData(OWNERS.get()));
        if (!owners.contains(owner.getUUID())) {
            owners.add(owner.getUUID());
            target.setData(OWNERS.get(), List.copyOf(owners));
        }
        send(owner, target, true);
    }

    static void consume(ServerPlayer owner, LivingEntity target) {
        var owners = new ArrayList<>(target.getData(OWNERS.get()));
        owners.remove(owner.getUUID());
        if (owners.isEmpty()) target.removeData(OWNERS.get());
        else target.setData(OWNERS.get(), List.copyOf(owners));
        send(owner, target, false);
    }

    private static void startTracking(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer owner && event.getTarget() instanceof LivingEntity target
                && has(owner, target)) send(owner, target, true);
    }

    private static void death(LivingDeathEvent event) {
        var target = event.getEntity();
        if (event.isCanceled() || target.level().isClientSide || !target.hasData(OWNERS.get())) return;
        for (UUID id : target.getData(OWNERS.get())) {
            if (target.level().getPlayerByUUID(id) instanceof ServerPlayer owner) send(owner, target, false);
        }
        target.removeData(OWNERS.get());
    }

    private static void send(ServerPlayer owner, LivingEntity target, boolean present) {
        PacketDistributor.sendToPlayer(owner, new MarkUpdate(target.getId(), target.getUUID(), present));
    }
}

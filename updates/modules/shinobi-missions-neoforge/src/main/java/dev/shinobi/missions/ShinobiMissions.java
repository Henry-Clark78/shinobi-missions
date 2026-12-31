package dev.shinobi.missions;

import dev.shinobi.missions.model.MissionLog;
import dev.shinobi.missions.network.BoardPayload;
import dev.shinobi.missions.network.MissionRequest;
import dev.shinobi.missions.server.MissionCommands;
import dev.shinobi.missions.server.MissionConfig;
import dev.shinobi.missions.server.MissionService;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

@Mod(ShinobiMissions.ID)
public final class ShinobiMissions {
    public static final String ID = "shinobi_missions";
    private static final class PlayerAttachments {
        private static final DeferredRegister<AttachmentType<?>> REGISTRY =
                DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, ID);
        private static final Supplier<AttachmentType<MissionLog>> LOG = REGISTRY.register("missions",
                () -> AttachmentType.builder(() -> MissionLog.EMPTY).serialize(MissionLog.CODEC).copyOnDeath().build());
    }

    public static AttachmentType<MissionLog> missionLogType() {
        return PlayerAttachments.LOG.get();
    }

    private final MissionService missions = new MissionService(
            FMLPaths.CONFIGDIR.get().resolve(MissionConfig.FILE_NAME));

    public ShinobiMissions(IEventBus modBus) {
        PlayerAttachments.REGISTRY.register(modBus);
        modBus.addListener(this::registerPayloads);
        NeoForge.EVENT_BUS.addListener(this::registerCommands);
        NeoForge.EVENT_BUS.addListener(this::start);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, this::onDeath);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }

    private void registerPayloads(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1").optional();
        registrar.playToServer(MissionRequest.ID, MissionRequest.CODEC, (request, context) -> {
            if (context.player() instanceof ServerPlayer player) missions.handle(player, request);
        });
        registrar.playToClient(BoardPayload.ID, BoardPayload.CODEC,
                (board, context) -> dev.shinobi.missions.client.MissionsClient.receive(board));
    }

    private void registerCommands(RegisterCommandsEvent event) {
        MissionCommands.register(event.getDispatcher(), missions);
    }

    private void start(ServerStartingEvent event) {
        missions.start();
    }

    private void onDeath(LivingDeathEvent event) {
        if (!event.isCanceled() && !event.getEntity().level().isClientSide()) {
            missions.onDeath(event.getEntity(), event.getSource());
        }
    }
}

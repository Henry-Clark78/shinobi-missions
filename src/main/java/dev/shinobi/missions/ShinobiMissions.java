package dev.shinobi.missions;

import dev.shinobi.missions.network.BoardPayload;
import dev.shinobi.missions.network.MissionRequest;
import dev.shinobi.missions.server.MissionCommands;
import dev.shinobi.missions.server.MissionConfig;
import dev.shinobi.missions.server.MissionService;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.util.Identifier;

public final class ShinobiMissions implements ModInitializer {
    public static final String ID = "shinobi_missions";

    public static Identifier id(String path) {
        return Identifier.of(ID, path);
    }

    @Override
    public void onInitialize() {
        MissionService missions = new MissionService(
                FabricLoader.getInstance().getConfigDir().resolve(MissionConfig.FILE_NAME));
        PayloadTypeRegistry.playS2C().register(BoardPayload.ID, BoardPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(MissionRequest.ID, MissionRequest.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(MissionRequest.ID,
                (request, context) -> missions.handle(context.player(), request));
        CommandRegistrationCallback.EVENT.register((dispatcher, registries, environment) ->
                MissionCommands.register(dispatcher, missions));
        ServerLifecycleEvents.SERVER_STARTING.register(server -> missions.start());
        ServerLivingEntityEvents.AFTER_DEATH.register(missions::onDeath);
    }
}

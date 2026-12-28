package dev.shinobi.missions;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.shinobi.missions.client.MissionScreen;
import dev.shinobi.missions.model.MissionLog;
import dev.shinobi.missions.model.MissionTerms;
import dev.shinobi.missions.model.Rank;
import dev.shinobi.missions.server.MissionConfig;
import dev.shinobi.missions.server.MissionService;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screen.DeathScreen;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.command.permission.PermissionPredicate;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.resource.ResourceType;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Files;
import java.util.Objects;
import java.util.function.Predicate;

/** Runs with a real client and integrated server. Entity types here are fixtures only. */
public final class MissionClientTest implements FabricClientGameTest {
    private ClientGameTestContext client;
    private TestServerContext server;

    @Override
    public void runTest(ClientGameTestContext context) {
        client = context;
        // On software renderers, large blurred loading screens can stall the
        // sync between client frames and integrated-server chunk generation.
        client.getInput().resizeWindow(480, 300);
        client.runOnClient(mc -> {
            mc.options.getMenuBackgroundBlurriness().setValue(0);
            mc.options.getViewDistance().setValue(3);
            mc.options.getSimulationDistance().setValue(5);
        });
        verifyBackgroundPack();
        TestWorldSave save;
        try (TestSingleplayerContext world = client.worldBuilder()
                .adjustSettings(settings -> settings.setCheatsEnabled(true)).create()) {
            save = world.getWorldSave();
            server = world.getServer();
            world.getClientWorld().waitForChunksRender();
            check(log().equals(MissionLog.EMPTY), "New player already has missions");
            client.getInput().pressKey(GLFW.GLFW_KEY_J);
            client.waitForScreen(MissionScreen.class);
            screenshot("01-mission-scroll");
            click(Rank.S.label());
            screenshot("02-s-rank");
            click(Rank.D.label());
            click("D03");
            screenshot("08-detail");
            click("返回列表");
            click(Rank.B.label());
            screenshot("09-b-list");
            client.runOnClient(mc -> {
                var labels = mc.currentScreen.children().stream().filter(ClickableWidget.class::isInstance)
                        .map(w -> ((ClickableWidget) w).getMessage().getString()).filter(t -> t.matches("[DCBAS]0[1-5]")).toList();
                check(labels.equals(java.util.List.of("B01","B02","B03","B04","B05")), "Mixed rank list " + labels);
            });
            click(Rank.D.label());
            click("D03");
            click("接取任务");
            await(log -> log.active().isPresent());
            check(log().active().orElseThrow().rank() == Rank.D, "Wrong rank accepted");
            command("mission accept S");
            command("mission claim");
            client.waitTicks(5);
            check(log().active().orElseThrow().rank() == Rank.D && log().points() == 0, "Early claim/replacement");
            kill(EntityType.COW, Cause.MELEE);
            kill(EntityType.ZOMBIE, Cause.ENVIRONMENT);
            check(progress() == 0, "Passive or environmental death counted");
            kill(EntityType.ZOMBIE, Cause.MELEE);
            check(progress() == 1, "Melee did not count exactly once");
            kill(EntityType.ZOMBIE, Cause.ARROW);
            check(progress() == 2, "Ranged kill did not count exactly once");
            verifyIndependentPlayer();
            screenshot("03-progress");
            client.getInput().pressKey(GLFW.GLFW_KEY_J);
            client.waitForScreen(null);
            verifyRespawn();
        }
        try (TestSingleplayerContext world = save.open()) {
            server = world.getServer();
            check(progress() == 2 && log().active().orElseThrow().slot() == 3, "World reload lost progress or slot");
            command("mission");
            client.waitForScreen(MissionScreen.class);
            kill(EntityType.ZOMBIE, Cause.MELEE);
            kill(EntityType.ZOMBIE, Cause.MELEE);
            check(progress() == 3, "Goal did not cap progress");
            screenshot("04-ready");
            int xp = experience();
            click("交付领奖");
            await(log -> log.active().isEmpty());
            command("mission claim");
            client.waitTicks(5);
            check(log().points() == 5 && log().completed() == 1 && experience() == xp + 30,
                    "Expected one payment of 30 XP and 5 points, got XP delta " + (experience() - xp) + ", log " + log());
            screenshot("05-claimed");
            command("mission accept s 5");
            await(log -> log.active().isPresent());
            check(log().active().orElseThrow().rank() == Rank.S, "S rank was locked");
            check(log().active().orElseThrow().slot() == 5, "Wrong S slot");
            click("查看当前任务");
            click("放弃任务");
            screenshot("06-confirm");
            client.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
            check(log().active().isPresent(), "Cancel confirmation lost mission");
            click("放弃任务");
            click("确认放弃");
            await(log -> log.active().isEmpty());
            check(log().points() == 5 && log().completed() == 1, "Abandon changed previous rewards");
            client.getInput().resizeWindow(640, 480);
            client.runOnClient(mc -> mc.options.getGuiScale().setValue(2));
            click(Rank.B.label());
            screenshot("07-small-window");
            click("关闭");
            client.waitForScreen(null);
        }
        try (TestSingleplayerContext world = save.open()) {
            server = world.getServer();
            check(log().points() == 5 && log().completed() == 1 && log().active().isEmpty(),
                    "World reload lost rewards or resurrected mission");
            verifyReloadAndClaims();
        }
        System.out.println("SHINOBI_MISSION_FLOW_OK");
    }

    private void verifyBackgroundPack() {
        client.runOnClient(mc -> {
            var packs = mc.getResourcePackManager();
            packs.scanPacks();
            var profile = Objects.requireNonNull(packs.getProfile("file/shinobi-missions-background-1.21.11.zip"),
                    "Background pack not found by game");
            check(profile.getCompatibility().isCompatible(), "Wrong resource pack version");
            try (var pack = profile.createResourcePack()) {
                var png = pack.open(ResourceType.CLIENT_RESOURCES, ShinobiMissions.id("textures/gui/mission_scroll.png"));
                check(png != null, "Background pack has no scroll texture");
            }
        });
        System.out.println("BACKGROUND_PACK_OK");
    }

    private void verifyIndependentPlayer() {
        try {
            server.runOnServer(mc -> {
                var world = player(mc).getEntityWorld();
                var other = FakePlayer.get(world);
                var source = other.getCommandSource().withPermissions(PermissionPredicate.NONE);
                var commands = mc.getCommandManager().getDispatcher();
                var root = commands.getRoot().getChild("mission");
                check(!root.getChild("reload").canUse(source), "Regular players can reload configuration");
                check(commands.execute("mission accept C", source) == 1, "Second player could not accept");
                var target = Objects.requireNonNull(EntityType.ZOMBIE.create(world, SpawnReason.COMMAND));
                target.disableExperienceDropping();
                target.setPosition(player(mc).getX() + 12, player(mc).getY(), player(mc).getZ());
                world.spawnEntity(target);
                target.damage(world, other.getDamageSources().playerAttack(other), 1000f);
                check(MissionService.getLog(other).active().orElseThrow().progress() == 1, "Second player has no kill");
                check(MissionService.getLog(player(mc)).active().orElseThrow().progress() == 2, "Another player got credit");
                check(commands.execute("mission abandon confirm A", source) == 0, "Wrong rank was abandoned");
                check(commands.execute("mission abandon confirm C", source) == 1, "Valid abandon command failed");
            });
        } catch (CommandSyntaxException error) {
            throw new AssertionError(error);
        }
        System.out.println("SECOND_PLAYER_AND_PERMISSIONS_OK");
    }

    private void verifyRespawn() {
        MissionLog before = log();
        server.runOnServer(mc -> player(mc).kill(player(mc).getEntityWorld()));
        client.waitForScreen(DeathScreen.class);
        client.runOnClient(mc -> Objects.requireNonNull(mc.player).requestRespawn());
        client.waitFor(mc -> mc.player != null && mc.player.isAlive() && mc.currentScreen == null);
        check(log().equals(before), "Respawn lost progress");
        System.out.println("RESPAWN_OK");
    }

    private void verifyReloadAndClaims() {
        var file = FabricLoader.getInstance().getConfigDir().resolve(MissionConfig.FILE_NAME);
        command("mission accept D");
        await(log -> log.active().isPresent());
        try {
            String defaults = Files.readString(file);
            try {
                Files.writeString(file, defaults.replace("\"kills\": 3,", "\"kills\": 1,")
                        .replace("\"points\": 5\n", "\"points\": 17\n"));
                command("mission reload");
                client.waitTicks(5);
                check(log().active().orElseThrow().terms().equals(new MissionTerms(3, 30, 5)),
                        "Reload changed accepted offer");
                command("mission abandon confirm D");
                await(log -> log.active().isEmpty());
                command("mission accept d");
                await(log -> log.active().isPresent());
                check(log().active().orElseThrow().terms().equals(new MissionTerms(1, 30, 17)),
                        "New offer did not use reloaded values");
                kill(EntityType.ZOMBIE, Cause.MELEE);
                int xp = experience();
                command("mission claim");
                command("mission claim");
                await(log -> log.active().isEmpty());
                client.waitTicks(3);
                check(experience() == xp + 30 && log().points() == 22 && log().completed() == 2,
                        "Reloaded command claim did not pay exactly once");
            } finally {
                Files.writeString(file, defaults);
            }
        } catch (IOException error) {
            throw new AssertionError(error);
        }
        System.out.println("CONFIG_AND_CLAIM_OK");
    }

    private void screenshot(String name) {
        boolean small = name.startsWith("07-");
        if (!small) {
            client.getInput().resizeWindow(1200, 800);
            client.runOnClient(mc -> mc.options.getGuiScale().setValue(3));
        }
        client.getInput().setCursorPos(8, 8);
        client.waitTicks(3);
        client.takeScreenshot(name);
        client.getInput().resizeWindow(480, 300);
        client.runOnClient(mc -> mc.options.getGuiScale().setValue(1));
        client.waitTick();
    }

    private void click(String label) {
        client.waitTicks(2);
        double[] pos = client.computeOnClient(mc -> {
            var screen = Objects.requireNonNull(mc.currentScreen);
            var button = screen.children().stream().filter(ClickableWidget.class::isInstance)
                    .map(ClickableWidget.class::cast)
                    .filter(widget -> widget.getMessage().getString().equals(label)).findFirst()
                    .orElseThrow(() -> new AssertionError("Missing button " + label));
            return new double[] {
                    (button.getX() + button.getWidth() * 0.5) * mc.getWindow().getWidth() / screen.width,
                    (button.getY() + button.getHeight() * 0.5) * mc.getWindow().getHeight() / screen.height
            };
        });
        client.getInput().setCursorPos(pos[0], pos[1]);
        client.waitTick();
        client.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        client.waitTicks(2);
    }

    private void command(String command) {
        client.runOnClient(mc -> Objects.requireNonNull(mc.getNetworkHandler()).sendChatCommand(command));
    }

    private void await(Predicate<MissionLog> condition) {
        for (int i = 0; i < 80; i++) {
            if (condition.test(log())) return;
            client.waitTick();
        }
        throw new AssertionError("Unexpected mission state " + log());
    }

    private enum Cause { MELEE, ARROW, ENVIRONMENT }

    private void kill(EntityType<? extends LivingEntity> type, Cause cause) {
        server.runOnServer(mc -> {
            ServerPlayerEntity player = player(mc);
            var world = player.getEntityWorld();
            var mob = Objects.requireNonNull(type.create(world, SpawnReason.COMMAND));
            // Random respawn positions can otherwise put the player within reach
            // of old vanilla XP orbs while the test measures the mission payout.
            mob.disableExperienceDropping();
            mob.setPosition(player.getX() + 12, player.getY() + 1, player.getZ());
            world.spawnEntity(mob);
            var sources = player.getDamageSources();
            var damage = switch (cause) {
                case MELEE -> sources.playerAttack(player);
                case ARROW -> sources.arrow(Objects.requireNonNull(
                        EntityType.ARROW.create(world, SpawnReason.COMMAND)), player);
                case ENVIRONMENT -> sources.fall();
            };
            mob.damage(world, damage, 1000f);
            check(!mob.isAlive(), "Test target did not die");
        });
    }

    private static ServerPlayerEntity player(MinecraftServer server) {
        return server.getPlayerManager().getPlayerList().getFirst();
    }

    private int progress() { return log().active().orElseThrow().progress(); }
    private int experience() { return server.computeOnServer(mc -> player(mc).totalExperience); }
    private MissionLog log() { return server.computeOnServer(mc -> MissionService.getLog(player(mc))); }

    private void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}

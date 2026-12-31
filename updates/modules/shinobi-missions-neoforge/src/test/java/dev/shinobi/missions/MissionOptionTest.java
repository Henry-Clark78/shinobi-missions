package dev.shinobi.missions;

import com.mojang.serialization.JsonOps;
import dev.shinobi.missions.model.*;
import dev.shinobi.missions.server.MissionOptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class MissionOptionTest {
    @TempDir Path temp;

    @Test
    void everyNumberIsIndependentAndSurvivesSaving() throws IOException {
        var catalog = MissionOptions.load(temp.resolve("base.json"));
        assertEquals(25, catalog.options().size());
        for (Rank rank : Rank.values()) {
            for (int i = 1; i <= 5; i++) {
                assertEquals(MissionOption.PENDING, catalog.option(rank, i));
                var log = MissionLog.EMPTY.accept(rank, i, catalog).recordKill();
                var saved = MissionLog.CODEC.encodeStart(JsonOps.INSTANCE, log).getOrThrow();
                var active = MissionLog.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow().active().orElseThrow();
                assertEquals(rank, active.rank());
                assertEquals(i, active.slot());
                assertEquals(1, active.progress());
            }
        }
        assertSame(MissionLog.EMPTY, MissionLog.EMPTY.accept(Rank.B, 6, catalog));
        assertSame(MissionLog.EMPTY, MissionLog.EMPTY.accept(Rank.B, 0, catalog));
    }

    @Test
    void editingOneEntryLeavesOtherRanksAndAcceptedCopiesAlone() throws IOException {
        Path base = temp.resolve("base.json");
        var first = MissionOptions.load(base);
        var accepted = MissionLog.EMPTY.accept(Rank.D, 1, first);
        Path file = temp.resolve("shinobi_mission_options.json");
        Files.writeString(file, Files.readString(file).replaceFirst("待定", "测试"));
        var changed = MissionOptions.load(base);
        assertEquals("测试", changed.option(Rank.D, 1).name());
        assertEquals(MissionOption.PENDING, changed.option(Rank.D, 2));
        assertEquals(MissionOption.PENDING, changed.option(Rank.B, 1));
        var json = MissionLog.CODEC.encodeStart(JsonOps.INSTANCE, accepted).getOrThrow();
        var old = json.getAsJsonObject().getAsJsonObject("active");
        old.remove("slot");
        old.remove("option");
        assertEquals(accepted, MissionLog.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
        Files.writeString(file, Files.readString(file).replace("D02", "D01"));
        assertThrows(IOException.class, () -> MissionOptions.load(base));
    }
}

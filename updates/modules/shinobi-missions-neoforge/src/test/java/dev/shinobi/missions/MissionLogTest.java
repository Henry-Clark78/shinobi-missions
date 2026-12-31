package dev.shinobi.missions;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import dev.shinobi.missions.model.ActiveMission;
import dev.shinobi.missions.model.MissionCatalog;
import dev.shinobi.missions.model.MissionLog;
import dev.shinobi.missions.model.MissionTerms;
import dev.shinobi.missions.model.Rank;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.EnumMap;
import java.util.Optional;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class MissionLogTest {
    private static final MissionCatalog DEFAULT = MissionCatalog.DEFAULT;

    @ParameterizedTest
    @EnumSource(Rank.class)
    void everyRankIsOpenRepeatableAndPaysOnce(Rank rank) {
        MissionTerms terms = DEFAULT.get(rank);
        MissionLog log = MissionLog.EMPTY;
        assertEquals(rank, Rank.parse(rank.name().toLowerCase()).orElseThrow());
        for (int round = 1; round <= 2; round++) {
            log = log.accept(rank, DEFAULT);
            for (int count = 0; count < terms.kills(); count++) {
                assertEquals(count, log.active().orElseThrow().progress());
                assertSame(log, log.accept(Rank.S, DEFAULT));
                assertSame(log, log.claim());
                log = log.recordKill();
            }
            assertTrue(log.active().orElseThrow().ready());
            assertSame(log, log.recordKill());
            assertSame(log, log.abandon());
            log = log.claim();
            assertEquals(new MissionLog((long) round * terms.points(), round, Optional.empty()), log);
            assertSame(log, log.claim());
        }
    }

    @Test
    void twoPlayersAndAnAbandonmentAreIsolated() {
        MissionLog first = MissionLog.EMPTY.accept(Rank.B, DEFAULT).recordKill();
        MissionLog second = MissionLog.EMPTY.accept(Rank.B, DEFAULT);
        assertEquals(0, second.active().orElseThrow().progress());
        assertEquals(MissionLog.EMPTY, first.abandon());
        assertEquals(second, first.abandon().accept(Rank.B, DEFAULT));
        assertSame(MissionLog.EMPTY, MissionLog.EMPTY.recordKill());
        assertSame(MissionLog.EMPTY, MissionLog.EMPTY.abandon());
        assertTrue(Rank.parse("SS").isEmpty());
    }

    @Test
    void acceptedTermsSurviveConfigChangeAndSaveRoundTrip() {
        MissionLog accepted = MissionLog.EMPTY.accept(Rank.D, DEFAULT).recordKill();
        var changed = new EnumMap<>(DEFAULT.offers());
        changed.put(Rank.D, new MissionTerms(1, 77, 100));
        MissionCatalog reloaded = new MissionCatalog(changed);
        changed.clear();
        JsonElement data = MissionLog.CODEC.encodeStart(JsonOps.INSTANCE, accepted).getOrThrow();
        MissionLog restored = MissionLog.CODEC.parse(JsonOps.INSTANCE, data).getOrThrow();
        assertEquals(accepted, restored);
        assertEquals(new MissionTerms(3, 30, 5), restored.active().orElseThrow().terms());
        MissionLog finished = restored.recordKill().recordKill().claim();
        assertEquals(5, finished.points());
        assertEquals(105, finished.accept(Rank.D, reloaded).recordKill().claim().points());
    }

    @Test
    void invalidProgressCannotCreateAClaimableMission() {
        MissionLog started = MissionLog.EMPTY.accept(Rank.D, DEFAULT);
        JsonElement encoded = MissionLog.CODEC.encodeStart(JsonOps.INSTANCE, started).getOrThrow();
        var active = encoded.getAsJsonObject().getAsJsonObject("active");
        for (int progress : new int[] {-1, 4, 10000}) {
            active.addProperty("progress", progress);
            assertTrue(MissionLog.CODEC.parse(JsonOps.INSTANCE, encoded).error().isPresent());
        }
        active.addProperty("progress", 3);
        active.addProperty("rank", "X");
        assertTrue(MissionLog.CODEC.parse(JsonOps.INSTANCE, encoded).error().isPresent());
    }

    @Test
    void largeTotalsNeverWrapNegative() {
        MissionLog ready = new MissionLog(Long.MAX_VALUE - 1, Long.MAX_VALUE,
                Optional.of(new ActiveMission(Rank.S, DEFAULT.get(Rank.S), DEFAULT.get(Rank.S).kills())));
        MissionLog paid = ready.claim();
        assertEquals(Long.MAX_VALUE, paid.points());
        assertEquals(Long.MAX_VALUE, paid.completed());
    }

    @Test
    void mixedActionsNeverPayWithoutConsumingACompletedMission() {
        Random random = new Random(12111);
        MissionLog log = MissionLog.EMPTY;
        long expectedPoints = 0, completed = 0;
        Rank[] ranks = Rank.values();
        for (int step = 0; step < 30_000; step++) {
            switch (random.nextInt(12)) {
                case 0, 1 -> log = log.accept(ranks[random.nextInt(ranks.length)], DEFAULT);
                case 2 -> log = log.abandon();
                case 3, 4 -> {
                    if (log.active().filter(ActiveMission::ready).isPresent()) {
                        expectedPoints += log.active().orElseThrow().terms().points();
                        completed++;
                    }
                    log = log.claim();
                }
                default -> log = log.recordKill();
            }
            assertEquals(expectedPoints, log.points());
            assertEquals(completed, log.completed());
            log.active().ifPresent(active -> assertTrue(active.progress() >= 0 && active.progress() <= active.terms().kills()));
        }
        assertTrue(completed > 50);
    }
}

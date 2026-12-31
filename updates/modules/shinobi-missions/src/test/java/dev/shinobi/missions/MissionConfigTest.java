package dev.shinobi.missions;

import dev.shinobi.missions.model.MissionCatalog;
import dev.shinobi.missions.model.MissionTerms;
import dev.shinobi.missions.model.Rank;
import dev.shinobi.missions.server.MissionConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class MissionConfigTest {
    @TempDir Path temp;

    @Test
    void defaultsAreCreatedOnceAndCanBeEdited() throws IOException {
        Path path = temp.resolve("config").resolve(MissionConfig.FILE_NAME);
        assertEquals(MissionCatalog.DEFAULT, MissionConfig.load(path));
        assertEquals(MissionCatalog.DEFAULT, MissionConfig.load(path));
        String edited = Files.readString(path).replace("\"kills\": 3,", "\"kills\": 9,");
        Files.writeString(path, edited);
        assertEquals(new MissionTerms(9, 30, 5), MissionConfig.load(path).get(Rank.D));
        assertEquals(edited, Files.readString(path));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-2", "10000", "1.5", "\"3\"", "null", "false", "{}", "[]", "4294967297"})
    void rejectsMalformedGoalsWithoutOverwritingTheFile(String invalid) throws IOException {
        Path path = temp.resolve(MissionConfig.FILE_NAME);
        MissionConfig.load(path);
        String text = Files.readString(path).replace("\"kills\": 3,", "\"kills\": " + invalid + ",");
        Files.writeString(path, text);
        assertThrows(IOException.class, () -> MissionConfig.load(path));
        assertEquals(text, Files.readString(path));
    }

    @Test
    void rejectsBadRanksFieldsAndRewards() throws IOException {
        Path path = temp.resolve(MissionConfig.FILE_NAME);
        MissionConfig.load(path);
        String valid = Files.readString(path);
        for (String invalid : new String[]{
                "", "[]", "{}", "{", "null", valid + " []",
                valid.replace("\"D\"", "\"X\""),
                valid.replace("\"C\"", "\"D\""),
                valid.replace("\"experience\": 30,", ""),
                valid.replace("\"points\": 5", "\"points\": -1"),
                valid.replace("\"points\": 5", "\"points\": 5, \"points\": 2"),
                valid.replace("\"points\": 5", "\"points\": 5, \"extra\": 1"),
                valid.replace("\"experience\": 30,", "\"experience\": 100000,")
        }) {
            Files.writeString(path, invalid);
            assertThrows(IOException.class, () -> MissionConfig.load(path), invalid);
        }
    }
}

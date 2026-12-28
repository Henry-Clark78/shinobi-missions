package dev.shinobi.missions.server;

import com.google.gson.GsonBuilder;
import com.google.gson.Strictness;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import dev.shinobi.missions.model.MissionCatalog;
import dev.shinobi.missions.model.MissionTerms;
import dev.shinobi.missions.model.Rank;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public final class MissionConfig {
    public static final String FILE_NAME = "shinobi_missions.json";
    private static final Set<String> FIELDS = Set.of("kills", "experience", "points");

    private MissionConfig() {}

    public static MissionCatalog load(Path file) throws IOException {
        if (Files.notExists(file)) {
            Files.createDirectories(file.getParent());
            String defaults = new GsonBuilder().setPrettyPrinting().create()
                    .toJson(new EnumMap<>(MissionCatalog.DEFAULT.offers()));
            Files.writeString(file, defaults + "\n", StandardOpenOption.CREATE_NEW);
            return MissionCatalog.DEFAULT;
        }

        // Read the original tokens so duplicate keys and fractional kill counts cannot be silently coerced.
        try (JsonReader reader = new JsonReader(Files.newBufferedReader(file))) {
            reader.setStrictness(Strictness.STRICT);
            Map<Rank, MissionTerms> offers = new EnumMap<>(Rank.class);
            reader.beginObject();
            while (reader.hasNext()) {
                String name = reader.nextName();
                Rank rank = Rank.parse(name).orElseThrow(() -> new IOException("未知等级 " + name));
                if (offers.containsKey(rank)) throw new IOException("等级重复 " + name);
                offers.put(rank, readOffer(reader, rank));
            }
            reader.endObject();
            if (reader.peek() != JsonToken.END_DOCUMENT) throw new IOException("配置末尾有多余内容");
            return new MissionCatalog(offers);
        } catch (IllegalStateException | IllegalArgumentException wrongFormat) {
            throw new IOException(wrongFormat.getMessage(), wrongFormat);
        }
    }

    private static MissionTerms readOffer(JsonReader reader, Rank rank) throws IOException {
        Map<String, Integer> values = new HashMap<>();
        reader.beginObject();
        while (reader.hasNext()) {
            String name = reader.nextName();
            if (!FIELDS.contains(name) || values.containsKey(name)) {
                throw new IOException(rank + " 级有未识别或重复的字段 " + name);
            }
            if (reader.peek() != JsonToken.NUMBER) throw new IOException(reader.getPath() + " 必须是整数");
            values.put(name, Integer.parseInt(reader.nextString()));
        }
        reader.endObject();
        if (!values.keySet().equals(FIELDS)) {
            throw new IOException(rank + " 级必须包含 kills、experience 和 points");
        }
        return new MissionTerms(values.get("kills"), values.get("experience"), values.get("points"));
    }
}

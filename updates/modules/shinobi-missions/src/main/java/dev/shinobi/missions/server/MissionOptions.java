package dev.shinobi.missions.server;

import com.google.gson.GsonBuilder;
import com.google.gson.Strictness;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import dev.shinobi.missions.model.MissionCatalog;
import dev.shinobi.missions.model.MissionOption;
import dev.shinobi.missions.model.Rank;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.LinkedHashMap;
import java.util.Map;

public final class MissionOptions {
    private MissionOptions() {}

    public static MissionCatalog load(Path config) throws IOException {
        var base = MissionConfig.load(config);
        Path file = config.resolveSibling("shinobi_mission_options.json");
        Map<String, MissionOption> options = new LinkedHashMap<>();
        for (Rank rank : Rank.values()) {
            for (int slot = 1; slot <= MissionOption.COUNT; slot++) {
                options.put(MissionOption.id(rank, slot), MissionOption.PENDING);
            }
        }
        if (Files.notExists(file)) {
            String defaults = new GsonBuilder().setPrettyPrinting().create().toJson(options);
            Files.writeString(file, defaults + "\n", StandardOpenOption.CREATE_NEW);
        } else {
            try (var reader = new JsonReader(Files.newBufferedReader(file))) {
                reader.setStrictness(Strictness.STRICT);
                var missing = new java.util.HashSet<>(options.keySet());
                reader.beginObject();
                while (reader.hasNext()) {
                    String id = reader.nextName();
                    if (!missing.remove(id)) throw new IOException("未知或重复的任务编号 " + id);
                    reader.beginObject();
                    String name = null, target = null;
                    while (reader.hasNext()) {
                        String key = reader.nextName();
                        if (reader.peek() != JsonToken.STRING) throw new IOException(id + " 需要文本");
                        String value = reader.nextString().strip();
                        if (value.isBlank() || value.chars().anyMatch(Character::isISOControl))
                            throw new IOException(id + " 需要单行文字");
                        if (key.equals("name") && name == null) name = value;
                        else if (key.equals("target") && target == null) target = value;
                        else throw new IOException(id + " 未知或重复字段 " + key);
                    }
                    reader.endObject();
                    if (name == null || target == null || name.length() > 8 || target.length() > 13)
                        throw new IOException(id + " 需要名称（最多8字）和目标（最多13字）");
                    options.put(id, new MissionOption(name, target));
                }
                reader.endObject();
                if (!missing.isEmpty() || reader.peek() != JsonToken.END_DOCUMENT)
                    throw new IOException("请检查任务文件，缺少 " + missing);
            } catch (IllegalStateException error) {
                throw new IOException("任务文件格式错误", error);
            }
        }
        return new MissionCatalog(base.offers(), options);
    }
}

package com.monolith.f35b.entity;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.monolith.f35b.physics.V3;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Where the moving parts of a model hinge, for the side that never loads the model: the server has to know where a roof gun stands. */
public final class Mounts {
    private static final Map<String, Map<String, V3>> ALL = new ConcurrentHashMap<>();

    /** Hinge of a part in the model's own frame, or null if the model has no such part. */
    public static V3 pivot(String model, String part) { return ALL.computeIfAbsent(model, Mounts::load).get(part); }

    private static Map<String, V3> load(String model) {
        Map<String, V3> out = new HashMap<>();
        try (var in = Mounts.class.getResourceAsStream("/assets/monolith_f35b/meshes/" + model + "_parts.json")) {
            if (in == null) return out;
            JsonObject parts = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonObject("parts");
            if (parts != null) for (var e : parts.entrySet()) {
                var p = e.getValue().getAsJsonObject().getAsJsonArray("pivot");
                if (p != null && p.size() == 3) out.put(e.getKey(), new V3(p.get(0).getAsDouble(), p.get(1).getAsDouble(), p.get(2).getAsDouble()));
            }
        } catch (Exception ignored) { }
        return out;
    }

    private Mounts() { }
}

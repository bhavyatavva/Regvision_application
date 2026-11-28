package com.regvision.basel4.common.util;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializer;
import com.google.gson.reflect.TypeToken;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.BufferedReader;
import java.io.IOException;
import java.lang.reflect.Type;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Collections;
import java.util.Map;

public final class JsonUtil {
    private static final Gson GSON = new GsonBuilder()
        .registerTypeAdapter(OffsetDateTime.class, (JsonSerializer<OffsetDateTime>) (src, t, ctx) ->
            new JsonPrimitive(src.toString()))
        .registerTypeAdapter(OffsetDateTime.class, (JsonDeserializer<OffsetDateTime>) (json, t, ctx) ->
            OffsetDateTime.parse(json.getAsString()))
        .registerTypeAdapter(Instant.class, (JsonSerializer<Instant>) (src, t, ctx) ->
            new JsonPrimitive(src.toString()))
        .registerTypeAdapter(Instant.class, (JsonDeserializer<Instant>) (json, t, ctx) ->
            Instant.parse(json.getAsString()))
        .registerTypeAdapter(LocalDate.class, (JsonSerializer<LocalDate>) (src, t, ctx) ->
            new JsonPrimitive(src.toString()))
        .registerTypeAdapter(LocalDate.class, (JsonDeserializer<LocalDate>) (json, t, ctx) ->
            LocalDate.parse(json.getAsString()))
        .serializeNulls()
        .create();

    private static final Type MAP_TYPE = new TypeToken<Map<String, Object>>() {}.getType();

    private JsonUtil() {
    }

    public static String toJson(Object value) {
        return GSON.toJson(value);
    }

    public static <T> T fromJson(String json, Class<T> type) {
        return GSON.fromJson(json, type);
    }

    public static Map<String, Object> readBodyAsMap(HttpServletRequest req) throws IOException {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = req.getReader()) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
        }
        String raw = sb.toString().trim();
        if (raw.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<String, Object> parsed = GSON.fromJson(raw, MAP_TYPE);
        return parsed == null ? Collections.emptyMap() : parsed;
    }

    public static void writeJson(HttpServletResponse resp, int status, Object payload) throws IOException {
        resp.setStatus(status);
        resp.setCharacterEncoding("UTF-8");
        resp.setContentType("application/json");
        resp.getWriter().write(GSON.toJson(payload));
    }

    public static String getString(Map<String, Object> map, String key) {
        Object v = map.get(key);
        return v == null ? null : String.valueOf(v);
    }
}

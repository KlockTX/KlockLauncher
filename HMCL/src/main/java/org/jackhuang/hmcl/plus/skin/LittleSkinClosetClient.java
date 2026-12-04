// SPDX-FileCopyrightText: Copyright (C) 2026 The HMCL Authors
// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-HMCL
package org.jackhuang.hmcl.plus.skin;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.jackhuang.hmcl.util.io.HttpRequest;
import org.jetbrains.annotations.NotNullByDefault;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/// Minimal LittleSkin closet and player-texture client.
@NotNullByDefault
public final class LittleSkinClosetClient {
    /// LittleSkin API base URL.
    private static final String API = "https://littleskin.cn/api";

    /// Prevents instantiation.
    private LittleSkinClosetClient() {
    }

    /// Lists closet entries for one category.
    public static List<ClosetEntry> list(String category, int page) throws IOException {
        String token = requireToken();
        JsonObject response = HttpRequest.GET(API + "/closet?category=" + category + "&page=" + Math.max(1, page))
                .authorization("Bearer", token)
                .accept("application/json")
                .ignoreHttpCode()
                .getJson(JsonObject.class);
        if (response == null || !response.has("data"))
            throw new IOException("LittleSkin closet response is malformed");
        JsonArray data = response.getAsJsonArray("data");
        List<ClosetEntry> entries = new ArrayList<>(data.size());
        for (JsonElement element : data) {
            JsonObject item = element.getAsJsonObject();
            entries.add(new ClosetEntry(
                    item.has("tid") ? item.get("tid").getAsLong() : 0,
                    item.has("name") ? item.get("name").getAsString() : "",
                    category
            ));
        }
        return List.copyOf(entries);
    }

    /// Deletes one closet entry.
    public static void delete(long tid) throws IOException {
        String token = requireToken();
        HttpRequest.DELETE(API + "/closet/" + tid)
                .authorization("Bearer", token)
                .accept("application/json")
                .ignoreHttpCode()
                .getJson(JsonObject.class);
    }

    /// Adds a public texture id to the closet.
    public static void add(long tid) throws IOException {
        String token = requireToken();
        HttpRequest.POST(API + "/closet")
                .json("{\"tid\":" + tid + "}")
                .authorization("Bearer", token)
                .accept("application/json")
                .ignoreHttpCode()
                .getJson(JsonObject.class);
    }

    /// Requires a login token with the configured scopes.
    private static String requireToken() throws IOException {
        @Nullable String token = LittleSkinOAuth.accessToken();
        if (token == null)
            throw new IOException("LittleSkin is not signed in");
        return token;
    }

    /// One closet entry.
    public record ClosetEntry(long tid, String name, String category) {
    }
}

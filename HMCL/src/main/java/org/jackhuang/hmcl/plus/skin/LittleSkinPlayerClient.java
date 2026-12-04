// SPDX-FileCopyrightText: Copyright (C) 2026 The HMCL Authors
// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-HMCL
package org.jackhuang.hmcl.plus.skin;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.jackhuang.hmcl.util.io.HttpRequest;
import org.jetbrains.annotations.NotNullByDefault;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/// Minimal LittleSkin player and texture application client.
@NotNullByDefault
public final class LittleSkinPlayerClient {
    /// LittleSkin API base URL.
    private static final String API = "https://littleskin.cn/api";

    /// Prevents instantiation.
    private LittleSkinPlayerClient() {
    }

    /// Lists the signed-in user's LittleSkin players.
    public static List<Player> list() throws IOException {
        String token = requireToken();
        JsonObject response = HttpRequest.GET(API + "/players")
                .authorization("Bearer", token)
                .accept("application/json")
                .ignoreHttpCode()
                .getJson(JsonObject.class);
        if (response == null || !response.has("data"))
            throw new IOException("LittleSkin player response is malformed");
        JsonArray data = response.getAsJsonArray("data");
        List<Player> players = new ArrayList<>(data.size());
        for (JsonElement element : data) {
            JsonObject object = element.getAsJsonObject();
            players.add(new Player(
                    object.has("pid") ? object.get("pid").getAsLong() : 0,
                    object.has("name") ? object.get("name").getAsString() : ""
            ));
        }
        return List.copyOf(players);
    }

    /// Applies a closet skin texture to one player.
    public static void applySkin(long playerId, long textureId) throws IOException {
        String token = requireToken();
        HttpRequest.PUT(API + "/players/" + playerId + "/textures")
                .json("{\"skin\":" + textureId + "}")
                .authorization("Bearer", token)
                .accept("application/json")
                .ignoreHttpCode()
                .getJson(JsonObject.class);
    }

    /// Requires a login token with player scopes.
    private static String requireToken() throws IOException {
        String token = LittleSkinOAuth.accessToken();
        if (token == null)
            throw new IOException("LittleSkin is not signed in");
        return token;
    }

    /// One LittleSkin player.
    public record Player(long pid, String name) {
    }
}

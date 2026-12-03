// SPDX-FileCopyrightText: Copyright (C) 2026 The HMCL Authors
// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-HMCL
package org.jackhuang.hmcl.plus.skin;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import org.jackhuang.hmcl.util.gson.JsonUtils;
import org.jackhuang.hmcl.util.io.IOUtils;
import org.jackhuang.hmcl.util.io.NetworkUtils;
import org.glavo.url.WebURL;
import org.jetbrains.annotations.NotNullByDefault;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/// Resolves a public Minecraft player's current skin from a name or UUID.
///
/// Uses Mojang's public profile endpoints and decodes the signed texture
/// property. No account credentials are required; this only reads public skins.
@NotNullByDefault
public final class MinecraftSkinLookup {
    /// Mojang profile-by-name endpoint.
    private static final String NAME_URL = "https://api.mojang.com/users/profiles/minecraft/";

    /// Session server profile endpoint, which contains the textures property.
    private static final String PROFILE_URL = "https://sessionserver.mojang.com/session/minecraft/profile/";

    /// Prevents instantiation.
    private MinecraftSkinLookup() {
    }

    /// One resolved player skin.
    ///
    /// @param name player name
    /// @param uuid player UUID without dashes
    /// @param skinUrl skin texture URL
    /// @param capeUrl optional cape texture URL
    /// @param model "slim" or "steve"
    public record ProfileSkin(
            String name,
            String uuid,
            String skinUrl,
            @Nullable String capeUrl,
            String model) {
        /// Returns whether this skin uses the slim arm model.
        public boolean isSlim() {
            return "slim".equalsIgnoreCase(model);
        }
    }

    /// Looks up a player by name or UUID.
    ///
    /// @param query player name or UUID (dashes optional)
    /// @return the resolved skin
    /// @throws IOException when the player does not exist or the response is invalid
    public static ProfileSkin lookup(String query) throws IOException {
        String value = query == null ? "" : query.trim();
        if (value.isEmpty())
            throw new IOException("Empty player name or UUID");

        String uuid = normalizeUuid(value);
        if (uuid == null)
            uuid = lookupUuid(value);
        JsonObject profile = JsonUtils.GSON.fromJson(getJson(PROFILE_URL + uuid + "?unsigned=false"), JsonObject.class);
        if (profile == null)
            throw new IOException("Empty Minecraft profile response");

        String name = profile.has("name") ? profile.get("name").getAsString() : value;
        JsonArray properties = profile.getAsJsonArray("properties");
        if (properties == null)
            throw new IOException("Minecraft profile has no properties");

        for (var element : properties) {
            JsonObject property = element.getAsJsonObject();
            if (!"textures".equals(property.get("name").getAsString()))
                continue;
            String encoded = property.get("value").getAsString();
            byte[] decoded = Base64.getDecoder().decode(encoded);
            JsonObject textures = JsonUtils.GSON.fromJson(new String(decoded, StandardCharsets.UTF_8), JsonObject.class);
            if (textures == null || !textures.has("textures"))
                break;
            JsonObject all = textures.getAsJsonObject("textures");
            if (!all.has("SKIN"))
                break;
            JsonObject skin = all.getAsJsonObject("SKIN");
            String skinUrl = skin.get("url").getAsString();
            String model = "steve";
            if (skin.has("metadata")) {
                JsonObject metadata = skin.getAsJsonObject("metadata");
                if (metadata.has("model"))
                    model = metadata.get("model").getAsString();
            }
            String capeUrl = null;
            if (all.has("CAPE"))
                capeUrl = all.getAsJsonObject("CAPE").get("url").getAsString();
            return new ProfileSkin(name, uuid, skinUrl, capeUrl, model);
        }
        throw new IOException("Player has no custom skin");
    }

    /// Downloads a texture URL with a small size guard.
    ///
    /// @param url texture URL
    /// @return PNG bytes
    /// @throws IOException on network or size failure
    public static byte[] download(String url) throws IOException {
        HttpURLConnection connection = NetworkUtils.createHttpConnection(WebURL.parse(url));
        try (InputStream input = connection.getInputStream()) {
            byte[] bytes = IOUtils.readFully(input);
            if (bytes.length == 0 || bytes.length > 4 * 1024 * 1024)
                throw new IOException("Invalid player texture size");
            return bytes;
        } finally {
            connection.disconnect();
        }
    }

    /// Returns a normalized dashed UUID, or null when the value is not a UUID.
    private static @Nullable String normalizeUuid(String value) {
        String plain = value.replace("-", "");
        if (!plain.matches("[0-9a-fA-F]{32}"))
            return null;
        return plain.toLowerCase(java.util.Locale.ROOT);
    }

    /// Resolves a player name to a UUID.
    private static String lookupUuid(String name) throws IOException {
        JsonObject profile = JsonUtils.GSON.fromJson(getJson(NAME_URL + URLEncoder.encode(name, StandardCharsets.UTF_8)), JsonObject.class);
        if (profile == null || !profile.has("id"))
            throw new IOException("Player not found: " + name);
        return profile.get("id").getAsString();
    }

    /// Reads a JSON endpoint and converts HTTP failures to readable messages.
    private static String getJson(String url) throws IOException {
        HttpURLConnection connection = NetworkUtils.createHttpConnection(WebURL.parse(url));
        try {
            int status = connection.getResponseCode();
            if (status == 404)
                throw new IOException("Player not found");
            if (status == 429)
                throw new IOException("Mojang rate limited the request; retry later");
            if (status >= 400)
                throw new IOException("Mojang request failed (HTTP " + status + ")");
            try (InputStream input = connection.getInputStream()) {
                return new String(IOUtils.readFully(input), StandardCharsets.UTF_8);
            }
        } finally {
            connection.disconnect();
        }
    }
}

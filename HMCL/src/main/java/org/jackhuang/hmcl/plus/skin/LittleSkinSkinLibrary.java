// SPDX-FileCopyrightText: Copyright (C) 2026 The HMCL Authors
// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-HMCL
package org.jackhuang.hmcl.plus.skin;

import com.google.gson.annotations.SerializedName;
import org.glavo.url.WebURL;
import org.jackhuang.hmcl.Metadata;
import org.jackhuang.hmcl.util.gson.JsonUtils;
import org.jackhuang.hmcl.util.io.IOUtils;
import org.jackhuang.hmcl.util.io.NetworkUtils;
import org.jetbrains.annotations.NotNullByDefault;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import javax.imageio.ImageIO;

/// Read-only client for the public LittleSkin skin library.
///
/// The public list API is `/skinlib/list`; the detail API is `/skinlib/info/{tid}`.
/// Both are anonymous and do not require a LittleSkin account.
@NotNullByDefault
public final class LittleSkinSkinLibrary {
    /// Base URL of the public LittleSkin site.
    private static final String BASE_URL = "https://littleskin.cn";

    /// Page size used by the LittleSkin list endpoint.
    private static final int PAGE_SIZE = 20;

    /// PNG file signature used to reject truncated cache files.
    private static final byte[] PNG_SIGNATURE = {
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
    };

    /// Prevents instantiation.
    private LittleSkinSkinLibrary() {
    }

    /// Searches public skins or capes.
    ///
    /// @param filter `skin` or `cape`
    /// @param keyword optional search keyword; blank means no keyword filter
    /// @param page one-based page number
    /// @return the entries on the requested page, never `null`
    /// @throws IOException if the request fails or the response is malformed
    public static List<SkinLibraryEntry> search(String filter, @Nullable String keyword, int page) throws IOException {
        return search(filter, keyword, "time", page);
    }

    /// Searches public skins or capes with an explicit order.
    ///
    /// @param filter `skin` or `cape`
    /// @param keyword optional search keyword; blank means no keyword filter
    /// @param sort `time` for newest or `likes` for most liked
    /// @param page one-based page number
    /// @return the entries on the requested page, never `null`
    /// @throws IOException if the request fails or the response is malformed
    public static List<SkinLibraryEntry> search(String filter, @Nullable String keyword, String sort, int page) throws IOException {
        String safeSort = "likes".equals(sort) ? "likes" : "time";
        StringBuilder url = new StringBuilder(BASE_URL)
                .append("/skinlib/list?filter=").append(encode(filter))
                .append("&sort=").append(safeSort)
                .append("&page=").append(Math.max(1, page));
        if (keyword != null && !keyword.isBlank())
            url.append("&keyword=").append(encode(keyword.trim()));

        String json = getJson(url.toString());
        @Nullable SkinListResponse response = JsonUtils.GSON.fromJson(json, SkinListResponse.class);
        return response == null || response.data == null ? List.of() : List.copyOf(response.data);
    }

    /// Fetches the detail record, including the texture hash.
    ///
    /// @param tid the LittleSkin texture id
    /// @return the detail entry
    /// @throws IOException if the request fails or the response is malformed
    public static SkinLibraryEntry detail(long tid) throws IOException {
        String json = getJson(BASE_URL + "/skinlib/info/" + tid);
        SkinLibraryEntry entry = JsonUtils.GSON.fromJson(json, SkinLibraryEntry.class);
        if (entry == null)
            throw new IOException("Empty LittleSkin response for " + tid);
        return entry;
    }

    /// Downloads and caches the PNG texture for an entry.
    ///
    /// Cached files are stored under `HMCL_LOCAL_HOME/skin-library/textures/<hash>.png`
    /// and reused by later previews or applications.
    ///
    /// @param entry the list entry; its detail hash is resolved on demand
    /// @return the cached PNG path
    /// @throws IOException if the texture cannot be downloaded or written
    public static Path downloadTexture(SkinLibraryEntry entry) throws IOException {
        return downloadTexture(entry, false);
    }

    /// Downloads a texture and records it in the user's saved skin library.
    public static Path downloadTextureForLibrary(SkinLibraryEntry entry) throws IOException {
        return downloadTexture(entry, true);
    }

    /// Shared texture download with optional library insertion.
    private static Path downloadTexture(SkinLibraryEntry entry, boolean remember) throws IOException {
        if (entry.localPath() != null) {
            Path local = Path.of(entry.localPath());
            if (Files.isRegularFile(local)) {
                if (isValidPng(local))
                    return local;
                throw new IOException("Local skin file is not a valid PNG: " + local);
            }
        }
        SkinLibraryEntry detailed = entry.hash() == null ? detail(entry.tid()) : entry;
        @Nullable String hash = detailed.hash();
        if (hash == null || hash.isBlank())
            throw new IOException("LittleSkin entry has no texture hash: " + entry.tid());

        Path directory = Metadata.HMCL_LOCAL_HOME.resolve("skin-library").resolve("textures");
        Files.createDirectories(directory);
        Path target = directory.resolve(hash + ".png");
        if (Files.isRegularFile(target) && Files.size(target) > 0 && isValidPng(target))
            return target;

        HttpURLConnection connection = NetworkUtils.createHttpConnection(
                WebURL.parse(BASE_URL + "/csl/textures/" + hash));
        try (InputStream input = connection.getInputStream()) {
            byte @org.jetbrains.annotations.Unmodifiable [] bytes = IOUtils.readFully(input);
            if (bytes.length == 0 || bytes.length > 4 * 1024 * 1024)
                throw new IOException("Invalid skin texture size: " + bytes.length);
            if (!hasPngSignature(bytes))
                throw new IOException("Skin texture is not a valid PNG");
            Path temporary = directory.resolve(hash + ".png.part");
            Files.write(temporary, bytes);
            Files.move(temporary, target, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        }
        if (remember)
            SkinLibraryStore.remember(detailed, target);
        return target;
    }

    /// Checks a PNG file's signature without initializing the JavaFX toolkit.
    private static boolean isValidPng(Path path) throws IOException {
        try (InputStream input = Files.newInputStream(path)) {
            if (!hasPngSignature(input.readNBytes(PNG_SIGNATURE.length)))
                return false;
        }
        // Decode as well as checking the signature; this catches truncated or
        // corrupted cache files that still start with the PNG magic bytes.
        return ImageIO.read(path.toFile()) != null;
    }

    /// Checks bytes against the PNG signature.
    private static boolean hasPngSignature(byte @org.jetbrains.annotations.Unmodifiable [] bytes) {
        if (bytes.length < PNG_SIGNATURE.length)
            return false;
        for (int i = 0; i < PNG_SIGNATURE.length; i++) {
            if (bytes[i] != PNG_SIGNATURE[i])
                return false;
        }
        return true;
    }

    /// Fetches a JSON endpoint with explicit status/rate-limit handling.
    private static String getJson(String url) throws IOException {
        HttpURLConnection connection = NetworkUtils.createHttpConnection(WebURL.parse(url));
        try {
            connection.setRequestProperty("Accept", "application/json");
            int status = connection.getResponseCode();
            if (status == 429) {
                String retryAfter = connection.getHeaderField("Retry-After");
                throw new IOException("LittleSkin rate limited" + (retryAfter == null ? "" : "; retry after " + retryAfter + "s"));
            }
            if (status == 401 || status == 403)
                throw new IOException("LittleSkin access denied (HTTP " + status + ")");
            if (status >= 400)
                throw new IOException("LittleSkin request failed (HTTP " + status + ")");
            try (InputStream input = connection.getInputStream()) {
                return new String(IOUtils.readFully(input), StandardCharsets.UTF_8);
            }
        } finally {
            connection.disconnect();
        }
    }

    /// URL-encodes a query value for the LittleSkin API.
    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    /// Gson shape of `/skinlib/list`.
    private static final class SkinListResponse {
        /// Page entries.
        @SerializedName("data")
        private @Nullable List<SkinLibraryEntry> data;
    }
}

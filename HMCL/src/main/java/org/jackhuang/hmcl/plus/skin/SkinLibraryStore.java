// SPDX-FileCopyrightText: Copyright (C) 2026 The HMCL Authors
// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-HMCL
package org.jackhuang.hmcl.plus.skin;

import com.google.gson.reflect.TypeToken;
import org.jackhuang.hmcl.Metadata;
import org.jackhuang.hmcl.util.gson.JsonUtils;
import org.jetbrains.annotations.NotNullByDefault;
import org.jetbrains.annotations.Unmodifiable;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

/// Persists the local "My skins" list for the LittleSkin gallery.
///
/// Only metadata is stored here; texture files live in
/// `HMCL_LOCAL_HOME/skin-library/textures/<hash>.png`. The index is intentionally
/// plain JSON so it survives launcher upgrades and can be edited by users.
@NotNullByDefault
public final class SkinLibraryStore {
    /// Shared index file under the launcher local home.
    private static final Path INDEX_FILE = Metadata.HMCL_LOCAL_HOME
            .resolve("skin-library")
            .resolve("index.json");

    /// Gson type of the entry list.
    private static final Type ENTRY_LIST_TYPE = new TypeToken<List<SkinLibraryEntry>>() {
    }.getType();

    /// Prevents instantiation.
    private SkinLibraryStore() {
    }

    /// Adds or replaces one entry after a successful texture download.
    ///
    /// @param entry the detailed entry, including its texture hash
    /// @param texture the cached texture path
    public static synchronized void remember(SkinLibraryEntry entry, Path texture) {
        if (entry.hash() == null || entry.hash().isBlank())
            return;

        SkinLibraryEntry stored = entry.localPath() == null
                ? entry.withLocalPath(texture.toAbsolutePath().toString())
                : entry;
        List<SkinLibraryEntry> entries = new ArrayList<>(list());
        entries.removeIf(existing -> (entry.tid() != 0 && existing.tid() == entry.tid())
                || entry.hash().equals(existing.hash()));
        entries.add(0, stored);
        try {
            writeIndex(entries);
        } catch (IOException ignored) {
            // The texture is still usable from its cache path; the index is best-effort.
        }
    }

    /// Replaces the saved order after a drag-and-drop reorder.
    ///
    /// @param entries saved entries in the new order
    /// @return whether the index was written
    public static synchronized boolean reorder(List<SkinLibraryEntry> entries) {
        try {
            writeIndex(entries);
            return true;
        } catch (IOException ignored) {
            return false;
        }
    }

    /// Removes one saved entry from the local index.
    ///
    /// @param entry the entry to remove
    /// @return whether the index changed
    public static synchronized boolean remove(SkinLibraryEntry entry) {
        List<SkinLibraryEntry> entries = new ArrayList<>(list());
        boolean removed = entries.removeIf(existing ->
                (entry.hash() != null && entry.hash().equals(existing.hash()))
                        || (entry.localPath() != null && entry.localPath().equals(existing.localPath()))
                        || (entry.tid() != 0 && existing.tid() == entry.tid()));
        if (!removed)
            return false;
        try {
            writeIndex(entries);
            return true;
        } catch (IOException ignored) {
            return false;
        }
    }

    /// Imports a local PNG into the library and records it in the index.
    ///
    /// @param source the selected PNG file
    /// @param name the display name
    /// @param cape whether this is a cape rather than a player skin
    /// @return the stored entry
    /// @throws IOException if the file cannot be copied or hashed
    public static SkinLibraryEntry importLocal(Path source, String name, boolean cape) throws IOException {
        byte @Unmodifiable [] bytes = Files.readAllBytes(source);
        if (bytes.length == 0 || bytes.length > 4 * 1024 * 1024)
            throw new IOException("Invalid local skin file size");

        String hash;
        try {
            hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException e) {
            throw new IOException("SHA-256 unavailable", e);
        }

        Path textures = INDEX_FILE.getParent().resolve("textures");
        Files.createDirectories(textures);
        Path target = textures.resolve(hash + ".png");
        Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);

        long id = Math.abs((long) hash.hashCode());
        SkinLibraryEntry entry = new SkinLibraryEntry(
                id, name, cape ? "cape" : "steve", "Local", 0, false, false, 0,
                hash, target.toAbsolutePath().toString());
        remember(entry, target);
        return entry;
    }

    /// Returns the launcher's bundled default skins, materialized into the cache
    /// so they can use the same local preview/apply path as saved entries.
    ///
    /// @return default skin entries in stable order
    public static @Unmodifiable List<SkinLibraryEntry> defaultSkins() {
        String[] names = {"Steve", "Alex", "Ari", "Efe", "Kai", "Makena", "Noor", "Sunny", "Zuri"};
        List<SkinLibraryEntry> entries = new ArrayList<>(names.length);
        Path textures = INDEX_FILE.getParent().resolve("textures");
        try {
            Files.createDirectories(textures);
        } catch (IOException ignored) {
            return List.of();
        }
        for (int i = 0; i < names.length; i++) {
            String name = names[i];
            String type = "Alex".equals(name) ? "alex" : "steve";
            Path target = textures.resolve("default-" + name.toLowerCase(java.util.Locale.ROOT) + ".png");
            if (!Files.isRegularFile(target)) {
                String resource = "/assets/img/skin/" + ("Alex".equals(name) ? "slim" : "wide")
                        + "/" + name.toLowerCase(java.util.Locale.ROOT) + ".png";
                try (InputStream input = SkinLibraryStore.class.getResourceAsStream(resource)) {
                    if (input == null)
                        continue;
                    Files.copy(input, target, StandardCopyOption.REPLACE_EXISTING);
                } catch (IOException ignored) {
                    continue;
                }
            }
            entries.add(new SkinLibraryEntry(
                    -(i + 1), name, type, "Minecraft", 0, true, false, 0,
                    "default-" + name.toLowerCase(java.util.Locale.ROOT), target.toAbsolutePath().toString()));
        }
        return List.copyOf(entries);
    }

    /// Returns saved entries in newest-first insertion order.
    ///
    /// Entries whose imported local file disappeared are omitted so the gallery
    /// never presents an unopenable card.
    ///
    /// @return an immutable entry list, empty when no index exists or it is unreadable
    public static synchronized @Unmodifiable List<SkinLibraryEntry> list() {
        try {
            if (!Files.isRegularFile(INDEX_FILE))
                return List.of();
            List<SkinLibraryEntry> entries = JsonUtils.GSON.fromJson(
                    Files.readString(INDEX_FILE), ENTRY_LIST_TYPE);
            if (entries == null)
                return List.of();
            List<SkinLibraryEntry> valid = new ArrayList<>(entries.size());
            for (SkinLibraryEntry entry : entries) {
                if (entry.localPath() != null) {
                    try {
                        if (!Files.isRegularFile(Path.of(entry.localPath())))
                            continue;
                    } catch (RuntimeException ignored) {
                        continue;
                    }
                }
                valid.add(entry);
            }
            return List.copyOf(valid);
        } catch (IOException | RuntimeException ignored) {
            return List.of();
        }
    }

    /// Writes the index atomically so an interrupted process cannot corrupt it.
    private static void writeIndex(List<SkinLibraryEntry> entries) throws IOException {
        Files.createDirectories(INDEX_FILE.getParent());
        Path temporary = INDEX_FILE.resolveSibling("index.json.tmp");
        Files.writeString(temporary, JsonUtils.GSON.toJson(entries, ENTRY_LIST_TYPE));
        try {
            Files.move(temporary, INDEX_FILE, StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
        } catch (java.nio.file.AtomicMoveNotSupportedException ignored) {
            Files.move(temporary, INDEX_FILE, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}

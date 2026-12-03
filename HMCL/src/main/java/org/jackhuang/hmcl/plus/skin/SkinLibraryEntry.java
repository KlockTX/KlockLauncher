// SPDX-FileCopyrightText: Copyright (C) 2026 The KlockLauncher Contributors
// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-HMCL
package org.jackhuang.hmcl.plus.skin;

import com.google.gson.annotations.SerializedName;
import org.jetbrains.annotations.NotNullByDefault;
import org.jetbrains.annotations.Nullable;

/// One public entry from the LittleSkin skin library.
///
/// The list endpoint omits [#hash]; it is filled by the detail endpoint when a
/// preview or download is requested.
@NotNullByDefault
public record SkinLibraryEntry(
        long tid,
        @Nullable String name,
        @Nullable String type,
        @Nullable String nickname,
        long uploader,
        @SerializedName("public") boolean publicTexture,
        boolean hd,
        int likes,
        @Nullable String hash,
        @Nullable String localPath) {

    /// Returns whether this entry is a cape rather than a player skin.
    public boolean isCape() {
        return "cape".equalsIgnoreCase(type);
    }

    /// Returns whether this entry uses the slim player model.
    public boolean isSlim() {
        return "alex".equalsIgnoreCase(type);
    }

    /// Returns the display name, falling back to the entry id.
    public String displayName() {
        return name == null || name.isBlank() ? "#" + tid : name;
    }

    /// Returns the public LittleSkin preview image URL.
    public String previewUrl() {
        return "https://littleskin.cn/preview/" + tid + "?height=180&png";
    }

    /// Returns a copy with the downloaded cache path attached.
    public SkinLibraryEntry withLocalPath(String path) {
        return new SkinLibraryEntry(tid, name, type, nickname, uploader, publicTexture,
                hd, likes, hash, path);
    }
}

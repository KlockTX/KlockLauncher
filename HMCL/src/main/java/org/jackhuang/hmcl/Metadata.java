// SPDX-FileCopyrightText: Copyright (C) 2021 The HMCL Authors
// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-HMCL
package org.jackhuang.hmcl;

import org.jackhuang.hmcl.util.StringUtils;
import org.jackhuang.hmcl.util.io.FileUtils;
import org.jackhuang.hmcl.util.io.JarUtils;
import org.jackhuang.hmcl.util.platform.Architecture;
import org.jackhuang.hmcl.util.platform.OperatingSystem;
import org.jackhuang.hmcl.util.platform.SystemInfo;
import org.jackhuang.hmcl.util.platform.SystemUtils;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumSet;

/**
 * Stores metadata about this application.
 */
public final class Metadata {
    private Metadata() {
    }

    public static final String NAME = "KlockLauncher";
    public static final String FULL_NAME = "KlockLauncher";
    /// Short brand name used where space is tight (window badges, icon tooltips).
    public static final String SHORT_NAME = "KL";
    public static final String VERSION = System.getProperty("hmcl.version.override", JarUtils.getAttribute("hmcl.version", "@develop@"));

    /// Explicit Application User Model ID used for Windows taskbar grouping and pinning.
    public static final String WINDOWS_APP_USER_MODEL_ID = "com.klocklauncher.app";

    public static final String TITLE = NAME + " " + VERSION;

    /// Whether the build metadata identifies this launcher as an official build.
    public static final boolean OFFICIAL_BUILD = Boolean.parseBoolean(JarUtils.getAttribute("hmcl.official", "false"));

    public static final int MINIMUM_SUPPORTED_JAVA_VERSION = 17;
    public static final int RECOMMENDED_JAVA_VERSION = 21;

    /// Public project home and release repository.
    public static final String PUBLISH_URL = "https://github.com/KlockTX/KlockLauncher";
    public static final String REPOSITORY_URL = "https://github.com/KlockTX/KlockLauncher";
    public static final String HMCL_UPDATE_URL = System.getProperty("hmcl.update_source.override", PUBLISH_URL + "/releases/latest/download/update.json");
    public static final String MANUAL_UPDATE_URL = REPOSITORY_URL + "/releases";

    public static final String DOCS_URL = REPOSITORY_URL + "/blob/main/README.md";
    public static final String HELP_URL = "https://docs.hmcl.net";
    public static final String CONTACT_URL = REPOSITORY_URL + "/issues";
    public static final String CHANGELOG_URL = REPOSITORY_URL + "/releases";
    public static final String EULA_URL = REPOSITORY_URL + "/blob/main/LICENSE";
    public static final String GROUPS_URL = REPOSITORY_URL + "/discussions";

    public static final String BUILD_CHANNEL = JarUtils.getAttribute("hmcl.version.type", "nightly");
    public static final String GITHUB_SHA = JarUtils.getAttribute("hmcl.version.hash", null);

    public static final Path CURRENT_DIRECTORY = Path.of(System.getProperty("user.dir")).toAbsolutePath().normalize();
    public static final Path MINECRAFT_DIRECTORY = SystemUtils.getWorkingDirectory("minecraft");
    public static final Path HMCL_USER_HOME;
    public static final Path HMCL_LOCAL_HOME;
    public static final Path DEPENDENCIES_DIRECTORY;

    static {
        String hmclHome = System.getProperty("hmcl.home", System.getenv("HMCL_USER_HOME"));
        if (StringUtils.isBlank(hmclHome)) {
            Path current;
            Path legacy;
            if (SystemInfo.isXdgPreferred()) {
                String xdgData = System.getenv("XDG_DATA_HOME");
                if (StringUtils.isNotBlank(xdgData)) {
                    current = Path.of(xdgData, "kl").toAbsolutePath().normalize();
                    legacy = Path.of(xdgData, "hmcl").toAbsolutePath().normalize();
                } else {
                    current = Path.of(System.getProperty("user.home"), ".local", "share", "kl").toAbsolutePath().normalize();
                    legacy = Path.of(System.getProperty("user.home"), ".local", "share", "hmcl").toAbsolutePath().normalize();
                }
            } else {
                current = SystemUtils.getWorkingDirectory("kl");
                legacy = SystemUtils.getWorkingDirectory("hmcl");
            }
            HMCL_USER_HOME = migrateLegacyHome(legacy, current);
        } else {
            HMCL_USER_HOME = Path.of(hmclHome).toAbsolutePath().normalize();
        }

        String hmclCurrentDir = System.getProperty("hmcl.dir", System.getenv("HMCL_LOCAL_HOME"));
        if (StringUtils.isNotBlank(hmclCurrentDir)) {
            HMCL_LOCAL_HOME = Path.of(hmclCurrentDir).toAbsolutePath().normalize();
        } else {
            HMCL_LOCAL_HOME = migrateLegacyHome(CURRENT_DIRECTORY.resolve(".hmcl"), CURRENT_DIRECTORY.resolve(".kl"));
        }

        String hmclDependencies = System.getProperty("hmcl.dependencies.dir", System.getenv("HMCL_DEPENDENCIES_DIR"));
        DEPENDENCIES_DIRECTORY = StringUtils.isNotBlank(hmclDependencies)
                ? Path.of(hmclDependencies).toAbsolutePath().normalize()
                : HMCL_LOCAL_HOME.resolve("dependencies");
    }

    /// Migrates one legacy HMCL home into the new KL home when needed.
    ///
    /// A move preserves the data without duplication; if it fails, a copy leaves
    /// the legacy directory intact so a failed migration never destroys settings.
    private static Path migrateLegacyHome(Path legacy, Path current) {
        if (Files.exists(current) || !Files.exists(legacy))
            return current;
        try {
            Path parent = current.getParent();
            if (parent != null)
                Files.createDirectories(parent);
            Files.move(legacy, current);
            return current;
        } catch (IOException moveFailed) {
            try {
                FileUtils.copyDirectory(legacy, current);
            } catch (IOException copyFailed) {
                // Keep the legacy directory untouched; the launcher starts with a fresh KL home.
            }
            return current;
        }
    }

    public static boolean isStable() {
        return "stable".equals(BUILD_CHANNEL);
    }

    public static boolean isDev() {
        return "dev".equals(BUILD_CHANNEL);
    }

    public static boolean isNightly() {
        return !isStable() && !isDev();
    }

    public static @Nullable String getSuggestedJavaDownloadLink() {
        if (SystemInfo.CURRENT_OS == OperatingSystem.LINUX && SystemInfo.SYSTEM_ARCH == Architecture.LOONGARCH64_OW)
            return "https://www.loongnix.cn/zh/api/java/downloads-jdk21/index.html";
        else {
            EnumSet<Architecture> supportedArchitectures;
            if (SystemInfo.CURRENT_OS == OperatingSystem.WINDOWS)
                supportedArchitectures = EnumSet.of(Architecture.X86_64, Architecture.X86, Architecture.ARM64);
            else if (SystemInfo.CURRENT_OS == OperatingSystem.LINUX)
                supportedArchitectures = EnumSet.of(
                        Architecture.X86_64, Architecture.X86,
                        Architecture.ARM64, Architecture.ARM32,
                        Architecture.RISCV64, Architecture.LOONGARCH64
                );
            else if (SystemInfo.CURRENT_OS == OperatingSystem.MACOS)
                supportedArchitectures = EnumSet.of(Architecture.X86_64, Architecture.ARM64);
            else
                supportedArchitectures = EnumSet.noneOf(Architecture.class);
            if (supportedArchitectures.contains(SystemInfo.SYSTEM_ARCH))
                return String.format("https://docs.hmcl.net/downloads/%s/%s.html",
                        SystemInfo.CURRENT_OS.getCheckedName(),
                        SystemInfo.SYSTEM_ARCH.getCheckedName()
                );
            else
                return null;
        }
    }

    /// Directory under [HMCL_LOCAL_HOME] that holds a launcher-bundled modpack for automatic install.
    public static final String BUNDLED_MODPACK_DIRECTORY_NAME = "modpack";

    /// Returns the directory for a launcher-bundled modpack (`[HMCL_LOCAL_HOME]/modpack`).
    public static Path getBundledModpackDirectory() {
        return HMCL_LOCAL_HOME.resolve(BUNDLED_MODPACK_DIRECTORY_NAME);
    }

    /// Returns the bundled modpack package under [getBundledModpackDirectory], if present.
    ///
    /// Prefers `modpack.zip` over `modpack.mrpack` when both exist. Presence of the package is the
    /// signal to offer automatic install; the file is removed after a successful install.
    ///
    /// @return the modpack path, or `null` when no package is present
    public static @Nullable Path findBundledModpackFile() {
        Path directory = getBundledModpackDirectory();
        Path zipModpack = directory.resolve("modpack.zip");
        if (Files.isRegularFile(zipModpack)) {
            return zipModpack;
        }
        Path mrpackModpack = directory.resolve("modpack.mrpack");
        if (Files.isRegularFile(mrpackModpack)) {
            return mrpackModpack;
        }
        return null;
    }

}

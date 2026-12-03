// SPDX-FileCopyrightText: Copyright (C) 2026 The HMCL Authors
// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-HMCL
package org.jackhuang.hmcl.gradle.pack;

import com.sun.jna.Library;
import com.sun.jna.Native;
import com.sun.jna.Pointer;
import com.sun.jna.WString;
import com.sun.jna.win32.StdCallLibrary.StdCallCallback;
import org.jetbrains.annotations.NotNullByDefault;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.Unmodifiable;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;

/// Replaces the Windows icon group of a self-extracting launcher executable.
///
/// The Gradle `makeExecutables` task first extracts the native launcher stub and appends
/// the launcher jar as a PE overlay. `BeginUpdateResourceW` rewrites the PE image and drops
/// that overlay, so this helper patches the icon group and then appends the payload jar again.
/// It is only invoked on Windows; other platforms keep the stock launcher resources.
@NotNullByDefault
public final class ExeIconPatcher {
    /// Resource type identifier for a single icon image.
    private static final int RT_ICON = 3;

    /// Resource type identifier for an icon group directory.
    private static final int RT_GROUP_ICON = 14;

    /// Loads a module for resource enumeration without running its entry point.
    private static final int LOAD_LIBRARY_AS_DATAFILE = 0x00000002;

    /// Prevents instantiation of this utility class.
    private ExeIconPatcher() {
    }

    /// Replaces every icon group in `exe` with the images from `ico`, then appends `payload`.
    ///
    /// @param exe the executable produced by `makeExecutables` (stub plus appended payload)
    /// @param ico the multi-size Windows icon file to install
    /// @param payload the launcher jar that must be re-appended after the resource rewrite
    /// @throws IOException if the icon is invalid, a Win32 resource call fails, or file access fails
    public static void patch(Path exe, Path ico, Path payload) throws IOException {
        IconFile icon = readIcon(ico);
        List<Integer> groupNames = readGroupIconNames(exe);

        Kernel32 kernel32 = Native.load("kernel32", Kernel32.class);
        Pointer update = kernel32.BeginUpdateResourceW(new WString(exe.toAbsolutePath().toString()), false);
        if (update == null)
            throw new IOException("BeginUpdateResourceW failed: " + Native.getLastError());

        try {
            List<Integer> iconIds = new ArrayList<>(icon.entries().size());
            for (int i = 0; i < icon.entries().size(); i++) {
                IconEntry entry = icon.entries().get(i);
                int resourceId = 1000 + i;
                byte @Unmodifiable [] blob = icon.data(entry);
                if (!kernel32.UpdateResourceW(update, id(RT_ICON), id(resourceId), (short) 0, blob, blob.length))
                    throw new IOException("UpdateResourceW(RT_ICON) failed: " + Native.getLastError());
                iconIds.add(resourceId);
            }

            byte @Unmodifiable [] group = buildGroupIcon(icon.entries(), iconIds);
            for (int name : groupNames) {
                if (!kernel32.UpdateResourceW(update, id(RT_GROUP_ICON), id(name), (short) 0, group, group.length))
                    throw new IOException("UpdateResourceW(RT_GROUP_ICON) failed: " + Native.getLastError());
            }
        } catch (IOException | RuntimeException e) {
            kernel32.EndUpdateResourceW(update, true);
            throw e;
        }

        if (!kernel32.EndUpdateResourceW(update, false))
            throw new IOException("EndUpdateResourceW failed: " + Native.getLastError());

        try (FileChannel channel = FileChannel.open(exe, StandardOpenOption.APPEND)) {
            channel.write(ByteBuffer.wrap(Files.readAllBytes(payload)));
        }
    }

    /// Wraps an integer resource identifier as the opaque pointer Win32 expects.
    private static Pointer id(int value) {
        return Pointer.createConstant(value);
    }

    /// Serializes an icon group directory from the ICO entries and their new resource ids.
    private static byte @Unmodifiable [] buildGroupIcon(@Unmodifiable List<IconEntry> entries,
                                                        @Unmodifiable List<Integer> iconIds) {
        ByteArrayOutputStream output = new ByteArrayOutputStream(6 + entries.size() * 14);
        writeShort(output, 0);
        writeShort(output, 1);
        writeShort(output, entries.size());
        for (int i = 0; i < entries.size(); i++) {
            IconEntry entry = entries.get(i);
            output.write(entry.width());
            output.write(entry.height());
            output.write(entry.colors());
            output.write(entry.reserved());
            writeShort(output, entry.planes());
            writeShort(output, entry.bitCount());
            writeInt(output, entry.size());
            writeShort(output, iconIds.get(i));
        }
        return output.toByteArray();
    }

    /// Writes one little-endian 16-bit integer to an in-memory buffer.
    private static void writeShort(ByteArrayOutputStream output, int value) {
        output.write(value & 0xFF);
        output.write((value >>> 8) & 0xFF);
    }

    /// Writes one little-endian 32-bit integer to an in-memory buffer.
    private static void writeInt(ByteArrayOutputStream output, int value) {
        output.write(value & 0xFF);
        output.write((value >>> 8) & 0xFF);
        output.write((value >>> 16) & 0xFF);
        output.write((value >>> 24) & 0xFF);
    }

    /// Reads the integer ids of all icon groups already present in the executable.
    ///
    /// @return the existing group ids, or `[1]` when the file has no readable icon group
    private static @Unmodifiable List<Integer> readGroupIconNames(Path exe) {
        Kernel32 kernel32 = Native.load("kernel32", Kernel32.class);
        Pointer module = kernel32.LoadLibraryExW(new WString(exe.toAbsolutePath().toString()), null, LOAD_LIBRARY_AS_DATAFILE);
        if (module == null)
            return List.of(1);

        List<Integer> names = new ArrayList<>();
        try {
            EnumResourceNameProc callback = (handle, type, name, parameter) -> {
                if (name != null)
                    names.add((int) Pointer.nativeValue(name));
                return true;
            };
            kernel32.EnumResourceNamesW(module, id(RT_GROUP_ICON), callback, null);
        } finally {
            kernel32.FreeLibrary(module);
        }
        return names.isEmpty() ? List.of(1) : List.copyOf(names);
    }

    /// Parses a Windows ICO file into its directory entries and backing bytes.
    ///
    /// @param path the ICO file to read
    /// @return the parsed icon file
    /// @throws IOException if the file is missing, truncated, or not a valid ICO
    private static IconFile readIcon(Path path) throws IOException {
        byte @Unmodifiable [] data = Files.readAllBytes(path);
        if (data.length < 6)
            throw new IOException("Not an ICO file: " + path);

        int reserved = readShort(data, 0);
        int type = readShort(data, 2);
        int count = readShort(data, 4);
        if (reserved != 0 || type != 1 || count <= 0)
            throw new IOException("Not a valid ICO file: " + path);

        List<IconEntry> entries = new ArrayList<>(count);
        int offset = 6;
        for (int i = 0; i < count; i++) {
            if (offset + 16 > data.length)
                throw new IOException("Truncated ICO directory: " + path);
            int width = data[offset] & 0xFF;
            int height = data[offset + 1] & 0xFF;
            int colors = data[offset + 2] & 0xFF;
            int reservedByte = data[offset + 3] & 0xFF;
            int planes = readShort(data, offset + 4);
            int bitCount = readShort(data, offset + 6);
            int size = readInt(data, offset + 8);
            int imageOffset = readInt(data, offset + 12);
            if (size <= 0 || imageOffset < 0 || imageOffset + size > data.length)
                throw new IOException("Invalid ICO entry: " + path);
            entries.add(new IconEntry(width, height, colors, reservedByte, planes, bitCount, size, imageOffset));
            offset += 16;
        }
        return new IconFile(data, List.copyOf(entries));
    }

    /// Reads a little-endian 16-bit integer from a byte array.
    private static int readShort(byte @Unmodifiable [] data, int offset) {
        return (data[offset] & 0xFF) | ((data[offset + 1] & 0xFF) << 8);
    }

    /// Reads a little-endian 32-bit integer from a byte array.
    private static int readInt(byte @Unmodifiable [] data, int offset) {
        return (data[offset] & 0xFF)
                | ((data[offset + 1] & 0xFF) << 8)
                | ((data[offset + 2] & 0xFF) << 16)
                | ((data[offset + 3] & 0xFF) << 24);
    }

    /// One directory entry in a Windows ICO file.
    ///
    /// @param width the image width in pixels, or 0 for 256
    /// @param height the image height in pixels, or 0 for 256
    /// @param colors the palette color count, or 0 for true color
    /// @param reserved the reserved byte from the directory entry
    /// @param planes the color plane count
    /// @param bitCount the bits per pixel
    /// @param size the image payload size in bytes
    /// @param imageOffset the image payload offset in the ICO file
    private record IconEntry(int width, int height, int colors, int reserved, int planes,
                             int bitCount, int size, int imageOffset) {
    }

    /// A parsed ICO file with its directory entries and backing bytes.
    ///
    /// @param data the complete ICO file contents
    /// @param entries the icon directory entries in file order
    private record IconFile(byte @Unmodifiable [] data, @Unmodifiable List<IconEntry> entries) {
        /// Returns a copy of one icon's image payload.
        byte @Unmodifiable [] data(IconEntry entry) {
            byte[] result = new byte[entry.size()];
            System.arraycopy(data, entry.imageOffset(), result, 0, entry.size());
            return result;
        }
    }

    /// Callback invoked by `EnumResourceNamesW` for each matching resource name.
    private interface EnumResourceNameProc extends StdCallCallback {
        /// Reports one resource name to the caller.
        ///
        /// @param module the module being enumerated
        /// @param type the resource type pointer
        /// @param name the resource name pointer, or null for the unnamed entry
        /// @param parameter the caller-supplied parameter
        /// @return true to continue enumeration
        boolean invoke(Pointer module, Pointer type, @Nullable Pointer name, @Nullable Pointer parameter);
    }

    /// The subset of the Win32 kernel32 API used to rewrite PE resources.
    private interface Kernel32 extends Library {
        /// Opens an executable for resource updates.
        ///
        /// @param fileName the executable path
        /// @param deleteExisting whether to discard all existing resources first
        /// @return an update handle, or null on failure
        @Nullable Pointer BeginUpdateResourceW(WString fileName, boolean deleteExisting);

        /// Adds or replaces one resource entry.
        ///
        /// @param update the update handle
        /// @param type the resource type pointer
        /// @param name the resource name pointer
        /// @param language the language id
        /// @param data the resource bytes
        /// @param dataSize the number of resource bytes
        /// @return true on success
        boolean UpdateResourceW(Pointer update, Pointer type, Pointer name, short language,
                                byte @Unmodifiable [] data, int dataSize);

        /// Commits or discards an executable resource update.
        ///
        /// @param update the update handle
        /// @param discard whether to discard all changes
        /// @return true on success
        boolean EndUpdateResourceW(Pointer update, boolean discard);

        /// Loads a module for read-only resource enumeration.
        ///
        /// @param fileName the module path
        /// @param file reserved, must be null
        /// @param flags the load flags
        /// @return the module handle, or null on failure
        @Nullable Pointer LoadLibraryExW(WString fileName, @Nullable Pointer file, int flags);

        /// Releases a module handle.
        ///
        /// @param module the module handle
        /// @return true on success
        boolean FreeLibrary(Pointer module);

        /// Enumerates resource names of one type in a loaded module.
        ///
        /// @param module the module handle
        /// @param type the resource type pointer
        /// @param callback the callback invoked for each name
        /// @param parameter the caller-supplied parameter
        /// @return true if enumeration completed
        boolean EnumResourceNamesW(Pointer module, Pointer type, EnumResourceNameProc callback,
                                   @Nullable Pointer parameter);
    }
}

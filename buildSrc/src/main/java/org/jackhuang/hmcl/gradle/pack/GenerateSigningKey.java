// SPDX-FileCopyrightText: Copyright (C) 2026 The HMCL Authors
// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-HMCL
package org.jackhuang.hmcl.gradle.pack;

import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.OutputDirectory;
import org.gradle.api.tasks.TaskAction;
import org.jetbrains.annotations.NotNullByDefault;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/// Generates the RSA key pair that signs KlockLauncher release artifacts.
///
/// The public key is written as X.509 SubjectPublicKeyInfo DER for bundling in the
/// launcher resources; the private key is written as PKCS#8 DER for the
/// `HMCL_SIGNATURE_KEY` environment variable. The task prints the SHA-256
/// fingerprint of the public key so it can be pinned in `HMCL/build.gradle.kts`.
@NotNullByDefault
public abstract class GenerateSigningKey extends DefaultTask {
    /// File name of the generated PKCS#8 private key.
    public static final String PRIVATE_KEY_FILE = "klocklauncher-private.der";

    /// File name of the generated X.509 public key.
    public static final String PUBLIC_KEY_FILE = "klocklauncher-public.der";

    /// Directory that receives the generated key files.
    @OutputDirectory
    public abstract DirectoryProperty getOutputDirectory();

    /// RSA modulus size in bits.
    @Input
    public abstract Property<Integer> getKeySize();

    /// Whether an existing key pair may be replaced.
    @Input
    public abstract Property<Boolean> getOverwrite();

    /// Generates the key pair and reports the public-key fingerprint.
    @TaskAction
    public void generate() {
        Path directory = getOutputDirectory().get().getAsFile().toPath();
        Path privateKey = directory.resolve(PRIVATE_KEY_FILE);
        Path publicKey = directory.resolve(PUBLIC_KEY_FILE);

        if (!getOverwrite().get() && (Files.exists(privateKey) || Files.exists(publicKey))) {
            getLogger().lifecycle("Signing key already exists in {}; pass -PklockKeyOverwrite=true to rotate it", directory);
            return;
        }

        try {
            Files.createDirectories(directory);
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(getKeySize().get());
            KeyPair pair = generator.generateKeyPair();
            Files.write(privateKey, pair.getPrivate().getEncoded());
            Files.write(publicKey, pair.getPublic().getEncoded());

            String fingerprint = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(pair.getPublic().getEncoded()));
            getLogger().lifecycle("Private key: {}", privateKey);
            getLogger().lifecycle("Public key:  {}", publicKey);
            getLogger().lifecycle("SHA-256:     {}", fingerprint);
        } catch (IOException | NoSuchAlgorithmException e) {
            throw new GradleException("Failed to generate signing key", e);
        }
    }
}

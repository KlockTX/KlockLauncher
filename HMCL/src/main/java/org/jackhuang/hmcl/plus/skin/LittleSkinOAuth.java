// SPDX-FileCopyrightText: Copyright (C) 2026 The HMCL Authors
// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-HMCL
package org.jackhuang.hmcl.plus.skin;

import com.google.gson.JsonObject;
import org.jackhuang.hmcl.util.io.HttpRequest;
import org.jetbrains.annotations.NotNullByDefault;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.Locale;

import static org.jackhuang.hmcl.util.Pair.pair;

/// Minimal LittleSkin device-code OAuth client.
///
/// The client id is supplied externally (LittleSkin OAuth application), so the
/// launcher never ships a shared secret. Tokens stay in memory for this session.
@NotNullByDefault
public final class LittleSkinOAuth {
    /// LittleSkin device-code endpoint.
    private static final String DEVICE_CODE_URL = "https://open.littleskin.cn/oauth/device_code";

    /// LittleSkin token endpoint.
    private static final String TOKEN_URL = "https://open.littleskin.cn/oauth/token";

    /// Minimum scopes for profile, closet, and player textures.
    private static final String SCOPE = "User.Read Closet.ReadWrite Player.ReadWrite offline_access";

    /// Current access token, or null when signed out.
    private static @Nullable String accessToken;

    /// Current refresh token, or null.
    private static @Nullable String refreshToken;

    /// Prevents instantiation.
    private LittleSkinOAuth() {
    }

    /// Returns the configured public client id, or an empty string.
    public static String clientId() {
        String property = System.getProperty("klock.littleskin.client_id");
        if (property != null && !property.isBlank())
            return property.trim();
        String environment = System.getenv("KL_LITTLESKIN_CLIENT_ID");
        return environment == null ? "" : environment.trim();
    }

    /// Returns whether a client id is configured.
    public static boolean isConfigured() {
        return !clientId().isEmpty();
    }

    /// Returns whether a session token is held.
    public static boolean isSignedIn() {
        return accessToken != null;
    }

    /// Returns the current access token, or null when signed out.
    public static @Nullable String accessToken() {
        return accessToken;
    }

    /// Clears the in-memory session.
    public static void signOut() {
        accessToken = null;
        refreshToken = null;
    }

    /// Requests a device code for the configured application.
    public static DeviceCode requestDeviceCode() throws IOException {
        String clientId = clientId();
        if (clientId.isEmpty())
            throw new IOException("LittleSkin OAuth client_id is not configured");
        JsonObject response = HttpRequest.POST(DEVICE_CODE_URL)
                .form(pair("client_id", clientId), pair("scope", SCOPE))
                .accept("application/json")
                .ignoreHttpCode()
                .getJson(JsonObject.class);
        if (response == null || !response.has("device_code"))
            throw new IOException("LittleSkin device code request failed: " + response);
        return new DeviceCode(
                response.get("device_code").getAsString(),
                response.get("user_code").getAsString(),
                response.get("verification_uri").getAsString(),
                response.has("verification_uri_complete") ? response.get("verification_uri_complete").getAsString() : null,
                response.has("expires_in") ? response.get("expires_in").getAsLong() : 900,
                response.has("interval") ? response.get("interval").getAsLong() : 5
        );
    }

    /// Polls until the user approves the device code or the code expires.
    public static Token poll(DeviceCode code) throws IOException, InterruptedException {
        long deadline = System.nanoTime() + code.expiresIn() * 1_000_000_000L;
        long interval = Math.max(1, code.interval());
        while (System.nanoTime() < deadline) {
            Thread.sleep(interval * 1000L);
            JsonObject response = HttpRequest.POST(TOKEN_URL)
                    .form(pair("client_id", clientId()),
                            pair("grant_type", "urn:ietf:params:oauth:grant-type:device_code"),
                            pair("device_code", code.deviceCode()))
                    .accept("application/json")
                    .ignoreHttpCode()
                    .getJson(JsonObject.class);
            if (response == null)
                continue;
            if (response.has("access_token")) {
                accessToken = response.get("access_token").getAsString();
                refreshToken = response.has("refresh_token") ? response.get("refresh_token").getAsString() : null;
                return new Token(accessToken, refreshToken);
            }
            String error = response.has("error") ? response.get("error").getAsString() : "";
            switch (error.toLowerCase(Locale.ROOT)) {
                case "authorization_pending" -> {
                }
                case "slow_down" -> interval += 5;
                default -> throw new IOException("LittleSkin authorization failed: " + error
                        + (response.has("error_description") ? " - " + response.get("error_description").getAsString() : ""));
            }
        }
        throw new IOException("LittleSkin device code expired");
    }

    /// Device code returned by LittleSkin.
    public record DeviceCode(String deviceCode, String userCode, String verificationUri,
                             @Nullable String verificationUriComplete, long expiresIn, long interval) {
    }

    /// OAuth token returned after approval.
    public record Token(String accessToken, @Nullable String refreshToken) {
    }
}

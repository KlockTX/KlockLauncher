// SPDX-FileCopyrightText: Copyright (C) 2026 The HMCL Authors
// SPDX-License-Identifier: GPL-3.0-or-later WITH AdditionRef-HMCL
package org.jackhuang.hmcl.plus.skin;

import com.google.gson.JsonObject;
import org.jackhuang.hmcl.util.io.HttpRequest;
import org.jetbrains.annotations.NotNullByDefault;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.prefs.Preferences;

import static org.jackhuang.hmcl.util.Pair.pair;

/// Minimal LittleSkin device-code OAuth client.
///
/// The client id is supplied externally (LittleSkin OAuth application), so the
/// launcher never ships a shared secret. Tokens are kept in user Preferences so
/// a login survives a restart; refresh tokens are used when available.
@NotNullByDefault
public final class LittleSkinOAuth {
    /// LittleSkin device-code endpoint.
    private static final String DEVICE_CODE_URL = "https://open.littleskin.cn/oauth/device_code";

    /// LittleSkin token endpoint.
    private static final String TOKEN_URL = "https://open.littleskin.cn/oauth/token";

    /// Minimum scopes for profile, closet, and player textures.
    private static final String SCOPE = "User.Read Closet.ReadWrite Player.ReadWrite offline_access";

    /// User preferences backing the session.
    private static final Preferences PREFS = Preferences.userNodeForPackage(LittleSkinOAuth.class);

    /// Current access token, or null when signed out.
    private static @Nullable String accessToken = blankToNull(PREFS.get("accessToken", ""));

    /// Current refresh token, or null.
    private static @Nullable String refreshToken = blankToNull(PREFS.get("refreshToken", ""));

    /// Epoch milliseconds when the access token expires, or 0 when unknown.
    private static long expiresAt = PREFS.getLong("expiresAt", 0);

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

    /// Returns a usable access token, refreshing it when needed.
    public static @Nullable String accessToken() throws IOException {
        if (accessToken == null)
            return null;
        if (expiresAt == 0 || expiresAt > System.currentTimeMillis() + 60_000)
            return accessToken;
        if (refreshToken == null) {
            signOut();
            return null;
        }

        JsonObject response = HttpRequest.POST(TOKEN_URL)
                .form(pair("client_id", clientId()),
                        pair("grant_type", "refresh_token"),
                        pair("refresh_token", refreshToken))
                .accept("application/json")
                .ignoreHttpCode()
                .getJson(JsonObject.class);
        if (response == null || !response.has("access_token")) {
            signOut();
            throw new IOException("LittleSkin token refresh failed");
        }
        saveSession(response);
        return accessToken;
    }

    /// Clears the persisted session.
    public static void signOut() {
        accessToken = null;
        refreshToken = null;
        expiresAt = 0;
        PREFS.remove("accessToken");
        PREFS.remove("refreshToken");
        PREFS.remove("expiresAt");
    }

    /// Stores a token response and persists the renewable session.
    private static void saveSession(JsonObject response) {
        accessToken = response.get("access_token").getAsString();
        refreshToken = response.has("refresh_token") ? response.get("refresh_token").getAsString() : null;
        long expiresIn = response.has("expires_in") ? response.get("expires_in").getAsLong() : 3600;
        expiresAt = System.currentTimeMillis() + expiresIn * 1000L;
        PREFS.put("accessToken", accessToken);
        if (refreshToken == null)
            PREFS.remove("refreshToken");
        else
            PREFS.put("refreshToken", refreshToken);
        PREFS.putLong("expiresAt", expiresAt);
    }

    /// Converts blank preference values to null.
    private static @Nullable String blankToNull(@Nullable String value) {
        return value == null || value.isBlank() ? null : value;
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
        return poll(code, () -> false);
    }

    /// Polls until approval, expiry, or the caller closes the login dialog.
    public static Token poll(DeviceCode code, BooleanSupplier cancelled) throws IOException, InterruptedException {
        long deadline = System.nanoTime() + code.expiresIn() * 1_000_000_000L;
        long interval = Math.max(1, code.interval());
        while (System.nanoTime() < deadline) {
            Thread.sleep(interval * 1000L);
            if (cancelled.getAsBoolean())
                throw new InterruptedException("LittleSkin login dialog closed");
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
                saveSession(response);
                return new Token(accessToken, refreshToken, expiresAt);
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
    public record Token(String accessToken, @Nullable String refreshToken, long expiresAt) {
    }
}

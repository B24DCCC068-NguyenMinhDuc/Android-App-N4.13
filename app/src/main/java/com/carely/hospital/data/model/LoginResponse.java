package com.carely.hospital.data.model;

import com.google.gson.annotations.SerializedName;
import java.util.Map;

/**
 * Response from Supabase Auth:
 *   POST /auth/v1/token?grant_type=password
 *   POST /auth/v1/signup
 */
public class LoginResponse {

    @SerializedName("access_token")
    private String accessToken;

    @SerializedName("token_type")
    private String tokenType;

    @SerializedName("expires_in")
    private int expiresIn;

    @SerializedName("refresh_token")
    private String refreshToken;

    @SerializedName("user")
    private User user;

    // --- Nested User class ---
    public static class User {
        @SerializedName("id")
        private String id;

        @SerializedName("email")
        private String email;

        @SerializedName("user_metadata")
        private Map<String, String> userMetadata;

        public String getId() { return id; }
        public String getEmail() { return email; }
        public Map<String, String> getUserMetadata() { return userMetadata; }

        /** Get role from user_metadata, default "patient" */
        public String getRole() {
            if (userMetadata != null && userMetadata.containsKey("role")) {
                return userMetadata.get("role");
            }
            return "patient";
        }

        /** Get full name from user_metadata */
        public String getFullName() {
            if (userMetadata != null && userMetadata.containsKey("full_name")) {
                return userMetadata.get("full_name");
            }
            return "";
        }

        /** Get avatar initials from user_metadata */
        public String getAvatarInitials() {
            if (userMetadata != null && userMetadata.containsKey("avatar_initials")) {
                return userMetadata.get("avatar_initials");
            }
            return "";
        }
    }

    // --- Getters ---
    public String getAccessToken() { return accessToken; }
    public String getTokenType() { return tokenType; }
    public int getExpiresIn() { return expiresIn; }
    public String getRefreshToken() { return refreshToken; }
    public User getUser() { return user; }
}

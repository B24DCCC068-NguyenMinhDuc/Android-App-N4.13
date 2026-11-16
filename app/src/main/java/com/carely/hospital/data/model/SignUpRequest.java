package com.carely.hospital.data.model;

import com.google.gson.annotations.SerializedName;
import java.util.HashMap;
import java.util.Map;

/** Request body for POST /auth/v1/signup */
public class SignUpRequest {
    @SerializedName("email")
    private final String email;

    @SerializedName("password")
    private final String password;

    /** user_metadata sent to Supabase — triggers profile creation */
    @SerializedName("data")
    private final Map<String, String> data;

    public SignUpRequest(String email, String password, String fullName, String role) {
        this.email = email;
        this.password = password;
        this.data = new HashMap<>();
        data.put("full_name", fullName);
        data.put("role", role);

        // Auto-generate initials from full name
        String initials = "";
        if (fullName != null && !fullName.isEmpty()) {
            String[] parts = fullName.trim().split("\\s+");
            if (parts.length >= 2) {
                initials = ("" + parts[0].charAt(0) + parts[parts.length - 1].charAt(0)).toUpperCase();
            } else {
                initials = fullName.substring(0, Math.min(2, fullName.length())).toUpperCase();
            }
        }
        data.put("avatar_initials", initials);
    }

    public String getEmail() { return email; }
    public String getPassword() { return password; }
    public Map<String, String> getData() { return data; }
}

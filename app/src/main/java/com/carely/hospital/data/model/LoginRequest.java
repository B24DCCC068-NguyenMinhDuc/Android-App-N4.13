package com.carely.hospital.data.model;

import com.google.gson.annotations.SerializedName;

/** Request body for POST /auth/v1/token?grant_type=password */
public class LoginRequest {
    @SerializedName("email")
    private final String email;

    @SerializedName("password")
    private final String password;

    public LoginRequest(String email, String password) {
        this.email = email;
        this.password = password;
    }

    public String getEmail() { return email; }
    public String getPassword() { return password; }
}

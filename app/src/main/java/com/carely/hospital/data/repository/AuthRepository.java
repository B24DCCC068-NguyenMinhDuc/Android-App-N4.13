package com.carely.hospital.data.repository;

import com.carely.hospital.data.api.SupabaseClient;
import com.carely.hospital.data.model.LoginRequest;
import com.carely.hospital.data.model.LoginResponse;
import com.carely.hospital.data.model.Profile;
import com.carely.hospital.data.model.SignUpRequest;

import java.util.List;

import retrofit2.Call;

/**
 * Repository for authentication and profile operations.
 */
public class AuthRepository {

    /** Login with email + password */
    public Call<LoginResponse> login(String email, String password) {
        return SupabaseClient.api().login(new LoginRequest(email, password));
    }

    /** Sign up a new account */
    public Call<LoginResponse> signUp(String email, String password, String fullName, String role) {
        return SupabaseClient.api().signUp(new SignUpRequest(email, password, fullName, role));
    }

    /** Get the current user's profile from the profiles table */
    public Call<List<Profile>> getMyProfile(String userId) {
        return SupabaseClient.api().getProfileById("eq." + userId, "*");
    }

    /** Update the current user's profile */
    public Call<Void> updateProfile(String userId, Profile profile) {
        return SupabaseClient.api().updateProfile("eq." + userId, profile);
    }
}

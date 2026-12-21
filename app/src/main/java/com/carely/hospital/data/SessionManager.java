package com.carely.hospital.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.carely.hospital.data.api.SupabaseClient;
import com.carely.hospital.data.model.LoginResponse;

/**
 * Persists auth session across app restarts using SharedPreferences.
 * On app launch, call restoreSession() to re-authenticate the Retrofit client.
 */
public class SessionManager {

    private static final String PREF_NAME       = "carely_session";
    private static final String KEY_TOKEN        = "access_token";
    private static final String KEY_REFRESH      = "refresh_token";
    private static final String KEY_USER_ID      = "user_id";
    private static final String KEY_EMAIL        = "email";
    private static final String KEY_ROLE         = "role";
    private static final String KEY_FULL_NAME    = "full_name";
    private static final String KEY_INITIALS     = "avatar_initials";
    private static final String KEY_PHONE        = "phone";
    private static final String KEY_DEPARTMENT   = "department";
    private static final String KEY_SPECIALTY    = "specialty";

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        // Khi SupabaseClient tự làm mới token, lưu token mới lại để lần mở app sau vẫn dùng được
        SupabaseClient.getInstance().setTokenListener((access, refresh) -> prefs.edit()
                .putString(KEY_TOKEN, access)
                .putString(KEY_REFRESH, refresh)
                .apply());
    }

    // ---- Save ----

    /** Save the full auth response after login / signup */
    public void saveSession(LoginResponse response) {
        LoginResponse.User user = response.getUser();
        prefs.edit()
                .putString(KEY_TOKEN,     response.getAccessToken())
                .putString(KEY_REFRESH,   response.getRefreshToken())
                .putString(KEY_USER_ID,   user.getId())
                .putString(KEY_EMAIL,     user.getEmail())
                .putString(KEY_ROLE,      user.getRole())
                .putString(KEY_FULL_NAME, user.getFullName())
                .putString(KEY_INITIALS,  user.getAvatarInitials())
                .apply();

        // Immediately set the token on the HTTP client
        SupabaseClient.getInstance().setAccessToken(response.getAccessToken());
        SupabaseClient.getInstance().setRefreshToken(response.getRefreshToken());
    }

    /** Save profile data fetched from profiles table */
    public void saveProfile(com.carely.hospital.data.model.Profile profile) {
        if (profile == null) return;
        SharedPreferences.Editor editor = prefs.edit();
        if (profile.getFullName() != null) editor.putString(KEY_FULL_NAME, profile.getFullName());
        if (profile.getRole() != null) editor.putString(KEY_ROLE, profile.getRole());
        if (profile.getInitials() != null) editor.putString(KEY_INITIALS, profile.getInitials());
        if (profile.getPhone() != null) editor.putString(KEY_PHONE, profile.getPhone());
        if (profile.getDepartment() != null) editor.putString(KEY_DEPARTMENT, profile.getDepartment());
        if (profile.getSpecialty() != null) editor.putString(KEY_SPECIALTY, profile.getSpecialty());
        editor.apply();
    }

    /** Override the role (useful when the profile from DB differs from metadata) */
    public void saveRole(String role) {
        prefs.edit().putString(KEY_ROLE, role).apply();
    }

    // ---- Read ----

    public String getToken()      { return prefs.getString(KEY_TOKEN, null); }
    public String getRefreshToken(){ return prefs.getString(KEY_REFRESH, null); }
    public String getUserId()     { return prefs.getString(KEY_USER_ID, null); }
    public String getEmail()      { return prefs.getString(KEY_EMAIL, ""); }
    public String getRole()       { return prefs.getString(KEY_ROLE, "patient"); }
    public String getFullName()   { return prefs.getString(KEY_FULL_NAME, ""); }
    public String getInitials()   { return prefs.getString(KEY_INITIALS, ""); }
    public String getPhone()      { return prefs.getString(KEY_PHONE, ""); }
    public String getDepartment() { return prefs.getString(KEY_DEPARTMENT, ""); }
    public String getSpecialty()  { return prefs.getString(KEY_SPECIALTY, ""); }

    public boolean isLoggedIn()   { return getToken() != null; }

    // ---- Restore ----

    /** Call on app start to re-attach the saved token to the HTTP client */
    public boolean restoreSession() {
        String token = getToken();
        if (token != null) {
            SupabaseClient.getInstance().setAccessToken(token);
            SupabaseClient.getInstance().setRefreshToken(getRefreshToken());
            return true;
        }
        return false;
    }

    // ---- Logout ----

    public void clearSession() {
        prefs.edit().clear().apply();
        SupabaseClient.getInstance().clearToken();
    }
}

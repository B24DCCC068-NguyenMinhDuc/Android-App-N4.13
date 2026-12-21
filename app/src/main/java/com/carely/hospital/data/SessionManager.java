package com.carely.hospital.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.carely.hospital.data.api.SupabaseClient;
import com.carely.hospital.data.model.LoginResponse;
import com.carely.hospital.data.model.Patient;
import com.carely.hospital.data.model.Profile;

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
    private static final String KEY_BLOOD_TYPE   = "blood_type";
    private static final String KEY_PATIENT_ID   = "patient_id";
    private static final String KEY_ADDRESS      = "address";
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
        if (response == null) return;
        LoginResponse.User user = response.getUser();
        SharedPreferences.Editor editor = prefs.edit()
                .putString(KEY_TOKEN,     response.getAccessToken())
                .putString(KEY_REFRESH,   response.getRefreshToken());

        if (user != null) {
            editor.putString(KEY_USER_ID,   user.getId())
                  .putString(KEY_EMAIL,     user.getEmail())
                  .putString(KEY_ROLE,      user.getRole());
            if (user.getFullName() != null && !user.getFullName().isEmpty()) {
                editor.putString(KEY_FULL_NAME, user.getFullName());
            }
            if (user.getAvatarInitials() != null && !user.getAvatarInitials().isEmpty()) {
                editor.putString(KEY_INITIALS,  user.getAvatarInitials());
            }
        }
        editor.apply();

        // Immediately set the token on the HTTP client
        if (response.getAccessToken() != null) {
            SupabaseClient.getInstance().setAccessToken(response.getAccessToken());
        }
        SupabaseClient.getInstance().setRefreshToken(response.getRefreshToken());
    }

    /** Save profile data fetched from profiles table */
    public void saveProfile(Profile profile) {
        if (profile == null) return;
        SharedPreferences.Editor editor = prefs.edit();
        if (profile.getFullName() != null && !profile.getFullName().isEmpty()) {
            editor.putString(KEY_FULL_NAME, profile.getFullName());
            editor.putString(KEY_INITIALS, profile.getInitials());
        }
        if (profile.getRole() != null) editor.putString(KEY_ROLE, profile.getRole());
        if (profile.getPhone() != null && !profile.getPhone().isEmpty()) {
            editor.putString(KEY_PHONE, profile.getPhone());
        }
        if (profile.getDepartment() != null) editor.putString(KEY_DEPARTMENT, profile.getDepartment());
        if (profile.getSpecialty() != null) editor.putString(KEY_SPECIALTY, profile.getSpecialty());
        editor.apply();
    }

    /** Ghi thẳng SĐT (kể cả rỗng) — dùng khi bác sĩ bấm "Xóa SĐT" */
    public void savePhone(String phone) {
        prefs.edit().putString(KEY_PHONE, phone != null ? phone : "").apply();
    }

    /** Save patient data fetched from patients table */
    public void savePatient(Patient patient) {
        if (patient == null) return;
        SharedPreferences.Editor editor = prefs.edit();
        if (patient.getId() != null) editor.putString(KEY_PATIENT_ID, patient.getId());
        if (patient.getFullName() != null && !patient.getFullName().isEmpty()) {
            editor.putString(KEY_FULL_NAME, patient.getFullName());
            editor.putString(KEY_INITIALS, patient.getInitials());
        }
        if (patient.getPhone() != null && !patient.getPhone().isEmpty()) {
            editor.putString(KEY_PHONE, patient.getPhone());
        }
        if (patient.getBloodType() != null && !patient.getBloodType().isEmpty()) {
            editor.putString(KEY_BLOOD_TYPE, patient.getBloodType());
        }
        if (patient.getAddress() != null && !patient.getAddress().isEmpty()) {
            editor.putString(KEY_ADDRESS, patient.getAddress());
        }
        editor.apply();
    }

    /** Override the role (useful when the profile from DB differs from metadata) */
    public void saveRole(String role) {
        prefs.edit().putString(KEY_ROLE, role).apply();
    }

    // ---- Read ----

    public String getToken()       { return prefs.getString(KEY_TOKEN, null); }
    public String getRefreshToken(){ return prefs.getString(KEY_REFRESH, null); }
    public String getUserId()      { return prefs.getString(KEY_USER_ID, null); }
    public String getEmail()       { return prefs.getString(KEY_EMAIL, ""); }
    public String getRole()        { return prefs.getString(KEY_ROLE, "patient"); }
    public String getFullName()    { return prefs.getString(KEY_FULL_NAME, ""); }
    public String getInitials()    { return prefs.getString(KEY_INITIALS, ""); }
    public String getPhone()       { return prefs.getString(KEY_PHONE, ""); }
    public String getBloodType()   { return prefs.getString(KEY_BLOOD_TYPE, ""); }
    public String getPatientId()   { return prefs.getString(KEY_PATIENT_ID, ""); }
    public String getAddress()     { return prefs.getString(KEY_ADDRESS, ""); }
    public String getDepartment()  { return prefs.getString(KEY_DEPARTMENT, ""); }
    public String getSpecialty()   { return prefs.getString(KEY_SPECIALTY, ""); }

    public boolean isLoggedIn()    { return getToken() != null; }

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

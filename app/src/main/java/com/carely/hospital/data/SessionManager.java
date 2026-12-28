package com.carely.hospital.data;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;

import com.carely.hospital.data.api.SupabaseClient;
import com.carely.hospital.data.model.LoginResponse;
import com.carely.hospital.data.model.Patient;
import com.carely.hospital.data.model.Profile;

import org.json.JSONObject;

import java.nio.charset.StandardCharsets;

/**
 * Persists auth session across app restarts using SharedPreferences.
 * On app launch, call restoreSession() to re-authenticate the Retrofit client
 * and register automatic token refresh persistence.
 */
public class SessionManager {

    private static final String PREF_NAME      = "carely_session";
    private static final String KEY_TOKEN      = "access_token";
    private static final String KEY_REFRESH    = "refresh_token";
    private static final String KEY_EXPIRES_AT = "expires_at";
    private static final String KEY_USER_ID    = "user_id";
    private static final String KEY_EMAIL      = "email";
    private static final String KEY_ROLE       = "role";
    private static final String KEY_FULL_NAME  = "full_name";
    private static final String KEY_INITIALS   = "avatar_initials";
    private static final String KEY_PHONE        = "phone";
    private static final String KEY_BLOOD_TYPE   = "blood_type";
    private static final String KEY_PATIENT_ID   = "patient_id";
    private static final String KEY_ADDRESS      = "address";
    private static final String KEY_DEPARTMENT   = "department";
    private static final String KEY_SPECIALTY    = "specialty";

    private final Context appContext;
    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        this.appContext = context.getApplicationContext();
        this.prefs = appContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    // ---- Save ----

    /** Save the full auth response after login / signup */
    public void saveSession(LoginResponse response) {
        if (response == null) return;

        String accessToken = trimToNull(response.getAccessToken());
        String refreshToken = trimToNull(response.getRefreshToken());
        long expiresAt = decodeJwtExp(accessToken);

        SharedPreferences.Editor editor = prefs.edit().clear();

        if (accessToken != null) {
            editor.putString(KEY_TOKEN, accessToken);
        }
        if (refreshToken != null) {
            editor.putString(KEY_REFRESH, refreshToken);
        }
        if (expiresAt > 0L) {
            editor.putLong(KEY_EXPIRES_AT, expiresAt);
        }

        LoginResponse.User user = response.getUser();
        if (user != null) {
            if (!isBlank(user.getId())) {
                editor.putString(KEY_USER_ID, user.getId().trim());
            }
            if (!isBlank(user.getEmail())) {
                editor.putString(KEY_EMAIL, user.getEmail().trim());
            }
            if (!isBlank(user.getRole())) {
                editor.putString(KEY_ROLE, user.getRole().trim());
            }
            if (!isBlank(user.getFullName())) {
                editor.putString(KEY_FULL_NAME, user.getFullName().trim());
            }
            if (!isBlank(user.getAvatarInitials())) {
                editor.putString(KEY_INITIALS, user.getAvatarInitials().trim());
            }
        }

        editor.apply();

        attachClientListener();
        SupabaseClient.getInstance().setSessionTokens(accessToken, refreshToken);
    }

    /** Save refreshed tokens without erasing user metadata */
    public void saveTokens(String accessToken, String refreshToken) {
        saveTokens(accessToken, refreshToken, 0L);
    }

    public void saveTokens(String accessToken, String refreshToken, long expiresAtSeconds) {
        String cleanAccess = trimToNull(accessToken);
        if (cleanAccess == null) return;

        String cleanRefresh = trimToNull(refreshToken);
        if (cleanRefresh == null) {
            cleanRefresh = trimToNull(getRefreshToken());
        }

        long finalExpiresAt = expiresAtSeconds > 0L
                ? expiresAtSeconds
                : decodeJwtExp(cleanAccess);

        SharedPreferences.Editor editor = prefs.edit();
        editor.putString(KEY_TOKEN, cleanAccess);
        if (cleanRefresh != null) {
            editor.putString(KEY_REFRESH, cleanRefresh);
        }
        if (finalExpiresAt > 0L) {
            editor.putLong(KEY_EXPIRES_AT, finalExpiresAt);
        } else {
            editor.remove(KEY_EXPIRES_AT);
        }
        editor.apply();

        SupabaseClient.getInstance().setSessionTokens(cleanAccess, cleanRefresh);
    }

    /** Save profile data fetched from profiles table */
    public void saveProfile(Profile profile) {
        if (profile == null) return;

        SharedPreferences.Editor editor = prefs.edit();
        if (!isBlank(profile.getFullName())) {
            editor.putString(KEY_FULL_NAME, profile.getFullName().trim());
            if (!isBlank(profile.getInitials())) {
                editor.putString(KEY_INITIALS, profile.getInitials().trim());
            }
        }
        if (!isBlank(profile.getRole())) {
            editor.putString(KEY_ROLE, profile.getRole().trim());
        }
        if (!isBlank(profile.getPhone())) {
            editor.putString(KEY_PHONE, profile.getPhone().trim());
        }
        if (!isBlank(profile.getDepartment())) {
            editor.putString(KEY_DEPARTMENT, profile.getDepartment().trim());
        }
        if (!isBlank(profile.getSpecialty())) {
            editor.putString(KEY_SPECIALTY, profile.getSpecialty().trim());
        }
        editor.apply();
    }

    public void savePhone(String phone) {
        prefs.edit().putString(KEY_PHONE, phone != null ? phone : "").apply();
    }

    /** Save patient data fetched from patients table */
    public void savePatient(Patient patient) {
        if (patient == null) return;

        SharedPreferences.Editor editor = prefs.edit();
        if (!isBlank(patient.getId())) {
            editor.putString(KEY_PATIENT_ID, patient.getId());
        }
        if (!isBlank(patient.getFullName())) {
            editor.putString(KEY_FULL_NAME, patient.getFullName());
        }
        if (!isBlank(patient.getInitials())) {
            editor.putString(KEY_INITIALS, patient.getInitials());
        }
        if (!isBlank(patient.getPhone())) {
            editor.putString(KEY_PHONE, patient.getPhone());
        }
        if (!isBlank(patient.getBloodType())) {
            editor.putString(KEY_BLOOD_TYPE, patient.getBloodType());
        }
        if (!isBlank(patient.getAddress())) {
            editor.putString(KEY_ADDRESS, patient.getAddress());
        }
        editor.apply();
    }
    /** Override the role (useful when the profile from DB differs from metadata) */
    public void saveRole(String role) {
        if (isBlank(role)) return;
        prefs.edit().putString(KEY_ROLE, role.trim()).apply();
    }

    // ---- Read ----

    public String getToken()        { return prefs.getString(KEY_TOKEN, null); }
    public String getRefreshToken() { return prefs.getString(KEY_REFRESH, null); }
    public long getExpiresAt()      { return prefs.getLong(KEY_EXPIRES_AT, 0L); }
    public String getUserId()       { return prefs.getString(KEY_USER_ID, null); }
    public String getEmail()        { return prefs.getString(KEY_EMAIL, ""); }
    public String getRole()         { return prefs.getString(KEY_ROLE, "patient"); }
    public String getFullName()     { return prefs.getString(KEY_FULL_NAME, ""); }
    public String getInitials()     { return prefs.getString(KEY_INITIALS, ""); }
    public String getPhone()        { return prefs.getString(KEY_PHONE, ""); }
    public String getBloodType()    { return prefs.getString(KEY_BLOOD_TYPE, ""); }
    public String getPatientId()    { return prefs.getString(KEY_PATIENT_ID, ""); }
    public String getAddress()      { return prefs.getString(KEY_ADDRESS, ""); }
    public String getDepartment()   { return prefs.getString(KEY_DEPARTMENT, ""); }
    public String getSpecialty()    { return prefs.getString(KEY_SPECIALTY, ""); }

    public boolean isLoggedIn() {
        return !isBlank(getToken());
    }

    public boolean hasSavedSession() {
        return !isBlank(getUserId())
                && (!isBlank(getToken()) || !isBlank(getRefreshToken()));
    }

    /**
     * Returns true when access token is missing or will expire within bufferSeconds.
     * If expiry cannot be determined locally, returns false and lets the server decide.
     */
    public boolean isTokenExpired(long bufferSeconds) {
        String token = getToken();
        if (isBlank(token)) {
            return true;
        }

        long expiresAt = getExpiresAt();
        if (expiresAt <= 0L) {
            expiresAt = decodeJwtExp(token);
            if (expiresAt > 0L) {
                prefs.edit().putLong(KEY_EXPIRES_AT, expiresAt).apply();
            }
        }

        if (expiresAt <= 0L) {
            return false;
        }

        long nowSeconds = System.currentTimeMillis() / 1000L;
        return nowSeconds >= (expiresAt - Math.max(0L, bufferSeconds));
    }

    // ---- Restore ----

    /** Call on app start to re-attach saved tokens and refresh listener to HTTP client */
    public boolean restoreSession() {
        attachClientListener();

        String token = trimToNull(getToken());
        String refreshToken = trimToNull(getRefreshToken());

        if (token != null || refreshToken != null) {
            SupabaseClient.getInstance().setSessionTokens(token, refreshToken);
            return true;
        }
        return false;
    }

    // ---- Logout ----

    public void clearSession() {
        prefs.edit().clear().apply();
        SupabaseClient.getInstance().clearToken();
    }

    // ---- Helpers ----

    private void attachClientListener() {
        final Context safeContext = this.appContext;
        SupabaseClient.getInstance().setTokenRefreshListener(
                new SupabaseClient.TokenRefreshListener() {
                    @Override
                    public void onTokenRefreshed(
                            String newAccessToken,
                            String newRefreshToken,
                            long expiresAtSeconds
                    ) {
                        new SessionManager(safeContext).saveTokens(
                                newAccessToken,
                                newRefreshToken,
                                expiresAtSeconds
                        );
                    }

                    @Override
                    public void onSessionExpired() {
                        new SessionManager(safeContext).clearSession();
                    }
                }
        );
    }

    private long decodeJwtExp(String jwt) {
        if (isBlank(jwt)) return 0L;
        try {
            String[] parts = jwt.split("\\.");
            if (parts.length < 2) return 0L;

            byte[] decoded = Base64.decode(
                    parts[1],
                    Base64.URL_SAFE | Base64.NO_WRAP | Base64.NO_PADDING
            );
            String json = new String(decoded, StandardCharsets.UTF_8);
            JSONObject obj = new JSONObject(json);
            return obj.optLong("exp", 0L);
        } catch (Exception ignored) {
            return 0L;
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private static String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
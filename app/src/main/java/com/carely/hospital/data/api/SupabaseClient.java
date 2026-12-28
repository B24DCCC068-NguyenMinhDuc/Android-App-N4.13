package com.carely.hospital.data.api;

import com.carely.hospital.data.model.LoginResponse;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import android.util.Log;

import org.json.JSONObject;

import java.io.IOException;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import okhttp3.Authenticator;
import okhttp3.Interceptor;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.Route;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public final class SupabaseClient {

    private static final String TAG = "CarelySupabase";

    // ▼▼▼ PASTE YOUR VALUES HERE ▼▼▼
    public static final String SUPABASE_URL      = "https://qicigspzidduqjnsxfgy.supabase.co/";
    public static final String SUPABASE_ANON_KEY = "sb_publishable_dRrMihaRKtS8svEwbr7EOg_Y_IRiWvu";
    // ▲▲▲ PASTE YOUR VALUES HERE ▲▲▲

    private static final String BASE_URL =
            SUPABASE_URL.endsWith("/") ? SUPABASE_URL : SUPABASE_URL + "/";

    private static final MediaType JSON_MEDIA_TYPE =
            MediaType.parse("application/json; charset=utf-8");

    public enum RefreshResult {
        SUCCESS,
        INVALID_SESSION,
        NETWORK_ERROR
    }

    public enum AuthActionStatus {
        SUCCESS,
        WRONG_PASSWORD,
        VALIDATION_ERROR,
        RATE_LIMITED,
        INVALID_SESSION,
        NETWORK_ERROR
    }

    public static final class AuthActionResult {
        public final AuthActionStatus status;
        public final String message;

        private AuthActionResult(AuthActionStatus status, String message) {
            this.status = status;
            this.message = message;
        }

        public static AuthActionResult ok() {
            return new AuthActionResult(AuthActionStatus.SUCCESS, "");
        }

        public static AuthActionResult error(AuthActionStatus status, String message) {
            return new AuthActionResult(status, message == null ? "" : message);
        }
    }

    public interface TokenListener {
        void onTokensRefreshed(String accessToken, String refreshToken);
    }

    public interface TokenRefreshListener {
        void onTokenRefreshed(String accessToken, String refreshToken, long expiresAtSeconds);
        void onSessionExpired();
    }

    private static volatile SupabaseClient instance;

    private final SupabaseApi api;
    private final OkHttpClient httpClient;
    private final Gson gson = new Gson();
    private volatile TokenListener tokenListener;
    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");
    private final OkHttpClient refreshClient;
    private final Object refreshLock = new Object();

    private volatile String accessToken;
    private volatile String refreshToken;
    private volatile TokenRefreshListener tokenRefreshListener;

    private SupabaseClient() {
        // Khi nộp bài / bản release nên đổi về Level.NONE để không log body đăng nhập và token
        HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
        logging.setLevel(HttpLoggingInterceptor.Level.BODY);

        refreshClient = new OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .build();

        Interceptor authInterceptor = chain -> {
            Request original = chain.request();
            Request.Builder builder = original.newBuilder()
                    .header("apikey", SUPABASE_ANON_KEY)
                    .header("Content-Type", "application/json")
                    .header("Prefer", "return=representation");

            String path = original.url().encodedPath();
            boolean isAuthPublicEndpoint = path.contains("/auth/v1/token")
                    || path.contains("/auth/v1/signup")
                    || path.contains("/auth/v1/recover");

            String token = getAccessToken();
            if (!isAuthPublicEndpoint && !isBlank(token)) {
                builder.header("Authorization", "Bearer " + token);
            } else if (!path.contains("/auth/v1/")) {
                builder.header("Authorization", "Bearer " + SUPABASE_ANON_KEY);
            }

            return chain.proceed(builder.build());
        };

        Authenticator tokenAuthenticator = (Route route, Response response) -> {
            String path = response.request().url().encodedPath();
            if (path.contains("/auth/v1/token")
                    || path.contains("/auth/v1/signup")
                    || path.contains("/auth/v1/recover")) {
                return null;
            }

            if (responseCount(response) >= 2) {
                return null;
            }

            String authHeader = response.request().header("Authorization");
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                return null;
            }

            String usedToken = authHeader.substring("Bearer ".length()).trim();
            if (usedToken.isEmpty() || SUPABASE_ANON_KEY.equals(usedToken)) {
                return null;
            }

            RefreshResult result = refreshAccessTokenInternal(usedToken);
            if (result == RefreshResult.SUCCESS) {
                String freshToken = getAccessToken();
                if (!isBlank(freshToken)) {
                    return response.request().newBuilder()
                            .header("Authorization", "Bearer " + freshToken)
                            .build();
                }
            }
            return null;
        };

        OkHttpClient client = new OkHttpClient.Builder()
                .addInterceptor(authInterceptor)
                .authenticator(tokenAuthenticator)
                .addInterceptor(logging)
                .build();

        this.httpClient = client;

        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build();

        api = retrofit.create(SupabaseApi.class);
    }

    private boolean refreshSessionBlocking() {
        String currentRefresh = refreshToken;
        if (currentRefresh == null || currentRefresh.isEmpty()) return false;

        JsonObject body = new JsonObject();
        body.addProperty("refresh_token", currentRefresh);

        String base = SUPABASE_URL.endsWith("/") ? SUPABASE_URL : SUPABASE_URL + "/";
        Request request = new Request.Builder()
                .url(base + "auth/v1/token?grant_type=refresh_token")
                .header("apikey", SUPABASE_ANON_KEY)
                .post(RequestBody.create(body.toString(), JSON))
                .build();

        try (Response resp = refreshClient.newCall(request).execute()) {
            if (!resp.isSuccessful() || resp.body() == null) return false;
            LoginResponse session = gson.fromJson(resp.body().string(), LoginResponse.class);
            if (session == null || session.getAccessToken() == null) return false;

            accessToken = session.getAccessToken();
            if (session.getRefreshToken() != null) refreshToken = session.getRefreshToken();

            TokenListener listener = tokenListener;
            if (listener != null) listener.onTokensRefreshed(accessToken, refreshToken);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public static SupabaseClient getInstance() {
        if (instance == null) {
            synchronized (SupabaseClient.class) {
                if (instance == null) {
                    instance = new SupabaseClient();
                }
            }
        }
        return instance;
    }

    public SupabaseApi getApi() {
        return api;
    }

    public OkHttpClient getHttpClient() {
        return httpClient;
    }

    public void setTokenRefreshListener(TokenRefreshListener listener) {
        this.tokenRefreshListener = listener;
    }

    public void setSessionTokens(String accessToken, String refreshToken) {
        synchronized (refreshLock) {
            this.accessToken = isBlank(accessToken) ? null : accessToken.trim();
            this.refreshToken = isBlank(refreshToken) ? null : refreshToken.trim();
        }
    }

    public void setAccessToken(String token) {
        synchronized (refreshLock) {
            this.accessToken = isBlank(token) ? null : token.trim();
        }
    }

    public void setRefreshToken(String token) {
        this.refreshToken = token;
    }

    public void setTokenListener(TokenListener listener) {
        this.tokenListener = listener;
    }

    public void setTokenListener(TokenListener listener) {
        this.tokenListener = listener;
    }

    public String getAccessToken() {
        return accessToken;
    }

    public String getRefreshToken() {
        return refreshToken;
    }

    public void clearToken() {
        synchronized (refreshLock) {
            this.accessToken = null;
            this.refreshToken = null;
        }
    }

    /** CHỈ gọi trên background thread. */
    public RefreshResult refreshAccessTokenSync() {
        return refreshAccessTokenInternal(null);
    }

    /**
     * Xác thực lại mật khẩu hiện tại rồi đổi sang mật khẩu mới trực tiếp trên Supabase Auth.
     * CHỈ gọi trên background thread.
     */
    public AuthActionResult changePasswordSync(
            String email,
            String currentPassword,
            String newPassword
    ) {
        if (isBlank(email) || isBlank(currentPassword) || isBlank(newPassword)) {
            return AuthActionResult.error(
                    AuthActionStatus.VALIDATION_ERROR,
                    "Thiếu thông tin email hoặc mật khẩu."
            );
        }

        String cleanEmail = email.trim();
        String verifiedAccess;
        String verifiedRefresh;
        long verifiedExpiresAt;

        // Bước 1: Xác minh mật khẩu hiện tại bằng refreshClient (không log body mật khẩu)
        try {
            JSONObject verifyPayload = new JSONObject();
            verifyPayload.put("email", cleanEmail);
            verifyPayload.put("password", currentPassword);

            RequestBody verifyBody = RequestBody.create(
                    JSON_MEDIA_TYPE,
                    verifyPayload.toString()
            );

            Request verifyReq = new Request.Builder()
                    .url(BASE_URL + "auth/v1/token?grant_type=password")
                    .header("apikey", SUPABASE_ANON_KEY)
                    .header("Content-Type", "application/json")
                    .post(verifyBody)
                    .build();

            try (Response verifyResp = refreshClient.newCall(verifyReq).execute()) {
                int code = verifyResp.code();
                String body = verifyResp.body() != null ? verifyResp.body().string() : "";

                if (!verifyResp.isSuccessful()) {
                    if (code == 400 || code == 401) {
                        return AuthActionResult.error(
                                AuthActionStatus.WRONG_PASSWORD,
                                "Mật khẩu hiện tại không đúng."
                        );
                    }
                    if (code == 429) {
                        return AuthActionResult.error(
                                AuthActionStatus.RATE_LIMITED,
                                "Bạn thao tác quá nhanh. Vui lòng thử lại sau ít phút."
                        );
                    }
                    return AuthActionResult.error(
                            AuthActionStatus.NETWORK_ERROR,
                            "Không thể xác minh mật khẩu (HTTP " + code + ")."
                    );
                }

                JSONObject json = new JSONObject(body);
                verifiedAccess = json.optString("access_token", "").trim();
                verifiedRefresh = json.optString("refresh_token", "").trim();
                verifiedExpiresAt = json.optLong("expires_at", 0L);

                if (verifiedExpiresAt <= 0L) {
                    long expiresIn = json.optLong("expires_in", 0L);
                    if (expiresIn > 0L) {
                        verifiedExpiresAt = (System.currentTimeMillis() / 1000L) + expiresIn;
                    }
                }

                if (verifiedAccess.isEmpty()) {
                    return AuthActionResult.error(
                            AuthActionStatus.NETWORK_ERROR,
                            "Không nhận được phiên xác thực mới từ Supabase."
                    );
                }
            }
        } catch (IOException e) {
            Log.w(TAG, "Verify password network error", e);
            return AuthActionResult.error(
                    AuthActionStatus.NETWORK_ERROR,
                    "Không thể kết nối máy chủ. Vui lòng kiểm tra Internet."
            );
        } catch (Exception e) {
            Log.e(TAG, "Verify password error", e);
            return AuthActionResult.error(
                    AuthActionStatus.NETWORK_ERROR,
                    "Lỗi xử lý phản hồi khi xác minh mật khẩu."
            );
        }

        // Bước 2: Đổi mật khẩu qua PUT /auth/v1/user
        try {
            JSONObject updatePayload = new JSONObject();
            updatePayload.put("password", newPassword);

            RequestBody updateBody = RequestBody.create(
                    JSON_MEDIA_TYPE,
                    updatePayload.toString()
            );

            Request updateReq = new Request.Builder()
                    .url(BASE_URL + "auth/v1/user")
                    .header("apikey", SUPABASE_ANON_KEY)
                    .header("Authorization", "Bearer " + verifiedAccess)
                    .header("Content-Type", "application/json")
                    .put(updateBody)
                    .build();

            try (Response updateResp = refreshClient.newCall(updateReq).execute()) {
                int code = updateResp.code();
                String body = updateResp.body() != null ? updateResp.body().string() : "";

                if (updateResp.isSuccessful()) {
                    String finalRefresh;
                    synchronized (refreshLock) {
                        this.accessToken = verifiedAccess;
                        finalRefresh = verifiedRefresh.isEmpty() ? this.refreshToken : verifiedRefresh;
                        this.refreshToken = finalRefresh;
                    }

                    TokenRefreshListener listener = this.tokenRefreshListener;
                    if (listener != null) {
                        listener.onTokenRefreshed(verifiedAccess, finalRefresh, verifiedExpiresAt);
                    }
                    return AuthActionResult.ok();
                }

                String serverMsg = parseSupabaseError(body);
                if (code == 401 || code == 403) {
                    return AuthActionResult.error(
                            AuthActionStatus.INVALID_SESSION,
                            "Phiên đăng nhập không hợp lệ hoặc đã hết hạn."
                    );
                }
                if (code == 429) {
                    return AuthActionResult.error(
                            AuthActionStatus.RATE_LIMITED,
                            "Bạn đổi mật khẩu quá nhiều lần. Vui lòng thử lại sau."
                    );
                }
                if (code == 400 || code == 422) {
                    String lower = serverMsg.toLowerCase(Locale.ROOT);
                    if (lower.contains("different from the old") || lower.contains("same_password")) {
                        return AuthActionResult.error(
                                AuthActionStatus.VALIDATION_ERROR,
                                "Mật khẩu mới phải khác mật khẩu hiện tại."
                        );
                    }
                    if (lower.contains("weak") || lower.contains("should be at least")) {
                        return AuthActionResult.error(
                                AuthActionStatus.VALIDATION_ERROR,
                                "Mật khẩu mới chưa đủ mạnh theo yêu cầu của Supabase."
                        );
                    }
                    return AuthActionResult.error(
                            AuthActionStatus.VALIDATION_ERROR,
                            isBlank(serverMsg)
                                    ? "Mật khẩu mới không hợp lệ (HTTP " + code + ")."
                                    : serverMsg
                    );
                }

                return AuthActionResult.error(
                        AuthActionStatus.NETWORK_ERROR,
                        "Đổi mật khẩu thất bại (HTTP " + code + ")."
                );
            }
        } catch (IOException e) {
            Log.w(TAG, "Update password network error", e);
            return AuthActionResult.error(
                    AuthActionStatus.NETWORK_ERROR,
                    "Mất kết nối khi cập nhật mật khẩu. Vui lòng thử lại."
            );
        } catch (Exception e) {
            Log.e(TAG, "Update password error", e);
            return AuthActionResult.error(
                    AuthActionStatus.NETWORK_ERROR,
                    "Lỗi xử lý phản hồi khi cập nhật mật khẩu."
            );
        }
    }

    /**
     * Gửi email đặt lại mật khẩu qua Supabase Auth (/auth/v1/recover).
     * CHỈ gọi trên background thread.
     */
    public AuthActionResult sendPasswordResetSync(String email) {
        if (isBlank(email)) {
            return AuthActionResult.error(
                    AuthActionStatus.VALIDATION_ERROR,
                    "Chưa có email tài khoản để gửi yêu cầu."
            );
        }

        try {
            JSONObject payload = new JSONObject();
            payload.put("email", email.trim());

            RequestBody reqBody = RequestBody.create(
                    JSON_MEDIA_TYPE,
                    payload.toString()
            );

            Request req = new Request.Builder()
                    .url(BASE_URL + "auth/v1/recover")
                    .header("apikey", SUPABASE_ANON_KEY)
                    .header("Content-Type", "application/json")
                    .post(reqBody)
                    .build();

            try (Response resp = refreshClient.newCall(req).execute()) {
                int code = resp.code();
                String body = resp.body() != null ? resp.body().string() : "";

                if (resp.isSuccessful()) {
                    return AuthActionResult.ok();
                }
                if (code == 429) {
                    return AuthActionResult.error(
                            AuthActionStatus.RATE_LIMITED,
                            "Vui lòng đợi ít phút trước khi gửi lại email."
                    );
                }
                if (code == 400 || code == 422) {
                    String msg = parseSupabaseError(body);
                    return AuthActionResult.error(
                            AuthActionStatus.VALIDATION_ERROR,
                            isBlank(msg) ? "Email không hợp lệ." : msg
                    );
                }
                return AuthActionResult.error(
                        AuthActionStatus.NETWORK_ERROR,
                        "Không gửi được email đặt lại mật khẩu (HTTP " + code + ")."
                );
            }
        } catch (IOException e) {
            Log.w(TAG, "Recover password network error", e);
            return AuthActionResult.error(
                    AuthActionStatus.NETWORK_ERROR,
                    "Không thể kết nối máy chủ. Vui lòng kiểm tra Internet."
            );
        } catch (Exception e) {
            Log.e(TAG, "Recover password error", e);
            return AuthActionResult.error(
                    AuthActionStatus.NETWORK_ERROR,
                    "Lỗi xử lý yêu cầu đặt lại mật khẩu."
            );
        }
    }

    private RefreshResult refreshAccessTokenInternal(String failedAccessToken) {
        String notifyAccess = null;
        String notifyRefresh = null;
        long notifyExpiresAt = 0L;
        boolean sessionExpired = false;
        RefreshResult result;

        synchronized (refreshLock) {
            String currentAccess = this.accessToken;
            String currentRefresh = this.refreshToken;

            if (!isBlank(failedAccessToken)
                    && !isBlank(currentAccess)
                    && !currentAccess.equals(failedAccessToken)) {
                return RefreshResult.SUCCESS;
            }

            if (isBlank(currentRefresh)) {
                this.accessToken = null;
                this.refreshToken = null;
                sessionExpired = true;
                result = RefreshResult.INVALID_SESSION;
            } else {
                try {
                    JSONObject payload = new JSONObject();
                    payload.put("refresh_token", currentRefresh);

                    RequestBody reqBody = RequestBody.create(
                            JSON_MEDIA_TYPE,
                            payload.toString()
                    );

                    Request refreshReq = new Request.Builder()
                            .url(BASE_URL + "auth/v1/token?grant_type=refresh_token")
                            .header("apikey", SUPABASE_ANON_KEY)
                            .header("Content-Type", "application/json")
                            .post(reqBody)
                            .build();

                    try (Response refreshResp = refreshClient.newCall(refreshReq).execute()) {
                        int code = refreshResp.code();
                        String body = refreshResp.body() != null
                                ? refreshResp.body().string()
                                : "";

                        if (refreshResp.isSuccessful() && !body.isEmpty()) {
                            JSONObject json = new JSONObject(body);
                            String newAccess = json.optString("access_token", "").trim();
                            String newRefresh = json.optString("refresh_token", "").trim();
                            long expiresAt = json.optLong("expires_at", 0L);

                            if (expiresAt <= 0L) {
                                long expiresIn = json.optLong("expires_in", 0L);
                                if (expiresIn > 0L) {
                                    expiresAt = (System.currentTimeMillis() / 1000L) + expiresIn;
                                }
                            }

                            if (!newAccess.isEmpty()) {
                                if (newRefresh.isEmpty()) {
                                    newRefresh = currentRefresh;
                                }
                                this.accessToken = newAccess;
                                this.refreshToken = newRefresh;

                                notifyAccess = newAccess;
                                notifyRefresh = newRefresh;
                                notifyExpiresAt = expiresAt;
                                result = RefreshResult.SUCCESS;
                            } else {
                                Log.w(TAG, "Refresh response missing access_token");
                                this.accessToken = null;
                                this.refreshToken = null;
                                sessionExpired = true;
                                result = RefreshResult.INVALID_SESSION;
                            }
                        } else if (code == 400 || code == 401 || code == 403) {
                            Log.w(TAG, "Refresh token rejected HTTP " + code);
                            this.accessToken = null;
                            this.refreshToken = null;
                            sessionExpired = true;
                            result = RefreshResult.INVALID_SESSION;
                        } else {
                            Log.w(TAG, "Refresh token temporary failure HTTP " + code);
                            result = RefreshResult.NETWORK_ERROR;
                        }
                    }
                } catch (IOException e) {
                    Log.w(TAG, "Refresh token network error", e);
                    result = RefreshResult.NETWORK_ERROR;
                } catch (Exception e) {
                    Log.e(TAG, "Refresh token unexpected error", e);
                    result = RefreshResult.NETWORK_ERROR;
                }
            }
        }

        TokenRefreshListener listener = this.tokenRefreshListener;
        if (listener != null) {
            if (result == RefreshResult.SUCCESS && notifyAccess != null) {
                listener.onTokenRefreshed(notifyAccess, notifyRefresh, notifyExpiresAt);
            } else if (sessionExpired) {
                listener.onSessionExpired();
            }
        }

        return result;
    }

    private String parseSupabaseError(String body) {
        if (isBlank(body)) return "";
        try {
            JSONObject obj = new JSONObject(body);
            String msg = obj.optString("msg", "");
            if (isBlank(msg)) msg = obj.optString("error_description", "");
            if (isBlank(msg)) msg = obj.optString("message", "");
            if (isBlank(msg)) msg = obj.optString("error_code", "");
            return msg.trim();
        } catch (Exception ignored) {
            return "";
        }
    }

    private int responseCount(Response response) {
        int count = 1;
        Response prior = response.priorResponse();
        while (prior != null) {
            count++;
            prior = prior.priorResponse();
        }
        return count;
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    /** Convenience: quick access to api without chaining getInstance().getApi() */
    public static SupabaseApi api() {
        return getInstance().getApi();
    }
}
package com.carely.hospital.data.api;

import com.carely.hospital.data.model.LoginResponse;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import okhttp3.Authenticator;
import okhttp3.Interceptor;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public final class SupabaseClient {

    // ▼▼▼ PASTE YOUR VALUES HERE ▼▼▼
    public static final String SUPABASE_URL      = "https://qicigspzidduqjnsxfgy.supabase.co/";
    public static final String SUPABASE_ANON_KEY  = "sb_publishable_dRrMihaRKtS8svEwbr7EOg_Y_IRiWvu";
    // ▲▲▲ PASTE YOUR VALUES HERE ▲▲▲

    /** Được gọi mỗi khi token được làm mới, để SessionManager lưu lại vào máy. */
    public interface TokenListener {
        void onTokensRefreshed(String accessToken, String refreshToken);
    }

    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");

    private static volatile SupabaseClient instance;

    private final SupabaseApi api;
    private final OkHttpClient httpClient;
    private final OkHttpClient refreshClient = new OkHttpClient();
    private final Gson gson = new Gson();
    private final Object refreshLock = new Object();

    private volatile String accessToken;   // set after login
    private volatile String refreshToken;  // dùng để xin access token mới khi hết hạn
    private volatile TokenListener tokenListener;

    private SupabaseClient() {
        HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
        logging.setLevel(HttpLoggingInterceptor.Level.BODY);

        Interceptor authInterceptor = chain -> {
            Request original = chain.request();
            Request.Builder builder = original.newBuilder()
                    .header("apikey", SUPABASE_ANON_KEY)
                    .header("Content-Type", "application/json")
                    .header("Prefer", "return=representation");

            // Only attach Authorization Bearer if we have an active access_token,
            // or if requesting PostgREST endpoints (/rest/v1/). Never attach dummy bearer to /auth/v1/token
            if (accessToken != null) {
                builder.header("Authorization", "Bearer " + accessToken);
            } else if (!original.url().encodedPath().contains("/auth/v1/")) {
                builder.header("Authorization", "Bearer " + SUPABASE_ANON_KEY);
            }

            return chain.proceed(builder.build());
        };

        // Khi Supabase trả 401 (thường là "JWT expired"), tự làm mới token rồi gửi lại request 1 lần.
        Authenticator tokenAuthenticator = (route, response) -> {
            Request failed = response.request();
            if (failed.url().encodedPath().contains("/auth/v1/")) return null;
            if (response.priorResponse() != null) return null; // đã thử lại rồi, không lặp vô hạn

            String failedAuth = failed.header("Authorization");
            synchronized (refreshLock) {
                String current = accessToken;
                // Một request khác đã làm mới token trong lúc chờ -> chỉ cần gửi lại với token mới
                if (current != null && !("Bearer " + current).equals(failedAuth)) {
                    return failed.newBuilder().header("Authorization", "Bearer " + current).build();
                }
                if (!refreshSessionBlocking()) return null;
                return failed.newBuilder().header("Authorization", "Bearer " + accessToken).build();
            }
        };

        httpClient = new OkHttpClient.Builder()
                .addInterceptor(authInterceptor)
                .addInterceptor(logging)
                .authenticator(tokenAuthenticator)
                .build();

        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(SUPABASE_URL.endsWith("/") ? SUPABASE_URL : SUPABASE_URL + "/")
                .client(httpClient)
                .addConverterFactory(GsonConverterFactory.create())
                .build();

        api = retrofit.create(SupabaseApi.class);
    }

    /** Gọi đồng bộ (chạy trên thread mạng của OkHttp) endpoint refresh_token của Supabase Auth. */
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

    /** OkHttpClient dùng chung (đã có header apikey/Authorization và tự làm mới token). */
    public OkHttpClient getHttpClient() {
        return httpClient;
    }

    public void setAccessToken(String token) {
        this.accessToken = token;
    }

    public void setRefreshToken(String token) {
        this.refreshToken = token;
    }

    public void setTokenListener(TokenListener listener) {
        this.tokenListener = listener;
    }

    public String getAccessToken() {
        return accessToken;
    }

    public void clearToken() {
        this.accessToken = null;
        this.refreshToken = null;
    }

    /** Convenience: quick access to api without chaining getInstance().getApi() */
    public static SupabaseApi api() {
        return getInstance().getApi();
    }
}

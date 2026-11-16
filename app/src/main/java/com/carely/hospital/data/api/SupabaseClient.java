package com.carely.hospital.data.api;

import okhttp3.Interceptor;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/**
 * Singleton Retrofit client configured for Supabase.
 *
 * ┌─────────────────────────────────────────────────────────────┐
 * │  TODO: Replace these two values with your Supabase project  │
 * │        Settings → API → Project URL / anon public key       │
 * └─────────────────────────────────────────────────────────────┘
 */
public final class SupabaseClient {

    // ▼▼▼ PASTE YOUR VALUES HERE ▼▼▼
    private static final String SUPABASE_URL      = "https://qicigspzidduqjnsxfgy.supabase.co/";
    private static final String SUPABASE_ANON_KEY  = "sb_publishable_dRrMihaRKtS8svEwbr7EOg_Y_IRiWvu";
    // ▲▲▲ PASTE YOUR VALUES HERE ▲▲▲

    private static volatile SupabaseClient instance;

    private final SupabaseApi api;
    private String accessToken;   // set after login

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

        OkHttpClient client = new OkHttpClient.Builder()
                .addInterceptor(authInterceptor)
                .addInterceptor(logging)
                .build();

        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(SUPABASE_URL.endsWith("/") ? SUPABASE_URL : SUPABASE_URL + "/")
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build();

        api = retrofit.create(SupabaseApi.class);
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

    public void setAccessToken(String token) {
        this.accessToken = token;
    }

    public String getAccessToken() {
        return accessToken;
    }

    public void clearToken() {
        this.accessToken = null;
    }

    /** Convenience: quick access to api without chaining getInstance().getApi() */
    public static SupabaseApi api() {
        return getInstance().getApi();
    }
}

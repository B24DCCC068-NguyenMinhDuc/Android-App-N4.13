package com.carely.hospital;

import com.carely.hospital.data.SessionManager;
import com.carely.hospital.data.api.SupabaseClient;
import com.carely.hospital.data.model.DoctorSchedule;
import com.carely.hospital.data.model.Profile;

import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.Headers;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.Query;

public class DoctorApiHelper {

    // Dùng chung cấu hình với SupabaseClient để không bị lệch URL/key
    public static final String SUPABASE_URL = SupabaseClient.SUPABASE_URL;
    public static final String SUPABASE_ANON_KEY = SupabaseClient.SUPABASE_ANON_KEY;

    public interface Service {
        @GET("rest/v1/profiles")
        Call<List<Profile>> getProfile(
                @Header("apikey") String apiKey,
                @Header("Authorization") String bearerToken,
                @Query("id") String idFilter,
                @Query("select") String select
        );

        @Headers({
                "Content-Type: application/json",
                "Prefer: return=representation"
        })
        @PATCH("rest/v1/profiles")
        Call<List<Profile>> updateProfile(
                @Header("apikey") String apiKey,
                @Header("Authorization") String bearerToken,
                @Query("id") String idFilter,
                @Body Map<String, Object> body
        );

        @GET("rest/v1/doctor_schedules")
        Call<List<DoctorSchedule>> getSchedules(
                @Header("apikey") String apiKey,
                @Header("Authorization") String bearerToken,
                @Query("doctor_id") String doctorIdFilter,
                @Query("select") String select,
                @Query("order") String order
        );

        @Headers({
                "Content-Type: application/json",
                "Prefer: return=representation"
        })
        @POST("rest/v1/doctor_schedules")
        Call<List<DoctorSchedule>> createSchedule(
                @Header("apikey") String apiKey,
                @Header("Authorization") String bearerToken,
                @Body Map<String, Object> body
        );
    }

    private final Service service;
    private final SessionManager sessionManager;

    public DoctorApiHelper(SessionManager sessionManager) {
        this.sessionManager = sessionManager;
        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(SUPABASE_URL)
                // Dùng chung OkHttpClient: tự gắn token hiện tại và tự làm mới khi hết hạn
                .client(SupabaseClient.getInstance().getHttpClient())
                .addConverterFactory(GsonConverterFactory.create())
                .build();
        this.service = retrofit.create(Service.class);
    }

    public Service service() {
        return service;
    }

    public String authHeader() {
        // Lưu ý: interceptor của SupabaseClient sẽ ghi đè header này bằng token mới nhất
        String token = SupabaseClient.getInstance().getAccessToken();
        if (token == null || token.isEmpty()) token = sessionManager.getToken();
        if (token == null || token.isEmpty()) {
            token = SUPABASE_ANON_KEY;
        }
        return "Bearer " + token;
    }
}
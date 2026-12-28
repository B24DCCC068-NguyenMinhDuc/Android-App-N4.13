
package com.carely.hospital;

import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AdminLoginService {

    private static final String BASE_URL =
            "https://qicigspzidduqjnsxfgy.supabase.co";

    private final String publishableKey;

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    private final Handler handler =
            new Handler(Looper.getMainLooper());

    public interface Callback {
        void onSuccess(AdminSession session);
        void onError(String message);
    }

    public static class AdminSession {

        public final String userId;
        public final String fullName;
        public final String accessToken;
        public final String refreshToken;

        public AdminSession(
                String userId,
                String fullName,
                String accessToken,
                String refreshToken
        ) {
            this.userId = userId;
            this.fullName = fullName;
            this.accessToken = accessToken;
            this.refreshToken = refreshToken;
        }
    }

    public AdminLoginService(String publishableKey) {

        this.publishableKey = publishableKey;
    }

    // UC18 - DANG NHAP ADMIN
    public void loginAdmin(
            String email,
            String password,
            Callback callback
    ) {

        if (email == null ||
                email.trim().isEmpty() ||
                password == null ||
                password.isEmpty()) {

            handler.post(() ->
                    callback.onError(
                            "Vui lòng nhập email và mật khẩu"
                    )
            );
            return;
        }

        if (publishableKey == null ||
                publishableKey.trim().isEmpty()) {

            handler.post(() ->
                    callback.onError(
                            "Chưa cấu hình Supabase API key"
                    )
            );
            return;
        }

        executor.execute(() -> {

            try {

                // 1. XAC THUC EMAIL VA MAT KHAU
                JSONObject loginBody = new JSONObject();

                loginBody.put(
                        "email",
                        email.trim()
                );

                loginBody.put(
                        "password",
                        password
                );

                String response = request(
                        "/auth/v1/token?grant_type=password",
                        "POST",
                        loginBody,
                        null
                );

                JSONObject auth = new JSONObject(response);

                String accessToken =
                        auth.getString("access_token");

                String refreshToken =
                        auth.optString("refresh_token");

                JSONObject user =
                        auth.getJSONObject("user");

                String userId =
                        user.getString("id");

                // 2. LAY THONG TIN QUYEN
                String encodedId = URLEncoder.encode(
                        userId,
                        "UTF-8"
                );

                String profileResponse = request(
                        "/rest/v1/profiles"
                                + "?id=eq." + encodedId
                                + "&select=id,full_name,role,is_active",
                        "GET",
                        null,
                        accessToken
                );

                JSONArray profiles =
                        new JSONArray(profileResponse);

                if (profiles.length() == 0) {

                    throw new Exception(
                            "Không đọc được hồ sơ tài khoản. "
                                    + "Hãy kiểm tra profiles và RLS."
                    );
                }

                JSONObject profile =
                        profiles.getJSONObject(0);

                String role =
                        profile.optString("role", "");

                boolean active =
                        profile.optBoolean(
                                "is_active", false
                        );

                // 3. KIEM TRA QUYEN ADMIN
                if (!"admin".equalsIgnoreCase(role)) {

                    throw new Exception(
                            "Tài khoản không có quyền Admin"
                    );
                }

                if (!active) {

                    throw new Exception(
                            "Tài khoản đã bị khóa"
                    );
                }

                // 4. DANG NHAP THANH CONG
                AdminSession session =
                        new AdminSession(
                                userId,
                                profile.optString(
                                        "full_name", "Admin"
                                ),
                                accessToken,
                                refreshToken
                        );

                handler.post(() ->
                        callback.onSuccess(session)
                );

            } catch (Exception e) {

                String message = e.getMessage();

                handler.post(() ->
                        callback.onError(
                                message == null
                                        ? "Đăng nhập thất bại"
                                        : message
                        )
                );
            }
        });
    }

    // GUI YEU CAU DEN SUPABASE
    private String request(
            String path,
            String method,
            JSONObject body,
            String accessToken
    ) throws Exception {

        HttpURLConnection connection = null;

        try {

            URL url = new URL(BASE_URL + path);

            connection = (HttpURLConnection)
                    url.openConnection();

            connection.setRequestMethod(method);

            connection.setConnectTimeout(15000);
            connection.setReadTimeout(15000);

            connection.setRequestProperty(
                    "apikey",
                    publishableKey
            );

            connection.setRequestProperty(
                    "Accept",
                    "application/json"
            );

            if (accessToken != null) {

                connection.setRequestProperty(
                        "Authorization",
                        "Bearer " + accessToken
                );
            }

            if (body != null) {

                connection.setDoOutput(true);

                connection.setRequestProperty(
                        "Content-Type",
                        "application/json"
                );

                byte[] bytes = body.toString()
                        .getBytes(StandardCharsets.UTF_8);

                try (OutputStream output =
                             connection.getOutputStream()) {

                    output.write(bytes);
                }
            }

            int status =
                    connection.getResponseCode();

            InputStream stream =
                    status >= 200 && status < 300
                            ? connection.getInputStream()
                            : connection.getErrorStream();

            String result = readStream(stream);

            if (status < 200 || status >= 300) {

                if (status == 400 || status == 401) {
                    throw new Exception(
                            "Email hoặc mật khẩu không hợp lệ"
                    );
                }

                throw new Exception(
                        "Lỗi Supabase HTTP " + status
                );
            }

            return result;

        } finally {

            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private String readStream(InputStream stream)
            throws Exception {

        if (stream == null) {
            return "";
        }

        StringBuilder builder = new StringBuilder();

        try (BufferedReader reader =
                     new BufferedReader(
                             new InputStreamReader(
                                     stream,
                                     StandardCharsets.UTF_8
                             )
                     )) {

            String line;

            while ((line = reader.readLine()) != null) {
                builder.append(line);
            }
        }

        return builder.toString();
    }

    public void shutdown() {
        executor.shutdown();
    }
}

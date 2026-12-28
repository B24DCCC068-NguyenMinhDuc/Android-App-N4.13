package com.carely.hospital;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.util.Patterns;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;

import com.carely.hospital.data.api.SupabaseClient;
import com.carely.hospital.data.model.LoginResponse;
import com.carely.hospital.data.model.Profile;
import com.carely.hospital.data.repository.AuthRepository;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class LoginActivity extends BaseActivity {

    private static final String TAG = "CarelyLogin";
    private static final long TOKEN_REFRESH_BUFFER_SECONDS = 60L;

    private EditText etUsername;
    private EditText etPassword;
    private View btnLogin;

    private AuthRepository authRepository;
    private final ExecutorService authExecutor = Executors.newSingleThreadExecutor();

    private boolean isLoggingIn = false;

    // ==========================================
    // 1. KHOI TAO MAN HINH DANG NHAP
    // ==========================================

    private boolean isLoggingIn = false;

    // ==========================================
    // 1. KHOI TAO MAN HINH DANG NHAP
    // ==========================================

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_login);

        authRepository = new AuthRepository();

        // ==========================================
        // 2. ANH XA CAC VIEW
        // ==========================================

        etUsername = findViewById(
                R.id.etUsername
        );

        etPassword = findViewById(
                R.id.etPassword
        );

        btnLogin = findViewById(
                R.id.btnLogin
        );

        View btnRegister = findViewById(
                R.id.btnRegister
        );

        View btnForgotPassword = findViewById(
                R.id.btnForgotPassword
        );

        View btnGoogle = findViewById(
                R.id.btnGoogle
        );

        View btnVNeID = findViewById(
                R.id.btnVNeID
        );

        // ==========================================
        // 3. SU KIEN DANG NHAP
        // ==========================================

        if (btnLogin != null) {

            btnLogin.setOnClickListener(
                    v -> performLogin()
            );
        }

        // ==========================================
        // 4. SU KIEN DANG KY
        // ==========================================

        if (btnRegister != null) {

            btnRegister.setOnClickListener(v -> {

                if (isLoggingIn) {
                    return;
                }

                Intent intent = new Intent(
                        LoginActivity.this,
                        RegisterActivity.class
                );

                startActivity(intent);
            });
        }

        // ==========================================
        // 5. CAC CHUC NANG KHAC
        // ==========================================

        if (btnForgotPassword != null) {

            btnForgotPassword.setOnClickListener(v ->
                    showToast(
                            "Chức năng quên mật khẩu đang phát triển"
                    )
            );
        }

        if (btnGoogle != null) {

            btnGoogle.setOnClickListener(v ->
                    showToast(
                            "Đăng nhập Google đang phát triển"
                    )
            );
        }

        if (btnVNeID != null) {

            btnVNeID.setOnClickListener(v ->
                    showToast(
                            "Đăng nhập VNeID đang phát triển"
                    )
            );
        }

        // ==========================================
        // 6. TU DONG DANG NHAP LAI NEU CON PHIEN
        // ==========================================

        tryRestoreSession();
    }

    @Override
    protected void onDestroy() {
        authExecutor.shutdownNow();
        super.onDestroy();
    }

    // ==========================================
    // 7. KHOI PHUC PHIEN DANG NHAP
    // ==========================================

    private void tryRestoreSession() {

        boolean restored = sessionManager.restoreSession();

        if (!restored || !sessionManager.hasSavedSession()) {
            return;
        }

        String userId = sessionManager.getUserId();

        if (TextUtils.isEmpty(userId)) {
            sessionManager.clearSession();
            return;
        }

        setLoading(true);

        if (sessionManager.isTokenExpired(TOKEN_REFRESH_BUFFER_SECONDS)) {

            if (TextUtils.isEmpty(sessionManager.getRefreshToken())) {
                sessionManager.clearSession();
                setLoading(false);
                showToast("Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.");
                return;
            }

            authExecutor.execute(() -> {

                SupabaseClient.RefreshResult result =
                        SupabaseClient.getInstance().refreshAccessTokenSync();

                runOnUiThread(() -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    if (result == SupabaseClient.RefreshResult.SUCCESS) {

                        fetchProfileForAutoLogin(userId);

                    } else if (result == SupabaseClient.RefreshResult.INVALID_SESSION) {

                        sessionManager.clearSession();
                        setLoading(false);
                        showToast("Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.");

                    } else {

                        // Giu nguyen phien khi mat mang tam thoi
                        setLoading(false);
                        showToast("Không thể kết nối để khôi phục phiên đăng nhập. Vui lòng kiểm tra Internet.");
                    }
                });
            });

            return;
        }

        fetchProfileForAutoLogin(userId);
    }

    private void fetchProfileForAutoLogin(String userId) {

        authRepository.getMyProfile(userId)
                .enqueue(new Callback<List<Profile>>() {

                    @Override
                    public void onResponse(
                            Call<List<Profile>> call,
                            Response<List<Profile>> response
                    ) {

                        if (isFinishing() || isDestroyed()) {
                            return;
                        }

                        if (response.code() == 401 || response.code() == 403) {
                            sessionManager.clearSession();
                            setLoading(false);
                            showToast("Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.");
                            return;
                        }

                        if (!response.isSuccessful()) {
                            Log.e(
                                    TAG,
                                    "Auto-login Profile HTTP " + response.code()
                            );
                            setLoading(false);
                            showToast("Không thể xác minh phiên đăng nhập. Mã lỗi: " + response.code());
                            return;
                        }

                        List<Profile> profiles = response.body();

                        if (profiles == null || profiles.isEmpty()) {
                            sessionManager.clearSession();
                            setLoading(false);
                            showToast("Tài khoản chưa có hồ sơ trong Supabase");
                            return;
                        }

                        Profile profile = profiles.get(0);
                        String role = normalizeRole(profile.getRole());

                        if (!isValidRole(role)) {
                            sessionManager.clearSession();
                            setLoading(false);
                            showToast("Tài khoản không có vai trò hợp lệ");
                            return;
                        }

                        sessionManager.saveProfile(profile);
                        setLoading(false);
                        navigateToRoleScreen(role);
                    }

                    @Override
                    public void onFailure(
                            Call<List<Profile>> call,
                            Throwable error
                    ) {

                        if (isFinishing() || isDestroyed()) {
                            return;
                        }

                        Log.e(
                                TAG,
                                "Lỗi kết nối khi tự động đăng nhập",
                                error
                        );

                        // Giu nguyen phien khi mat mang tam thoi
                        setLoading(false);
                        showToast("Không thể kết nối Supabase. Vui lòng kiểm tra Internet.");
                    }
                });
    }

    // ==========================================
    // 8. UC18 - DANG NHAP TAI KHOAN
    // ==========================================

    private void performLogin() {

        // Chan nhan nut dang nhap nhieu lan
        if (isLoggingIn) {
            return;
        }

        String email = etUsername.getText()
                .toString()
                .trim();

        // Khong trim mat khau
        String password = etPassword.getText()
                .toString();

        // ==========================================
        // KIEM TRA EMAIL
        // ==========================================

        if (TextUtils.isEmpty(email)) {

            etUsername.setError(
                    "Vui lòng nhập email"
            );

            etUsername.requestFocus();

            return;
        }

        if (!Patterns.EMAIL_ADDRESS
                .matcher(email)
                .matches()) {

            etUsername.setError(
                    "Email không đúng định dạng"
            );

            etUsername.requestFocus();

            return;
        }

        // ==========================================
        // KIEM TRA MAT KHAU
        // ==========================================

        if (TextUtils.isEmpty(password)) {

            etPassword.setError(
                    "Vui lòng nhập mật khẩu"
            );

            etPassword.requestFocus();

            return;
        }

        // ==========================================
        // GUI YEU CAU DANG NHAP
        // ==========================================

        setLoading(true);

        authRepository.login(email, password)
                .enqueue(new Callback<LoginResponse>() {

                    @Override
                    public void onResponse(
                            Call<LoginResponse> call,
                            Response<LoginResponse> response
                    ) {

                        if (isFinishing() || isDestroyed()) {
                            return;
                        }

                        if (!response.isSuccessful()
                                || response.body() == null) {

                            Log.e(
                                    TAG,
                                    "Supabase Auth HTTP "
                                            + response.code()
                            );

                            String message;

                            if (response.code() == 400
                                    || response.code() == 401) {

                                message =
                                        "Email hoặc mật khẩu không đúng";

                            } else {

                                message =
                                        "Đăng nhập thất bại. Mã lỗi: "
                                                + response.code();
                            }

                            failLogin(message);
                            return;
                        }

                        LoginResponse authResp =
                                response.body();

                        String token =
                                authResp.getAccessToken();

                        String userId =
                                authResp.getUser() != null
                                        ? authResp.getUser().getId()
                                        : null;

                        // Kiem tra Supabase tra ve token va userId
                        if (TextUtils.isEmpty(token)
                                || TextUtils.isEmpty(userId)) {

                            failLogin(
                                    "Supabase không trả về phiên đăng nhập hợp lệ"
                            );

                            return;
                        }

                        // Gan token de tai profile
                        SupabaseClient.getInstance()
                                .setAccessToken(token);

                        fetchProfileAndNavigate(
                                userId,
                                authResp
                        );
                    }

                    @Override
                    public void onFailure(
                            Call<LoginResponse> call,
                            Throwable error
                    ) {

                        if (isFinishing() || isDestroyed()) {
                            return;
                        }

                        Log.e(
                                TAG,
                                "Lỗi kết nối Supabase",
                                error
                        );

                        failLogin(
                                "Không thể kết nối Supabase. "
                                        + "Vui lòng kiểm tra Internet."
                        );
                    }
                });
    }

    // ==========================================
    // 9. LAY PROFILE VA XAC NHAN VAI TRO
    // ==========================================

    private void fetchProfileAndNavigate(
            String userId,
            LoginResponse authResp
    ) {

        authRepository.getMyProfile(userId)
                .enqueue(new Callback<List<Profile>>() {

                    @Override
                    public void onResponse(
                            Call<List<Profile>> call,
                            Response<List<Profile>> response
                    ) {

                        if (isFinishing() || isDestroyed()) {
                            return;
                        }

                        if (!response.isSuccessful()) {

                            Log.e(
                                    TAG,
                                    "Profile HTTP "
                                            + response.code()
                            );

                            failLogin(
                                    "Không thể kiểm tra quyền tài khoản. "
                                            + "Mã lỗi: "
                                            + response.code()
                            );

                            return;
                        }

                        List<Profile> profiles =
                                response.body();

                        if (profiles == null
                                || profiles.isEmpty()) {

                            failLogin(
                                    "Tài khoản chưa có hồ sơ trong Supabase"
                            );

                            return;
                        }

                        Profile profile = profiles.get(0);

                        String role = normalizeRole(
                                profile.getRole()
                        );

                        // Chi cho phep 3 vai tro
                        if (!isValidRole(role)) {

                            failLogin(
                                    "Tài khoản không có vai trò hợp lệ"
                            );

                            return;
                        }

                        // ==========================================
                        // LUU PHIEN DANG NHAP MOI
                        // ==========================================

                        try {

                            sessionManager.saveSession(
                                    authResp
                            );

                            sessionManager.saveProfile(
                                    profile
                            );

                        } catch (Exception e) {

                            Log.e(
                                    TAG,
                                    "Lỗi lưu phiên đăng nhập",
                                    e
                            );

                            failLogin(
                                    "Không thể lưu phiên đăng nhập"
                            );

                            return;
                        }

                        // ==========================================
                        // CHUYEN DEN GIAO DIEN THEO ROLE
                        // ==========================================

                        setLoading(false);

                        showToast(
                                "Đăng nhập thành công!"
                        );

                        navigateToRoleScreen(role);
                    }

                    @Override
                    public void onFailure(
                            Call<List<Profile>> call,
                            Throwable error
                    ) {

                        if (isFinishing() || isDestroyed()) {
                            return;
                        }

                        Log.e(
                                TAG,
                                "Không tải được Profile",
                                error
                        );

                        failLogin(
                                "Không thể tải thông tin tài khoản. "
                                        + "Vui lòng thử lại."
                        );
                    }
                });
    }

    // ==========================================
    // 10. CHUAN HOA VAI TRO
    // ==========================================

    private String normalizeRole(String role) {

        if (role == null) {
            return "";
        }

        return role.trim()
                .toLowerCase(Locale.ROOT);
    }

    private boolean isValidRole(String role) {

        return "admin".equals(role)
                || "doctor".equals(role)
                || "patient".equals(role);
    }

    // ==========================================
    // 11. TRANG THAI NUT DANG NHAP
    // ==========================================

    private void setLoading(boolean loading) {

        isLoggingIn = loading;

        if (btnLogin != null) {

            btnLogin.setEnabled(!loading);

            btnLogin.setAlpha(
                    loading ? 0.6f : 1.0f
            );
        }
    }

    // ==========================================
    // 12. XU LY DANG NHAP THAT BAI
    // ==========================================

    private void failLogin(String message) {

        setLoading(false);

        // Khong giu access token khi dang nhap that bai
        SupabaseClient.getInstance()
                .clearToken();

        Toast.makeText(
                LoginActivity.this,
                message,
                Toast.LENGTH_LONG
        ).show();
    }
}

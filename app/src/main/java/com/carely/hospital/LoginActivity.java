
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

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class LoginActivity extends BaseActivity {

    private static final String TAG = "CarelyLogin";

    private EditText etUsername;
    private EditText etPassword;
    private View btnLogin;

    private AuthRepository authRepository;

    private boolean isLoggingIn = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // 1. KIEM TRA PHIEN DANG NHAP DA LUU
        if (sessionManager.restoreSession()
                && sessionManager.isLoggedIn()) {

            String savedRole = normalizeRole(
                    sessionManager.getRole()
            );

            if (isValidRole(savedRole)) {
                navigateToRoleScreen(savedRole);
                return;
            }
        }

        // 2. HIEN THI MAN HINH DANG NHAP
        setContentView(R.layout.activity_login);

        authRepository = new AuthRepository();

        etUsername = findViewById(R.id.etUsername);
        etPassword = findViewById(R.id.etPassword);

        btnLogin = findViewById(R.id.btnLogin);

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

        // NUT DANG NHAP
        if (btnLogin != null) {
            btnLogin.setOnClickListener(
                    v -> performLogin()
            );
        }

        // NUT DANG KY
        if (btnRegister != null) {
            btnRegister.setOnClickListener(v ->
                    startActivity(
                            new Intent(
                                    LoginActivity.this,
                                    RegisterActivity.class
                            )
                    )
            );
        }

        // QUEN MAT KHAU
        if (btnForgotPassword != null) {
            btnForgotPassword.setOnClickListener(v ->
                    showToast(
                            "Chức năng quên mật khẩu đang phát triển"
                    )
            );
        }

        // DANG NHAP GOOGLE
        if (btnGoogle != null) {
            btnGoogle.setOnClickListener(v ->
                    showToast(
                            "Đăng nhập Google đang phát triển"
                    )
            );
        }

        // DANG NHAP VNEID
        if (btnVNeID != null) {
            btnVNeID.setOnClickListener(v ->
                    showToast(
                            "Đăng nhập VNeID đang phát triển"
                    )
            );
        }
    }

    // ==========================================
    // UC18 - DANG NHAP TAI KHOAN
    // ==========================================

    private void performLogin() {

        if (isLoggingIn) {
            return;
        }

        String email = etUsername.getText()
                .toString()
                .trim();

        // KHONG trim MAT KHAU
        String password = etPassword.getText()
                .toString();

        // KIEM TRA EMAIL
        if (TextUtils.isEmpty(email)) {
            etUsername.setError(
                    "Vui lòng nhập email"
            );
            etUsername.requestFocus();
            return;
        }

        if (!Patterns.EMAIL_ADDRESS
                .matcher(email).matches()) {

            etUsername.setError(
                    "Email không đúng định dạng"
            );

            etUsername.requestFocus();
            return;
        }

        // KIEM TRA MAT KHAU
        if (TextUtils.isEmpty(password)) {

            etPassword.setError(
                    "Vui lòng nhập mật khẩu"
            );

            etPassword.requestFocus();
            return;
        }

        setLoading(true);

        // GUI THONG TIN DANG NHAP DEN SUPABASE
        authRepository.login(email, password)
                .enqueue(new Callback<LoginResponse>() {

                    @Override
                    public void onResponse(
                            Call<LoginResponse> call,
                            Response<LoginResponse> response
                    ) {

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

                        if (TextUtils.isEmpty(token)
                                || TextUtils.isEmpty(userId)) {

                            failLogin(
                                    "Supabase không trả về phiên đăng nhập hợp lệ"
                            );
                            return;
                        }

                        // CHI GAN TOKEN TAM DE DOC PROFILE
                        // CHUA LUU PHIEN DANG NHAP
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
                            Throwable t
                    ) {

                        Log.e(
                                TAG,
                                "Loi ket noi Supabase",
                                t
                        );

                        failLogin(
                                "Không thể kết nối Supabase. "
                                        + "Vui lòng kiểm tra Internet."
                        );
                    }
                });
    }

    // ==========================================
    // LAY PROFILE VA KIEM TRA QUYEN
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

                        if (!response.isSuccessful()) {

                            Log.e(
                                    TAG,
                                    "Profile HTTP " + response.code()
                            );

                            failLogin(
                                    "Không thể kiểm tra quyền tài khoản. "
                                            + "Mã lỗi: " + response.code()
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

                        // QUYEN THUC TE TU PUBLIC.PROFILES
                        String role = normalizeRole(
                                profile.getRole()
                        );

                        if (!isValidRole(role)) {

                            failLogin(
                                    "Tài khoản không có vai trò hợp lệ"
                            );
                            return;
                        }

                        // CHI LUU PHIEN SAU KHI PROFILE HOP LE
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
                                    "Loi luu phien dang nhap",
                                    e
                            );

                            failLogin(
                                    "Không thể lưu phiên đăng nhập"
                            );
                            return;
                        }

                        setLoading(false);

                        showToast(
                                "Đăng nhập thành công!"
                        );

                        // CHUYEN THEO QUYEN DA XAC NHAN
                        navigateToRoleScreen(role);
                    }

                    @Override
                    public void onFailure(
                            Call<List<Profile>> call,
                            Throwable t
                    ) {

                        Log.e(
                                TAG,
                                "Loi lay Profile",
                                t
                        );

                        failLogin(
                                "Không thể tải thông tin tài khoản. "
                                        + "Vui lòng thử lại."
                        );
                    }
                });
    }

    // ==========================================
    // KIEM TRA VAI TRO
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
    // TRANG THAI NUT DANG NHAP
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
    // XU LY DANG NHAP THAT BAI
    // ==========================================

    private void failLogin(String message) {

        setLoading(false);

        // KHONG GIU TOKEN TAM KHI PROFILE KHONG HOP LE
        SupabaseClient.getInstance()
                .setAccessToken(null);

        Toast.makeText(
                LoginActivity.this,
                message,
                Toast.LENGTH_LONG
        ).show();
    }
}

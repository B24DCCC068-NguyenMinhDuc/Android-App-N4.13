package com.carely.hospital;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;

import com.carely.hospital.data.api.SupabaseClient;
import com.carely.hospital.data.model.LoginResponse;
import com.carely.hospital.data.model.Profile;
import com.carely.hospital.data.repository.AuthRepository;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class LoginActivity extends BaseActivity {

    private EditText etUsername;
    private EditText etPassword;
    private View btnLogin;

    private AuthRepository authRepository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Restore saved session if user is already logged in
        if (sessionManager.restoreSession() && sessionManager.isLoggedIn()) {
            navigateToRoleScreen(sessionManager.getRole());
            return;
        }

        setContentView(R.layout.activity_login);

        authRepository = new AuthRepository();

        etUsername = findViewById(R.id.etUsername);
        etPassword = findViewById(R.id.etPassword);

        btnLogin = findViewById(R.id.btnLogin);
        View btnRegister = findViewById(R.id.btnRegister);
        View btnForgotPassword = findViewById(R.id.btnForgotPassword);
        View btnGoogle = findViewById(R.id.btnGoogle);
        View btnVNeID = findViewById(R.id.btnVNeID);

        if (btnLogin != null) {
            btnLogin.setOnClickListener(v -> performLogin());
        }

        if (btnRegister != null) {
            btnRegister.setOnClickListener(v ->
                    startActivity(new Intent(LoginActivity.this, RegisterActivity.class))
            );
        }

        if (btnForgotPassword != null) {
            btnForgotPassword.setOnClickListener(v ->
                    showToast("Chức năng quên mật khẩu sẽ được phát triển sau")
            );
        }

        if (btnGoogle != null) {
            btnGoogle.setOnClickListener(v ->
                    showToast("Đăng nhập bằng Google sẽ được phát triển sau")
            );
        }

        if (btnVNeID != null) {
            btnVNeID.setOnClickListener(v ->
                    showToast("Đăng nhập bằng VNeID sẽ được phát triển sau")
            );
        }
    }

    private void performLogin() {
        String email = etUsername.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        if (TextUtils.isEmpty(email)) {
            etUsername.setError("Vui lòng nhập email");
            etUsername.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(password)) {
            etPassword.setError("Vui lòng nhập mật khẩu");
            etPassword.requestFocus();
            return;
        }

        btnLogin.setEnabled(false);
        showToast("Đang đăng nhập...");

        authRepository.login(email, password).enqueue(new Callback<LoginResponse>() {
            @Override
            public void onResponse(Call<LoginResponse> call, Response<LoginResponse> response) {
                btnLogin.setEnabled(true);
                if (response.isSuccessful() && response.body() != null) {
                    LoginResponse authResp = response.body();
                    if (authResp.getAccessToken() != null) {
                        SupabaseClient.getInstance().setAccessToken(authResp.getAccessToken());
                    }
                    sessionManager.saveSession(authResp);

                    String userId = authResp.getUser() != null ? authResp.getUser().getId() : null;
                    if (userId != null) {
                        fetchProfileAndNavigate(userId);
                    } else {
                        navigateToRoleScreen(sessionManager.getRole());
                    }
                } else {
                    String errorDetail = response.message();
                    try {
                        if (response.errorBody() != null) {
                            errorDetail = response.errorBody().string();
                        }
                    } catch (Exception ignored) {}

                    Log.e("CarelyLogin", "Login error: " + errorDetail);
                    Toast.makeText(LoginActivity.this,
                            "Đăng nhập thất bại (Mã " + response.code() + "): " + errorDetail,
                            Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(Call<LoginResponse> call, Throwable t) {
                btnLogin.setEnabled(true);
                Toast.makeText(LoginActivity.this,
                        "Không thể kết nối Supabase: " + t.getMessage(),
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    private void fetchProfileAndNavigate(String userId) {
        authRepository.getMyProfile(userId).enqueue(new Callback<List<Profile>>() {
            @Override
            public void onResponse(Call<List<Profile>> call, Response<List<Profile>> response) {
                String role = sessionManager.getRole();
                if (response.isSuccessful() && response.body() != null && !response.body().isEmpty()) {
                    Profile profile = response.body().get(0);
                    sessionManager.saveProfile(profile);
                    if (profile.getRole() != null && !profile.getRole().trim().isEmpty()) {
                        role = profile.getRole();
                    }
                }
                showToast("Đăng nhập thành công!");
                navigateToRoleScreen(role);
            }

            @Override
            public void onFailure(Call<List<Profile>> call, Throwable t) {
                showToast("Đăng nhập thành công!");
                navigateToRoleScreen(sessionManager.getRole());
            }
        });
    }
}

package com.carely.hospital;

import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.util.Patterns;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;

import com.carely.hospital.data.api.SupabaseClient;
import com.carely.hospital.data.model.LoginResponse;
import com.carely.hospital.data.repository.AuthRepository;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Self-registration screen for Patient accounts only.
 * Doctor and counter-created Patient accounts are provisioned by Admin.
 */
public class RegisterActivity extends BaseActivity {

    private static final String ROLE_PATIENT = "patient";

    private EditText etFullName;
    private EditText etEmail;
    private EditText etPassword;
    private EditText etConfirmPassword;
    private View btnSignUp;

    private AuthRepository authRepository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        authRepository = new AuthRepository();

        etFullName = findViewById(R.id.etFullName);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        etConfirmPassword = findViewById(R.id.etConfirmPassword);
        btnSignUp = findViewById(R.id.btnSignUp);
        View btnBackToLogin = findViewById(R.id.btnBackToLogin);

        if (btnSignUp != null) {
            btnSignUp.setOnClickListener(v -> performSignUp());
        }

        if (btnBackToLogin != null) {
            btnBackToLogin.setOnClickListener(v -> finish());
        }
    }

    private void performSignUp() {
        String fullName = etFullName.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString().trim();
        String confirmPassword = etConfirmPassword.getText().toString().trim();

        if (TextUtils.isEmpty(fullName)) {
            etFullName.setError("Vui lòng nhập họ và tên");
            etFullName.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(email) || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError("Vui lòng nhập email hợp lệ");
            etEmail.requestFocus();
            return;
        }

        if (password.length() < 6) {
            etPassword.setError("Mật khẩu phải có ít nhất 6 ký tự");
            etPassword.requestFocus();
            return;
        }

        if (!password.equals(confirmPassword)) {
            etConfirmPassword.setError("Mật khẩu xác nhận không khớp");
            etConfirmPassword.requestFocus();
            return;
        }

        btnSignUp.setEnabled(false);
        showToast("Đang tạo tài khoản...");

        authRepository.signUp(email, password, fullName, ROLE_PATIENT).enqueue(new Callback<LoginResponse>() {
            @Override
            public void onResponse(Call<LoginResponse> call, Response<LoginResponse> response) {
                btnSignUp.setEnabled(true);
                if (response.isSuccessful() && response.body() != null) {
                    LoginResponse authResp = response.body();
                    if (authResp.getAccessToken() != null && authResp.getUser() != null) {
                        SupabaseClient.getInstance().setAccessToken(authResp.getAccessToken());
                        sessionManager.saveSession(authResp);
                        sessionManager.saveRole(ROLE_PATIENT);
                        showToast("Đăng ký thành công!");
                        navigateToRoleScreen(ROLE_PATIENT);
                    } else {
                        Toast.makeText(RegisterActivity.this,
                                "Đăng ký thành công! Vui lòng kiểm tra email hoặc đăng nhập.",
                                Toast.LENGTH_LONG).show();
                        finish();
                    }
                } else {
                    String errorDetail = response.message();
                    try {
                        if (response.errorBody() != null) {
                            errorDetail = response.errorBody().string();
                        }
                    } catch (Exception ignored) {}

                    Log.e("CarelyRegister", "SignUp error: " + errorDetail);
                    Toast.makeText(RegisterActivity.this,
                            "Đăng ký thất bại (Mã " + response.code() + "): " + errorDetail,
                            Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(Call<LoginResponse> call, Throwable t) {
                btnSignUp.setEnabled(true);
                Toast.makeText(RegisterActivity.this,
                        "Không thể kết nối Supabase: " + t.getMessage(),
                        Toast.LENGTH_LONG).show();
            }
        });
    }
}

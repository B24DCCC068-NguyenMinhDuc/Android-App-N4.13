package com.carely.hospital;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import com.carely.hospital.data.SessionManager;
import com.carely.hospital.data.api.SupabaseClient;
import com.carely.hospital.data.model.LoginResponse;
import com.carely.hospital.data.model.Profile;
import com.carely.hospital.data.repository.AuthRepository;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class LoginActivity extends Activity {

    private EditText etUsername;
    private EditText etPassword;
    private TextView rolePatient;
    private TextView roleDoctor;
    private TextView roleAdmin;
    private View btnLogin;

    private String selectedRole = "patient";
    private AuthRepository authRepository;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        authRepository = new AuthRepository();
        sessionManager = new SessionManager(this);

        etUsername = findViewById(R.id.etUsername);
        etPassword = findViewById(R.id.etPassword);

        rolePatient = findViewById(R.id.rolePatient);
        roleDoctor = findViewById(R.id.roleDoctor);
        roleAdmin = findViewById(R.id.roleAdmin);

        if (rolePatient != null) rolePatient.setOnClickListener(v -> selectRole("patient"));
        if (roleDoctor != null) roleDoctor.setOnClickListener(v -> selectRole("doctor"));
        if (roleAdmin != null) roleAdmin.setOnClickListener(v -> selectRole("admin"));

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
                Toast.makeText(this, "Chức năng đăng ký sẽ được phát triển sau", Toast.LENGTH_SHORT).show()
            );
        }

        if (btnForgotPassword != null) {
            btnForgotPassword.setOnClickListener(v -> 
                Toast.makeText(this, "Chức năng quên mật khẩu sẽ được phát triển sau", Toast.LENGTH_SHORT).show()
            );
        }

        if (btnGoogle != null) {
            btnGoogle.setOnClickListener(v -> 
                Toast.makeText(this, "Đăng nhập bằng Google sẽ được phát triển sau", Toast.LENGTH_SHORT).show()
            );
        }

        if (btnVNeID != null) {
            btnVNeID.setOnClickListener(v -> 
                Toast.makeText(this, "Đăng nhập bằng VNeID sẽ được phát triển sau", Toast.LENGTH_SHORT).show()
            );
        }

        // Autofill default sample account
        selectRole("patient");
    }

    private void selectRole(String role) {
        selectedRole = role;
        boolean isPatient = role.equals("patient");
        boolean isDoctor = role.equals("doctor");
        boolean isAdmin = role.equals("admin");

        setRoleStyle(rolePatient, isPatient);
        setRoleStyle(roleDoctor, isDoctor);
        setRoleStyle(roleAdmin, isAdmin);

        if (isPatient) {
            etUsername.setText("patient@carely.com");
            etPassword.setText("123456");
        } else if (isDoctor) {
            etUsername.setText("doctor@carely.com");
            etPassword.setText("123456");
        } else if (isAdmin) {
            etUsername.setText("admin@carely.com");
            etPassword.setText("123456");
        }
    }

    private void setRoleStyle(TextView view, boolean selected) {
        if (view == null) return;
        view.setBackgroundResource(selected ? R.drawable.bg_role_selected : R.drawable.bg_role_default);
        view.setTextColor(getColor(selected ? R.color.white : R.color.text_muted));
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

        // Check if Supabase keys are configured
        String token = SupabaseClient.getInstance().getAccessToken();
        if (token == null && SupabaseClient.getInstance().getApi() != null) {
            // Proceed with real auth call
            btnLogin.setEnabled(false);
            Toast.makeText(this, "Đang đăng nhập...", Toast.LENGTH_SHORT).show();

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
                            navigateToRoleScreen(selectedRole);
                        }
                    } else {
                        String errorDetail = response.message();
                        try {
                            if (response.errorBody() != null) {
                                errorDetail = response.errorBody().string();
                            }
                        } catch (Exception ignored) {}
                        
                        android.util.Log.e("CarelyLogin", "Login error: " + errorDetail);
                        Toast.makeText(LoginActivity.this, 
                                "Đăng nhập thất bại (Mã " + response.code() + "): " + errorDetail, 
                                Toast.LENGTH_LONG).show();
                    }
                }

                @Override
                public void onFailure(Call<LoginResponse> call, Throwable t) {
                    btnLogin.setEnabled(true);
                    // Network or config error — notify user
                    Toast.makeText(LoginActivity.this, 
                            "Không thể kết nối Supabase: " + t.getMessage(), 
                            Toast.LENGTH_LONG).show();
                }
            });
        } else {
            navigateToRoleScreen(selectedRole);
        }
    }

    private void fetchProfileAndNavigate(String userId) {
        authRepository.getMyProfile(userId).enqueue(new Callback<List<Profile>>() {
            @Override
            public void onResponse(Call<List<Profile>> call, Response<List<Profile>> response) {
                String role = selectedRole;
                if (response.isSuccessful() && response.body() != null && !response.body().isEmpty()) {
                    Profile profile = response.body().get(0);
                    sessionManager.saveProfile(profile);
                    if (profile.getRole() != null) {
                        role = profile.getRole();
                    }
                }
                Toast.makeText(LoginActivity.this, "Đăng nhập thành công!", Toast.LENGTH_SHORT).show();
                navigateToRoleScreen(role);
            }

            @Override
            public void onFailure(Call<List<Profile>> call, Throwable t) {
                navigateToRoleScreen(selectedRole);
            }
        });
    }

    private void navigateToRoleScreen(String role) {
        Intent intent;
        switch (role.toLowerCase()) {
            case "admin":
                intent = new Intent(LoginActivity.this, AdminActivity.class);
                break;
            case "doctor":
                intent = new Intent(LoginActivity.this, DoctorActivity.class);
                break;
            case "patient":
            default:
                intent = new Intent(LoginActivity.this, PatientActivity.class);
                break;
        }
        startActivity(intent);
        finish();
    }
}

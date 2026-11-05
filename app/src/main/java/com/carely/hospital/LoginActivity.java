package com.carely.hospital;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

public class LoginActivity extends Activity {

    private EditText etUsername;
    private EditText etPassword;
    private TextView rolePatient;
    private TextView roleDoctor;
    private TextView roleAdmin;

    private String selectedRole = "patient";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        etUsername = findViewById(R.id.etUsername);
        etPassword = findViewById(R.id.etPassword);

        rolePatient = findViewById(R.id.rolePatient);
        roleDoctor = findViewById(R.id.roleDoctor);
        roleAdmin = findViewById(R.id.roleAdmin);

        if (rolePatient != null) rolePatient.setOnClickListener(v -> selectRole("patient"));
        if (roleDoctor != null) roleDoctor.setOnClickListener(v -> selectRole("doctor"));
        if (roleAdmin != null) roleAdmin.setOnClickListener(v -> selectRole("admin"));

        View btnLogin = findViewById(R.id.btnLogin);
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
    }

    private void selectRole(String role) {
        selectedRole = role;
        boolean isPatient = role.equals("patient");
        boolean isDoctor = role.equals("doctor");
        boolean isAdmin = role.equals("admin");

        setRoleStyle(rolePatient, isPatient);
        setRoleStyle(roleDoctor, isDoctor);
        setRoleStyle(roleAdmin, isAdmin);
    }

    private void setRoleStyle(TextView view, boolean selected) {
        if (view == null) return;
        view.setBackgroundResource(selected ? R.drawable.bg_role_selected : R.drawable.bg_role_default);
        view.setTextColor(getColor(selected ? R.color.white : R.color.text_muted));
    }

    private void performLogin() {
        String username = etUsername.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        if (TextUtils.isEmpty(username)) {
            etUsername.setError("Vui lòng nhập số điện thoại hoặc email");
            etUsername.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(password)) {
            etPassword.setError("Vui lòng nhập mật khẩu");
            etPassword.requestFocus();
            return;
        }

        Toast.makeText(this, "Đăng nhập thành công!", Toast.LENGTH_SHORT).show();

        Intent intent;
        switch (selectedRole) {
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

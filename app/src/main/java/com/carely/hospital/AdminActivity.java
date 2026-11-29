package com.carely.hospital;

import android.os.Bundle;
import android.view.View;

public class AdminActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin);

        View notificationButton = findViewById(R.id.notificationButton);
        if (notificationButton != null) {
            notificationButton.setOnClickListener(
                    view -> showToast("No new notifications")
            );
        }

        View headerInitials = findViewById(R.id.headerInitials);
        if (headerInitials != null) {
            headerInitials.setOnClickListener(
                    view -> showToast("Admin Profile clicked")
            );
        }

        setupBottomNavigation();
    }
}

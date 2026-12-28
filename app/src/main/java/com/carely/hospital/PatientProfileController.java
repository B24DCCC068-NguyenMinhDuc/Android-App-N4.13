package com.carely.hospital;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Intent;
import android.widget.TextView;
import android.widget.Toast;

import com.carely.hospital.data.SessionManager;
import com.carely.hospital.data.model.Patient;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

@SuppressLint("SetTextI18n")
public class PatientProfileController {

    private final Activity activity;
    private final SessionManager sessionManager;
    private Patient currentPatientProfile = null;

    public PatientProfileController(Activity activity, SessionManager sessionManager) {
        this.activity = activity;
        this.sessionManager = sessionManager;
    }

    public void updateHeaderIdentity() {
        TextView tvHeaderInitials = activity.findViewById(R.id.headerInitials);
        if (tvHeaderInitials != null) {
            String fullName = sessionManager.getFullName();
            tvHeaderInitials.setText(getInitials(fullName));
        }

        TextView tvGreetingName = activity.findViewById(R.id.tvGreetingName);
        if (tvGreetingName != null) {
            String fullName = sessionManager.getFullName();
            if (fullName != null && !fullName.trim().isEmpty()) {
                tvGreetingName.setText("Chào buổi sáng, " + getFirstName(fullName));
            } else {
                tvGreetingName.setText("Chào buổi sáng");
            }
        }
    }

    public void updatePatientProfile(Patient patient) {
        this.currentPatientProfile = patient;
        bindProfileData();
    }

    public Patient getCurrentPatientProfile() {
        return currentPatientProfile;
    }

    public String getResolvedPatientId() {
        if (currentPatientProfile != null && currentPatientProfile.getId() != null) {
            return currentPatientProfile.getId();
        }
        return sessionManager.getUserId();
    }

    private void bindProfileData() {
        String fullName = sessionManager.getFullName();
        String initials = getInitials(fullName);
        String patientCode = sessionManager.getUserId();
        if (patientCode != null && patientCode.length() > 8) {
            patientCode = "BN-" + patientCode.substring(0, 8).toUpperCase(Locale.ROOT);
        } else if (patientCode == null) {
            patientCode = "BN-202604";
        }

        TextView tvAvatar = activity.findViewById(R.id.tvProfileAvatarInitials);
        if (tvAvatar != null) tvAvatar.setText(initials);

        TextView tvName = activity.findViewById(R.id.tvProfileFullName);
        if (tvName != null) tvName.setText(fullName != null ? fullName : "Bệnh nhân");

        TextView tvCode = activity.findViewById(R.id.tvProfilePatientId);
        if (tvCode != null) tvCode.setText("Mã bệnh nhân: " + patientCode);

        TextView tvPhone = activity.findViewById(R.id.tvProfilePhone);
        if (tvPhone != null) {
            String phone = (currentPatientProfile != null && currentPatientProfile.getPhone() != null)
                    ? currentPatientProfile.getPhone() : "Chưa cập nhật";
            tvPhone.setText(phone);
        }

        TextView tvEmail = activity.findViewById(R.id.tvProfileEmail);
        if (tvEmail != null) {
            String email = sessionManager.getEmail();
            tvEmail.setText(email != null ? email : "Chưa cập nhật");
        }

        TextView tvBlood = activity.findViewById(R.id.tvProfileBloodType);
        if (tvBlood != null) {
            String blood = (currentPatientProfile != null && currentPatientProfile.getBloodType() != null)
                    ? currentPatientProfile.getBloodType() : "Chưa cập nhật";
            tvBlood.setText(blood);
        }

        TextView tvInsurance = activity.findViewById(R.id.tvProfileInsuranceNumber);
        if (tvInsurance != null) {
            String bhytCode = getResolvedPatientId();
            if (bhytCode != null && bhytCode.length() >= 8) {
                bhytCode = "DN4" + bhytCode.replaceAll("-", "").substring(0, 10).toUpperCase(Locale.ROOT);
            } else {
                bhytCode = "DN4790128490";
            }
            tvInsurance.setText(bhytCode);
        }

        TextView btnLogout = activity.findViewById(R.id.btnProfileLogout);
        if (btnLogout != null) {
            btnLogout.setOnClickListener(v -> logoutPatient());
        }
    }

    private void logoutPatient() {
        sessionManager.clearSession();
        Toast.makeText(activity, "Đã đăng xuất khỏi tài khoản", Toast.LENGTH_SHORT).show();
        Intent loginIntent = new Intent(activity, LoginActivity.class);
        loginIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        activity.startActivity(loginIntent);
        activity.finish();
    }

    public static String getFirstName(String fullName) {
        if (fullName == null || fullName.trim().isEmpty()) return "";
        String[] parts = fullName.trim().split("\\s+");
        return parts[parts.length - 1];
    }

    public static String getInitials(String fullName) {
        if (fullName == null || fullName.trim().isEmpty()) return "BN";
        String[] parts = fullName.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase(Locale.ROOT);
        }
        return ("" + parts[0].charAt(0) + parts[parts.length - 1].charAt(0)).toUpperCase(Locale.ROOT);
    }

    public static String parseDateDisplay(String isoDateStr) {
        if (isoDateStr == null || isoDateStr.isEmpty()) return "Hôm nay";
        try {
            SimpleDateFormat isoFormat = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US);
            isoFormat.setTimeZone(TimeZone.getTimeZone("UTC"));
            Date parsed = isoFormat.parse(isoDateStr);
            if (parsed != null) {
                SimpleDateFormat outFormat = new SimpleDateFormat("dd/MM/yyyy", Locale.US);
                return outFormat.format(parsed);
            }
        } catch (ParseException ignored) {
        }
        if (isoDateStr.contains("T")) return isoDateStr.split("T")[0];
        return isoDateStr;
    }
}

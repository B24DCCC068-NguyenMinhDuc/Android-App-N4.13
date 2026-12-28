package com.carely.hospital;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.carely.hospital.data.api.SupabaseClient;
import com.carely.hospital.data.model.Appointment;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

@SuppressLint("SetTextI18n")
public class PatientScheduleController {

    private final Activity activity;
    private final Runnable onDataChanged;
    private List<Appointment> patientAppointments = new ArrayList<>();
    private String selectedTab = "upcoming";

    public PatientScheduleController(Activity activity, Runnable onDataChanged) {
        this.activity = activity;
        this.onDataChanged = onDataChanged;
    }

    public void updateAppointments(List<Appointment> appointments) {
        this.patientAppointments = appointments != null ? appointments : new ArrayList<>();
        bindScheduleList();
    }

    private void bindScheduleList() {
        LinearLayout container = activity.findViewById(R.id.containerAppointments);
        TextView tvTabUpcoming = activity.findViewById(R.id.btnTabUpcoming);
        TextView tvTabCompleted = activity.findViewById(R.id.btnTabCompleted);

        if (container == null) return;
        container.removeAllViews();

        List<Appointment> upcoming = new ArrayList<>();
        List<Appointment> completed = new ArrayList<>();

        for (Appointment appt : patientAppointments) {
            if ("completed".equalsIgnoreCase(appt.getStatus()) || "cancelled".equalsIgnoreCase(appt.getStatus())) {
                completed.add(appt);
            } else {
                upcoming.add(appt);
            }
        }

        if (tvTabUpcoming != null) {
            tvTabUpcoming.setText("Sắp tới (" + upcoming.size() + ")");
            boolean isUp = "upcoming".equalsIgnoreCase(selectedTab);
            tvTabUpcoming.setBackgroundResource(isUp ? R.drawable.bg_tab_white : 0);
            tvTabUpcoming.setTextColor(activity.getColor(isUp ? R.color.text_primary : R.color.text_muted));
            tvTabUpcoming.setTypeface(null, isUp ? Typeface.BOLD : Typeface.NORMAL);
            tvTabUpcoming.setOnClickListener(v -> {
                selectedTab = "upcoming";
                bindScheduleList();
            });
        }

        if (tvTabCompleted != null) {
            tvTabCompleted.setText("Đã khám (" + completed.size() + ")");
            boolean isComp = "completed".equalsIgnoreCase(selectedTab);
            tvTabCompleted.setBackgroundResource(isComp ? R.drawable.bg_tab_white : 0);
            tvTabCompleted.setTextColor(activity.getColor(isComp ? R.color.text_primary : R.color.text_muted));
            tvTabCompleted.setTypeface(null, isComp ? Typeface.BOLD : Typeface.NORMAL);
            tvTabCompleted.setOnClickListener(v -> {
                selectedTab = "completed";
                bindScheduleList();
            });
        }

        List<Appointment> listToDisplay = "completed".equalsIgnoreCase(selectedTab) ? completed : upcoming;

        if (listToDisplay.isEmpty()) {
            TextView emptyView = new TextView(activity);
            String emptyMsg = "completed".equalsIgnoreCase(selectedTab)
                    ? "Bạn chưa có lịch khám nào đã hoàn thành."
                    : "Bạn chưa có lịch khám sắp tới nào.";
            emptyView.setText(emptyMsg);
            emptyView.setTextColor(activity.getColor(R.color.text_muted));
            emptyView.setPadding(0, 48, 0, 48);
            emptyView.setGravity(Gravity.CENTER);
            container.addView(emptyView);
            return;
        }

        for (Appointment appt : listToDisplay) {
            container.addView(createPatientAppointmentCard(appt));
        }
    }

    private View createPatientAppointmentCard(Appointment appt) {
        LinearLayout card = new LinearLayout(activity);
        card.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_card);
        card.setPadding(36, 36, 36, 36);

        LinearLayout.LayoutParams marginLp = (LinearLayout.LayoutParams) card.getLayoutParams();
        marginLp.topMargin = 28;
        card.setLayoutParams(marginLp);

        String docName = appt.getDoctor() != null ? appt.getDoctor().getFullName() : "Bác sĩ Carely";
        String timeDisplay = appt.getDisplayTime();
        String dateDisplay = PatientProfileController.parseDateDisplay(appt.getAppointmentDate());

        TextView tvDoc = new TextView(activity);
        tvDoc.setText(docName);
        tvDoc.setTextSize(16f);
        tvDoc.setTypeface(null, Typeface.BOLD);
        tvDoc.setTextColor(activity.getColor(R.color.text_primary));

        TextView tvTime = new TextView(activity);
        tvTime.setText("Lịch hẹn: " + dateDisplay + " · " + timeDisplay);
        tvTime.setTextSize(14f);
        tvTime.setTextColor(activity.getColor(R.color.teal_dark));
        tvTime.setPadding(0, 8, 0, 0);

        TextView tvStatus = new TextView(activity);
        boolean isConfirmed = "confirmed".equalsIgnoreCase(appt.getStatus());
        boolean isCompleted = "completed".equalsIgnoreCase(appt.getStatus());
        boolean isCancelled = "cancelled".equalsIgnoreCase(appt.getStatus());

        if (isCompleted) {
            tvStatus.setText("✓ Đã hoàn tất khám");
            tvStatus.setTextColor(activity.getColor(R.color.teal));
        } else if (isCancelled) {
            tvStatus.setText("❌ Đã hủy");
            tvStatus.setTextColor(activity.getColor(R.color.coral));
        } else {
            tvStatus.setText(isConfirmed ? "✓ Đã xác nhận" : "⏳ Chờ xác nhận");
            tvStatus.setTextColor(activity.getColor(isConfirmed ? R.color.teal : R.color.amber));
        }
        tvStatus.setTextSize(13f);
        tvStatus.setTypeface(null, Typeface.BOLD);
        tvStatus.setPadding(0, 12, 0, 0);

        card.addView(tvDoc);
        card.addView(tvTime);
        card.addView(tvStatus);

        if (!isCompleted && !isCancelled) {
            TextView btnCancel = new TextView(activity);
            btnCancel.setText("Hủy lịch hẹn");
            btnCancel.setTextColor(activity.getColor(R.color.coral));
            btnCancel.setTextSize(13f);
            btnCancel.setPadding(0, 16, 0, 0);
            btnCancel.setOnClickListener(v -> cancelAppointment(appt.getId()));
            card.addView(btnCancel);
        }

        return card;
    }

    private void cancelAppointment(String appointmentId) {
        if (appointmentId == null || appointmentId.isEmpty()) return;

        Appointment body = new Appointment();
        body.setStatus("cancelled");

        SupabaseClient.api().updateAppointmentStatus("eq." + appointmentId, body).enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                if (response.isSuccessful()) {
                    toast("Đã hủy lịch hẹn thành công");
                    if (onDataChanged != null) onDataChanged.run();
                } else {
                    toast("Không thể hủy lịch hẹn: " + response.code());
                }
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                toast("Lỗi kết nối: " + t.getMessage());
            }
        });
    }

    private void toast(String msg) {
        Toast.makeText(activity, msg, Toast.LENGTH_SHORT).show();
    }
}

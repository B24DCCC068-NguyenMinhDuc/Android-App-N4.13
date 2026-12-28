package com.carely.hospital;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Typeface;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.carely.hospital.data.api.SupabaseClient;
import com.carely.hospital.data.model.Appointment;
import com.carely.hospital.data.model.Patient;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

@SuppressLint("SetTextI18n")
public class DoctorPatientsController {
    public interface OnExamOpenListener {
        void onOpenExam(Appointment appointment);
    }

    private static class PatientSummary {
        final String patientId;
        final String initials;
        final String fullName;
        final String ageGender;
        final String condition;
        final String lastVisit;
        final String filterTag;
        final Patient rawPatient;

        PatientSummary(String patientId, String initials, String fullName, String ageGender,
                       String condition, String lastVisit, String filterTag, Patient rawPatient) {
            this.patientId = patientId;
            this.initials = initials;
            this.fullName = fullName;
            this.ageGender = ageGender;
            this.condition = condition;
            this.lastVisit = lastVisit;
            this.filterTag = filterTag;
            this.rawPatient = rawPatient;
        }
    }

    private final Activity activity;
    private final DoctorApiHelper apiHelper;
    private final OnExamOpenListener examOpenListener;

    private final List<PatientSummary> allPatients = new ArrayList<>();
    private final List<PatientSummary> filteredPatients = new ArrayList<>();
    private BaseAdapter patientsAdapter;
    private TextView tvTotalMyPatients, chipFilterAll, chipFilterTreating, chipFilterFollowUp;
    private String currentFilterStatus = "all";
    private String currentSearchKeyword = "";

    private final List<Appointment> waitingAppointments = new ArrayList<>();
    private BaseAdapter waitingAdapter;

    public DoctorPatientsController(Activity activity, DoctorApiHelper apiHelper, OnExamOpenListener examOpenListener) {
        this.activity = activity;
        this.apiHelper = apiHelper;
        this.examOpenListener = examOpenListener;
    }

    public void init() {
        setupPatientsList();
        setupWaitingList();
    }

    public List<Appointment> getWaitingAppointments() {
        return waitingAppointments;
    }

    public void updateFromAppointments(List<Appointment> appointments) {
        waitingAppointments.clear();
        Map<String, PatientSummary> uniquePatients = new LinkedHashMap<>();

        for (Appointment appt : appointments) {
            String status = appt.getStatus();
            if (!"completed".equalsIgnoreCase(status) && !"cancelled".equalsIgnoreCase(status)) {
                waitingAppointments.add(appt);
            }

            String pKey = appt.getPatientId() != null ? appt.getPatientId() : appt.getPatientName();
            String pName = appt.getPatientName();
            String initials = DoctorProfileController.getInitials(pName);
            String ageGender = buildPatientMeta(appt.getPatient());
            String condition = appt.getReason().isEmpty() ? "Khám tổng quát" : appt.getReason();
            String lastVisit = ("completed".equalsIgnoreCase(status) ? "Đã khám: " : "Lịch hẹn: ") + appt.getDisplayTime();
            String filterTag = "completed".equalsIgnoreCase(status) ? "followup" : "treating";

            uniquePatients.put(pKey, new PatientSummary(
                    appt.getPatientId(), initials, pName, ageGender, condition, lastVisit, filterTag, appt.getPatient()
            ));
        }

        if (waitingAdapter != null) waitingAdapter.notifyDataSetChanged();
        TextView tvWaitingBadge = activity.findViewById(R.id.tvWaitingCountBadge);
        if (tvWaitingBadge != null) {
            tvWaitingBadge.setText(waitingAppointments.size() + " chờ khám");
        }

        allPatients.clear();
        allPatients.addAll(uniquePatients.values());
        applyPatientFilters();
    }

    private void setupPatientsList() {
        ListView lvDoctorPatients = activity.findViewById(R.id.lvDoctorPatients);
        tvTotalMyPatients = activity.findViewById(R.id.tvTotalMyPatients);
        chipFilterAll = activity.findViewById(R.id.chipFilterAll);
        chipFilterTreating = activity.findViewById(R.id.chipFilterTreating);
        chipFilterFollowUp = activity.findViewById(R.id.chipFilterFollowUp);
        EditText edtSearchPatient = activity.findViewById(R.id.edtSearchPatient);

        if (lvDoctorPatients == null) return;

        patientsAdapter = new BaseAdapter() {
            @Override
            public int getCount() {
                return filteredPatients.size();
            }

            @Override
            public Object getItem(int position) {
                return filteredPatients.get(position);
            }

            @Override
            public long getItemId(int position) {
                return position;
            }

            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                if (convertView == null) {
                    convertView = activity.getLayoutInflater().inflate(R.layout.item_doctor_patient, parent, false);
                }
                PatientSummary p = filteredPatients.get(position);
                ((TextView) convertView.findViewById(R.id.tvPatientListAvatar)).setText(p.initials);
                ((TextView) convertView.findViewById(R.id.tvPatientListName)).setText(p.fullName);
                ((TextView) convertView.findViewById(R.id.tvPatientListAgeGender)).setText(p.ageGender);
                ((TextView) convertView.findViewById(R.id.tvPatientListCondition)).setText(p.condition);
                ((TextView) convertView.findViewById(R.id.tvPatientListLastVisit)).setText(p.lastVisit);
                return convertView;
            }
        };

        lvDoctorPatients.setAdapter(patientsAdapter);

        lvDoctorPatients.setOnItemClickListener((parent, view, position, id) -> {
            if (position >= 0 && position < filteredPatients.size()) {
                openMedicalRecordDialog(filteredPatients.get(position));
            }
        });

        if (chipFilterAll != null) chipFilterAll.setOnClickListener(v -> filterPatients("all"));
        if (chipFilterTreating != null) chipFilterTreating.setOnClickListener(v -> filterPatients("treating"));
        if (chipFilterFollowUp != null) chipFilterFollowUp.setOnClickListener(v -> filterPatients("followup"));

        if (edtSearchPatient != null) {
            edtSearchPatient.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    currentSearchKeyword = s != null ? s.toString().trim().toLowerCase() : "";
                    applyPatientFilters();
                }

                @Override
                public void afterTextChanged(Editable s) {}
            });
        }
    }

    private void openMedicalRecordDialog(PatientSummary summary) {
        if (summary.patientId == null || summary.patientId.isEmpty()) {
            Toast.makeText(activity, "Không tìm thấy mã bệnh nhân", Toast.LENGTH_SHORT).show();
            return;
        }

        ScrollView scrollView = new ScrollView(activity);
        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(48, 32, 48, 24);
        scrollView.addView(root);

        addSectionHeader(root, "THÔNG TIN BỆNH NHÂN");
        addInfoLine(root, "Họ và tên", summary.fullName);
        if (summary.rawPatient != null) {
            if (summary.rawPatient.getGender() != null && !summary.rawPatient.getGender().isEmpty()) {
                addInfoLine(root, "Giới tính", summary.rawPatient.getGender());
            }
            if (summary.rawPatient.getPhone() != null && !summary.rawPatient.getPhone().isEmpty()) {
                addInfoLine(root, "Số điện thoại", summary.rawPatient.getPhone());
            }
            if (summary.rawPatient.getBloodType() != null && !summary.rawPatient.getBloodType().isEmpty()) {
                addInfoLine(root, "Nhóm máu", summary.rawPatient.getBloodType());
            }
            String allergies = summary.rawPatient.getAllergies();
            addInfoLine(root, "Dị ứng", (allergies != null && !allergies.isEmpty()) ? allergies : "Không ghi nhận");
        }

        addSectionHeader(root, "LỊCH SỬ KHÁM & ĐƠN THUỐC");
        TextView tvLoading = new TextView(activity);
        tvLoading.setText("Đang tải hồ sơ bệnh án...");
        tvLoading.setTextColor(activity.getColor(R.color.text_muted));
        tvLoading.setPadding(0, 16, 0, 16);
        root.addView(tvLoading);

        new AlertDialog.Builder(activity)
                .setTitle("Hồ sơ bệnh án · " + summary.fullName)
                .setView(scrollView)
                .setPositiveButton("Đóng", null)
                .show();

        SupabaseClient.api().getPatientMedicalHistoryRaw(
                "eq." + summary.patientId,
                "*,prescriptions(*,prescription_items(*))",
                "created_at.desc"
        ).enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<List<JsonObject>> call, Response<List<JsonObject>> response) {
                root.removeView(tvLoading);
                if (!response.isSuccessful() || response.body() == null || response.body().isEmpty()) {
                    TextView tvEmpty = new TextView(activity);
                    tvEmpty.setText("Bệnh nhân chưa có lịch sử bệnh án.");
                    tvEmpty.setTextColor(activity.getColor(R.color.text_muted));
                    tvEmpty.setPadding(0, 16, 0, 16);
                    root.addView(tvEmpty);
                    return;
                }

                List<JsonObject> records = response.body();
                for (int i = 0; i < records.size(); i++) {
                    renderMedicalRecordCard(root, records.get(i), i + 1);
                }
            }

            @Override
            public void onFailure(Call<List<JsonObject>> call, Throwable t) {
                tvLoading.setText("Lỗi tải bệnh án: " + t.getMessage());
            }
        });
    }

    private void renderMedicalRecordCard(LinearLayout parent, JsonObject rec, int index) {
        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_card);
        card.setPadding(32, 24, 32, 24);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 16, 0, 16);
        card.setLayoutParams(lp);

        String createdAt = getStr(rec, "created_at");
        String dateLabel = createdAt.contains("T") ? createdAt.split("T")[0] : createdAt;

        TextView tvHeader = new TextView(activity);
        tvHeader.setText("Lần khám #" + index + " · Ngày " + dateLabel);
        tvHeader.setTextColor(activity.getColor(R.color.teal_dark));
        tvHeader.setTypeface(null, Typeface.BOLD);
        tvHeader.setTextSize(14f);
        card.addView(tvHeader);

        addCardDetail(card, "Triệu chứng", getStr(rec, "symptoms"));
        addCardDetail(card, "Chẩn đoán", getStr(rec, "diagnosis"));

        if (rec.has("vital_signs") && rec.get("vital_signs").isJsonObject()) {
            JsonObject vitals = rec.getAsJsonObject("vital_signs");
            String bp = getStr(vitals, "blood_pressure");
            if (bp.isEmpty()) bp = getStr(vitals, "bp");
            String hr = getStr(vitals, "heart_rate");
            StringBuilder vitalStr = new StringBuilder();
            if (!bp.isEmpty()) vitalStr.append("HA: ").append(bp);
            if (!hr.isEmpty()) {
                if (vitalStr.length() > 0) vitalStr.append(" · ");
                vitalStr.append("Nhịp tim: ").append(hr);
            }
            if (vitalStr.length() > 0) {
                addCardDetail(card, "Sinh hiệu", vitalStr.toString());
            }
        }

        addCardDetail(card, "Phác đồ điều trị", getStr(rec, "notes"));

        JsonArray prescriptions = toJsonArray(rec, "prescriptions");
        {
            if (prescriptions.size() > 0) {
                TextView tvMedHeader = new TextView(activity);
                tvMedHeader.setText("Đơn thuốc đã kê:");
                tvMedHeader.setTextColor(activity.getColor(R.color.text_primary));
                tvMedHeader.setTypeface(null, Typeface.BOLD);
                tvMedHeader.setPadding(0, 14, 0, 4);
                card.addView(tvMedHeader);

                for (JsonElement presEl : prescriptions) {
                    if (!presEl.isJsonObject()) continue;
                    JsonObject pres = presEl.getAsJsonObject();
                    {
                        JsonArray items = toJsonArray(pres, "prescription_items");
                        for (JsonElement itemEl : items) {
                            if (!itemEl.isJsonObject()) continue;
                            JsonObject item = itemEl.getAsJsonObject();
                            String medName = getStr(item, "medicine_name");
                            String dosage = getStr(item, "dosage");
                            String freq = getStr(item, "frequency");

                            TextView tvMed = new TextView(activity);
                            tvMed.setText("• " + medName + " — " + dosage + (freq.isEmpty() ? "" : " (" + freq + ")"));
                            tvMed.setTextColor(activity.getColor(R.color.text_muted));
                            tvMed.setTextSize(13f);
                            tvMed.setPadding(8, 4, 0, 4);
                            card.addView(tvMed);
                        }
                    }
                }
            }
        }

        parent.addView(card);
    }

    private JsonArray toJsonArray(JsonObject obj, String key) {
        JsonArray result = new JsonArray();
        if (obj == null || !obj.has(key) || obj.get(key).isJsonNull()) return result;
        JsonElement el = obj.get(key);
        if (el.isJsonArray()) return el.getAsJsonArray();
        if (el.isJsonObject()) result.add(el);
        return result;
    }

    private String getStr(JsonObject obj, String key) {
        if (obj == null || !obj.has(key) || obj.get(key).isJsonNull()) return "";
        try {
            return obj.get(key).getAsString().trim();
        } catch (Exception e) {
            return "";
        }
    }

    private void addSectionHeader(LinearLayout parent, String title) {
        TextView tv = new TextView(activity);
        tv.setText(title);
        tv.setTextColor(activity.getColor(R.color.teal_dark));
        tv.setTypeface(null, Typeface.BOLD);
        tv.setTextSize(13f);
        tv.setPadding(0, 20, 0, 8);
        parent.addView(tv);
    }

    private void addInfoLine(LinearLayout parent, String label, String value) {
        TextView tv = new TextView(activity);
        tv.setText(label + ": " + value);
        tv.setTextColor(activity.getColor(R.color.text_primary));
        tv.setTextSize(14f);
        tv.setPadding(0, 4, 0, 4);
        parent.addView(tv);
    }

    private void addCardDetail(LinearLayout card, String label, String val) {
        if (val == null || val.isEmpty() || "null".equalsIgnoreCase(val)) return;

        TextView tv = new TextView(activity);
        tv.setText(label + ": " + val);
        tv.setTextColor(activity.getColor(R.color.text_primary));
        tv.setTextSize(13.5f);
        tv.setPadding(0, 6, 0, 2);
        card.addView(tv);
    }

    private void filterPatients(String status) {
        currentFilterStatus = status;
        applyPatientFilters();
    }

    private void applyPatientFilters() {
        filteredPatients.clear();
        for (PatientSummary p : allPatients) {
            boolean matchStatus = currentFilterStatus.equals("all") || p.filterTag.equals(currentFilterStatus);
            boolean matchKeyword = currentSearchKeyword.isEmpty()
                    || p.fullName.toLowerCase().contains(currentSearchKeyword)
                    || p.ageGender.toLowerCase().contains(currentSearchKeyword)
                    || p.condition.toLowerCase().contains(currentSearchKeyword);

            if (matchStatus && matchKeyword) {
                filteredPatients.add(p);
            }
        }
        if (patientsAdapter != null) patientsAdapter.notifyDataSetChanged();
        if (tvTotalMyPatients != null) {
            tvTotalMyPatients.setText(filteredPatients.size() + " bệnh nhân");
        }

        updateChipStyle(chipFilterAll, currentFilterStatus.equals("all"));
        updateChipStyle(chipFilterTreating, currentFilterStatus.equals("treating"));
        updateChipStyle(chipFilterFollowUp, currentFilterStatus.equals("followup"));
    }

    private void updateChipStyle(TextView chip, boolean selected) {
        if (chip == null) return;
        chip.setBackgroundResource(selected ? R.drawable.bg_button : R.drawable.bg_chip_unselected);
        chip.setTextColor(activity.getColor(selected ? R.color.white : R.color.text_muted));
        chip.setTypeface(null, selected ? Typeface.BOLD : Typeface.NORMAL);
    }

    private void setupWaitingList() {
        ListView lvWaitingPatients = activity.findViewById(R.id.lvWaitingPatients);
        if (lvWaitingPatients == null) return;

        waitingAdapter = new BaseAdapter() {
            @Override
            public int getCount() {
                return waitingAppointments.size();
            }

            @Override
            public Object getItem(int position) {
                return waitingAppointments.get(position);
            }

            @Override
            public long getItemId(int position) {
                return position;
            }

            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                if (convertView == null) {
                    convertView = activity.getLayoutInflater().inflate(R.layout.item_patient_waiting, parent, false);
                }
                Appointment appt = waitingAppointments.get(position);
                String name = appt.getPatientName();

                ((TextView) convertView.findViewById(R.id.tvAppointmentTime)).setText(appt.getDisplayTime());
                ((TextView) convertView.findViewById(R.id.tvAvatarInitials)).setText(DoctorProfileController.getInitials(name));
                ((TextView) convertView.findViewById(R.id.tvPatientName)).setText(name);
                ((TextView) convertView.findViewById(R.id.tvExamReason)).setText(
                        appt.getReason().isEmpty() ? "Khám bệnh theo lịch hẹn" : appt.getReason()
                );

                Button btnConfirm = convertView.findViewById(R.id.btnConfirmAppointment);
                if (btnConfirm != null) {
                    boolean isPending = "pending".equalsIgnoreCase(appt.getStatus());
                    if (isPending) {
                        btnConfirm.setText("Xác nhận lịch");
                        btnConfirm.setEnabled(true);
                        btnConfirm.setAlpha(1.0f);
                        btnConfirm.setOnClickListener(v -> confirmAppointmentStatus(appt));
                    } else {
                        btnConfirm.setText("✓ Đã xác nhận");
                        btnConfirm.setEnabled(false);
                        btnConfirm.setAlpha(0.6f);
                        btnConfirm.setOnClickListener(null);
                    }
                }

                Button btnStart = convertView.findViewById(R.id.btnStartExam);
                btnStart.setOnClickListener(v -> {
                    if (examOpenListener != null) examOpenListener.onOpenExam(appt);
                });
                return convertView;
            }
        };

        lvWaitingPatients.setAdapter(waitingAdapter);
    }

    private void confirmAppointmentStatus(Appointment appt) {
        if (appt == null || appt.getId() == null) return;

        Appointment body = new Appointment();
        body.setStatus("confirmed");

        SupabaseClient.api().updateAppointmentStatus("eq." + appt.getId(), body).enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                if (response.isSuccessful()) {
                    Toast.makeText(activity, "Đã xác nhận lịch hẹn thành công!", Toast.LENGTH_SHORT).show();
                    appt.setStatus("confirmed");
                    if (waitingAdapter != null) waitingAdapter.notifyDataSetChanged();
                } else {
                    Toast.makeText(activity, "Không thể xác nhận: " + response.code(), Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                Toast.makeText(activity, "Lỗi kết nối: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private String buildPatientMeta(Patient patient) {
        if (patient == null) return "Bệnh nhân Carely";
        String gender = patient.getGender() != null ? patient.getGender() : "";
        String phone = patient.getPhone() != null ? patient.getPhone() : "";
        if (!gender.isEmpty() && !phone.isEmpty()) return gender + " · " + phone;
        if (!gender.isEmpty()) return gender;
        if (!phone.isEmpty()) return "SĐT: " + phone;
        return "Bệnh nhân Carely";
    }
}

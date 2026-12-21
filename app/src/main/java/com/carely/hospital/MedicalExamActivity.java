package com.carely.hospital;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.carely.hospital.data.SessionManager;
import com.carely.hospital.data.api.SupabaseClient;
import com.carely.hospital.data.model.Appointment;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

@SuppressLint("SetTextI18n")
public class MedicalExamActivity extends Activity {

    private static class MedicineEntry {
        final String name;
        final String dosage;
        final String quantity;
        final String usage;

        MedicineEntry(String name, String dosage, String quantity, String usage) {
            this.name = name;
            this.dosage = dosage;
            this.quantity = quantity;
            this.usage = usage;
        }
    }

    private EditText edtSymptoms, edtDiagnosis, edtTreatmentPlan, edtBloodPressure, edtHeartRate;

    private String appointmentId;
    private String patientId;
    private String patientName;
    private String examReason;
    private String patientPhone;
    private String patientGender;
    private String patientAllergies;

    private String savedSymptoms = "";
    private String savedDiagnosis = "";
    private String savedTreatment = "";
    private String savedBloodPressure = "";
    private String savedHeartRate = "";

    private final List<MedicineEntry> prescribedMedicines = new ArrayList<>();

    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        sessionManager = new SessionManager(this);
        sessionManager.restoreSession();

        appointmentId = getIntent().getStringExtra("appointment_id");
        patientId = getIntent().getStringExtra("patient_id");
        patientName = getIntent().getStringExtra("name");
        examReason = getIntent().getStringExtra("reason");
        patientPhone = getIntent().getStringExtra("phone");
        patientGender = getIntent().getStringExtra("gender");
        patientAllergies = getIntent().getStringExtra("allergies");

        showExamStep();
    }

    private void showExamStep() {
        setContentView(R.layout.activity_medical_exam);

        TextView tvDoctorInitialsHeader = findViewById(R.id.tvDoctorInitialsHeader);
        if (tvDoctorInitialsHeader != null) {
            String docInitials = sessionManager.getInitials();
            if (docInitials != null && !docInitials.isEmpty()) {
                tvDoctorInitialsHeader.setText(docInitials);
            }
        }

        TextView tvExamPatientName = findViewById(R.id.tvExamPatientName);
        TextView tvExamPatientCode = findViewById(R.id.tvExamPatientCode);
        TextView tvExamPatientAgeGender = findViewById(R.id.tvExamPatientAgeGender);
        TextView tvExamPatientPhone = findViewById(R.id.tvExamPatientPhone);
        TextView tvExamAllergyBadge = findViewById(R.id.tvExamAllergyBadge);
        EditText edtExamReason = findViewById(R.id.edtExamReason);

        if (!TextUtils.isEmpty(patientName) && tvExamPatientName != null) {
            tvExamPatientName.setText(patientName);
        }
        if (!TextUtils.isEmpty(patientId) && tvExamPatientCode != null) {
            String shortCode = patientId.length() > 8 ? patientId.substring(0, 8).toUpperCase() : patientId;
            tvExamPatientCode.setText("BN-" + shortCode);
        }
        if (!TextUtils.isEmpty(patientGender) && tvExamPatientAgeGender != null) {
            tvExamPatientAgeGender.setText(patientGender);
        }
        if (!TextUtils.isEmpty(patientPhone) && tvExamPatientPhone != null) {
            tvExamPatientPhone.setText(patientPhone);
        }
        if (tvExamAllergyBadge != null) {
            if (!TextUtils.isEmpty(patientAllergies)) {
                tvExamAllergyBadge.setText("! " + patientAllergies);
            } else if (!TextUtils.isEmpty(patientId)) {
                tvExamAllergyBadge.setText("Không có");
            }
        }
        if (!TextUtils.isEmpty(examReason) && edtExamReason != null) {
            edtExamReason.setText(examReason);
        }

        ImageButton btnBackExam = findViewById(R.id.btnBackExam);
        edtSymptoms = findViewById(R.id.edtSymptoms);
        edtDiagnosis = findViewById(R.id.edtDiagnosis);
        edtTreatmentPlan = findViewById(R.id.edtTreatmentPlan);
        edtBloodPressure = findViewById(R.id.edtBloodPressure);
        edtHeartRate = findViewById(R.id.edtHeartRate);
        Button btnProceedPrescription = findViewById(R.id.btnProceedPrescription);

        if (!savedSymptoms.isEmpty()) edtSymptoms.setText(savedSymptoms);
        if (!savedDiagnosis.isEmpty()) edtDiagnosis.setText(savedDiagnosis);
        if (!savedTreatment.isEmpty()) edtTreatmentPlan.setText(savedTreatment);
        if (!savedBloodPressure.isEmpty() && edtBloodPressure != null) edtBloodPressure.setText(savedBloodPressure);
        if (!savedHeartRate.isEmpty() && edtHeartRate != null) edtHeartRate.setText(savedHeartRate);

        if (btnBackExam != null) {
            btnBackExam.setOnClickListener(v -> finish());
        }

        if (btnProceedPrescription != null) {
            btnProceedPrescription.setOnClickListener(v -> {
                if (validateExamForm()) {
                    savedSymptoms = edtSymptoms.getText().toString().trim();
                    savedDiagnosis = edtDiagnosis.getText().toString().trim();
                    savedTreatment = edtTreatmentPlan.getText().toString().trim();
                    savedBloodPressure = edtBloodPressure != null ? edtBloodPressure.getText().toString().trim() : "";
                    savedHeartRate = edtHeartRate != null ? edtHeartRate.getText().toString().trim() : "";
                    showPrescriptionStep();
                }
            });
        }
    }

    private boolean validateExamForm() {
        String symptoms = edtSymptoms.getText().toString().trim();
        String diagnosis = edtDiagnosis.getText().toString().trim();
        String treatment = edtTreatmentPlan.getText().toString().trim();

        if (TextUtils.isEmpty(symptoms)) {
            edtSymptoms.setError("Vui lòng nhập triệu chứng lâm sàng");
            edtSymptoms.requestFocus();
            return false;
        }
        if (TextUtils.isEmpty(diagnosis)) {
            edtDiagnosis.setError("Vui lòng nhập chẩn đoán xác định");
            edtDiagnosis.requestFocus();
            return false;
        }
        if (TextUtils.isEmpty(treatment)) {
            edtTreatmentPlan.setError("Vui lòng nhập phác đồ điều trị");
            edtTreatmentPlan.requestFocus();
            return false;
        }
        return true;
    }

    private void showPrescriptionStep() {
        setContentView(R.layout.dialog_prescription);

        ImageButton btnBackPrescription = findViewById(R.id.btnBackPrescription);
        Button btnAddMedicineRow = findViewById(R.id.btnAddMedicineRow);
        LinearLayout layoutQuickAddMedicine = findViewById(R.id.layoutQuickAddMedicine);
        Button btnConfirmAddMedicine = findViewById(R.id.btnConfirmAddMedicine);
        LinearLayout containerMedicines = findViewById(R.id.containerPrescriptionMedicines);
        TextView tvMedicineCount = findViewById(R.id.tvMedicineCount);
        Button btnSaveMedicalRecord = findViewById(R.id.btnSaveMedicalRecord);

        EditText edtNewName = findViewById(R.id.edtNewMedicineName);
        EditText edtNewDosage = findViewById(R.id.edtNewMedicineDosage);
        EditText edtNewQty = findViewById(R.id.edtNewMedicineQty);
        EditText edtNewUsage = findViewById(R.id.edtNewMedicineUsage);

        if (containerMedicines != null) {
            containerMedicines.removeAllViews();
            for (MedicineEntry entry : prescribedMedicines) {
                renderMedicineRow(containerMedicines, tvMedicineCount, entry);
            }
        }
        updateMedicineCount(tvMedicineCount);

        if (btnBackPrescription != null) {
            btnBackPrescription.setOnClickListener(v -> showExamStep());
        }

        if (btnAddMedicineRow != null && layoutQuickAddMedicine != null) {
            btnAddMedicineRow.setOnClickListener(v -> {
                boolean isVisible = layoutQuickAddMedicine.getVisibility() == View.VISIBLE;
                layoutQuickAddMedicine.setVisibility(isVisible ? View.GONE : View.VISIBLE);
            });
        }

        if (btnConfirmAddMedicine != null) {
            btnConfirmAddMedicine.setOnClickListener(v -> {
                String name = edtNewName.getText().toString().trim();
                String dosage = edtNewDosage.getText().toString().trim();
                String qty = edtNewQty.getText().toString().trim();
                String usage = edtNewUsage.getText().toString().trim();

                if (TextUtils.isEmpty(name)) {
                    edtNewName.setError("Nhập tên thuốc");
                    return;
                }

                MedicineEntry entry = new MedicineEntry(
                        name,
                        TextUtils.isEmpty(dosage) ? "1 viên / lần" : dosage,
                        TextUtils.isEmpty(qty) ? "10 viên" : qty,
                        TextUtils.isEmpty(usage) ? "Uống sau ăn" : usage
                );
                prescribedMedicines.add(entry);
                renderMedicineRow(containerMedicines, tvMedicineCount, entry);

                edtNewName.setText("");
                edtNewDosage.setText("");
                edtNewQty.setText("");
                edtNewUsage.setText("");
                layoutQuickAddMedicine.setVisibility(View.GONE);
            });
        }

        if (btnSaveMedicalRecord != null) {
            btnSaveMedicalRecord.setOnClickListener(v -> {
                btnSaveMedicalRecord.setEnabled(false);
                btnSaveMedicalRecord.setText("Đang lưu bệnh án...");
                saveFullExamRecordToSupabase(btnSaveMedicalRecord);
            });
        }
    }

    private void saveFullExamRecordToSupabase(Button btnSave) {
        String doctorId = sessionManager.getUserId();

        if (TextUtils.isEmpty(patientId) || TextUtils.isEmpty(doctorId)) {
            completeAppointmentOnSupabase(btnSave);
            return;
        }

        JsonObject vitalSigns = new JsonObject();
        if (!savedBloodPressure.isEmpty()) vitalSigns.addProperty("blood_pressure", savedBloodPressure);
        if (!savedHeartRate.isEmpty()) vitalSigns.addProperty("heart_rate", savedHeartRate);

        JsonObject recordBody = new JsonObject();
        if (!TextUtils.isEmpty(appointmentId)) recordBody.addProperty("appointment_id", appointmentId);
        recordBody.addProperty("patient_id", patientId);
        recordBody.addProperty("doctor_id", doctorId);
        recordBody.addProperty("symptoms", savedSymptoms);
        recordBody.addProperty("diagnosis", savedDiagnosis);
        recordBody.addProperty("notes", savedTreatment);
        recordBody.add("vital_signs", vitalSigns);

        SupabaseClient.api().createMedicalRecord(recordBody).enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<List<JsonObject>> call, Response<List<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && !response.body().isEmpty()) {
                    JsonObject created = response.body().get(0);
                    String medicalRecordId = created.has("id") && !created.get("id").isJsonNull()
                            ? created.get("id").getAsString()
                            : null;

                    if (medicalRecordId != null && !prescribedMedicines.isEmpty()) {
                        savePrescriptionToSupabase(medicalRecordId, btnSave);
                    } else {
                        completeAppointmentOnSupabase(btnSave);
                    }
                } else {
                    resetSaveButton(btnSave);
                    Toast.makeText(MedicalExamActivity.this, "Lỗi lưu hồ sơ bệnh án (" + response.code() + ")", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<List<JsonObject>> call, Throwable t) {
                resetSaveButton(btnSave);
                Toast.makeText(MedicalExamActivity.this, "Lỗi kết nối máy chủ: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void savePrescriptionToSupabase(String medicalRecordId, Button btnSave) {
        JsonObject prescriptionBody = new JsonObject();
        prescriptionBody.addProperty("medical_record_id", medicalRecordId);
        prescriptionBody.addProperty("notes", savedTreatment);

        SupabaseClient.api().createPrescription(prescriptionBody).enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<List<JsonObject>> call, Response<List<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && !response.body().isEmpty()) {
                    JsonObject created = response.body().get(0);
                    String prescriptionId = created.has("id") && !created.get("id").isJsonNull()
                            ? created.get("id").getAsString()
                            : null;

                    if (prescriptionId != null) {
                        savePrescriptionItemsToSupabase(prescriptionId, btnSave);
                    } else {
                        completeAppointmentOnSupabase(btnSave);
                    }
                } else {
                    resetSaveButton(btnSave);
                    Toast.makeText(MedicalExamActivity.this, "Lỗi tạo đơn thuốc (" + response.code() + ")", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<List<JsonObject>> call, Throwable t) {
                resetSaveButton(btnSave);
                Toast.makeText(MedicalExamActivity.this, "Lỗi lưu đơn thuốc: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void savePrescriptionItemsToSupabase(String prescriptionId, Button btnSave) {
        JsonArray items = new JsonArray();
        for (MedicineEntry entry : prescribedMedicines) {
            JsonObject item = new JsonObject();
            item.addProperty("prescription_id", prescriptionId);
            item.addProperty("medicine_name", entry.name);
            item.addProperty("dosage", entry.dosage + " (" + entry.quantity + ")");
            item.addProperty("frequency", entry.usage);
            item.addProperty("duration_days", parseDaysFromQuantity(entry.quantity));
            item.addProperty("price", 0);
            items.add(item);
        }

        SupabaseClient.api().createPrescriptionItems(items).enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<List<JsonObject>> call, Response<List<JsonObject>> response) {
                if (response.isSuccessful()) {
                    completeAppointmentOnSupabase(btnSave);
                } else {
                    resetSaveButton(btnSave);
                    Toast.makeText(MedicalExamActivity.this, "Lỗi lưu danh sách thuốc (" + response.code() + ")", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<List<JsonObject>> call, Throwable t) {
                resetSaveButton(btnSave);
                Toast.makeText(MedicalExamActivity.this, "Lỗi lưu chi tiết thuốc: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void completeAppointmentOnSupabase(Button btnSave) {
        if (TextUtils.isEmpty(appointmentId)) {
            Toast.makeText(this, "Đã lưu bệnh án và đơn thuốc thành công!", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        Appointment body = new Appointment();
        body.setStatus("completed");

        SupabaseClient.api().updateAppointmentStatus("eq." + appointmentId, body).enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                if (response.isSuccessful()) {
                    Toast.makeText(MedicalExamActivity.this, "Đã lưu bệnh án, đơn thuốc & hoàn tất ca khám!", Toast.LENGTH_SHORT).show();
                    finish();
                } else {
                    resetSaveButton(btnSave);
                    Toast.makeText(MedicalExamActivity.this, "Lỗi cập nhật trạng thái lịch hẹn (" + response.code() + ")", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                resetSaveButton(btnSave);
                Toast.makeText(MedicalExamActivity.this, "Lỗi kết nối: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void resetSaveButton(Button btnSave) {
        btnSave.setEnabled(true);
        btnSave.setText("Hoàn tất & Lưu bệnh án");
    }

    private int parseDaysFromQuantity(String qty) {
        if (TextUtils.isEmpty(qty)) return 5;
        String digits = qty.replaceAll("[^0-9]", "");
        if (digits.isEmpty()) return 5;
        try {
            int val = Integer.parseInt(digits);
            return val > 0 ? val : 5;
        } catch (NumberFormatException e) {
            return 5;
        }
    }

    private void renderMedicineRow(LinearLayout container, TextView tvCount, MedicineEntry entry) {
        if (container == null) return;
        View itemView = LayoutInflater.from(this).inflate(R.layout.item_prescription_medicine, container, false);

        TextView tvName = itemView.findViewById(R.id.tvMedicineName);
        TextView tvDosage = itemView.findViewById(R.id.tvMedicineDosage);
        TextView tvQty = itemView.findViewById(R.id.tvMedicineQuantity);
        TextView tvUsage = itemView.findViewById(R.id.tvMedicineUsage);
        ImageButton btnDelete = itemView.findViewById(R.id.btnDeleteMedicine);

        tvName.setText(entry.name);
        tvDosage.setText(entry.dosage);
        tvQty.setText(entry.quantity);
        tvUsage.setText(entry.usage);

        btnDelete.setOnClickListener(v -> {
            prescribedMedicines.remove(entry);
            container.removeView(itemView);
            updateMedicineCount(tvCount);
        });

        container.addView(itemView);
        updateMedicineCount(tvCount);
    }

    private void updateMedicineCount(TextView tvCount) {
        if (tvCount != null) {
            tvCount.setText(prescribedMedicines.size() + " loại thuốc");
        }
    }
}

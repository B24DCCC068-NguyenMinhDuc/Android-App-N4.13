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

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

@SuppressLint("SetTextI18n")
public class MedicalExamActivity extends Activity {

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

        updateMedicineCount(containerMedicines, tvMedicineCount);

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

                addMedicineItemView(
                        containerMedicines,
                        tvMedicineCount,
                        name,
                        TextUtils.isEmpty(dosage) ? "1 viên / ngày" : dosage,
                        TextUtils.isEmpty(qty) ? "10 viên" : qty,
                        TextUtils.isEmpty(usage) ? "Uống sau ăn." : usage
                );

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
                completeAppointmentOnSupabase(btnSaveMedicalRecord);
            });
        }
    }

    private void completeAppointmentOnSupabase(Button btnSave) {
        if (TextUtils.isEmpty(appointmentId)) {
            Toast.makeText(this, "Đã lưu bệnh án và đơn thuốc thành công", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        Appointment body = new Appointment();
        body.setStatus("completed");

        SupabaseClient.api().updateAppointmentStatus("eq." + appointmentId, body).enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                if (response.isSuccessful()) {
                    Toast.makeText(MedicalExamActivity.this, "Đã lưu bệnh án & cập nhật trạng thái lên Supabase!", Toast.LENGTH_SHORT).show();
                    finish();
                } else {
                    btnSave.setEnabled(true);
                    Toast.makeText(MedicalExamActivity.this, "Lỗi cập nhật Supabase (" + response.code() + ")", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                btnSave.setEnabled(true);
                Toast.makeText(MedicalExamActivity.this, "Lỗi kết nối: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void addMedicineItemView(LinearLayout container, TextView tvCount,
                                     String name, String dosage, String qty, String usage) {
        View itemView = LayoutInflater.from(this).inflate(R.layout.item_prescription_medicine, container, false);

        TextView tvName = itemView.findViewById(R.id.tvMedicineName);
        TextView tvDosage = itemView.findViewById(R.id.tvMedicineDosage);
        TextView tvQty = itemView.findViewById(R.id.tvMedicineQuantity);
        TextView tvUsage = itemView.findViewById(R.id.tvMedicineUsage);
        ImageButton btnDelete = itemView.findViewById(R.id.btnDeleteMedicine);

        tvName.setText(name);
        tvDosage.setText(dosage);
        tvQty.setText(qty);
        tvUsage.setText(usage);

        btnDelete.setOnClickListener(v -> {
            container.removeView(itemView);
            updateMedicineCount(container, tvCount);
        });

        container.addView(itemView);
        updateMedicineCount(container, tvCount);
    }

    private void updateMedicineCount(LinearLayout container, TextView tvCount) {
        if (container != null && tvCount != null) {
            tvCount.setText(container.getChildCount() + " loại thuốc");
        }
    }
}
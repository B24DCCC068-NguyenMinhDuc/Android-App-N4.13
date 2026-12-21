package com.carely.hospital;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.inputmethod.EditorInfo;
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

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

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
    private String patientDob;

    /** Tiền sử bệnh lấy từ medical_records (null = chưa tải). */
    private String medicalHistoryText;

    private String savedSymptoms = "";
    private String savedDiagnosis = "";
    private String savedTreatment = "";
    private String savedBloodPressure = "";
    private String savedHeartRate = "";
    private String savedAdvice = "";

    /** Tên thuốc đã từng kê trong hệ thống (để gợi ý khi tìm thuốc). */
    private final List<String> knownMedicineNames = new ArrayList<>();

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
        patientDob = getIntent().getStringExtra("date_of_birth");

        showExamStep();
        loadKnownMedicineNames();
    }

    private void loadKnownMedicineNames() {
        SupabaseClient.api().getMedicineNames("medicine_name", "medicine_name.asc", 1000)
                .enqueue(new Callback<>() {
                    @Override
                    public void onResponse(Call<List<JsonObject>> call, Response<List<JsonObject>> response) {
                        if (!response.isSuccessful() || response.body() == null) return;
                        Set<String> seen = new LinkedHashSet<>();
                        knownMedicineNames.clear();
                        for (JsonObject row : response.body()) {
                            if (!row.has("medicine_name") || row.get("medicine_name").isJsonNull()) continue;
                            String name = row.get("medicine_name").getAsString().trim();
                            if (!name.isEmpty() && seen.add(name.toLowerCase(Locale.ROOT))) {
                                knownMedicineNames.add(name);
                            }
                        }
                    }

                    @Override
                    public void onFailure(Call<List<JsonObject>> call, Throwable t) {
                        // Không có gợi ý thì bác sĩ vẫn nhập tên thuốc bằng tay được
                    }
                });
    }

    private List<String> findMedicineMatches(String keyword) {
        List<String> matches = new ArrayList<>();
        String k = keyword.toLowerCase(Locale.ROOT);
        for (String name : knownMedicineNames) {
            if (name.toLowerCase(Locale.ROOT).contains(k)) {
                matches.add(name);
                if (matches.size() >= 10) break;
            }
        }
        return matches;
    }

    private void openQuickAddWithName(LinearLayout layoutQuickAdd, EditText edtName, EditText edtDosage, String name) {
        if (layoutQuickAdd == null || edtName == null) return;
        layoutQuickAdd.setVisibility(View.VISIBLE);
        edtName.setText(name);
        if (edtDosage != null) edtDosage.requestFocus();
    }

    private void showExamStep() {
        setContentView(R.layout.activity_medical_exam);

        TextView tvDoctorInitialsHeader = findViewById(R.id.tvDoctorInitialsHeader);
        if (tvDoctorInitialsHeader != null) {
            // Tự tính từ họ tên để bỏ qua "BS." ở đầu
            String docInitials = DoctorProfileController.getInitials(sessionManager.getFullName());
            tvDoctorInitialsHeader.setText(docInitials);
            DoctorProfileController.fitAvatarText(tvDoctorInitialsHeader);
        }

        TextView tvExamPatientName = findViewById(R.id.tvExamPatientName);
        TextView tvExamPatientCode = findViewById(R.id.tvExamPatientCode);
        TextView tvExamPatientAgeGender = findViewById(R.id.tvExamPatientAgeGender);
        TextView tvExamPatientPhone = findViewById(R.id.tvExamPatientPhone);
        TextView tvExamAllergyBadge = findViewById(R.id.tvExamAllergyBadge);
        EditText edtExamReason = findViewById(R.id.edtExamReason);

        // Luôn ghi đè chữ mẫu trong layout bằng dữ liệu thật (hoặc thông báo "chưa cập nhật")
        if (tvExamPatientName != null) {
            tvExamPatientName.setText(!TextUtils.isEmpty(patientName) ? patientName : "Chưa rõ tên");
        }
        if (tvExamPatientCode != null) {
            if (!TextUtils.isEmpty(patientId)) {
                String shortCode = patientId.length() > 8 ? patientId.substring(0, 8).toUpperCase(Locale.ROOT) : patientId;
                tvExamPatientCode.setText("BN-" + shortCode);
            } else {
                tvExamPatientCode.setText("--");
            }
        }
        if (tvExamPatientAgeGender != null) {
            tvExamPatientAgeGender.setText(buildAgeGender());
        }
        if (tvExamPatientPhone != null) {
            tvExamPatientPhone.setText(!TextUtils.isEmpty(patientPhone) ? patientPhone : "Chưa cập nhật");
        }
        if (tvExamAllergyBadge != null) {
            tvExamAllergyBadge.setText(!TextUtils.isEmpty(patientAllergies)
                    ? "! " + patientAllergies
                    : "Không ghi nhận");
        }
        if (edtExamReason != null) {
            edtExamReason.setText(!TextUtils.isEmpty(examReason) ? examReason : "");
        }
        bindMedicalHistory();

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

    /** "45 tuổi · Nam" từ ngày sinh và giới tính; thiếu phần nào thì bỏ phần đó. */
    private String buildAgeGender() {
        int age = calculateAge(patientDob);
        String agePart = age >= 0 ? age + " tuổi" : "";
        String genderPart = !TextUtils.isEmpty(patientGender) ? patientGender : "";
        if (!agePart.isEmpty() && !genderPart.isEmpty()) return agePart + " · " + genderPart;
        if (!agePart.isEmpty()) return agePart;
        if (!genderPart.isEmpty()) return genderPart;
        return "Chưa cập nhật";
    }

    private int calculateAge(String dob) {
        if (TextUtils.isEmpty(dob)) return -1;
        try {
            String datePart = dob.length() >= 10 ? dob.substring(0, 10) : dob;
            Date birth = new SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(datePart);
            if (birth == null) return -1;
            Calendar b = Calendar.getInstance();
            b.setTime(birth);
            Calendar now = Calendar.getInstance();
            int age = now.get(Calendar.YEAR) - b.get(Calendar.YEAR);
            if (now.get(Calendar.DAY_OF_YEAR) < b.get(Calendar.DAY_OF_YEAR)) age--;
            return Math.max(age, 0);
        } catch (Exception e) {
            return -1;
        }
    }

    /** Hiện tiền sử bệnh: các chẩn đoán gần nhất trong medical_records của bệnh nhân. */
    private void bindMedicalHistory() {
        TextView tvHistory = findViewById(R.id.tvExamMedicalHistory);
        if (tvHistory == null) return;

        if (medicalHistoryText != null) {
            tvHistory.setText(medicalHistoryText);
            return;
        }
        if (TextUtils.isEmpty(patientId)) {
            tvHistory.setText("Chưa có dữ liệu");
            return;
        }

        tvHistory.setText("Đang tải...");
        SupabaseClient.api().getPatientMedicalHistoryRaw(
                "eq." + patientId,
                "diagnosis,created_at",
                "created_at.desc"
        ).enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<List<JsonObject>> call, Response<List<JsonObject>> response) {
                if (!response.isSuccessful() || response.body() == null) {
                    showHistory("Không tải được (" + response.code() + ")", false);
                    return;
                }
                Set<String> diagnoses = new LinkedHashSet<>();
                for (JsonObject rec : response.body()) {
                    if (rec.has("diagnosis") && !rec.get("diagnosis").isJsonNull()) {
                        String d = rec.get("diagnosis").getAsString().trim();
                        if (!d.isEmpty()) diagnoses.add(d);
                    }
                    if (diagnoses.size() >= 3) break;
                }
                showHistory(diagnoses.isEmpty() ? "Chưa có tiền sử khám" : TextUtils.join(", ", diagnoses), true);
            }

            @Override
            public void onFailure(Call<List<JsonObject>> call, Throwable t) {
                showHistory("Không tải được tiền sử", false);
            }
        });
    }

    private void showHistory(String text, boolean cache) {
        if (cache) medicalHistoryText = text;
        TextView tvHistory = findViewById(R.id.tvExamMedicalHistory);
        if (tvHistory != null) tvHistory.setText(text);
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
        EditText edtSearchMedicine = findViewById(R.id.edtSearchMedicine);
        EditText edtDoctorAdvice = findViewById(R.id.edtDoctorAdvice);

        if (edtDoctorAdvice != null && !savedAdvice.isEmpty()) {
            edtDoctorAdvice.setText(savedAdvice);
        }

        TextView tvPrescriptionPatientInfo = findViewById(R.id.tvPrescriptionPatientInfo);
        if (tvPrescriptionPatientInfo != null) {
            String name = !TextUtils.isEmpty(patientName) ? patientName : "Bệnh nhân";
            String meta = buildAgeGender();
            tvPrescriptionPatientInfo.setText("Chưa cập nhật".equals(meta) ? name : name + " · " + meta);
        }

        if (containerMedicines != null) {
            containerMedicines.removeAllViews();
            for (MedicineEntry entry : prescribedMedicines) {
                renderMedicineRow(containerMedicines, tvMedicineCount, entry);
            }
        }
        updateMedicineCount(tvMedicineCount);

        if (btnBackPrescription != null) {
            btnBackPrescription.setOnClickListener(v -> {
                // Giữ lại lời dặn khi quay về bước 1
                if (edtDoctorAdvice != null) savedAdvice = edtDoctorAdvice.getText().toString().trim();
                showExamStep();
            });
        }

        if (btnAddMedicineRow != null && layoutQuickAddMedicine != null) {
            btnAddMedicineRow.setOnClickListener(v -> {
                String keyword = edtSearchMedicine != null ? edtSearchMedicine.getText().toString().trim() : "";
                if (keyword.isEmpty()) {
                    boolean isVisible = layoutQuickAddMedicine.getVisibility() == View.VISIBLE;
                    layoutQuickAddMedicine.setVisibility(isVisible ? View.GONE : View.VISIBLE);
                    return;
                }

                List<String> matches = findMedicineMatches(keyword);
                boolean exactMatch = false;
                for (String m : matches) {
                    if (m.equalsIgnoreCase(keyword)) { exactMatch = true; break; }
                }
                if (matches.isEmpty()) {
                    openQuickAddWithName(layoutQuickAddMedicine, edtNewName, edtNewDosage, keyword);
                    edtSearchMedicine.setText("");
                    return;
                }

                List<String> options = new ArrayList<>(matches);
                if (!exactMatch) options.add("+ Thêm thuốc mới: " + keyword);
                new AlertDialog.Builder(this)
                        .setTitle("Chọn thuốc")
                        .setItems(options.toArray(new String[0]), (dialog, which) -> {
                            String chosen = which < matches.size() ? matches.get(which) : keyword;
                            openQuickAddWithName(layoutQuickAddMedicine, edtNewName, edtNewDosage, chosen);
                            edtSearchMedicine.setText("");
                        })
                        .setNegativeButton("Hủy", null)
                        .show();
            });
        }

        if (edtSearchMedicine != null && btnAddMedicineRow != null) {
            edtSearchMedicine.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
            edtSearchMedicine.setSingleLine(true);
            edtSearchMedicine.setOnEditorActionListener((tv, actionId, event) -> {
                if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_DONE) {
                    btnAddMedicineRow.performClick();
                    return true;
                }
                return false;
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
                savedAdvice = edtDoctorAdvice != null ? edtDoctorAdvice.getText().toString().trim() : "";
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
        // Phác đồ + lời dặn/hẹn tái khám (lưu cả khi không kê thuốc)
        String recordNotes = savedAdvice.isEmpty()
                ? savedTreatment
                : savedTreatment + "\n\nLời dặn & hẹn tái khám: " + savedAdvice;
        recordBody.addProperty("notes", recordNotes);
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
        prescriptionBody.addProperty("notes", savedAdvice.isEmpty() ? savedTreatment : savedAdvice);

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
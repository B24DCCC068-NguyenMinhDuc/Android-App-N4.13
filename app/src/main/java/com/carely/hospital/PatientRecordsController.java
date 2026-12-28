package com.carely.hospital;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.carely.hospital.data.model.MedicalRecord;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;

@SuppressLint("SetTextI18n")
public class PatientRecordsController {

    private final Activity activity;
    private List<MedicalRecord> patientRecords = new ArrayList<>();
    private List<JsonObject> patientRecordsRaw = new ArrayList<>();

    public PatientRecordsController(Activity activity) {
        this.activity = activity;
    }

    public void updateRecords(List<MedicalRecord> records) {
        this.patientRecords = records != null ? records : new ArrayList<>();
        bindMedicalRecordsList();
    }

    public void updateRecordsRaw(List<JsonObject> records) {
        this.patientRecordsRaw = records != null ? records : new ArrayList<>();
        bindMedicalRecordsListRaw();
    }

    private void bindMedicalRecordsListRaw() {
        LinearLayout container = activity.findViewById(R.id.containerMedicalRecords);
        TextView tvCount = activity.findViewById(R.id.tvMedicalHistoryCount);

        if (container == null) return;
        container.removeAllViews();

        if (tvCount != null) {
            tvCount.setText(patientRecordsRaw.size() + " lần khám");
        }

        if (!patientRecordsRaw.isEmpty()) {
            JsonObject latest = patientRecordsRaw.get(0);
            if (latest.has("vital_signs") && latest.get("vital_signs").isJsonObject()) {
                JsonObject vitals = latest.getAsJsonObject("vital_signs");
                String bp = getStr(vitals, "blood_pressure");
                if (bp.isEmpty()) bp = getStr(vitals, "bp");
                String hr = getStr(vitals, "heart_rate");
                String weight = getStr(vitals, "weight");

                TextView tvBp = activity.findViewById(R.id.tvMetricBloodPressure);
                TextView tvHr = activity.findViewById(R.id.tvMetricHeartRate);
                TextView tvWeight = activity.findViewById(R.id.tvMetricWeight);

                if (tvBp != null && !bp.isEmpty()) tvBp.setText(bp);
                if (tvHr != null && !hr.isEmpty()) tvHr.setText(hr);
                if (tvWeight != null && !weight.isEmpty()) tvWeight.setText(weight);
            }
        }

        if (patientRecordsRaw.isEmpty()) {
            TextView emptyView = new TextView(activity);
            emptyView.setText("Bạn chưa có lịch sử khám bệnh nào.");
            emptyView.setTextColor(activity.getColor(R.color.text_muted));
            emptyView.setPadding(0, 48, 0, 48);
            emptyView.setGravity(Gravity.CENTER);
            container.addView(emptyView);
            return;
        }

        for (JsonObject rec : patientRecordsRaw) {
            container.addView(createRawMedicalRecordCard(rec));
        }
    }

    private View createRawMedicalRecordCard(JsonObject rec) {
        LinearLayout card = new LinearLayout(activity);
        card.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_card);
        card.setPadding(36, 36, 36, 36);

        LinearLayout.LayoutParams marginLp = (LinearLayout.LayoutParams) card.getLayoutParams();
        marginLp.topMargin = 28;
        card.setLayoutParams(marginLp);

        String docName = "BS. Carely";
        if (rec.has("doctor") && rec.get("doctor").isJsonObject()) {
            JsonObject docObj = rec.getAsJsonObject("doctor");
            String name = getStr(docObj, "full_name");
            if (!name.isEmpty()) docName = name;
        }

        String diag = getStr(rec, "diagnosis");
        if (diag.isEmpty()) diag = "Chẩn đoán tổng quát";
        String symptoms = getStr(rec, "symptoms");
        String notes = getStr(rec, "notes");
        String createdAt = getStr(rec, "created_at");
        String dateDisplay = PatientProfileController.parseDateDisplay(createdAt);

        TextView tvDiagLabel = new TextView(activity);
        tvDiagLabel.setText("CHẨN ĐOÁN");
        tvDiagLabel.setTextSize(11f);
        tvDiagLabel.setTextColor(activity.getColor(R.color.text_muted));

        TextView tvDiag = new TextView(activity);
        tvDiag.setText(diag);
        tvDiag.setTextSize(16f);
        tvDiag.setTypeface(null, Typeface.BOLD);
        tvDiag.setTextColor(activity.getColor(R.color.text_primary));

        TextView tvDoc = new TextView(activity);
        tvDoc.setText("Bác sĩ: " + docName + " · " + dateDisplay);
        tvDoc.setTextSize(13f);
        tvDoc.setTextColor(activity.getColor(R.color.teal_dark));
        tvDoc.setPadding(0, 8, 0, 0);

        card.addView(tvDiagLabel);
        card.addView(tvDiag);
        card.addView(tvDoc);

        if (!symptoms.isEmpty()) {
            TextView tvSymp = new TextView(activity);
            tvSymp.setText("Triệu chứng: " + symptoms);
            tvSymp.setTextSize(13f);
            tvSymp.setTextColor(activity.getColor(R.color.text_primary));
            tvSymp.setPadding(0, 6, 0, 0);
            card.addView(tvSymp);
        }

        if (!notes.isEmpty()) {
            TextView tvNotes = new TextView(activity);
            tvNotes.setText("Lời dặn: " + notes);
            tvNotes.setTextSize(13f);
            tvNotes.setTextColor(activity.getColor(R.color.text_muted));
            tvNotes.setPadding(0, 6, 0, 0);
            card.addView(tvNotes);
        }

        if (rec.has("prescriptions") && rec.get("prescriptions").isJsonArray()) {
            JsonArray prescriptions = rec.getAsJsonArray("prescriptions");
            if (prescriptions.size() > 0) {
                LinearLayout presBox = new LinearLayout(activity);
                presBox.setOrientation(LinearLayout.VERTICAL);
                presBox.setBackgroundResource(R.drawable.bg_mint_card);
                presBox.setPadding(24, 20, 24, 20);

                LinearLayout.LayoutParams presLp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                presLp.topMargin = 16;
                presBox.setLayoutParams(presLp);

                TextView tvPresTitle = new TextView(activity);
                tvPresTitle.setText("💊 Đơn thuốc đã kê:");
                tvPresTitle.setTextSize(13f);
                tvPresTitle.setTypeface(null, Typeface.BOLD);
                tvPresTitle.setTextColor(activity.getColor(R.color.teal_dark));
                presBox.addView(tvPresTitle);

                for (JsonElement presEl : prescriptions) {
                    if (!presEl.isJsonObject()) continue;
                    JsonObject pres = presEl.getAsJsonObject();

                    String presNotes = getStr(pres, "notes");
                    if (!presNotes.isEmpty()) {
                        TextView tvPresNotes = new TextView(activity);
                        tvPresNotes.setText("Ghi chú đơn: " + presNotes);
                        tvPresNotes.setTextSize(12f);
                        tvPresNotes.setTextColor(activity.getColor(R.color.text_muted));
                        tvPresNotes.setPadding(0, 4, 0, 4);
                        presBox.addView(tvPresNotes);
                    }

                    if (pres.has("prescription_items") && pres.get("prescription_items").isJsonArray()) {
                        JsonArray items = pres.getAsJsonArray("prescription_items");
                        for (JsonElement itemEl : items) {
                            if (!itemEl.isJsonObject()) continue;
                            JsonObject item = itemEl.getAsJsonObject();

                            String medName = getStr(item, "medicine_name");
                            String dosage = getStr(item, "dosage");
                            String freq = getStr(item, "frequency");
                            String duration = getStr(item, "duration_days");

                            StringBuilder line = new StringBuilder("• ").append(medName);
                            if (!dosage.isEmpty()) line.append(" - ").append(dosage);
                            if (!freq.isEmpty()) line.append(" (").append(freq).append(")");
                            if (!duration.isEmpty()) line.append(" [").append(duration).append(" ngày]");

                            TextView tvItem = new TextView(activity);
                            tvItem.setText(line.toString());
                            tvItem.setTextSize(13f);
                            tvItem.setTextColor(activity.getColor(R.color.text_primary));
                            tvItem.setPadding(0, 6, 0, 2);
                            presBox.addView(tvItem);
                        }
                    }
                }
                card.addView(presBox);
            }
        }

        return card;
    }

    private String getStr(JsonObject obj, String key) {
        if (obj == null || !obj.has(key) || obj.get(key).isJsonNull()) return "";
        return obj.get(key).getAsString();
    }

    private void bindMedicalRecordsList() {
        LinearLayout container = activity.findViewById(R.id.containerMedicalRecords);
        TextView tvCount = activity.findViewById(R.id.tvMedicalHistoryCount);

        if (container == null) return;
        container.removeAllViews();

        if (tvCount != null) {
            tvCount.setText(patientRecords.size() + " lần khám");
        }

        if (!patientRecords.isEmpty()) {
            MedicalRecord latest = patientRecords.get(0);
            if (latest.getVitalSigns() != null) {
                Object bp = latest.getVitalSigns().get("blood_pressure");
                Object hr = latest.getVitalSigns().get("heart_rate");
                Object weight = latest.getVitalSigns().get("weight");

                TextView tvBp = activity.findViewById(R.id.tvMetricBloodPressure);
                TextView tvHr = activity.findViewById(R.id.tvMetricHeartRate);
                TextView tvWeight = activity.findViewById(R.id.tvMetricWeight);

                if (tvBp != null && bp != null) tvBp.setText(String.valueOf(bp));
                if (tvHr != null && hr != null) tvHr.setText(String.valueOf(hr));
                if (tvWeight != null && weight != null) tvWeight.setText(String.valueOf(weight));
            }
        }

        if (patientRecords.isEmpty()) {
            TextView emptyView = new TextView(activity);
            emptyView.setText("Bạn chưa có lịch sử khám bệnh nào.");
            emptyView.setTextColor(activity.getColor(R.color.text_muted));
            emptyView.setPadding(0, 48, 0, 48);
            emptyView.setGravity(Gravity.CENTER);
            container.addView(emptyView);
            return;
        }

        for (MedicalRecord rec : patientRecords) {
            container.addView(createMedicalRecordCard(rec));
        }
    }

    private View createMedicalRecordCard(MedicalRecord rec) {
        LinearLayout card = new LinearLayout(activity);
        card.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_card);
        card.setPadding(36, 36, 36, 36);

        LinearLayout.LayoutParams marginLp = (LinearLayout.LayoutParams) card.getLayoutParams();
        marginLp.topMargin = 28;
        card.setLayoutParams(marginLp);

        String docName = (rec.getDoctor() != null && rec.getDoctor().getFullName() != null && !rec.getDoctor().getFullName().trim().isEmpty())
                ? rec.getDoctor().getFullName()
                : "BS. Carely";
        String diag = rec.getDiagnosis() != null ? rec.getDiagnosis() : "Chẩn đoán tổng quát";
        String notes = rec.getNotes() != null ? rec.getNotes() : "";
        String dateDisplay = PatientProfileController.parseDateDisplay(rec.getCreatedAt());

        TextView tvDiagLabel = new TextView(activity);
        tvDiagLabel.setText("CHẨN ĐOÁN");
        tvDiagLabel.setTextSize(11f);
        tvDiagLabel.setTextColor(activity.getColor(R.color.text_muted));

        TextView tvDiag = new TextView(activity);
        tvDiag.setText(diag);
        tvDiag.setTextSize(16f);
        tvDiag.setTypeface(null, Typeface.BOLD);
        tvDiag.setTextColor(activity.getColor(R.color.text_primary));

        TextView tvDoc = new TextView(activity);
        tvDoc.setText("Bác sĩ: " + docName + " · " + dateDisplay);
        tvDoc.setTextSize(13f);
        tvDoc.setTextColor(activity.getColor(R.color.teal_dark));
        tvDoc.setPadding(0, 8, 0, 0);

        card.addView(tvDiagLabel);
        card.addView(tvDiag);
        card.addView(tvDoc);

        if (!notes.isEmpty()) {
            TextView tvNotes = new TextView(activity);
            tvNotes.setText("Lời dặn: " + notes);
            tvNotes.setTextSize(13f);
            tvNotes.setTextColor(activity.getColor(R.color.text_muted));
            tvNotes.setPadding(0, 8, 0, 0);
            card.addView(tvNotes);
        }

        // [TODO] Chưa render đơn thuốc (prescriptions / prescription_items)

        return card;
    }
}

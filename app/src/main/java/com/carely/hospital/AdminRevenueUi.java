package com.carely.hospital;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.carely.hospital.data.api.SupabaseClient;
import com.google.gson.JsonObject;

import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AdminRevenueUi {

    private static List<JsonObject> loadedInvoices = new ArrayList<>();

    public static void bind(
            Activity activity,
            View root,
            Runnable onBack) {

        View backButton = root.findViewById(R.id.revenueBack);
        if (backButton != null) {
            backButton.setOnClickListener(v -> {
                if (onBack != null) onBack.run();
            });
        }

        View notification = root.findViewById(R.id.revenueNotification);
        if (notification != null) {
            notification.setOnClickListener(v ->
                    Toast.makeText(activity, "Chưa có thông báo mới", Toast.LENGTH_SHORT).show()
            );
        }

        View avatar = root.findViewById(R.id.revenueAvatar);
        if (avatar != null) {
            avatar.setOnClickListener(v ->
                    Toast.makeText(activity, "Tài khoản quản trị viên", Toast.LENGTH_SHORT).show()
            );
        }

        View monthButton = root.findViewById(R.id.revenueMonthFilter);
        TextView monthLabel = root.findViewById(R.id.revenueMonthText);
        if (monthButton != null && monthLabel != null) {
            monthButton.setOnClickListener(v -> {
                String[] months = {"Tháng 6, 2024", "Tất cả các tháng"};
                new AlertDialog.Builder(activity)
                        .setTitle("Chọn tháng thống kê")
                        .setItems(months, (dialog, which) -> {
                            monthLabel.setText(months[which] + "   ▾");
                            loadInvoicesFromSupabase(activity, root);
                        })
                        .show();
            });
        }

        loadInvoicesFromSupabase(activity, root);
    }

    private static void loadInvoicesFromSupabase(Activity activity, View root) {
        SupabaseClient.api().getInvoicesRaw("*,patient:patients(*)", "created_at.desc")
                .enqueue(new Callback<>() {
                    @Override
                    public void onResponse(Call<List<JsonObject>> call, Response<List<JsonObject>> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            loadedInvoices = response.body();
                        } else {
                            loadedInvoices = new ArrayList<>();
                        }
                        renderRevenueData(activity, root);
                    }

                    @Override
                    public void onFailure(Call<List<JsonObject>> call, Throwable t) {
                        loadedInvoices = new ArrayList<>();
                        renderRevenueData(activity, root);
                    }
                });
    }

    private static void renderRevenueData(Activity activity, View root) {
        LinearLayout container = root.findViewById(R.id.containerAdminInvoices);
        TextView tvTotalIncome = root.findViewById(R.id.revenueTotalIncome);
        TextView tvTotalExpense = root.findViewById(R.id.revenueTotalExpense);

        double totalPaid = 0;
        double totalUnpaid = 0;

        for (JsonObject inv : loadedInvoices) {
            double amt = 0;
            if (inv.has("total_amount") && !inv.get("total_amount").isJsonNull()) {
                amt = inv.get("total_amount").getAsDouble();
            } else {
                double exam = inv.has("examination_fee") && !inv.get("examination_fee").isJsonNull() ? inv.get("examination_fee").getAsDouble() : 0;
                double med = inv.has("medicine_fee") && !inv.get("medicine_fee").isJsonNull() ? inv.get("medicine_fee").getAsDouble() : 0;
                amt = exam + med;
            }

            String status = getStr(inv, "payment_status");
            if ("paid".equalsIgnoreCase(status)) {
                totalPaid += amt;
            } else {
                totalUnpaid += amt;
            }
        }

        DecimalFormat df = new DecimalFormat("#,###");
        if (tvTotalIncome != null) {
            tvTotalIncome.setText(totalPaid > 0 ? df.format(totalPaid) + "đ" : "0đ");
        }

        if (tvTotalExpense != null) {
            tvTotalExpense.setText(totalUnpaid > 0 ? df.format(totalUnpaid) + "đ" : "0đ");
        }

        if (container == null) return;
        container.removeAllViews();

        if (loadedInvoices.isEmpty()) {
            TextView empty = new TextView(activity);
            empty.setText("Chưa có hóa đơn nào.");
            empty.setTextColor(activity.getColor(R.color.text_muted));
            empty.setPadding(0, 32, 0, 32);
            empty.setGravity(Gravity.CENTER);
            container.addView(empty);
            return;
        }

        for (int i = 0; i < loadedInvoices.size(); i++) {
            JsonObject inv = loadedInvoices.get(i);
            View itemView = createInvoiceItemView(activity, root, inv, i > 0);
            container.addView(itemView);
        }
    }

    private static View createInvoiceItemView(Activity activity, View root, JsonObject inv, boolean addDivider) {
        LinearLayout wrapper = new LinearLayout(activity);
        wrapper.setOrientation(LinearLayout.VERTICAL);

        if (addDivider) {
            View divider = new View(activity);
            divider.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 1));
            divider.setBackgroundColor(activity.getColor(R.color.line));
            wrapper.addView(divider);
        }

        LinearLayout row = new LinearLayout(activity);
        row.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 144));
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setClickable(true);
        row.setFocusable(true);

        String id = getStr(inv, "id");
        String code = id.length() > 8 ? "HĐ-" + id.substring(0, 8).toUpperCase(Locale.ROOT) : "HĐ-" + id;

        String patientName = "Bệnh nhân Carely";
        if (inv.has("patient") && inv.get("patient").isJsonObject()) {
            JsonObject patObj = inv.getAsJsonObject("patient");
            String name = getStr(patObj, "full_name");
            if (!name.isEmpty()) patientName = name;
        }

        double amt = 0;
        if (inv.has("total_amount") && !inv.get("total_amount").isJsonNull()) {
            amt = inv.get("total_amount").getAsDouble();
        }

        String status = getStr(inv, "payment_status");
        boolean isPaid = "paid".equalsIgnoreCase(status);

        LinearLayout info = new LinearLayout(activity);
        info.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        info.setOrientation(LinearLayout.VERTICAL);

        TextView tvCode = new TextView(activity);
        tvCode.setText(code);
        tvCode.setTextSize(10f);
        tvCode.setTextColor(activity.getColor(R.color.text_muted));

        TextView tvName = new TextView(activity);
        tvName.setText(patientName);
        tvName.setTextSize(13f);
        tvName.setTypeface(null, Typeface.BOLD);
        tvName.setTextColor(activity.getColor(R.color.text_primary));
        tvName.setPadding(0, 4, 0, 0);

        info.addView(tvCode);
        info.addView(tvName);

        LinearLayout side = new LinearLayout(activity);
        side.setLayoutParams(new LinearLayout.LayoutParams(220, LinearLayout.LayoutParams.WRAP_CONTENT));
        side.setOrientation(LinearLayout.VERTICAL);

        DecimalFormat df = new DecimalFormat("#,###");
        TextView tvAmount = new TextView(activity);
        tvAmount.setText(df.format(amt) + "đ");
        tvAmount.setTextSize(14f);
        tvAmount.setTypeface(null, Typeface.BOLD);
        tvAmount.setGravity(Gravity.END);
        tvAmount.setTextColor(activity.getColor(R.color.text_primary));

        TextView tvStatus = new TextView(activity);
        tvStatus.setText(isPaid ? "Đã thanh toán" : "Chưa thu");
        tvStatus.setTextSize(11f);
        tvStatus.setGravity(Gravity.CENTER);
        tvStatus.setPadding(0, 8, 0, 8);
        tvStatus.setBackgroundResource(isPaid ? R.drawable.bg_appt_confirmed : R.drawable.bg_chip_unselected);
        tvStatus.setTextColor(activity.getColor(isPaid ? R.color.teal : R.color.amber));

        side.addView(tvAmount);
        side.addView(tvStatus);

        row.addView(info);
        row.addView(side);

        final String finalPatientName = patientName;
        final double finalAmt = amt;
        final boolean finalIsPaid = isPaid;
        row.setOnClickListener(v -> showInvoiceDialog(activity, root, inv, code, finalPatientName, finalAmt, finalIsPaid));

        wrapper.addView(row);
        return wrapper;
    }

    private static void showInvoiceDialog(
            Activity activity,
            View root,
            JsonObject inv,
            String code,
            String patient,
            double amount,
            boolean isPaid) {

        DecimalFormat df = new DecimalFormat("#,###");
        String message = "Mã hóa đơn: " + code
                + "\n\nBệnh nhân: " + patient
                + "\n\nTổng tiền: " + df.format(amount) + " VNĐ"
                + "\n\nTrạng thái: " + (isPaid ? "Đã thanh toán" : "Chưa thu tiền");

        AlertDialog.Builder builder = new AlertDialog.Builder(activity)
                .setTitle("Chi tiết hóa đơn " + code)
                .setMessage(message)
                .setNegativeButton("Đóng", null);

        if (!isPaid) {
            builder.setPositiveButton("Xác nhận đã thanh toán", (dialog, which) -> {
                updatePaymentStatusToPaid(activity, root, inv);
            });
        }

        builder.show();
    }

    private static void updatePaymentStatusToPaid(Activity activity, View root, JsonObject inv) {
        String id = getStr(inv, "id");
        if (id.isEmpty()) return;

        JsonObject body = new JsonObject();
        body.addProperty("payment_status", "paid");
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US);
        body.addProperty("paid_at", sdf.format(new Date()));

        SupabaseClient.api().updateInvoicePaymentStatus("eq." + id, body).enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                if (response.isSuccessful()) {
                    Toast.makeText(activity, "🎉 Đã cập nhật trạng thái thanh toán!", Toast.LENGTH_SHORT).show();
                    inv.addProperty("payment_status", "paid");
                    renderRevenueData(activity, root);
                } else {
                    Toast.makeText(activity, "Không thể cập nhật: " + response.code(), Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                Toast.makeText(activity, "Lỗi kết nối: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private static String getStr(JsonObject obj, String key) {
        if (obj == null || !obj.has(key) || obj.get(key).isJsonNull()) return "";
        return obj.get(key).getAsString();
    }
}


package com.carely.hospital;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.carely.hospital.data.api.SupabaseClient;
import com.carely.hospital.data.model.Invoice;
import com.carely.hospital.data.model.Patient;
import com.google.gson.JsonObject;

import java.math.RoundingMode;
import java.text.NumberFormat;
import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AdminInvoicesActivity extends BaseActivity {

    private static final int TEAL = 0xFF0D9488;
    private static final int DARK = 0xFF172F34;
    private static final int MUTED = 0xFF718096;
    private static final int BORDER = 0xFFE4ECEA;
    private static final int SOFT = 0xFFEAF6F2;

    private final List<Invoice> invoices =
            new ArrayList<>();

    private final Map<String, String> patientNames =
            new HashMap<>();

    private LinearLayout invoiceList;
    private TextView dateButton;
    private TextView statusButton;
    private TextView countView;
    private TextView emptyView;
    private TextView errorView;
    private ProgressBar loadingView;

    private String selectedDate = "";
    private String selectedStatus = "all";

    private boolean loaded = false;
    private boolean savingPayment = false;
    private int requestVersion = 0;

    // =====================================
    // 1. KHOI TAO UC24 VA UC25
    // =====================================

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.content_admin_invoices);

        invoiceList = findViewById(R.id.invoiceList);
        dateButton = findViewById(R.id.invoiceFilterDate);
        statusButton = findViewById(R.id.invoiceFilterStatus);
        countView = findViewById(R.id.invoiceCount);
        emptyView = findViewById(R.id.invoiceEmpty);
        errorView = findViewById(R.id.invoiceError);
        loadingView = findViewById(R.id.invoiceLoading);

        findViewById(R.id.invoiceBack)
                .setOnClickListener(v -> finish());

        dateButton.setOnClickListener(
                v -> chooseDate()
        );

        statusButton.setOnClickListener(
                v -> chooseStatus()
        );

        findViewById(R.id.invoiceClearFilters)
                .setOnClickListener(v -> clearFilters());

        findViewById(R.id.invoiceRefresh)
                .setOnClickListener(v -> loadInvoices());

        errorView.setOnClickListener(
                v -> loadInvoices()
        );

        loadInvoices();
    }

    // =====================================
    // 2. TAI HOA DON TU SUPABASE
    // =====================================

    private void loadInvoices() {

        final int request = ++requestVersion;

        loaded = false;
        invoices.clear();
        invoiceList.removeAllViews();

        loadingView.setVisibility(View.VISIBLE);
        emptyView.setVisibility(View.GONE);
        errorView.setVisibility(View.GONE);

        countView.setText("Đang tải...");

        SupabaseClient.getInstance()
                .getApi()
                .getAllInvoices("*")
                .enqueue(new Callback<List<Invoice>>() {

                    @Override
                    public void onResponse(
                            Call<List<Invoice>> call,
                            Response<List<Invoice>> response
                    ) {

                        if (!isActive(request)) return;

                        loadingView.setVisibility(View.GONE);

                        if (!response.isSuccessful()
                                || response.body() == null) {

                            showError(
                                    "Không tải được hóa đơn (HTTP "
                                            + response.code()
                                            + "). Nhấn để thử lại."
                            );
                            return;
                        }

                        invoices.clear();

                        for (Invoice invoice : response.body()) {
                            if (invoice != null) {
                                invoices.add(invoice);
                            }
                        }

                        invoices.sort((a, b) -> {

                            String dateA =
                                    safeDate(a.getCreatedAt());

                            String dateB =
                                    safeDate(b.getCreatedAt());

                            return dateB.compareTo(dateA);
                        });

                        loaded = true;
                        renderInvoices();
                    }

                    @Override
                    public void onFailure(
                            Call<List<Invoice>> call,
                            Throwable error
                    ) {

                        if (!isActive(request)) return;

                        loadingView.setVisibility(View.GONE);

                        showError(
                                "Không thể kết nối Supabase. "
                                        + "Kiểm tra Internet và thử lại."
                        );
                    }
                });

        loadPatients(request);
    }

    // =====================================
    // 3. TAI TEN BENH NHAN
    // =====================================

    private void loadPatients(int request) {

        SupabaseClient.getInstance()
                .getApi()
                .getAllPatients(
                        "id,profile_id,full_name",
                        "full_name.asc"
                )
                .enqueue(new Callback<List<Patient>>() {

                    @Override
                    public void onResponse(
                            Call<List<Patient>> call,
                            Response<List<Patient>> response
                    ) {

                        if (!isActive(request)
                                || !response.isSuccessful()
                                || response.body() == null) {
                            return;
                        }

                        patientNames.clear();

                        for (Patient patient : response.body()) {

                            if (patient == null) continue;

                            String name = patient.getFullName();

                            if (name == null
                                    || name.trim().isEmpty()) {
                                continue;
                            }

                            if (patient.getId() != null) {
                                patientNames.put(
                                        patient.getId(),
                                        name
                                );
                            }

                            if (patient.getProfileId() != null) {
                                patientNames.put(
                                        patient.getProfileId(),
                                        name
                                );
                            }
                        }

                        if (loaded) {
                            renderInvoices();
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<List<Patient>> call,
                            Throwable error
                    ) {
                        // Hoa don van hien thi khi loi tai ten
                    }
                });
    }

    // =====================================
    // 4. LOC THEO NGAY
    // =====================================

    private void chooseDate() {

        String[] options = {
                "Tất cả ngày",
                "Chọn ngày lập hóa đơn"
        };

        new AlertDialog.Builder(this)
                .setTitle("Lọc hóa đơn theo ngày")
                .setItems(options, (dialog, which) -> {

                    if (which == 0) {

                        selectedDate = "";
                        dateButton.setText("Tất cả ngày ▾");
                        renderInvoices();
                        return;
                    }

                    Calendar calendar =
                            Calendar.getInstance();

                    new DatePickerDialog(
                            this,
                            (picker, year, month, day) -> {

                                selectedDate = String.format(
                                        Locale.ROOT,
                                        "%04d-%02d-%02d",
                                        year,
                                        month + 1,
                                        day
                                );

                                dateButton.setText(
                                        String.format(
                                                Locale.ROOT,
                                                "%02d/%02d/%04d ▾",
                                                day,
                                                month + 1,
                                                year
                                        )
                                );

                                renderInvoices();
                            },
                            calendar.get(Calendar.YEAR),
                            calendar.get(Calendar.MONTH),
                            calendar.get(Calendar.DAY_OF_MONTH)
                    ).show();
                })
                .show();
    }

    // =====================================
    // 5. LOC THEO TRANG THAI
    // =====================================

    private void chooseStatus() {

        String[] labels = {
                "Tất cả trạng thái",
                "Đã thanh toán",
                "Chưa thanh toán"
        };

        String[] values = {
                "all",
                "paid",
                "unpaid"
        };

        int index = 0;

        if ("paid".equals(selectedStatus)) {
            index = 1;
        } else if ("unpaid".equals(selectedStatus)) {
            index = 2;
        }

        new AlertDialog.Builder(this)
                .setTitle("Trạng thái thanh toán")
                .setSingleChoiceItems(
                        labels,
                        index,
                        (dialog, which) -> {

                            selectedStatus = values[which];

                            statusButton.setText(
                                    labels[which] + " ▾"
                            );

                            dialog.dismiss();
                            renderInvoices();
                        }
                )
                .setNegativeButton("Đóng", null)
                .show();
    }

    private void clearFilters() {

        selectedDate = "";
        selectedStatus = "all";

        dateButton.setText("Tất cả ngày ▾");

        statusButton.setText(
                "Tất cả trạng thái ▾"
        );

        renderInvoices();
    }

    // =====================================
    // 6. KIEM TRA BO LOC
    // =====================================

    private boolean matches(Invoice invoice) {

        if (!selectedDate.isEmpty()) {

            String date = dateKey(
                    invoice.getCreatedAt()
            );

            if (!selectedDate.equals(date)) {
                return false;
            }
        }

        if (!"all".equals(selectedStatus)) {

            String status = normalizeStatus(
                    invoice.getPaymentStatus()
            );

            if (!selectedStatus.equals(status)) {
                return false;
            }
        }

        return true;
    }

    // =====================================
    // 7. HIEN THI DANH SACH
    // =====================================

    private void renderInvoices() {

        if (!loaded || isFinishing() || isDestroyed()) {
            return;
        }

        invoiceList.removeAllViews();

        int displayed = 0;

        for (Invoice invoice : invoices) {

            if (!matches(invoice)) continue;

            invoiceList.addView(
                    createInvoiceCard(invoice)
            );

            displayed++;
        }

        countView.setText(displayed + " hóa đơn");

        emptyView.setVisibility(
                displayed == 0
                        ? View.VISIBLE
                        : View.GONE
        );

        if (displayed == 0) {

            emptyView.setText(
                    invoices.isEmpty()
                            ? "Chưa có hóa đơn trong hệ thống."
                            : "Không có hóa đơn phù hợp."
            );
        }
    }

    // =====================================
    // 8. CARD HOA DON
    // =====================================

    private View createInvoiceCard(Invoice invoice) {

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);

        card.setPadding(
                dp(15),
                dp(14),
                dp(15),
                dp(14)
        );

        card.setBackground(
                rounded(Color.WHITE, BORDER, 14)
        );

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        cardParams.topMargin = dp(10);
        card.setLayoutParams(cardParams);

        // Ma hoa don + trang thai
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        TextView code = text(
                "HĐ · " + shortId(invoice.getId()),
                12,
                MUTED,
                false
        );

        top.addView(
                code,
                new LinearLayout.LayoutParams(
                        0,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        1f
                )
        );

        String status = invoice.getPaymentStatus();

        TextView chip = text(
                statusLabel(status),
                11,
                statusColor(status),
                true
        );

        chip.setPadding(
                dp(9),
                dp(6),
                dp(9),
                dp(6)
        );

        chip.setBackground(
                rounded(
                        statusBackground(status),
                        statusBackground(status),
                        12
                )
        );

        top.addView(chip);
        card.addView(top);

        // Benh nhan
        addText(
                card,
                patientName(invoice.getPatientId()),
                16,
                DARK,
                true,
                14
        );

        addText(
                card,
                "Ngày lập: "
                        + displayDate(invoice.getCreatedAt()),
                12,
                MUTED,
                false,
                7
        );

        // Tong tien VNĐ
        addText(
                card,
                formatMoney(invoice.getTotalAmount()),
                20,
                TEAL,
                true,
                10
        );

        TextView detail = text(
                "Xem chi tiết hóa đơn ›",
                13,
                TEAL,
                true
        );

        detail.setGravity(Gravity.CENTER);

        detail.setBackground(
                rounded(SOFT, SOFT, 10)
        );

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(43)
                );

        params.topMargin = dp(14);

        card.addView(detail, params);

        View.OnClickListener open =
                v -> showInvoiceDetails(invoice);

        detail.setOnClickListener(open);
        card.setOnClickListener(open);

        return card;
    }

    // =====================================
    // 9. POPUP CHI TIET HOA DON
    // =====================================

    private void showInvoiceDetails(Invoice invoice) {

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);

        content.setPadding(
                dp(20),
                dp(20),
                dp(20),
                dp(18)
        );

        content.setBackground(
                rounded(Color.WHITE, Color.WHITE, 18)
        );

        addText(
                content,
                "CARELY HOSPITAL",
                11,
                TEAL,
                true,
                0
        );

        addText(
                content,
                "Chi tiết hóa đơn",
                21,
                DARK,
                true,
                7
        );

        String status = invoice.getPaymentStatus();

        TextView statusView = text(
                statusLabel(status),
                12,
                statusColor(status),
                true
        );

        statusView.setPadding(
                dp(12),
                dp(8),
                dp(12),
                dp(8)
        );

        statusView.setBackground(
                rounded(
                        statusBackground(status),
                        statusBackground(status),
                        12
                )
        );

        LinearLayout.LayoutParams statusParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        statusParams.topMargin = dp(12);
        content.addView(statusView, statusParams);

        // Thong tin hoa don
        section(content, "THÔNG TIN HÓA ĐƠN");

        detailField(
                content,
                "Mã hóa đơn",
                safe(invoice.getId())
        );

        detailField(
                content,
                "Bệnh nhân",
                patientName(invoice.getPatientId())
        );

        detailField(
                content,
                "Ngày lập",
                displayDate(invoice.getCreatedAt())
        );

        detailField(
                content,
                "Mã lịch hẹn",
                safe(invoice.getAppointmentId())
        );

        // Vien phi
        section(content, "CHI TIẾT VIỆN PHÍ");

        detailField(
                content,
                "Phí khám",
                formatMoney(invoice.getExaminationFee())
        );

        detailField(
                content,
                "Phí thuốc",
                formatMoney(invoice.getMedicineFee())
        );

        TextView totalText = text(
                "Tổng tiền: "
                        + formatMoney(invoice.getTotalAmount()),
                18,
                TEAL,
                true
        );

        totalText.setPadding(
                dp(12),
                dp(13),
                dp(12),
                dp(13)
        );

        totalText.setBackground(
                rounded(SOFT, SOFT, 12)
        );

        LinearLayout.LayoutParams totalParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        totalParams.topMargin = dp(15);
        content.addView(totalText, totalParams);

        // Thanh toan
        section(content, "THÔNG TIN THANH TOÁN");

        detailField(
                content,
                "Trạng thái",
                statusLabel(invoice.getPaymentStatus())
        );

        detailField(
                content,
                "Phương thức",
                methodLabel(invoice.getPaymentMethod())
        );

        detailField(
                content,
                "Ngày thanh toán",
                displayDate(invoice.getPaidAt())
        );

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.addView(content);

        AlertDialog.Builder builder =
                new AlertDialog.Builder(this)
                        .setView(scroll)
                        .setPositiveButton("Đóng", null);

        // UC25: Chi hoa don chua thanh toan moi duoc thu
        if (isUnpaid(status) && !savingPayment) {

            builder.setNeutralButton(
                    "Xác nhận thanh toán",
                    (dialog, which) ->
                            showPaymentDialog(invoice)
            );
        }

        AlertDialog dialog = builder.create();
        dialog.show();

        Window window = dialog.getWindow();

        if (window != null) {

            int width = Math.min(
                    getResources().getDisplayMetrics()
                            .widthPixels - dp(28),
                    dp(430)
            );

            int height = (int) (
                    getResources().getDisplayMetrics()
                            .heightPixels * 0.80f
            );

            window.setLayout(width, height);
        }
    }

    // =====================================
    // 10. UC25 - CHON PHUONG THUC
    // =====================================

    private void showPaymentDialog(Invoice invoice) {

        if (savingPayment) {
            toast("Đang xử lý thanh toán khác.");
            return;
        }

        if (!isUnpaid(invoice.getPaymentStatus())) {

            toast(
                    "Hóa đơn không ở trạng thái chưa thanh toán."
            );
            return;
        }

        String invoiceId = invoice.getId();

        if (invoiceId == null ||
                invoiceId.trim().isEmpty()) {

            toast("Không tìm thấy mã hóa đơn.");
            return;
        }

        Double total = invoice.getTotalAmount();

        if (total == null ||
                !Double.isFinite(total) ||
                total <= 0) {

            toast(
                    "Số tiền hóa đơn không hợp lệ. "
                            + "Kiểm tra dữ liệu trước khi thu."
            );
            return;
        }

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);

        content.setPadding(
                dp(22),
                dp(10),
                dp(22),
                dp(12)
        );

        addText(
                content,
                "Mã hóa đơn: " + shortId(invoiceId),
                13,
                MUTED,
                false,
                0
        );

        addText(
                content,
                "Số tiền cần thanh toán",
                13,
                MUTED,
                false,
                14
        );

        addText(
                content,
                formatMoney(total),
                23,
                TEAL,
                true,
                5
        );

        addText(
                content,
                "Phương thức thanh toán",
                15,
                DARK,
                true,
                18
        );

        RadioGroup group = new RadioGroup(this);
        group.setOrientation(RadioGroup.VERTICAL);

        String[] labels = {
                "Tiền mặt",
                "Chuyển khoản ngân hàng",
                "Thẻ ngân hàng"
        };

        String[] values = {
                "cash",
                "bank_transfer",
                "card"
        };

        RadioButton[] buttons = new RadioButton[3];

        for (int i = 0; i < labels.length; i++) {

            RadioButton button = new RadioButton(this);

            button.setId(View.generateViewId());
            button.setText(labels[i]);
            button.setTextColor(DARK);
            button.setTextSize(15);

            button.setPadding(
                    0,
                    dp(7),
                    0,
                    dp(7)
            );

            group.addView(button);
            buttons[i] = button;
        }

        LinearLayout.LayoutParams groupParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        groupParams.topMargin = dp(10);
        content.addView(group, groupParams);

        TextView note = text(
                "Chỉ xác nhận khi đã thực sự nhận đủ tiền. "
                        + "Thao tác sẽ cập nhật dữ liệu Supabase.",
                12,
                MUTED,
                false
        );

        LinearLayout.LayoutParams noteParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        noteParams.topMargin = dp(12);
        content.addView(note, noteParams);

        AlertDialog dialog =
                new AlertDialog.Builder(this)
                        .setTitle("Xác nhận thu viện phí")
                        .setView(content)
                        .setNegativeButton("Hủy", null)
                        .setPositiveButton("Tiếp tục", null)
                        .create();

        dialog.setOnShowListener(ignored -> {

            dialog.getButton(
                    AlertDialog.BUTTON_POSITIVE
            ).setOnClickListener(v -> {

                if (savingPayment) return;

                int checkedId =
                        group.getCheckedRadioButtonId();

                String method = null;

                for (int i = 0; i < buttons.length; i++) {

                    if (buttons[i].getId() == checkedId) {

                        method = values[i];
                        break;
                    }
                }

                if (method == null) {

                    toast(
                            "Vui lòng chọn phương thức thanh toán."
                    );
                    return;
                }

                final String chosenMethod = method;

                new AlertDialog.Builder(this)
                        .setTitle("Xác nhận đã nhận tiền?")
                        .setMessage(
                                "Hóa đơn: "
                                        + shortId(invoiceId)
                                        + "\nSố tiền: "
                                        + formatMoney(total)
                                        + "\nPhương thức: "
                                        + methodLabel(chosenMethod)
                                        + "\n\nBạn xác nhận đã "
                                        + "nhận đầy đủ số tiền này?"
                        )
                        .setNegativeButton(
                                "Quay lại",
                                null
                        )
                        .setPositiveButton(
                                "Ghi nhận",
                                (confirm, which) ->
                                        savePayment(
                                                invoice,
                                                chosenMethod,
                                                dialog
                                        )
                        )
                        .show();
            });
        });

        dialog.show();
    }

    // =====================================
    // 11. UC25 - LUU THANH TOAN SUPABASE
    // =====================================

    private void savePayment(
            Invoice invoice,
            String method,
            AlertDialog paymentDialog
    ) {

        if (savingPayment) return;

        String id = invoice.getId();

        if (id == null || id.trim().isEmpty()) {
            toast("Mã hóa đơn không hợp lệ.");
            return;
        }

        String oldStatus = invoice.getPaymentStatus();

        if (!isUnpaid(oldStatus)) {
            toast("Trạng thái hóa đơn không hợp lệ.");
            return;
        }

        savingPayment = true;

        TextView positive =
                paymentDialog.getButton(
                        AlertDialog.BUTTON_POSITIVE
                );

        TextView negative =
                paymentDialog.getButton(
                        AlertDialog.BUTTON_NEGATIVE
                );

        positive.setEnabled(false);
        negative.setEnabled(false);

        paymentDialog.setCancelable(false);
        positive.setText("Đang lưu...");

        JsonObject body = new JsonObject();

        body.addProperty(
                "payment_status",
                "paid"
        );

        body.addProperty(
                "payment_method",
                method
        );

        SimpleDateFormat utc =
                new SimpleDateFormat(
                        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
                        Locale.US
                );

        utc.setTimeZone(
                TimeZone.getTimeZone("UTC")
        );

        body.addProperty(
                "paid_at",
                utc.format(new Date())
        );

        // Loc theo ID va trang thai cu.
        // Chi 1 yeu cau duoc phep doi trang thai.
        String expectedStatus =
                oldStatus.trim().toLowerCase(Locale.ROOT);

        SupabaseClient.getInstance()
                .getApi()
                .confirmInvoicePayment(
                        "eq." + id,
                        "eq." + expectedStatus,
                        body
                )
                .enqueue(
                        new Callback<List<JsonObject>>() {

                            @Override
                            public void onResponse(
                                    Call<List<JsonObject>> call,
                                    Response<List<JsonObject>> response
                            ) {

                                if (isFinishing() || isDestroyed()) {
                                    return;
                                }

                                savingPayment = false;

                                positive.setEnabled(true);
                                negative.setEnabled(true);
                                paymentDialog.setCancelable(true);
                                positive.setText("Tiếp tục");

                                if (!response.isSuccessful()) {

                                    toast(
                                            "Không lưu được thanh toán "
                                                    + "(HTTP " + response.code() + "). "
                                                    + "Kiểm tra bảng invoices "
                                                    + "và quyền tài khoản Admin."
                                    );

                                    return;
                                }

                                List<JsonObject> rows = response.body();

                                if (rows == null || rows.size() != 1) {

                                    toast(
                                            "Không có hóa đơn nào được cập nhật. "
                                                    + "Có thể hóa đơn đã thanh toán "
                                                    + "hoặc dữ liệu đã thay đổi."
                                    );

                                    paymentDialog.dismiss();
                                    loadInvoices();
                                    return;
                                }

                                JsonObject updated = rows.get(0);

                                boolean confirmed =
                                        updated.has("payment_status")
                                                && !updated.get(
                                                "payment_status"
                                        ).isJsonNull()
                                                && "paid".equalsIgnoreCase(
                                                updated.get(
                                                        "payment_status"
                                                ).getAsString()
                                        );

                                if (!confirmed) {

                                    toast(
                                            "Chưa xác minh được kết quả lưu. "
                                                    + "Hãy kiểm tra hóa đơn."
                                    );

                                    paymentDialog.dismiss();
                                    loadInvoices();
                                    return;
                                }

                                paymentDialog.dismiss();

                                Toast.makeText(
                                        AdminInvoicesActivity.this,
                                        "Đã ghi nhận thanh toán thành công!",
                                        Toast.LENGTH_LONG
                                ).show();

                                // Tai lai du lieu that tu Supabase
                                loadInvoices();
                            }

                            @Override
                            public void onFailure(
                                    Call<List<JsonObject>> call,
                                    Throwable error
                            ) {

                                if (isFinishing() || isDestroyed()) {
                                    return;
                                }

                                savingPayment = false;

                                positive.setEnabled(true);
                                negative.setEnabled(true);
                                paymentDialog.setCancelable(true);
                                positive.setText("Tiếp tục");

                                toast(
                                        "Không nhận được phản hồi từ máy chủ. "
                                                + "Hãy làm mới và kiểm tra trạng thái "
                                                + "trước khi thử lại."
                                );

                                paymentDialog.dismiss();
                                loadInvoices();
                            }
                        });
    }

    // =====================================
    // 12. TRANG THAI THANH TOAN
    // =====================================

    private String normalizeStatus(String value) {

        if (value == null) {
            return "unknown";
        }

        String status =
                value.trim().toLowerCase(Locale.ROOT);

        if ("paid".equals(status)) {
            return "paid";
        }

        if ("unpaid".equals(status)
                || "pending".equals(status)) {

            return "unpaid";
        }

        return status;
    }

    private boolean isUnpaid(String status) {

        return "unpaid".equals(
                normalizeStatus(status)
        );
    }

    private String statusLabel(String status) {

        switch (normalizeStatus(status)) {

            case "paid":
                return "Đã thanh toán";

            case "unpaid":
                return "Chưa thanh toán";

            default:
                return "Trạng thái không xác định";
        }
    }

    private String methodLabel(String method) {

        if (method == null ||
                method.trim().isEmpty()) {

            return "Chưa cập nhật";
        }

        switch (method.toLowerCase(Locale.ROOT)) {

            case "cash":
                return "Tiền mặt";

            case "bank_transfer":
                return "Chuyển khoản ngân hàng";

            case "card":
                return "Thẻ ngân hàng";

            default:
                return method;
        }
    }

    private int statusColor(String status) {

        if ("paid".equals(normalizeStatus(status))) {
            return TEAL;
        }

        if (isUnpaid(status)) {
            return 0xFFB7791F;
        }

        return MUTED;
    }

    private int statusBackground(String status) {

        if ("paid".equals(normalizeStatus(status))) {
            return 0xFFE0F7EF;
        }

        if (isUnpaid(status)) {
            return 0xFFFFF4DE;
        }

        return 0xFFF1F5F9;
    }

    // =====================================
    // 13. DINH DANG NGAY THANG
    // =====================================

    private Date parseDate(String value) {

        if (value == null ||
                value.trim().isEmpty()) {

            return null;
        }

        String raw = value.trim().replaceAll(
                "\\.(\\d{3})\\d+",
                ".$1"
        );

        String[] patterns = {
                "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
                "yyyy-MM-dd'T'HH:mm:ssXXX",
                "yyyy-MM-dd'T'HH:mm:ss.SSSX",
                "yyyy-MM-dd'T'HH:mm:ssX",
                "yyyy-MM-dd'T'HH:mm:ss.SSS",
                "yyyy-MM-dd'T'HH:mm:ss",
                "yyyy-MM-dd"
        };

        for (String pattern : patterns) {

            SimpleDateFormat parser =
                    new SimpleDateFormat(
                            pattern,
                            Locale.ROOT
                    );

            parser.setLenient(false);

            ParsePosition pos =
                    new ParsePosition(0);

            Date date = parser.parse(raw, pos);

            if (date != null &&
                    pos.getIndex() == raw.length()) {

                return date;
            }
        }

        return null;
    }

    private String dateKey(String value) {

        Date date = parseDate(value);

        if (date == null) {
            return "";
        }

        return new SimpleDateFormat(
                "yyyy-MM-dd",
                Locale.ROOT
        ).format(date);
    }

    private String displayDate(String value) {

        Date date = parseDate(value);

        if (date == null) {
            return safe(value);
        }

        String pattern = value.contains("T")
                ? "HH:mm · dd/MM/yyyy"
                : "dd/MM/yyyy";

        return new SimpleDateFormat(
                pattern,
                new Locale("vi", "VN")
        ).format(date);
    }

    private String safeDate(String value) {

        return value == null ? "" : value;
    }

    // =====================================
    // 14. DINH DANG TIEN VNĐ
    // =====================================

    private String formatMoney(Double value) {

        if (value == null) {
            return "Chưa cập nhật";
        }

        NumberFormat formatter =
                NumberFormat.getNumberInstance(
                        new Locale("vi", "VN")
                );

        formatter.setMinimumFractionDigits(0);
        formatter.setMaximumFractionDigits(0);

        formatter.setRoundingMode(
                RoundingMode.HALF_UP
        );

        return formatter.format(value) + " đ";
    }

    // =====================================
    // 15. THONG TIN BENH NHAN
    // =====================================

    private String patientName(String patientId) {

        if (patientId == null ||
                patientId.isEmpty()) {

            return "Chưa cập nhật bệnh nhân";
        }

        String name =
                patientNames.get(patientId);

        if (name != null &&
                !name.trim().isEmpty()) {

            return name;
        }

        return "Mã BN: " + shortId(patientId);
    }

    private String shortId(String value) {

        if (value == null || value.isEmpty()) {
            return "—";
        }

        return value.length() <= 8
                ? value
                : value.substring(0, 8)
                .toUpperCase(Locale.ROOT);
    }

    private String safe(String value) {

        return value == null ||
                value.trim().isEmpty()
                ? "Chưa cập nhật"
                : value.trim();
    }

    private boolean isActive(int request) {

        return request == requestVersion
                && !isFinishing()
                && !isDestroyed();
    }

    // =====================================
    // 16. THONG BAO LOI
    // =====================================

    private void showError(String message) {

        loaded = false;
        invoiceList.removeAllViews();

        countView.setText("0 hóa đơn");

        emptyView.setVisibility(View.GONE);

        errorView.setText(message);
        errorView.setVisibility(View.VISIBLE);
    }

    private void toast(String message) {

        Toast.makeText(
                this,
                message,
                Toast.LENGTH_LONG
        ).show();
    }

    // =====================================
    // 17. CAC HAM HO TRO GIAO DIEN
    // =====================================

    private void section(
            LinearLayout parent,
            String heading
    ) {

        addText(
                parent,
                heading,
                11,
                TEAL,
                true,
                20
        );
    }

    private void detailField(
            LinearLayout parent,
            String label,
            String value
    ) {

        addText(
                parent,
                label,
                12,
                MUTED,
                false,
                12
        );

        addText(
                parent,
                value,
                14,
                DARK,
                true,
                4
        );
    }

    private void addText(
            LinearLayout parent,
            String value,
            int size,
            int color,
            boolean bold,
            int topMargin
    ) {

        TextView textView = text(
                value,
                size,
                color,
                bold
        );

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        params.topMargin = dp(topMargin);
        parent.addView(textView, params);
    }

    private TextView text(
            String value,
            int size,
            int color,
            boolean bold
    ) {

        TextView view = new TextView(this);

        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);

        if (bold) {
            view.setTypeface(
                    null,
                    Typeface.BOLD
            );
        }

        return view;
    }

    private GradientDrawable rounded(
            int color,
            int border,
            int radius
    ) {

        GradientDrawable drawable =
                new GradientDrawable();

        drawable.setColor(color);
        drawable.setCornerRadius(
                dp(radius)
        );

        drawable.setStroke(
                dp(1),
                border
        );

        return drawable;
    }

    private int dp(int value) {

        return Math.round(
                value * getResources()
                        .getDisplayMetrics()
                        .density
        );
    }
}

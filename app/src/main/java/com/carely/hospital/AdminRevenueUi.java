
package com.carely.hospital;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.carely.hospital.data.api.SupabaseClient;
import com.carely.hospital.data.model.Appointment;
import com.carely.hospital.data.model.Invoice;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public final class AdminRevenueUi {

    private static final int TEAL = 0xFF0D9488;
    private static final int DARK = 0xFF172033;
    private static final int MUTED = 0xFF8190A2;
    private static final int WHITE = Color.WHITE;
    private static final int SOFT = 0xFFF3F8F6;
    private static final int RED = 0xFFE47768;
    private static final int BORDER = 0xFFE8EDF0;

    private final Activity activity;
    private final View root;
    private final Gson gson = new Gson();

    private final List<Invoice> invoices =
            new ArrayList<>();

    private final List<JsonObject> expenses =
            new ArrayList<>();

    private final List<JsonObject> appointments =
            new ArrayList<>();

    private TextView incomeView;
    private TextView visitsView;
    private TextView expenseView;
    private TextView balanceView;
    private TextView monthLabel;

    private LinearLayout invoiceContainer;
    private LinearLayout expenseContainer;
    private ViewGroup chartContainer;

    private boolean invoicesLoaded = false;
    private boolean expensesLoaded = false;
    private boolean appointmentsLoaded = false;

    private String selectedMonth = "";

    private AdminRevenueUi(
            Activity activity,
            View root
    ) {
        this.activity = activity;
        this.root = root;
    }

    // =====================================
    // 1. KHOI TAO GIAO DIEN
    // =====================================

    private static List<JsonObject> loadedInvoices = new ArrayList<>();

    public static void bind(
            Activity activity,
            View root,
            Runnable onBack
    ) {

        AdminRevenueUi ui =
                new AdminRevenueUi(activity, root);

        ui.setup(onBack);

        ui.loadInvoices();
        ui.loadExpenses();
        ui.loadAppointments();
    }

    private void setup(Runnable onBack) {

        incomeView = root.findViewById(
                R.id.revenueTotalIncome
        );

        visitsView = root.findViewById(
                R.id.revenueTotalExpense
        );

        monthLabel = root.findViewById(
                R.id.revenueMonthText
        );

        // QUAY LAI
        View back = root.findViewById(
                R.id.revenueBack
        );

        if (back != null) {
            back.setOnClickListener(v -> {
                if (onBack != null) {
                    onBack.run();
                }
            });
        }

        // THONG BAO
        View notification = root.findViewById(
                R.id.revenueNotification
        );

        if (notification != null) {
            notification.setOnClickListener(v ->
                    toast("Chưa có thông báo mới")
            );
        }

        // AVATAR
        View avatar = root.findViewById(
                R.id.revenueAvatar
        );

        if (avatar != null) {
            avatar.setOnClickListener(v ->
                    toast("Tài khoản quản trị viên")
            );
        }

        // CHON THOI GIAN
        View filter = root.findViewById(
                R.id.revenueMonthFilter
        );

        if (filter != null) {
            filter.setOnClickListener(
                    v -> chooseMonth()
            );
        }

        if (monthLabel != null) {
            monthLabel.setText(
                    "Tất cả thời gian ▾"
            );
        }

        // MO UC24 - UC25
        View openInvoices = root.findViewById(
                R.id.openAdminInvoices
        );

        if (openInvoices != null) {
            openInvoices.setOnClickListener(
                    v -> openInvoices()
            );
        }

        if (incomeView != null) {
            incomeView.setText("Đang tải...");
        }

        if (visitsView != null) {
            visitsView.setText("Đang tải...");
        }

        // DOI TEN BIEU DO
        TextView chartTitle = findText(
                root,
                "Biểu đồ doanh thu"
        );

        if (chartTitle != null) {
            chartTitle.setText(
                    "Biểu đồ Thu & Chi"
            );
        }

        TextView chartUnit = findText(
                root,
                "Đơn vị: VNĐ"
        );

        if (chartUnit == null) {
            chartUnit = findText(root, "Nghìn USD");
        }

        if (chartUnit != null) {
            chartUnit.setText("Đơn vị: VNĐ");
        }

        // CONTAINER BIEU DO
        View chart = findViewNamed(
                "revenueChartContainer"
        );

        if (chart instanceof ViewGroup) {
            chartContainer = (ViewGroup) chart;
        }

        // Tuong thich voi XML cu
        if (chartContainer == null &&
                chartUnit != null &&
                chartUnit.getParent() instanceof ViewGroup) {

            ViewGroup parent =
                    (ViewGroup) chartUnit.getParent();

            int position =
                    parent.indexOfChild(chartUnit);

            if (position >= 0
                    && position + 1 < parent.getChildCount()) {

                View next = parent.getChildAt(
                        position + 1
                );

                if (next instanceof ViewGroup) {
                    chartContainer = (ViewGroup) next;
                }
            }
        }

        // CONTAINER HOA DON
        View invoiceList = findViewNamed(
                "revenueInvoiceContainer"
        );

        if (invoiceList instanceof LinearLayout) {

            invoiceContainer =
                    (LinearLayout) invoiceList;

        } else {

            View sample = root.findViewById(
                    R.id.revenueInvoice1
            );

            if (sample != null
                    && sample.getParent()
                    instanceof LinearLayout) {

                invoiceContainer =
                        (LinearLayout) sample.getParent();
            }
        }

        // TAO THEM HAI THE CHI PHI VA CHENH LECH
        createExpenseSummary();

        // TAO DANH SACH KHOAN CHI
        createExpenseSection();

        showInvoiceMessage("Đang tải hóa đơn...");
        showExpenseMessage("Đang tải khoản chi...");
        showChartMessage("Đang tải biểu đồ...");
    }

    // =====================================
    // 2. THE CHI PHI VA CHENH LECH
    // =====================================

    private void createExpenseSummary() {

        if (incomeView == null
                || !(incomeView.getParent()
                instanceof ViewGroup)) {
            return;
        }

        ViewGroup incomeCard =
                (ViewGroup) incomeView.getParent();

        if (!(incomeCard.getParent()
                instanceof LinearLayout)) {
            return;
        }

        LinearLayout originalRow =
                (LinearLayout) incomeCard.getParent();

        if (!(originalRow.getParent()
                instanceof LinearLayout)) {
            return;
        }

        LinearLayout main =
                (LinearLayout) originalRow.getParent();

        LinearLayout newRow =
                new LinearLayout(activity);

        newRow.setOrientation(
                LinearLayout.HORIZONTAL
        );

        expenseView = createSummaryCard(
                newRow,
                "Tổng chi phí",
                "Các khoản chi đã ghi nhận",
                RED,
                0xFFFFF2EF,
                true
        );

        balanceView = createSummaryCard(
                newRow,
                "Chênh lệch Thu – Chi",
                "Doanh thu trừ chi phí",
                TEAL,
                0xFFEAF7F3,
                false
        );

        LinearLayout.LayoutParams rowParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        rowParams.topMargin = dp(10);

        int position =
                main.indexOfChild(originalRow);

        main.addView(
                newRow,
                position + 1,
                rowParams
        );
    }

    private TextView createSummaryCard(
            LinearLayout row,
            String title,
            String subtitle,
            int accent,
            int background,
            boolean first
    ) {

        LinearLayout card =
                new LinearLayout(activity);

        card.setOrientation(
                LinearLayout.VERTICAL
        );

        card.setPadding(
                dp(12), dp(13),
                dp(12), dp(13)
        );

        card.setBackground(
                rounded(background, BORDER, 14)
        );

        card.setMinimumHeight(dp(112));

        card.addView(
                text(title, 12, accent, true)
        );

        TextView amount = text(
                "Đang tải...",
                20,
                DARK,
                true
        );

        amount.setMaxLines(1);

        amount.setAutoSizeTextTypeUniformWithConfiguration(
                11,
                20,
                1,
                2
        );

        LinearLayout.LayoutParams amountParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        amountParams.topMargin = dp(10);

        card.addView(amount, amountParams);

        TextView description = text(
                subtitle, 10, MUTED, false
        );

        LinearLayout.LayoutParams subParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        subParams.topMargin = dp(5);

        card.addView(description, subParams);

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                        0,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        1f
                );

        if (first) {
            cardParams.rightMargin = dp(10);
        }

        row.addView(card, cardParams);

        return amount;
    }

    // =====================================
    // 3. DANH SACH CHI PHI GAN DAY
    // =====================================

    private void createExpenseSection() {

        if (invoiceContainer == null
                || !(invoiceContainer.getParent()
                instanceof LinearLayout)) {
            return;
        }

        LinearLayout parent =
                (LinearLayout) invoiceContainer.getParent();

        LinearLayout section =
                new LinearLayout(activity);

        section.setOrientation(
                LinearLayout.VERTICAL
        );

        LinearLayout.LayoutParams sectionParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        sectionParams.topMargin = dp(20);

        addText(
                section,
                "Các khoản chi gần đây",
                17,
                DARK,
                true,
                0
        );

        addText(
                section,
                "Dữ liệu chi phí từ Supabase",
                11,
                MUTED,
                false,
                4
        );

        expenseContainer =
                new LinearLayout(activity);

        expenseContainer.setOrientation(
                LinearLayout.VERTICAL
        );

        expenseContainer.setPadding(
                dp(12), dp(8),
                dp(12), dp(8)
        );

        expenseContainer.setBackground(
                rounded(WHITE, BORDER, 14)
        );

        LinearLayout.LayoutParams listParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        listParams.topMargin = dp(12);

        section.addView(
                expenseContainer,
                listParams
        );

        int position =
                parent.indexOfChild(invoiceContainer);

        parent.addView(
                section,
                position + 1,
                sectionParams
        );
    }

    // =====================================
    // 4. TAI HOA DON
    // =====================================

    private void loadInvoices() {

        SupabaseClient.getInstance()
                .getApi()
                .getAllInvoices("*")
                .enqueue(new Callback<List<Invoice>>() {

                    @Override
                    public void onResponse(
                            Call<List<Invoice>> call,
                            Response<List<Invoice>> response
                    ) {

                        if (!isActive()) return;

                        if (!response.isSuccessful()
                                || response.body() == null) {

                            if (incomeView != null) {
                                incomeView.setText(
                                        "Không tải được"
                                );
                            }

                            if (balanceView != null) {
                                balanceView.setText("—");
                            }

                            showInvoiceMessage(
                                    "Không tải được hóa đơn: HTTP "
                                            + response.code()
                            );

                            showChartMessage(
                                    "Không tải được doanh thu"
                            );

                            return;
                        }

                        invoices.clear();

                        for (Invoice invoice : response.body()) {
                            if (invoice != null) {
                                invoices.add(invoice);
                            }
                        }

                        invoices.sort((a, b) ->
                                safe(b.getCreatedAt())
                                        .compareTo(
                                                safe(a.getCreatedAt())
                                        )
                        );

                        invoicesLoaded = true;

                        refreshStatistics();
                    }

                    @Override
                    public void onFailure(
                            Call<List<Invoice>> call,
                            Throwable error
                    ) {

                        if (!isActive()) return;

                        if (incomeView != null) {
                            incomeView.setText(
                                    "Lỗi kết nối"
                            );
                        }

                        showInvoiceMessage(
                                "Không kết nối được dữ liệu hóa đơn"
                        );

                        showChartMessage(
                                "Không tải được dữ liệu doanh thu"
                        );
                    }
                });
    }

    // =====================================
    // 5. TAI CHI PHI - MOI
    // =====================================

    private void loadExpenses() {

        SupabaseClient.getInstance()
                .getApi()
                .getAllExpenses(
                        "*",
                        "expense_date.desc,created_at.desc"
                )
                .enqueue(new Callback<List<JsonObject>>() {

                    @Override
                    public void onResponse(
                            Call<List<JsonObject>> call,
                            Response<List<JsonObject>> response
                    ) {

                        if (!isActive()) return;

                        if (!response.isSuccessful()
                                || response.body() == null) {

                            if (expenseView != null) {
                                expenseView.setText(
                                        "Không tải được"
                                );
                            }

                            if (balanceView != null) {
                                balanceView.setText("—");
                            }

                            showExpenseMessage(
                                    "Không đọc được chi phí (HTTP "
                                            + response.code()
                                            + "). Kiểm tra quyền Admin."
                            );

                            showChartMessage(
                                    "Không tải được dữ liệu chi phí"
                            );

                            return;
                        }

                        expenses.clear();

                        for (JsonObject expense : response.body()) {
                            if (expense != null) {
                                expenses.add(expense);
                            }
                        }

                        expensesLoaded = true;

                        refreshStatistics();
                    }

                    @Override
                    public void onFailure(
                            Call<List<JsonObject>> call,
                            Throwable error
                    ) {

                        if (!isActive()) return;

                        if (expenseView != null) {
                            expenseView.setText(
                                    "Lỗi kết nối"
                            );
                        }

                        if (balanceView != null) {
                            balanceView.setText("—");
                        }

                        showExpenseMessage(
                                "Lỗi kết nối khi tải khoản chi"
                        );

                        showChartMessage(
                                "Không tải được dữ liệu chi phí"
                        );
                    }
                });
    }

    // =====================================
    // 6. TAI SO CA KHAM
    // =====================================

    private void loadAppointments() {

        SupabaseClient.getInstance()
                .getApi()
                .getAllAppointments(
                        "*",
                        "appointment_date.desc"
                )
                .enqueue(new Callback<List<Appointment>>() {

                    @Override
                    public void onResponse(
                            Call<List<Appointment>> call,
                            Response<List<Appointment>> response
                    ) {

                        if (!isActive()) return;

                        if (!response.isSuccessful()
                                || response.body() == null) {

                            if (visitsView != null) {
                                visitsView.setText(
                                        "Không tải được"
                                );
                            }

                            return;
                        }

                        appointments.clear();

                        for (Appointment appointment
                                : response.body()) {

                            if (appointment != null) {

                                JsonElement element =
                                        gson.toJsonTree(appointment);

                                if (element.isJsonObject()) {
                                    appointments.add(
                                            element.getAsJsonObject()
                                    );
                                }
                            }
                        }

                        appointmentsLoaded = true;

                        refreshStatistics();
                    }

                    @Override
                    public void onFailure(
                            Call<List<Appointment>> call,
                            Throwable error
                    ) {

                        if (!isActive()) return;

                        if (visitsView != null) {
                            visitsView.setText(
                                    "Lỗi kết nối"
                            );
                        }
                    }
                });
    }

    // =====================================
    // 7. CAP NHAT THONG KE
    // =====================================

    private void refreshStatistics() {

        renderTotals();
        renderInvoices();
        renderExpenses();
        renderChart();
    }

    private void renderTotals() {

        BigDecimal revenue = BigDecimal.ZERO;
        BigDecimal expenseTotal = BigDecimal.ZERO;

        // DOANH THU
        if (invoicesLoaded) {

            for (Invoice invoice : invoices) {

                if (!isPaid(invoice)) {
                    continue;
                }

                if (!selectedMonth.isEmpty()
                        && !selectedMonth.equals(
                        monthKey(invoice.getPaidAt()))) {
                    continue;
                }

                Double amount =
                        invoice.getTotalAmount();

                if (amount != null
                        && Double.isFinite(amount)
                        && amount >= 0) {

                    revenue = revenue.add(
                            BigDecimal.valueOf(amount)
                    );
                }
            }

            if (incomeView != null) {
                incomeView.setText(money(revenue));
            }
        }

        // CHI PHI
        if (expensesLoaded) {

            for (JsonObject expense : expenses) {

                String date = get(
                        expense,
                        "expense_date"
                );

                if (!selectedMonth.isEmpty()
                        && !selectedMonth.equals(
                        monthKey(date))) {
                    continue;
                }

                BigDecimal amount = decimal(
                        expense,
                        "amount"
                );

                if (amount != null
                        && amount.signum() >= 0) {

                    expenseTotal = expenseTotal.add(
                            amount
                    );
                }
            }

            if (expenseView != null) {
                expenseView.setText(
                        money(expenseTotal)
                );
            }
        }

        // CHENH LECH
        if (balanceView != null
                && invoicesLoaded
                && expensesLoaded) {

            BigDecimal balance =
                    revenue.subtract(expenseTotal);

            balanceView.setText(
                    money(balance)
            );

            balanceView.setTextColor(
                    balance.signum() < 0
                            ? RED : TEAL
            );
        }

        // SO CA KHAM
        if (appointmentsLoaded
                && visitsView != null) {

            int count = 0;

            for (JsonObject appointment : appointments) {

                String status = get(
                        appointment,
                        "status"
                );

                if (!"completed".equalsIgnoreCase(status)) {
                    continue;
                }

                String date = get(
                        appointment,
                        "appointment_date",
                        "appointmentDate"
                );

                if (!selectedMonth.isEmpty()
                        && !selectedMonth.equals(
                        monthKey(date))) {
                    continue;
                }

                count++;
            }

            visitsView.setText(
                    count + " ca"
            );
        }
    }

    // =====================================
    // 8. POPUP CHON THANG
    // =====================================

    private void chooseMonth() {

        final int[] year = {
                Calendar.getInstance().get(Calendar.YEAR)
        };

        final String[] chosen = {
                selectedMonth
        };

        if (!selectedMonth.isEmpty()) {

            try {
                year[0] = Integer.parseInt(
                        selectedMonth.substring(0, 4)
                );
            } catch (Exception ignored) {
            }
        }

        LinearLayout content =
                new LinearLayout(activity);

        content.setOrientation(
                LinearLayout.VERTICAL
        );

        content.setPadding(
                dp(20), dp(20),
                dp(20), dp(20)
        );

        content.setBackground(
                rounded(WHITE, WHITE, 18)
        );

        addText(
                content,
                "Chọn thời gian thống kê",
                19,
                DARK,
                true,
                0
        );

        addText(
                content,
                "Áp dụng cho doanh thu, chi phí và số ca khám",
                12,
                MUTED,
                false,
                6
        );

        TextView allTime = text(
                "✓  Tất cả thời gian",
                14,
                TEAL,
                true
        );

        allTime.setGravity(Gravity.CENTER_VERTICAL);

        allTime.setPadding(
                dp(12), 0,
                dp(12), 0
        );

        LinearLayout.LayoutParams allParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(48)
                );

        allParams.topMargin = dp(14);

        content.addView(allTime, allParams);

        // CHON NAM
        LinearLayout yearRow =
                new LinearLayout(activity);

        yearRow.setOrientation(
                LinearLayout.HORIZONTAL
        );

        yearRow.setGravity(
                Gravity.CENTER_VERTICAL
        );

        LinearLayout.LayoutParams yearParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(48)
                );

        yearParams.topMargin = dp(14);

        content.addView(yearRow, yearParams);

        TextView previous = text(
                "‹", 26, TEAL, true
        );

        previous.setGravity(Gravity.CENTER);

        yearRow.addView(
                previous,
                new LinearLayout.LayoutParams(
                        dp(45), dp(45)
                )
        );

        TextView yearLabel = text(
                "", 17, DARK, true
        );

        yearLabel.setGravity(Gravity.CENTER);

        yearRow.addView(
                yearLabel,
                new LinearLayout.LayoutParams(
                        0, dp(45), 1f
                )
        );

        TextView next = text(
                "›", 26, TEAL, true
        );

        next.setGravity(Gravity.CENTER);

        yearRow.addView(
                next,
                new LinearLayout.LayoutParams(
                        dp(45), dp(45)
                )
        );

        // LUOI THANG
        LinearLayout grid =
                new LinearLayout(activity);

        grid.setOrientation(
                LinearLayout.VERTICAL
        );

        content.addView(grid);

        final Runnable[] refresh = new Runnable[1];

        refresh[0] = () -> {

            yearLabel.setText(
                    "Năm " + year[0]
            );

            boolean allSelected =
                    chosen[0].isEmpty();

            allTime.setText(
                    allSelected
                            ? "✓  Tất cả thời gian"
                            : "○  Tất cả thời gian"
            );

            allTime.setBackground(
                    rounded(
                            allSelected
                                    ? 0xFFE0F7EF : SOFT,
                            12
                    )
            );

            grid.removeAllViews();

            for (int row = 0; row < 4; row++) {

                LinearLayout line =
                        new LinearLayout(activity);

                line.setOrientation(
                        LinearLayout.HORIZONTAL
                );

                LinearLayout.LayoutParams lineParams =
                        new LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                dp(46)
                        );

                lineParams.topMargin = dp(8);

                grid.addView(line, lineParams);

                for (int column = 0;
                     column < 3;
                     column++) {

                    int month =
                            row * 3 + column + 1;

                    String key = String.format(
                            Locale.ROOT,
                            "%04d-%02d",
                            year[0],
                            month
                    );

                    boolean selected =
                            key.equals(chosen[0]);

                    TextView button = text(
                            "Tháng " + month,
                            13,
                            selected ? WHITE : DARK,
                            selected
                    );

                    button.setGravity(Gravity.CENTER);

                    button.setBackground(
                            rounded(
                                    selected ? TEAL : SOFT,
                                    11
                            )
                    );

                    LinearLayout.LayoutParams cellParams =
                            new LinearLayout.LayoutParams(
                                    0,
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    1f
                            );

                    if (column < 2) {
                        cellParams.rightMargin = dp(8);
                    }

                    line.addView(button, cellParams);

                    button.setOnClickListener(v -> {

                        chosen[0] = key;
                        refresh[0].run();
                    });
                }
            }
        };

        previous.setOnClickListener(v -> {

            year[0]--;
            refresh[0].run();
        });

        next.setOnClickListener(v -> {

            year[0]++;
            refresh[0].run();
        });

        allTime.setOnClickListener(v -> {

            chosen[0] = "";
            refresh[0].run();
        });

        refresh[0].run();

        LinearLayout actions =
                new LinearLayout(activity);

        LinearLayout.LayoutParams actionsParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(46)
                );

        actionsParams.topMargin = dp(18);

        content.addView(actions, actionsParams);

        TextView cancel = text(
                "Hủy", 14, MUTED, true
        );

        cancel.setGravity(Gravity.CENTER);
        cancel.setBackground(
                rounded(SOFT, 11)
        );

        LinearLayout.LayoutParams cancelParams =
                new LinearLayout.LayoutParams(
                        0, dp(46), 1f
                );

        cancelParams.rightMargin = dp(10);

        actions.addView(cancel, cancelParams);

        TextView apply = text(
                "Áp dụng",
                14,
                WHITE,
                true
        );

        apply.setGravity(Gravity.CENTER);
        apply.setBackground(
                rounded(TEAL, 11)
        );

        actions.addView(
                apply,
                new LinearLayout.LayoutParams(
                        0, dp(46), 1f
                )
        );

        AlertDialog dialog =
                new AlertDialog.Builder(activity)
                        .setView(content)
                        .create();

        cancel.setOnClickListener(
                v -> dialog.dismiss()
        );

        apply.setOnClickListener(v -> {

            selectedMonth = chosen[0];

            if (monthLabel != null) {

                if (selectedMonth.isEmpty()) {

                    monthLabel.setText(
                            "Tất cả thời gian ▾"
                    );

                } else {

                    String[] parts =
                            selectedMonth.split("-");

                    monthLabel.setText(
                            "Tháng "
                                    + Integer.parseInt(parts[1])
                                    + ", " + parts[0]
                                    + " ▾"
                    );
                }
            }

            refreshStatistics();
            dialog.dismiss();
        });

        dialog.show();

        Window window = dialog.getWindow();

        if (window != null) {

            window.setBackgroundDrawable(
                    new ColorDrawable(
                            Color.TRANSPARENT
                    )
            );

            window.setLayout(
                    Math.min(
                            activity.getResources()
                                    .getDisplayMetrics()
                                    .widthPixels - dp(32),
                            dp(440)
                    ),
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
        }
    }

    // =====================================
    // 9. BIEU DO THU VA CHI
    // =====================================

    private void renderChart() {

        if (chartContainer == null
                || !invoicesLoaded
                || !expensesLoaded) {
            return;
        }

        chartContainer.removeAllViews();

        Calendar end = Calendar.getInstance();

        if (!selectedMonth.isEmpty()) {

            String[] parts =
                    selectedMonth.split("-");

            try {

                end.set(
                        Integer.parseInt(parts[0]),
                        Integer.parseInt(parts[1]) - 1,
                        1
                );

            } catch (Exception ignored) {
            }
        }

        end.set(Calendar.DAY_OF_MONTH, 1);

        Calendar cursor =
                (Calendar) end.clone();

        cursor.add(Calendar.MONTH, -5);

        List<String> monthKeys =
                new ArrayList<>();

        List<String> labels =
                new ArrayList<>();

        BigDecimal[] revenue = new BigDecimal[6];
        BigDecimal[] costs = new BigDecimal[6];

        for (int i = 0; i < 6; i++) {

            monthKeys.add(
                    String.format(
                            Locale.ROOT,
                            "%04d-%02d",
                            cursor.get(Calendar.YEAR),
                            cursor.get(Calendar.MONTH) + 1
                    )
            );

            labels.add(
                    "T" + (cursor.get(Calendar.MONTH) + 1)
            );

            revenue[i] = BigDecimal.ZERO;
            costs[i] = BigDecimal.ZERO;

            cursor.add(Calendar.MONTH, 1);
        }

        for (Invoice invoice : invoices) {

            if (!isPaid(invoice)) continue;

            int index = monthKeys.indexOf(
                    monthKey(invoice.getPaidAt())
            );

            if (index < 0) continue;

            Double amount = invoice.getTotalAmount();

            if (amount != null
                    && Double.isFinite(amount)
                    && amount >= 0) {

                revenue[index] = revenue[index].add(
                        BigDecimal.valueOf(amount)
                );
            }
        }

        for (JsonObject expense : expenses) {

            int index = monthKeys.indexOf(
                    monthKey(get(expense, "expense_date"))
            );

            if (index < 0) continue;

            BigDecimal amount = decimal(
                    expense, "amount"
            );

            if (amount != null
                    && amount.signum() >= 0) {

                costs[index] = costs[index].add(amount);
            }
        }

        BigDecimal maximum = BigDecimal.ZERO;

        for (int i = 0; i < 6; i++) {

            if (revenue[i].compareTo(maximum) > 0) {
                maximum = revenue[i];
            }

            if (costs[i].compareTo(maximum) > 0) {
                maximum = costs[i];
            }
        }

        if (maximum.signum() == 0) {

            showChartMessage(
                    "Chưa có dữ liệu Thu & Chi trong 6 tháng này"
            );

            return;
        }

        final BigDecimal maxValue = maximum;

        LinearLayout chart =
                new LinearLayout(activity);

        chart.setOrientation(
                LinearLayout.VERTICAL
        );

        // CHU GIAI
        LinearLayout legend =
                new LinearLayout(activity);

        legend.setGravity(Gravity.CENTER);

        addLegend(legend, TEAL, "Doanh thu");
        addLegend(legend, RED, "Chi phí");

        chart.addView(legend);

        // COT BIEU DO
        LinearLayout bars =
                new LinearLayout(activity);

        bars.setGravity(Gravity.BOTTOM);

        LinearLayout.LayoutParams barsParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(115)
                );

        barsParams.topMargin = dp(8);

        chart.addView(bars, barsParams);

        for (int i = 0; i < 6; i++) {

            final int index = i;

            LinearLayout pair =
                    new LinearLayout(activity);

            pair.setGravity(
                    Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL
            );

            pair.setOrientation(
                    LinearLayout.HORIZONTAL
            );

            int revenueHeight = barHeight(
                    revenue[i], maxValue
            );

            int expenseHeight = barHeight(
                    costs[i], maxValue
            );

            View revenueBar = new View(activity);
            revenueBar.setBackground(
                    rounded(TEAL, 4)
            );

            LinearLayout.LayoutParams revenueParams =
                    new LinearLayout.LayoutParams(
                            dp(13),
                            revenueHeight
                    );

            revenueParams.rightMargin = dp(3);

            pair.addView(
                    revenueBar, revenueParams
            );

            View expenseBar = new View(activity);
            expenseBar.setBackground(
                    rounded(RED, 4)
            );

            pair.addView(
                    expenseBar,
                    new LinearLayout.LayoutParams(
                            dp(13),
                            expenseHeight
                    )
            );

            bars.addView(
                    pair,
                    new LinearLayout.LayoutParams(
                            0,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            1f
                    )
            );

            pair.setOnClickListener(v -> {

                toast(
                        labels.get(index)
                                + "\nThu: " + money(revenue[index])
                                + "\nChi: " + money(costs[index])
                );
            });
        }

        LinearLayout months =
                new LinearLayout(activity);

        for (String label : labels) {

            TextView view = text(
                    label, 11, MUTED, false
            );

            view.setGravity(Gravity.CENTER);

            months.addView(
                    view,
                    new LinearLayout.LayoutParams(
                            0, dp(25), 1f
                    )
            );
        }

        chart.addView(months);

        chartContainer.addView(chart);
    }

    private void addLegend(
            LinearLayout row,
            int color,
            String title
    ) {

        TextView label = text(
                "■ " + title,
                11,
                color,
                true
        );

        label.setPadding(
                dp(9), 0,
                dp(9), 0
        );

        row.addView(label);
    }

    private int barHeight(
            BigDecimal value,
            BigDecimal maximum
    ) {

        if (value.signum() <= 0
                || maximum.signum() <= 0) {
            return 0;
        }

        int height = value.multiply(
                BigDecimal.valueOf(dp(100))
        ).divide(
                maximum,
                0,
                RoundingMode.HALF_UP
        ).intValue();

        return Math.max(dp(3), height);
    }

    private void showChartMessage(
            String message
    ) {

        if (chartContainer == null) return;

        chartContainer.removeAllViews();

        TextView view = text(
                message, 12, MUTED, false
        );

        view.setGravity(Gravity.CENTER);

        chartContainer.addView(view);
    }

    // =====================================
    // 10. DANH SACH HOA DON GAN NHAT
    // =====================================

    private void renderInvoices() {

        if (!invoicesLoaded
                || invoiceContainer == null) {
            return;
        }

        invoiceContainer.removeAllViews();

        int count = 0;

        for (Invoice invoice : invoices) {

            if (!selectedMonth.isEmpty()
                    && !selectedMonth.equals(
                    monthKey(invoice.getCreatedAt()))) {
                continue;
            }

            LinearLayout row =
                    new LinearLayout(activity);

            row.setOrientation(
                    LinearLayout.HORIZONTAL
            );

            row.setGravity(Gravity.CENTER_VERTICAL);

            row.setPadding(
                    dp(12), dp(12),
                    dp(12), dp(12)
            );

            LinearLayout left =
                    new LinearLayout(activity);

            left.setOrientation(
                    LinearLayout.VERTICAL
            );

            left.addView(
                    text(
                            "HĐ · " + shortId(invoice.getId()),
                            12, MUTED, false
                    )
            );

            addText(
                    left,
                    displayDate(invoice.getCreatedAt()),
                    13, DARK, true, 5
            );

            row.addView(
                    left,
                    new LinearLayout.LayoutParams(
                            0,
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            1f
                    )
            );

            LinearLayout right =
                    new LinearLayout(activity);

            right.setOrientation(
                    LinearLayout.VERTICAL
            );

            right.setGravity(Gravity.END);

            Double total = invoice.getTotalAmount();

            right.addView(
                    text(
                            total != null
                                    && Double.isFinite(total)
                                    ? money(
                                    BigDecimal.valueOf(total)
                            )
                                    : "Chưa cập nhật",
                            15,
                            DARK,
                            true
                    )
            );

            addText(
                    right,
                    isPaid(invoice)
                            ? "Đã thanh toán"
                            : "Chưa thanh toán",
                    11,
                    isPaid(invoice)
                            ? TEAL : RED,
                    true,
                    4
            );

            row.addView(right);

            row.setOnClickListener(v ->
                    openInvoices()
            );

            invoiceContainer.addView(row);

            count++;

            if (count >= 3) break;
        }

        if (count == 0) {
            showInvoiceMessage(
                    "Không có hóa đơn trong thời gian đã chọn"
            );
        }
    }

    private void showInvoiceMessage(
            String message
    ) {

        if (invoiceContainer == null) return;

        invoiceContainer.removeAllViews();

        TextView label = text(
                message, 12, MUTED, false
        );

        label.setGravity(Gravity.CENTER);

        label.setPadding(
                dp(12), dp(22),
                dp(12), dp(22)
        );

        invoiceContainer.addView(label);
    }

    // =====================================
    // 11. DANH SACH KHOAN CHI
    // =====================================

    private void renderExpenses() {

        if (!expensesLoaded
                || expenseContainer == null) {
            return;
        }

        expenseContainer.removeAllViews();

        int displayed = 0;

        for (JsonObject expense : expenses) {

            String date = get(
                    expense, "expense_date"
            );

            if (!selectedMonth.isEmpty()
                    && !selectedMonth.equals(
                    monthKey(date))) {
                continue;
            }

            String category = get(
                    expense, "category"
            );

            String description = get(
                    expense, "description"
            );

            BigDecimal amount = decimal(
                    expense, "amount"
            );

            LinearLayout row =
                    new LinearLayout(activity);

            row.setOrientation(
                    LinearLayout.HORIZONTAL
            );

            row.setGravity(Gravity.CENTER_VERTICAL);

            row.setPadding(
                    dp(10), dp(12),
                    dp(10), dp(12)
            );

            LinearLayout left =
                    new LinearLayout(activity);

            left.setOrientation(
                    LinearLayout.VERTICAL
            );

            left.addView(
                    text(
                            category.isEmpty()
                                    ? "Khoản chi"
                                    : category,
                            14,
                            DARK,
                            true
                    )
            );

            addText(
                    left,
                    description,
                    11,
                    MUTED,
                    false,
                    4
            );

            addText(
                    left,
                    displayDate(date),
                    11,
                    MUTED,
                    false,
                    4
            );

            row.addView(
                    left,
                    new LinearLayout.LayoutParams(
                            0,
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            1f
                    )
            );

            row.addView(
                    text(
                            amount == null
                                    ? "—"
                                    : money(amount),
                            14,
                            RED,
                            true
                    )
            );

            expenseContainer.addView(row);

            View divider = new View(activity);
            divider.setBackgroundColor(BORDER);

            expenseContainer.addView(
                    divider,
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            dp(1)
                    )
            );

            displayed++;

            if (displayed >= 3) break;
        }

        if (displayed == 0) {

            showExpenseMessage(
                    "Không có khoản chi được trả về. "
                            + "Nếu Supabase có dữ liệu, "
                            + "hãy kiểm tra quyền RLS của Admin."
            );
        }
    }

    private void showExpenseMessage(
            String message
    ) {

        if (expenseContainer == null) return;

        expenseContainer.removeAllViews();

        TextView label = text(
                message, 12, MUTED, false
        );

        label.setGravity(Gravity.CENTER);

        label.setPadding(
                dp(12), dp(20),
                dp(12), dp(20)
        );

        expenseContainer.addView(label);
    }

    // =====================================
    // 12. XU LY DU LIEU
    // =====================================

    private boolean isPaid(Invoice invoice) {

        return invoice.getPaymentStatus() != null
                && "paid".equalsIgnoreCase(
                invoice.getPaymentStatus().trim()
        );
    }

    private String get(
            JsonObject object,
            String... keys
    ) {

        if (object == null) return "";

        for (String key : keys) {

            JsonElement element = object.get(key);

            if (element != null
                    && !element.isJsonNull()
                    && element.isJsonPrimitive()) {

                return element.getAsString().trim();
            }
        }

        return "";
    }

    private BigDecimal decimal(
            JsonObject object,
            String key
    ) {

        String value = get(object, key);

        if (value.isEmpty()) return null;

        try {
            return new BigDecimal(value);
        } catch (NumberFormatException error) {
            return null;
        }
    }

    // =====================================
    // 13. DINH DANG NGAY THANG
    // =====================================

    private Date parseDate(String value) {

        if (value == null
                || value.trim().isEmpty()) {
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

            parser.setTimeZone(
                    TimeZone.getTimeZone(
                            "Asia/Ho_Chi_Minh"
                    )
            );

            ParsePosition position =
                    new ParsePosition(0);

            Date date = parser.parse(
                    raw, position
            );

            if (date != null
                    && position.getIndex() == raw.length()) {

                return date;
            }
        }

        return null;
    }

    private String monthKey(String value) {

        Date date = parseDate(value);

        if (date == null) return "";

        SimpleDateFormat formatter =
                new SimpleDateFormat(
                        "yyyy-MM",
                        Locale.ROOT
                );

        formatter.setTimeZone(
                TimeZone.getTimeZone(
                        "Asia/Ho_Chi_Minh"
                )
        );

        return formatter.format(date);
    }

    private String displayDate(String value) {

        Date date = parseDate(value);

        if (date == null) {
            return "Chưa cập nhật";
        }

        SimpleDateFormat formatter =
                new SimpleDateFormat(
                        "dd/MM/yyyy",
                        new Locale("vi", "VN")
                );

        formatter.setTimeZone(
                TimeZone.getTimeZone(
                        "Asia/Ho_Chi_Minh"
                )
        );

        return formatter.format(date);
    }

    private String money(BigDecimal value) {

        if (value == null) {
            return "Chưa cập nhật";
        }

        NumberFormat format =
                NumberFormat.getNumberInstance(
                        new Locale("vi", "VN")
                );

        format.setMinimumFractionDigits(0);
        format.setMaximumFractionDigits(0);

        format.setRoundingMode(
                RoundingMode.HALF_UP
        );

        return format.format(value) + " đ";
    }

    // =====================================
    // 14. HAM GIAO DIEN
    // =====================================

    private TextView text(
            String value,
            int size,
            int color,
            boolean bold
    ) {

        TextView view = new TextView(activity);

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

    private void addText(
            LinearLayout parent,
            String value,
            int size,
            int color,
            boolean bold,
            int marginTop
    ) {

        TextView view = text(
                value, size, color, bold
        );

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        params.topMargin = dp(marginTop);

        parent.addView(view, params);
    }

    private GradientDrawable rounded(
            int color,
            int radius
    ) {
        return rounded(color, color, radius);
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
                value * activity.getResources()
                        .getDisplayMetrics().density
        );
    }

    private String safe(String value) {

        return value == null ? "" : value;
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

    private View findViewNamed(String name) {

        int id = activity.getResources()
                .getIdentifier(
                        name,
                        "id",
                        activity.getPackageName()
                );

        return id == 0
                ? null
                : root.findViewById(id);
    }

    private static TextView findText(
            View view,
            String exactText
    ) {

        if (view instanceof TextView) {

            TextView text = (TextView) view;

            if (text.getText() != null
                    && exactText.equals(
                    text.getText().toString()
            )) {

                return text;
            }
        }

        if (view instanceof ViewGroup) {

            ViewGroup parent = (ViewGroup) view;

            for (int i = 0;
                 i < parent.getChildCount();
                 i++) {

                TextView found = findText(
                        parent.getChildAt(i),
                        exactText
                );

                if (found != null) {
                    return found;
                }
            }
        }

        return null;
    }

    private boolean isActive() {

        return !activity.isFinishing()
                && !activity.isDestroyed()
                && root.isAttachedToWindow();
    }

    private void openInvoices() {

        activity.startActivity(
                new Intent(
                        activity,
                        AdminInvoicesActivity.class
                )
        );
    }

    private void toast(String message) {

        Toast.makeText(
                activity,
                message,
                Toast.LENGTH_LONG
        ).show();
    }
}

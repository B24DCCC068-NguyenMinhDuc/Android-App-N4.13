
package com.carely.hospital;

import android.app.Activity;
import android.content.Context;
import android.graphics.Typeface;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.carely.hospital.data.SessionManager;
import com.carely.hospital.data.api.SupabaseClient;
import com.carely.hospital.data.model.DoctorSchedule;
import com.carely.hospital.data.model.Profile;
import com.google.gson.JsonObject;

import java.math.BigDecimal;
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

public final class AdminOverviewUi {

    private static final Locale VI =
            new Locale("vi", "VN");

    private static final TimeZone VN_TIME =
            TimeZone.getTimeZone("Asia/Ho_Chi_Minh");

    private AdminOverviewUi() {
    }

    // =========================================
    // 1. KHOI TAO DASHBOARD
    // =========================================

    public static void showLoading(View root) {

        if (root == null) return;

        updateDate(root);
        updateLabels(root);

        setText(root, R.id.adminDoctorCount, "...");
        setText(root, R.id.adminPatientCount, "...");
        setText(root, R.id.adminAppointmentCount, "...");

        setText(
                root,
                R.id.adminRevenueValue,
                "Đang tải"
        );

        setText(
                root,
                R.id.adminIncomeValue,
                "..."
        );

        setText(
                root,
                R.id.adminExpenseValue,
                "Đang tải..."
        );

        setText(
                root,
                R.id.adminGreeting,
                greeting() + "Quản trị viên"
        );

        setChartMessage(
                root,
                "Đang tải biểu đồ..."
        );

        drawChart(root, null);

        showScheduleMessage(
                root,
                "Đang tải lịch làm việc..."
        );

        // Tai du lieu tu Supabase
        loadAdminName(root);
        loadSchedules(root);
        loadRevenueChart(root);

        // MOI: Tai tong chi phi
        loadExpenses(root);
    }

    // =========================================
    // 2. HIEN THI THONG KE TONG QUAN
    // =========================================

    public static void showData(
            View root,
            AdminOverviewStats stats
    ) {

        if (!isValid(root) || stats == null) {
            return;
        }

        setText(
                root,
                R.id.adminDoctorCount,
                String.valueOf(
                        stats.getActiveDoctors()
                )
        );

        setText(
                root,
                R.id.adminPatientCount,
                String.valueOf(
                        stats.getTotalPatients()
                )
        );

        setText(
                root,
                R.id.adminAppointmentCount,
                String.valueOf(
                        stats.getTodayAppointments()
                )
        );

        String revenue = money(
                stats.getAllTimeRevenue()
        );

        setText(
                root,
                R.id.adminRevenueValue,
                revenue
        );

        setText(
                root,
                R.id.adminIncomeValue,
                revenue
        );

        // Khong ghi de adminExpenseValue.
        // Tong chi duoc tai rieng tu bang expenses.
    }

    public static void showError(View root) {

        if (!isValid(root)) return;

        setText(
                root,
                R.id.adminDoctorCount,
                "—"
        );

        setText(
                root,
                R.id.adminPatientCount,
                "—"
        );

        setText(
                root,
                R.id.adminAppointmentCount,
                "—"
        );

        setText(
                root,
                R.id.adminRevenueValue,
                "—"
        );

        setText(
                root,
                R.id.adminIncomeValue,
                "—"
        );

        // Khong reset Tong chi vi API expenses
        // co the van tai thanh cong.
    }

    // =========================================
    // 3. MOI - TONG CHI TU SUPABASE
    // =========================================

    private static void loadExpenses(View root) {

        if (!isValid(root)) return;

        setText(
                root,
                R.id.adminExpenseValue,
                "Đang tải..."
        );

        SupabaseClient.getInstance()
                .getApi()
                .getAllExpenses(
                        "amount",
                        "expense_date.desc,created_at.desc"
                )
                .enqueue(
                        new Callback<List<JsonObject>>() {

                            @Override
                            public void onResponse(
                                    Call<List<JsonObject>> call,
                                    Response<List<JsonObject>> response
                            ) {

                                if (!isValid(root)) return;

                                if (!response.isSuccessful()
                                        || response.body() == null) {

                                    setText(
                                            root,
                                            R.id.adminExpenseValue,
                                            "Lỗi tải"
                                    );

                                    return;
                                }

                                BigDecimal totalExpense =
                                        BigDecimal.ZERO;

                                for (JsonObject expense : response.body()) {

                                    if (expense == null
                                            || !expense.has("amount")
                                            || expense.get("amount").isJsonNull()) {

                                        continue;
                                    }

                                    try {

                                        BigDecimal amount =
                                                expense.get("amount")
                                                        .getAsBigDecimal();

                                        totalExpense =
                                                totalExpense.add(amount);

                                    } catch (Exception error) {

                                        setText(
                                                root,
                                                R.id.adminExpenseValue,
                                                "Lỗi dữ liệu"
                                        );

                                        return;
                                    }
                                }

                                setText(
                                        root,
                                        R.id.adminExpenseValue,
                                        money(totalExpense)
                                );
                            }

                            @Override
                            public void onFailure(
                                    Call<List<JsonObject>> call,
                                    Throwable error
                            ) {

                                if (!isValid(root)) return;

                                setText(
                                        root,
                                        R.id.adminExpenseValue,
                                        "Lỗi mạng"
                                );
                            }
                        });
    }

    // =========================================
    // 4. CAP NHAT NHAN DASHBOARD
    // =========================================

    private static void updateLabels(View root) {

        changeCountLabel(
                root,
                R.id.adminDoctorCount,
                "Bác sĩ hoạt động"
        );

        changeCountLabel(
                root,
                R.id.adminAppointmentCount,
                "Hẹn hôm nay"
        );

        TextView revenue =
                root.findViewById(
                        R.id.adminRevenueValue
                );

        if (revenue != null
                && revenue.getParent() instanceof ViewGroup) {

            ViewGroup parent =
                    (ViewGroup) revenue.getParent();

            if (parent.getChildCount() > 0
                    && parent.getChildAt(0)
                    instanceof TextView) {

                ((TextView) parent.getChildAt(0))
                        .setText("TỔNG DOANH THU");
            }
        }

        TextView scheduleDate =
                root.findViewById(
                        R.id.adminScheduleDate
                );

        if (scheduleDate != null
                && scheduleDate.getParent()
                instanceof ViewGroup) {

            ViewGroup header =
                    (ViewGroup) scheduleDate.getParent();

            if (header.getChildCount() > 0
                    && header.getChildAt(0)
                    instanceof TextView) {

                ((TextView) header.getChildAt(0))
                        .setText(
                                "Lịch làm việc hôm nay"
                        );
            }
        }
    }

    private static void changeCountLabel(
            View root,
            int countId,
            String label
    ) {

        TextView count =
                root.findViewById(countId);

        if (count == null
                || !(count.getParent()
                instanceof ViewGroup)) {

            return;
        }

        ViewGroup parent =
                (ViewGroup) count.getParent();

        int index =
                parent.indexOfChild(count) + 1;

        if (index < parent.getChildCount()
                && parent.getChildAt(index)
                instanceof TextView) {

            ((TextView) parent.getChildAt(index))
                    .setText(label);
        }
    }

    // =========================================
    // 5. NGAY THANG
    // =========================================

    private static void updateDate(View root) {

        Date now = new Date();

        SimpleDateFormat fullFormat =
                new SimpleDateFormat(
                        "EEEE, dd 'tháng' MM",
                        VI
                );

        fullFormat.setTimeZone(VN_TIME);

        SimpleDateFormat shortFormat =
                new SimpleDateFormat(
                        "dd/MM",
                        VI
                );

        shortFormat.setTimeZone(VN_TIME);

        setText(
                root,
                R.id.adminToday,
                fullFormat.format(now).toUpperCase(VI)
        );

        setText(
                root,
                R.id.adminScheduleDate,
                shortFormat.format(now)
        );
    }

    // =========================================
    // 6. CHAO ADMIN
    // =========================================

    private static String greeting() {

        Calendar calendar =
                Calendar.getInstance(VN_TIME);

        int hour = calendar.get(
                Calendar.HOUR_OF_DAY
        );

        if (hour < 11) {
            return "Chào buổi sáng, ";
        }

        if (hour < 18) {
            return "Chào buổi chiều, ";
        }

        return "Chào buổi tối, ";
    }

    private static void loadAdminName(View root) {

        SessionManager session =
                new SessionManager(root.getContext());

        String userId =
                session.getUserId();

        String savedName =
                session.getFullName();

        if (savedName != null
                && !savedName.trim().isEmpty()) {

            setText(
                    root,
                    R.id.adminGreeting,
                    greeting() + savedName
            );
        }

        if (userId == null
                || userId.trim().isEmpty()) {

            return;
        }

        SupabaseClient.getInstance()
                .getApi()
                .getProfileById(
                        "eq." + userId,
                        "id,full_name,role"
                )
                .enqueue(
                        new Callback<List<Profile>>() {

                            @Override
                            public void onResponse(
                                    Call<List<Profile>> call,
                                    Response<List<Profile>> response
                            ) {

                                if (!isValid(root)) return;

                                if (!response.isSuccessful()
                                        || response.body() == null
                                        || response.body().isEmpty()) {

                                    return;
                                }

                                Profile profile =
                                        response.body().get(0);

                                if (profile == null
                                        || !"admin".equalsIgnoreCase(
                                        profile.getRole())) {

                                    return;
                                }

                                String name =
                                        profile.getFullName();

                                if (name != null
                                        && !name.trim().isEmpty()) {

                                    setText(
                                            root,
                                            R.id.adminGreeting,
                                            greeting() + name
                                    );
                                }
                            }

                            @Override
                            public void onFailure(
                                    Call<List<Profile>> call,
                                    Throwable error
                            ) {
                                // Giu ten Admin da luu trong session.
                            }
                        });
    }

    // =========================================
    // 7. LICH LAM VIEC HOM NAY
    // =========================================

    private static void loadSchedules(View root) {

        Calendar calendar =
                Calendar.getInstance(VN_TIME);

        // 0 = Chu Nhat; 1 = Thu Hai; ... 6 = Thu Bay
        int today =
                calendar.get(Calendar.DAY_OF_WEEK) - 1;

        SupabaseClient.getInstance()
                .getApi()
                .getAdminSchedulesForDay(
                        "eq." + today,
                        "doctor_id,day_of_week,"
                                + "start_time,end_time,"
                                + "room_number,is_available",
                        "start_time.asc"
                )
                .enqueue(
                        new Callback<List<DoctorSchedule>>() {

                            @Override
                            public void onResponse(
                                    Call<List<DoctorSchedule>> call,
                                    Response<List<DoctorSchedule>> response
                            ) {

                                if (!isValid(root)) return;

                                if (!response.isSuccessful()
                                        || response.body() == null) {

                                    showScheduleMessage(
                                            root,
                                            "Không tải được lịch làm việc"
                                    );

                                    return;
                                }

                                List<DoctorSchedule> schedules =
                                        response.body();

                                if (schedules.isEmpty()) {

                                    showScheduleMessage(
                                            root,
                                            "Chưa có lịch làm việc hôm nay"
                                    );

                                    return;
                                }

                                loadDoctorNames(root, schedules);
                            }

                            @Override
                            public void onFailure(
                                    Call<List<DoctorSchedule>> call,
                                    Throwable error
                            ) {

                                if (isValid(root)) {

                                    showScheduleMessage(
                                            root,
                                            "Lỗi kết nối lịch làm việc"
                                    );
                                }
                            }
                        });
    }

    // =========================================
    // 8. LAY TEN BAC SI
    // =========================================

    private static void loadDoctorNames(
            View root,
            List<DoctorSchedule> schedules
    ) {

        SupabaseClient.getInstance()
                .getApi()
                .getDoctors(
                        "eq.doctor",
                        "eq.true",
                        "id,full_name,specialty,"
                                + "department,is_active"
                )
                .enqueue(
                        new Callback<List<Profile>>() {

                            @Override
                            public void onResponse(
                                    Call<List<Profile>> call,
                                    Response<List<Profile>> response
                            ) {

                                if (!isValid(root)) return;

                                if (!response.isSuccessful()
                                        || response.body() == null) {

                                    showScheduleMessage(
                                            root,
                                            "Không tải được thông tin bác sĩ"
                                    );

                                    return;
                                }

                                Map<String, Profile> doctors =
                                        new HashMap<>();

                                for (Profile profile : response.body()) {

                                    if (profile != null
                                            && profile.getId() != null) {

                                        doctors.put(
                                                profile.getId(),
                                                profile
                                        );
                                    }
                                }

                                renderSchedules(
                                        root,
                                        schedules,
                                        doctors
                                );
                            }

                            @Override
                            public void onFailure(
                                    Call<List<Profile>> call,
                                    Throwable error
                            ) {

                                if (isValid(root)) {

                                    showScheduleMessage(
                                            root,
                                            "Lỗi tải thông tin bác sĩ"
                                    );
                                }
                            }
                        });
    }

    // =========================================
    // 9. TIM KHUNG LICH LAM VIEC
    // =========================================

    private static LinearLayout scheduleList(
            View root
    ) {

        TextView date =
                root.findViewById(
                        R.id.adminScheduleDate
                );

        if (date == null
                || !(date.getParent()
                instanceof ViewGroup)) {

            return null;
        }

        View header =
                (View) date.getParent();

        if (!(header.getParent()
                instanceof ViewGroup)) {

            return null;
        }

        ViewGroup page =
                (ViewGroup) header.getParent();

        int next =
                page.indexOfChild(header) + 1;

        if (next < page.getChildCount()
                && page.getChildAt(next)
                instanceof LinearLayout) {

            return (LinearLayout)
                    page.getChildAt(next);
        }

        return null;
    }

    private static void showScheduleMessage(
            View root,
            String message
    ) {

        LinearLayout list =
                scheduleList(root);

        if (list == null) return;

        list.removeAllViews();

        TextView view =
                new TextView(root.getContext());

        view.setText(message);
        view.setTextSize(12);
        view.setGravity(Gravity.CENTER_VERTICAL);

        view.setTextColor(
                root.getContext().getColor(
                        R.color.text_muted
                )
        );

        list.addView(
                view,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(root.getContext(), 60)
                )
        );
    }

    // =========================================
    // 10. HIEN THI DANH SACH BAC SI
    // =========================================

    private static void renderSchedules(
            View root,
            List<DoctorSchedule> schedules,
            Map<String, Profile> doctors
    ) {

        LinearLayout list =
                scheduleList(root);

        if (list == null) return;

        list.removeAllViews();

        int added = 0;

        for (DoctorSchedule schedule : schedules) {

            Profile doctor =
                    doctors.get(
                            schedule.getDoctorId()
                    );

            if (doctor == null) {
                continue;
            }

            if (added > 0) {

                View divider =
                        new View(root.getContext());

                divider.setBackgroundColor(
                        root.getContext().getColor(
                                R.color.line
                        )
                );

                list.addView(
                        divider,
                        new LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                dp(root.getContext(), 1)
                        )
                );
            }

            addDoctorRow(
                    list,
                    doctor,
                    schedule
            );

            added++;
        }

        if (added == 0) {

            showScheduleMessage(
                    root,
                    "Không có bác sĩ hoạt động trong lịch hôm nay"
            );
        }
    }

    private static void addDoctorRow(
            LinearLayout list,
            Profile doctor,
            DoctorSchedule schedule
    ) {

        Context context =
                list.getContext();

        LinearLayout row =
                new LinearLayout(context);

        row.setOrientation(
                LinearLayout.HORIZONTAL
        );

        row.setGravity(Gravity.CENTER_VERTICAL);

        list.addView(
                row,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(context, 65)
                )
        );

        // AVATAR
        TextView avatar =
                new TextView(context);

        avatar.setText(
                doctor.getInitials()
        );

        avatar.setTextSize(11);
        avatar.setGravity(Gravity.CENTER);

        avatar.setTypeface(
                null,
                Typeface.BOLD
        );

        avatar.setTextColor(
                context.getColor(
                        R.color.teal_dark
                )
        );

        avatar.setBackgroundResource(
                R.drawable.bg_avatar
        );

        row.addView(
                avatar,
                new LinearLayout.LayoutParams(
                        dp(context, 36),
                        dp(context, 36)
                )
        );

        // THONG TIN
        LinearLayout info =
                new LinearLayout(context);

        info.setOrientation(
                LinearLayout.VERTICAL
        );

        LinearLayout.LayoutParams infoParams =
                new LinearLayout.LayoutParams(
                        0,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        1f
                );

        infoParams.setMargins(
                dp(context, 10),
                0,
                dp(context, 5),
                0
        );

        row.addView(info, infoParams);

        String doctorName =
                doctor.getFullName();

        if (doctorName == null
                || doctorName.trim().isEmpty()) {

            doctorName = "Chưa cập nhật";
        }

        if (!doctorName.startsWith("BS.")
                && !doctorName.startsWith("Bác sĩ")) {

            doctorName = "BS. " + doctorName;
        }

        TextView name =
                new TextView(context);

        name.setText(doctorName);
        name.setTextSize(12);

        name.setTypeface(
                null,
                Typeface.BOLD
        );

        name.setTextColor(
                context.getColor(
                        R.color.text_primary
                )
        );

        name.setSingleLine(true);

        name.setEllipsize(
                TextUtils.TruncateAt.END
        );

        info.addView(name);

        // CHUYEN KHOA VA GIO
        String specialty =
                doctor.getSpecialty();

        if (specialty == null
                || specialty.trim().isEmpty()) {

            specialty = doctor.getDepartment();
        }

        String hours =
                schedule.getTimeRange();

        String subtitle =
                specialty == null
                        || specialty.trim().isEmpty()
                        ? hours
                        : specialty + " · " + hours;

        TextView details =
                new TextView(context);

        details.setText(subtitle);
        details.setTextSize(10);

        details.setTextColor(
                context.getColor(
                        R.color.text_muted
                )
        );

        details.setSingleLine(true);

        details.setEllipsize(
                TextUtils.TruncateAt.END
        );

        LinearLayout.LayoutParams detailsParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        detailsParams.topMargin =
                dp(context, 4);

        info.addView(details, detailsParams);

        // TRANG THAI CA
        String state =
                scheduleState(schedule);

        TextView chip =
                new TextView(context);

        chip.setText(state);
        chip.setTextSize(10);

        chip.setPadding(
                dp(context, 8),
                dp(context, 5),
                dp(context, 8),
                dp(context, 5)
        );

        if ("Trong giờ".equals(state)) {

            chip.setBackgroundResource(
                    R.drawable.bg_admin_status_mint
            );

            chip.setTextColor(
                    context.getColor(
                            R.color.teal_dark
                    )
            );

        } else {

            chip.setBackgroundResource(
                    R.drawable.bg_admin_status_gray
            );

            chip.setTextColor(
                    context.getColor(
                            R.color.text_muted
                    )
            );
        }

        row.addView(chip);
    }

    // =========================================
    // 11. TRANG THAI CA TRUC
    // =========================================

    private static String scheduleState(
            DoctorSchedule schedule
    ) {

        // Chi ca truc bi khoa moi khong kha dung.
        if (Boolean.FALSE.equals(
                schedule.getAvailable())) {

            return "Không khả dụng";
        }

        String start =
                shortTime(schedule.getStartTime());

        String end =
                shortTime(schedule.getEndTime());

        if (start.isEmpty() || end.isEmpty()) {
            return "Chưa rõ giờ";
        }

        if (end.compareTo(start) <= 0) {
            return "Ca qua đêm";
        }

        SimpleDateFormat formatter =
                new SimpleDateFormat(
                        "HH:mm",
                        Locale.US
                );

        formatter.setTimeZone(VN_TIME);

        String now =
                formatter.format(new Date());

        if (now.compareTo(start) < 0) {
            return "Ca sau";
        }

        if (now.compareTo(end) >= 0) {
            return "Đã hết giờ";
        }

        return "Trong giờ";
    }

    // =========================================
    // 12. BIEU DO DOANH THU 7 THANG
    // =========================================

    private static void loadRevenueChart(View root) {

        Calendar start =
                Calendar.getInstance(VN_TIME);

        start.set(
                Calendar.DAY_OF_MONTH,
                1
        );

        start.set(
                Calendar.HOUR_OF_DAY,
                0
        );

        start.set(
                Calendar.MINUTE,
                0
        );

        start.set(
                Calendar.SECOND,
                0
        );

        start.set(
                Calendar.MILLISECOND,
                0
        );

        start.add(
                Calendar.MONTH,
                -6
        );

        SimpleDateFormat apiFormat =
                new SimpleDateFormat(
                        "yyyy-MM-dd'T'HH:mm:ssXXX",
                        Locale.US
                );

        apiFormat.setTimeZone(VN_TIME);

        String fromDate =
                apiFormat.format(start.getTime());

        SupabaseClient.getInstance()
                .getApi()
                .getAdminPaidInvoices(
                        "gte." + fromDate,
                        "paid_at,total_amount",
                        "paid_at.asc"
                )
                .enqueue(
                        new Callback<List<JsonObject>>() {

                            @Override
                            public void onResponse(
                                    Call<List<JsonObject>> call,
                                    Response<List<JsonObject>> response
                            ) {

                                if (!isValid(root)) return;

                                if (!response.isSuccessful()
                                        || response.body() == null) {

                                    setChartMessage(
                                            root,
                                            "Không tải được biểu đồ"
                                    );

                                    drawChart(root, null);
                                    return;
                                }

                                BigDecimal[] monthly =
                                        new BigDecimal[7];

                                List<String> months =
                                        new ArrayList<>();

                                Calendar month =
                                        Calendar.getInstance(VN_TIME);

                                month.set(
                                        Calendar.DAY_OF_MONTH,
                                        1
                                );

                                month.add(
                                        Calendar.MONTH,
                                        -6
                                );

                                SimpleDateFormat monthFormat =
                                        new SimpleDateFormat(
                                                "yyyy-MM",
                                                Locale.US
                                        );

                                monthFormat.setTimeZone(VN_TIME);

                                for (int i = 0; i < 7; i++) {

                                    monthly[i] =
                                            BigDecimal.ZERO;

                                    months.add(
                                            monthFormat.format(
                                                    month.getTime()
                                            )
                                    );

                                    month.add(
                                            Calendar.MONTH,
                                            1
                                    );
                                }

                                for (JsonObject invoice : response.body()) {

                                    Date paidDate = parseDate(
                                            stringValue(
                                                    invoice,
                                                    "paid_at"
                                            )
                                    );

                                    if (paidDate == null) {
                                        continue;
                                    }

                                    int index = months.indexOf(
                                            monthFormat.format(paidDate)
                                    );

                                    if (index < 0) {
                                        continue;
                                    }

                                    try {

                                        BigDecimal amount =
                                                invoice.get("total_amount")
                                                        .getAsBigDecimal();

                                        monthly[index] =
                                                monthly[index].add(
                                                        amount
                                                );

                                    } catch (Exception ignored) {
                                    }
                                }

                                drawChart(root, monthly);

                                boolean hasRevenue = false;

                                for (BigDecimal value : monthly) {

                                    if (value.signum() > 0) {
                                        hasRevenue = true;
                                        break;
                                    }
                                }

                                setChartMessage(
                                        root,
                                        hasRevenue
                                                ? "Doanh thu 7 tháng gần đây"
                                                : "Chưa có doanh thu 7 tháng gần đây"
                                );
                            }

                            @Override
                            public void onFailure(
                                    Call<List<JsonObject>> call,
                                    Throwable error
                            ) {

                                if (!isValid(root)) return;

                                setChartMessage(
                                        root,
                                        "Lỗi kết nối biểu đồ"
                                );

                                drawChart(root, null);
                            }
                        });
    }

    private static void setChartMessage(
            View root,
            String message
    ) {

        TextView revenue =
                root.findViewById(
                        R.id.adminRevenueValue
                );

        if (revenue == null
                || !(revenue.getParent()
                instanceof ViewGroup)) {

            return;
        }

        ViewGroup parent =
                (ViewGroup) revenue.getParent();

        int index =
                parent.indexOfChild(revenue) + 1;

        if (index < parent.getChildCount()
                && parent.getChildAt(index)
                instanceof TextView) {

            ((TextView) parent.getChildAt(index))
                    .setText(message);
        }
    }

    // =========================================
    // 13. VE BIEU DO TRONG DASHBOARD
    // =========================================

    private static void drawChart(
            View root,
            BigDecimal[] amounts
    ) {

        TextView revenue =
                root.findViewById(
                        R.id.adminRevenueValue
                );

        if (revenue == null
                || !(revenue.getParent()
                instanceof ViewGroup)) {

            return;
        }

        ViewGroup info =
                (ViewGroup) revenue.getParent();

        if (!(info.getParent()
                instanceof ViewGroup)) {

            return;
        }

        ViewGroup card =
                (ViewGroup) info.getParent();

        if (card.getChildCount() < 2
                || !(card.getChildAt(1)
                instanceof LinearLayout)) {

            return;
        }

        LinearLayout bars =
                (LinearLayout) card.getChildAt(1);

        BigDecimal max =
                BigDecimal.ZERO;

        if (amounts != null) {

            for (BigDecimal amount : amounts) {

                if (amount != null
                        && amount.compareTo(max) > 0) {

                    max = amount;
                }
            }
        }

        for (int i = 0;
             i < 7 && i < bars.getChildCount();
             i++) {

            View bar = bars.getChildAt(i);

            ViewGroup.LayoutParams params =
                    bar.getLayoutParams();

            int height = 2;

            if (amounts != null
                    && i < amounts.length
                    && amounts[i] != null
                    && max.signum() > 0
                    && amounts[i].signum() > 0) {

                double ratio =
                        amounts[i].doubleValue()
                                / max.doubleValue();

                height = Math.max(
                        6,
                        (int) Math.round(
                                72 * ratio
                        )
                );
            }

            params.height = dp(
                    root.getContext(),
                    height
            );

            bar.setLayoutParams(params);
        }
    }

    // =========================================
    // 14. DINH DANG THOI GIAN
    // =========================================

    private static String shortTime(String value) {

        if (value == null) {
            return "";
        }

        if (value.length() >= 5) {
            return value.substring(0, 5);
        }

        return value;
    }

    private static String stringValue(
            JsonObject object,
            String key
    ) {

        try {

            if (object == null
                    || !object.has(key)
                    || object.get(key).isJsonNull()) {

                return "";
            }

            return object.get(key)
                    .getAsString();

        } catch (Exception error) {
            return "";
        }
    }

    private static Date parseDate(String input) {

        if (input == null
                || input.trim().isEmpty()) {

            return null;
        }

        String normalized =
                input.trim().replaceFirst(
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

            SimpleDateFormat format =
                    new SimpleDateFormat(
                            pattern,
                            Locale.US
                    );

            format.setLenient(false);
            format.setTimeZone(VN_TIME);

            ParsePosition position =
                    new ParsePosition(0);

            Date date =
                    format.parse(
                            normalized,
                            position
                    );

            if (date != null
                    && position.getIndex()
                    == normalized.length()) {

                return date;
            }
        }

        return null;
    }

    // =========================================
    // 15. DINH DANG TIEN VIET NAM
    // =========================================

    private static String money(
            BigDecimal amount
    ) {

        if (amount == null) {
            amount = BigDecimal.ZERO;
        }

        NumberFormat format =
                NumberFormat.getNumberInstance(VI);

        format.setMinimumFractionDigits(0);
        format.setMaximumFractionDigits(0);

        format.setRoundingMode(
                RoundingMode.HALF_UP
        );

        return format.format(amount) + " đ";
    }

    // =========================================
    // 16. CAC HAM HO TRO
    // =========================================

    private static void setText(
            View root,
            int id,
            String value
    ) {

        if (root == null) return;

        TextView text =
                root.findViewById(id);

        if (text != null) {
            text.setText(value);
        }
    }

    private static int dp(
            Context context,
            float value
    ) {

        return Math.round(
                value * context.getResources()
                        .getDisplayMetrics()
                        .density
        );
    }

    private static boolean isValid(View root) {

        if (root == null
                || root.getParent() == null) {

            return false;
        }

        Context context =
                root.getContext();

        if (context instanceof Activity) {

            Activity activity =
                    (Activity) context;

            return !activity.isFinishing()
                    && !activity.isDestroyed();
        }

        return true;
    }
}

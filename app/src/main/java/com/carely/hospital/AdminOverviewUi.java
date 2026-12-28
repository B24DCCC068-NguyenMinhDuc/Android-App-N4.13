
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
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public final class AdminOverviewUi {

    private static final Locale VI =
            new Locale("vi", "VN");

    private AdminOverviewUi() {
    }

    // ======================================
    // 1. KHI MO DASHBOARD
    // ======================================

    public static void showLoading(View root) {

        if (root == null) return;

        updateDate(root);
        updateLabels(root);

        setText(root, R.id.adminDoctorCount, "...");
        setText(root, R.id.adminPatientCount, "...");
        setText(root, R.id.adminAppointmentCount, "...");
        setText(root, R.id.adminRevenueValue, "Đang tải");
        setText(root, R.id.adminIncomeValue, "...");
        setText(root, R.id.adminExpenseValue, "—");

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

        loadAdminName(root);
        loadSchedules(root);
        loadRevenueChart(root);
    }

    // ======================================
    // 2. HIEN THI SO LIEU THAT
    // ======================================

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

        // Database chua co tong chi
        setText(
                root,
                R.id.adminExpenseValue,
                "—"
        );
    }

    public static void showError(View root) {

        if (!isValid(root)) return;

        setText(root, R.id.adminDoctorCount, "—");
        setText(root, R.id.adminPatientCount, "—");
        setText(root, R.id.adminAppointmentCount, "—");
        setText(root, R.id.adminRevenueValue, "—");
        setText(root, R.id.adminIncomeValue, "—");
        setText(root, R.id.adminExpenseValue, "—");
    }

    // ======================================
    // 3. SUA NHAN THONG KE
    // ======================================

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

        TextView revenue = root.findViewById(
                R.id.adminRevenueValue
        );

        if (revenue != null &&
                revenue.getParent() instanceof ViewGroup) {

            ViewGroup parent =
                    (ViewGroup) revenue.getParent();

            if (parent.getChildCount() > 0 &&
                    parent.getChildAt(0)
                            instanceof TextView) {

                ((TextView) parent.getChildAt(0))
                        .setText("TỔNG DOANH THU");
            }
        }

        // Sua ten phan lich truc tren Figma
        TextView scheduleDate = root.findViewById(
                R.id.adminScheduleDate
        );

        if (scheduleDate != null &&
                scheduleDate.getParent()
                        instanceof ViewGroup) {

            ViewGroup header =
                    (ViewGroup) scheduleDate.getParent();

            if (header.getChildCount() > 0 &&
                    header.getChildAt(0)
                            instanceof TextView) {

                ((TextView) header.getChildAt(0))
                        .setText("Lịch làm việc hôm nay");
            }
        }
    }

    private static void changeCountLabel(
            View root,
            int countId,
            String newLabel
    ) {

        TextView count = root.findViewById(
                countId
        );

        if (count == null ||
                !(count.getParent()
                        instanceof ViewGroup)) {
            return;
        }

        ViewGroup parent =
                (ViewGroup) count.getParent();

        int index =
                parent.indexOfChild(count) + 1;

        if (index < parent.getChildCount() &&
                parent.getChildAt(index)
                        instanceof TextView) {

            ((TextView) parent.getChildAt(index))
                    .setText(newLabel);
        }
    }

    // ======================================
    // 4. NGAY THANG HIEN TAI
    // ======================================

    private static void updateDate(View root) {

        Date now = new Date();

        String fullDate =
                new SimpleDateFormat(
                        "EEEE, dd 'tháng' MM",
                        VI
                ).format(now).toUpperCase(VI);

        String shortDate =
                new SimpleDateFormat(
                        "dd/MM",
                        VI
                ).format(now);

        setText(
                root,
                R.id.adminToday,
                fullDate
        );

        setText(
                root,
                R.id.adminScheduleDate,
                shortDate
        );
    }

    // ======================================
    // 5. TEN ADMIN DANG DANG NHAP
    // ======================================

    private static String greeting() {

        int hour = Calendar.getInstance()
                .get(Calendar.HOUR_OF_DAY);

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
                new SessionManager(
                        root.getContext()
                );

        String userId = session.getUserId();
        String savedName = session.getFullName();

        if (savedName != null &&
                !savedName.trim().isEmpty()) {

            setText(
                    root,
                    R.id.adminGreeting,
                    greeting() + savedName
            );
        }

        if (userId == null ||
                userId.trim().isEmpty()) {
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

                                if (!response.isSuccessful() ||
                                        response.body() == null ||
                                        response.body().isEmpty()) {
                                    return;
                                }

                                Profile profile =
                                        response.body().get(0);

                                if (!"admin".equalsIgnoreCase(
                                        profile.getRole())) {
                                    return;
                                }

                                String name =
                                        profile.getFullName();

                                if (name != null &&
                                        !name.trim().isEmpty()) {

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
                                // Giu ten da luu trong phien
                            }
                        });
    }

    // ======================================
    // 6. LICH LAM VIEC BAC SI
    // ======================================

    private static void loadSchedules(View root) {

        // DoctorSchedule cua du an:
        // 0 = Chu Nhat, 1 = Thu Hai,
        // ..., 6 = Thu Bay.

        int today = Calendar.getInstance()
                .get(Calendar.DAY_OF_WEEK) - 1;

        SupabaseClient.getInstance()
                .getApi()
                .getAdminSchedulesForDay(
                        "eq." + today,
                        "doctor_id,day_of_week," +
                                "start_time,end_time," +
                                "room_number,is_available",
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

                                if (!response.isSuccessful() ||
                                        response.body() == null) {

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

    private static void loadDoctorNames(
            View root,
            List<DoctorSchedule> schedules
    ) {

        SupabaseClient.getInstance()
                .getApi()
                .getDoctors(
                        "eq.doctor",
                        "eq.true",
                        "id,full_name,specialty," +
                                "department,is_active"
                )
                .enqueue(
                        new Callback<List<Profile>>() {

                            @Override
                            public void onResponse(
                                    Call<List<Profile>> call,
                                    Response<List<Profile>> response
                            ) {

                                if (!isValid(root)) return;

                                if (!response.isSuccessful() ||
                                        response.body() == null) {

                                    showScheduleMessage(
                                            root,
                                            "Không tải được thông tin bác sĩ"
                                    );
                                    return;
                                }

                                Map<String, Profile> doctors =
                                        new HashMap<>();

                                for (Profile profile :
                                        response.body()) {

                                    doctors.put(
                                            profile.getId(),
                                            profile
                                    );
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

    // Tim dung khung danh sach trong Figma
    private static LinearLayout scheduleList(
            View root
    ) {

        TextView date = root.findViewById(
                R.id.adminScheduleDate
        );

        if (date == null ||
                !(date.getParent()
                        instanceof ViewGroup)) {
            return null;
        }

        View header = (View) date.getParent();

        if (!(header.getParent()
                instanceof ViewGroup)) {
            return null;
        }

        ViewGroup page =
                (ViewGroup) header.getParent();

        int next =
                page.indexOfChild(header) + 1;

        if (next < page.getChildCount() &&
                page.getChildAt(next)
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

        TextView text = new TextView(
                root.getContext()
        );

        text.setText(message);
        text.setTextSize(12);

        text.setTextColor(
                root.getContext().getColor(
                        R.color.text_muted
                )
        );

        text.setGravity(
                Gravity.CENTER_VERTICAL
        );

        list.addView(
                text,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(root.getContext(), 60)
                )
        );
    }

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

            Profile doctor = doctors.get(
                    schedule.getDoctorId()
            );

            if (doctor == null) {
                continue;
            }

            if (added > 0) {

                View line = new View(
                        root.getContext()
                );

                line.setBackgroundColor(
                        root.getContext().getColor(
                                R.color.line
                        )
                );

                list.addView(
                        line,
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

        row.setGravity(
                Gravity.CENTER_VERTICAL
        );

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

        // THONG TIN BAC SI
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

        TextView name =
                new TextView(context);

        String doctorName =
                doctor.getFullName();

        if (!doctorName.startsWith("BS.") &&
                !doctorName.startsWith("Bác sĩ")) {

            doctorName = "BS. " + doctorName;
        }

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
        TextView details =
                new TextView(context);

        String specialty =
                doctor.getSpecialty();

        if (specialty == null ||
                specialty.trim().isEmpty()) {

            specialty =
                    doctor.getDepartment();
        }

        String hours =
                schedule.getTimeRange();

        String subtitle =
                specialty == null ||
                        specialty.trim().isEmpty()
                        ? hours
                        : specialty + " · " + hours;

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

        LinearLayout.LayoutParams detailParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );

        detailParams.topMargin =
                dp(context, 4);

        info.addView(
                details,
                detailParams
        );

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

    private static String scheduleState(
            DoctorSchedule schedule
    ) {

        if (!Boolean.TRUE.equals(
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

        // Ca qua dem can quy tac rieng
        if (end.compareTo(start) <= 0) {
            return "Ca qua đêm";
        }

        String now =
                new SimpleDateFormat(
                        "HH:mm",
                        Locale.US
                ).format(new Date());

        if (now.compareTo(start) < 0) {
            return "Ca sau";
        }

        if (now.compareTo(end) >= 0) {
            return "Đã hết giờ";
        }

        return "Trong giờ";
    }

    // ======================================
    // 7. BIEU DO DOANH THU 7 THANG
    // ======================================

    private static void loadRevenueChart(View root) {

        Calendar start =
                Calendar.getInstance();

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

        String fromDate =
                new SimpleDateFormat(
                        "yyyy-MM-dd'T'HH:mm:ssXXX",
                        Locale.US
                ).format(start.getTime());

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

                                if (!response.isSuccessful() ||
                                        response.body() == null) {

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
                                        Calendar.getInstance();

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

                                for (JsonObject invoice :
                                        response.body()) {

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
                                            monthFormat.format(
                                                    paidDate
                                            )
                                    );

                                    if (index < 0) {
                                        continue;
                                    }

                                    try {

                                        BigDecimal amount =
                                                invoice.get(
                                                        "total_amount"
                                                ).getAsBigDecimal();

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

    // Thay dong +12.4% mau bang noi dung that
    private static void setChartMessage(
            View root,
            String message
    ) {

        TextView revenue = root.findViewById(
                R.id.adminRevenueValue
        );

        if (revenue == null ||
                !(revenue.getParent()
                        instanceof ViewGroup)) {
            return;
        }

        ViewGroup parent =
                (ViewGroup) revenue.getParent();

        int index =
                parent.indexOfChild(revenue) + 1;

        if (index < parent.getChildCount() &&
                parent.getChildAt(index)
                        instanceof TextView) {

            ((TextView) parent.getChildAt(index))
                    .setText(message);
        }
    }

    private static void drawChart(
            View root,
            BigDecimal[] amounts
    ) {

        TextView revenue = root.findViewById(
                R.id.adminRevenueValue
        );

        if (revenue == null ||
                !(revenue.getParent()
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

        if (card.getChildCount() < 2 ||
                !(card.getChildAt(1)
                        instanceof LinearLayout)) {
            return;
        }

        LinearLayout bars =
                (LinearLayout) card.getChildAt(1);

        BigDecimal max =
                BigDecimal.ZERO;

        if (amounts != null) {

            for (BigDecimal value : amounts) {

                if (value.compareTo(max) > 0) {
                    max = value;
                }
            }
        }

        for (int i = 0;
             i < 7 && i < bars.getChildCount();
             i++) {

            View bar =
                    bars.getChildAt(i);

            ViewGroup.LayoutParams params =
                    bar.getLayoutParams();

            int height = 2;

            if (amounts != null &&
                    max.signum() > 0 &&
                    amounts[i].signum() > 0) {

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

    // ======================================
    // 8. CAC HAM HO TRO
    // ======================================

    private static String shortTime(
            String value
    ) {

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

            if (object == null ||
                    !object.has(key) ||
                    object.get(key).isJsonNull()) {
                return "";
            }

            return object.get(key)
                    .getAsString();

        } catch (Exception e) {
            return "";
        }
    }

    private static Date parseDate(String input) {

        if (input == null ||
                input.isEmpty()) {
            return null;
        }

        String normalized = input.replaceFirst(
                "\\.(\\d{3})\\d+",
                ".$1"
        );

        String[] patterns = {
                "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
                "yyyy-MM-dd'T'HH:mm:ssXXX",
                "yyyy-MM-dd'T'HH:mm:ss.SSS",
                "yyyy-MM-dd'T'HH:mm:ss"
        };

        for (String pattern : patterns) {

            try {

                SimpleDateFormat format =
                        new SimpleDateFormat(
                                pattern,
                                Locale.US
                        );

                format.setLenient(false);

                return format.parse(normalized);

            } catch (Exception ignored) {
            }
        }

        return null;
    }

    private static String money(
            BigDecimal amount
    ) {

        if (amount == null) {
            amount = BigDecimal.ZERO;
        }

        NumberFormat format =
                NumberFormat.getNumberInstance(VI);

        format.setMaximumFractionDigits(0);

        return format.format(amount) + " đ";
    }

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
                        .getDisplayMetrics().density
        );
    }

    private static boolean isValid(View root) {

        if (root == null ||
                root.getParent() == null) {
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

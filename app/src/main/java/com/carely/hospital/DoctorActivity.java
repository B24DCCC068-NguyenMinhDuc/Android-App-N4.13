package com.carely.hospital;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import com.carely.hospital.data.SessionManager;
import com.carely.hospital.data.api.SupabaseClient;
import com.carely.hospital.data.model.Appointment;
import com.carely.hospital.data.model.Patient;
import com.carely.hospital.data.repository.AppointmentRepository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

@SuppressLint("SetTextI18n")
public class DoctorActivity extends Activity {

    private ImageView navHomeIcon, navScheduleIcon, navExamIcon, navPeopleIcon, navProfileIcon;
    private TextView navHomeLabel, navScheduleLabel, navExamLabel, navPeopleLabel, navProfileLabel;
    private View tabHomeContent, tabScheduleContent, tabWaitingContent, tabPatientsContent, tabProfileContent;

    private final List<String[]> allPatients = new ArrayList<>();
    private final List<String[]> filteredPatients = new ArrayList<>();
    private BaseAdapter patientsAdapter;
    private TextView tvTotalMyPatients, chipFilterAll, chipFilterTreating, chipFilterFollowUp;
    private String currentFilterStatus = "all";
    private String currentSearchKeyword = "";

    private final List<Appointment> waitingAppointments = new ArrayList<>();
    private BaseAdapter waitingAdapter;

    private SessionManager sessionManager;
    private AppointmentRepository appointmentRepository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_doctor);

        sessionManager = new SessionManager(this);
        sessionManager.restoreSession();
        appointmentRepository = new AppointmentRepository();

        tabHomeContent = findViewById(R.id.tabHomeContent);
        tabScheduleContent = findViewById(R.id.tabScheduleContent);
        tabWaitingContent = findViewById(R.id.tabWaitingContent);
        tabPatientsContent = findViewById(R.id.tabPatientsContent);
        tabProfileContent = findViewById(R.id.tabProfileContent);

        TextView headerInitials = findViewById(R.id.headerInitials);
        if (headerInitials != null) {
            String initials = sessionManager.getInitials();
            if (initials != null && !initials.isEmpty()) {
                headerInitials.setText(initials);
            }
            headerInitials.setOnClickListener(view -> selectBottomTab("profile"));
        }

        TextView tvDoctorGreeting = findViewById(R.id.tvDoctorGreeting);
        if (tvDoctorGreeting != null) {
            String fullName = sessionManager.getFullName();
            if (fullName != null && !fullName.isEmpty()) {
                tvDoctorGreeting.setText("Xin chào, " + fullName);
            }
        }

        View registerScheduleButton = findViewById(R.id.registerScheduleButton);
        if (registerScheduleButton != null) {
            registerScheduleButton.setOnClickListener(view -> selectBottomTab("schedule"));
        }

        View reviewProfileButton = findViewById(R.id.reviewProfileButton);
        if (reviewProfileButton != null) {
            reviewProfileButton.setOnClickListener(view -> selectBottomTab("profile"));
        }

        View editProfileButton = findViewById(R.id.editProfileButton);
        if (editProfileButton != null) {
            editProfileButton.setOnClickListener(view -> selectBottomTab("profile"));
        }

        View btnStartNextExam = findViewById(R.id.btnStartNextExam);
        if (btnStartNextExam != null) {
            btnStartNextExam.setOnClickListener(view -> {
                if (!waitingAppointments.isEmpty()) {
                    openExamScreen(waitingAppointments.get(0));
                } else {
                    startActivity(new Intent(DoctorActivity.this, MedicalExamActivity.class));
                }
            });
        }

        View notificationButton = findViewById(R.id.notificationButton);
        if (notificationButton != null) {
            notificationButton.setOnClickListener(
                    view -> Toast.makeText(this, "Không có thông báo mới", Toast.LENGTH_SHORT).show()
            );
        }

        setupBottomNavigation();
        setupPatientsList();
        setupWaitingList();
        loadDataFromSupabase();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadDataFromSupabase();
    }

    private void loadDataFromSupabase() {
        String doctorId = sessionManager.getUserId();
        if (doctorId == null || doctorId.isEmpty()) {
            loadFallbackDemoData();
            return;
        }

        appointmentRepository.getAppointmentsForDoctor(doctorId).enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<List<Appointment>> call, Response<List<Appointment>> response) {
                if (response.isSuccessful() && response.body() != null && !response.body().isEmpty()) {
                    bindAppointmentsData(response.body());
                } else {
                    fetchAllOrFallback();
                }
            }

            @Override
            public void onFailure(Call<List<Appointment>> call, Throwable t) {
                loadFallbackDemoData();
            }
        });
    }

    private void fetchAllOrFallback() {
        appointmentRepository.getAllAppointments().enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<List<Appointment>> call, Response<List<Appointment>> response) {
                if (response.isSuccessful() && response.body() != null && !response.body().isEmpty()) {
                    bindAppointmentsData(response.body());
                } else {
                    loadFallbackDemoData();
                }
            }

            @Override
            public void onFailure(Call<List<Appointment>> call, Throwable t) {
                loadFallbackDemoData();
            }
        });
    }

    private void bindAppointmentsData(List<Appointment> appointments) {
        waitingAppointments.clear();
        Map<String, String[]> uniquePatients = new LinkedHashMap<>();

        for (Appointment appt : appointments) {
            String status = appt.getStatus();
            if (!"completed".equalsIgnoreCase(status) && !"cancelled".equalsIgnoreCase(status)) {
                waitingAppointments.add(appt);
            }

            String pId = appt.getPatientId() != null ? appt.getPatientId() : appt.getPatientName();
            if (!uniquePatients.containsKey(pId)) {
                String pName = appt.getPatientName();
                String initials = getInitialsFromName(pName);
                String ageGender = buildPatientMeta(appt.getPatient());
                String condition = appt.getReason().isEmpty() ? "Khám tổng quát" : appt.getReason();
                String lastVisit = "Lịch hẹn: " + appt.getDisplayTime();
                String filterTag = "completed".equalsIgnoreCase(status) ? "followup" : "treating";

                uniquePatients.put(pId, new String[]{
                        initials, pName, ageGender, condition, lastVisit, filterTag
                });
            }
        }

        waitingAdapter.notifyDataSetChanged();
        updateDashboardOverview(appointments);
        loadAllPatientsFromSupabase(uniquePatients);
    }

    private void loadFallbackDemoData() {
        List<Appointment> demoList = new ArrayList<>();

        Appointment a1 = new Appointment();
        a1.setAppointmentDate("2026-11-29T09:30:00+00:00");
        a1.setStatus("confirmed");
        a1.setReason("Tái khám tim mạch");
        Patient p1 = new Patient();
        p1.setFullName("Robert Olson");
        p1.setGender("45 tuổi · Nam");
        p1.setPhone("0912 345 678");
        p1.setAllergies("Penicillin");
        a1.setPatient(p1);

        Appointment a2 = new Appointment();
        a2.setAppointmentDate("2026-11-29T10:15:00+00:00");
        a2.setStatus("confirmed");
        a2.setReason("Khám định kỳ");
        Patient p2 = new Patient();
        p2.setFullName("Julia Peterson");
        p2.setGender("32 tuổi · Nữ");
        p2.setPhone("0987 654 321");
        a2.setPatient(p2);

        Appointment a3 = new Appointment();
        a3.setAppointmentDate("2026-11-29T11:00:00+00:00");
        a3.setStatus("confirmed");
        a3.setReason("Khám lần đầu · Đau họng");
        Patient p3 = new Patient();
        p3.setFullName("Michael Scott");
        p3.setGender("58 tuổi · Nam");
        p3.setPhone("0901 222 333");
        a3.setPatient(p3);

        Appointment a4 = new Appointment();
        a4.setAppointmentDate("2026-11-29T13:30:00+00:00");
        a4.setStatus("confirmed");
        a4.setReason("Tái khám huyết áp");
        Patient p4 = new Patient();
        p4.setFullName("Anna Cooper");
        p4.setGender("29 tuổi · Nữ");
        p4.setPhone("0933 444 555");
        a4.setPatient(p4);

        demoList.add(a1);
        demoList.add(a2);
        demoList.add(a3);
        demoList.add(a4);

        waitingAppointments.clear();
        waitingAppointments.addAll(demoList);
        waitingAdapter.notifyDataSetChanged();

        updateDashboardOverview(demoList);

        allPatients.clear();
        allPatients.add(new String[]{"RO", "Robert Olson", "45 tuổi · Nam", "Tăng huyết áp", "Khám gần nhất: 17/06/2026", "followup"});
        allPatients.add(new String[]{"JP", "Julia Peterson", "32 tuổi · Nữ", "Khám định kỳ", "Khám gần nhất: 20/06/2026", "treating"});
        allPatients.add(new String[]{"MS", "Michael Scott", "58 tuổi · Nam", "Viêm họng cấp", "Khám gần nhất: 15/06/2026", "treating"});
        allPatients.add(new String[]{"AC", "Anna Cooper", "29 tuổi · Nữ", "Rối loạn tiền đình", "Khám gần nhất: 22/06/2026", "followup"});
        applyPatientFilters();
    }

    private void updateDashboardOverview(List<Appointment> allAppointments) {
        TextView tvSummary = findViewById(R.id.tvDoctorAppointmentSummary);
        TextView tvTodayCount = findViewById(R.id.tvTodayAppointmentCount);
        TextView tvNextAvatar = findViewById(R.id.tvNextPatientAvatar);
        TextView tvNextTitle = findViewById(R.id.tvNextPatientTitle);
        TextView tvNextTimeRoom = findViewById(R.id.tvNextPatientTimeRoom);
        TextView tvAfternoonNote = findViewById(R.id.tvAfternoonAppointmentsNote);
        LinearLayout containerToday = findViewById(R.id.containerTodayAppointments);

        int waitingCount = waitingAppointments.size();

        if (tvSummary != null) {
            tvSummary.setText("Bạn có " + waitingCount + " lịch hẹn hôm nay");
        }
        if (tvTodayCount != null) {
            tvTodayCount.setText(allAppointments.size() + " lịch hẹn");
        }

        if (!waitingAppointments.isEmpty()) {
            Appointment next = waitingAppointments.get(0);
            String name = next.getPatientName();
            String reason = next.getReason().isEmpty() ? "Khám bệnh" : next.getReason();

            if (tvNextAvatar != null) tvNextAvatar.setText(getInitialsFromName(name));
            if (tvNextTitle != null) tvNextTitle.setText(name + " - " + reason);
            if (tvNextTimeRoom != null) tvNextTimeRoom.setText(next.getDisplayTime() + " · Phòng 302");
        } else {
            if (tvNextAvatar != null) tvNextAvatar.setText("--");
            if (tvNextTitle != null) tvNextTitle.setText("Chưa có lịch hẹn tiếp theo");
            if (tvNextTimeRoom != null) tvNextTimeRoom.setText("Danh sách chờ trống");
        }

        if (containerToday != null) {
            containerToday.removeAllViews();

            if (allAppointments.isEmpty()) {
                TextView emptyView = new TextView(this);
                emptyView.setText("Chưa có lịch hẹn nào");
                emptyView.setTextColor(getColor(R.color.text_muted));
                emptyView.setPadding(0, 36, 0, 36);
                emptyView.setGravity(Gravity.CENTER);
                containerToday.addView(emptyView);
            } else {
                for (int i = 0; i < allAppointments.size(); i++) {
                    Appointment appt = allAppointments.get(i);
                    containerToday.addView(createDashboardAppointmentRow(appt));

                    if (i < allAppointments.size() - 1) {
                        View divider = new View(this);
                        divider.setLayoutParams(new LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT, 2));
                        divider.setBackgroundColor(getColor(R.color.line));
                        containerToday.addView(divider);
                    }
                }
            }
        }

        if (tvAfternoonNote != null) {
            tvAfternoonNote.setVisibility(View.GONE);
        }
    }

    private View createDashboardAppointmentRow(Appointment appt) {
        LinearLayout row = new LinearLayout(this);
        row.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, 32, 0, 32);

        TextView tvTime = new TextView(this);
        tvTime.setLayoutParams(new LinearLayout.LayoutParams(150, ViewGroup.LayoutParams.WRAP_CONTENT));
        tvTime.setText(appt.getDisplayTime());
        tvTime.setTextColor(getColor(R.color.teal_dark));
        tvTime.setTextSize(14f);
        tvTime.setTypeface(null, Typeface.BOLD);

        LinearLayout infoBox = new LinearLayout(this);
        infoBox.setLayoutParams(new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        infoBox.setOrientation(LinearLayout.VERTICAL);

        TextView tvName = new TextView(this);
        tvName.setText(appt.getPatientName());
        tvName.setTextColor(getColor(R.color.text_primary));
        tvName.setTextSize(15f);
        tvName.setTypeface(null, Typeface.BOLD);

        TextView tvSub = new TextView(this);
        String reason = appt.getReason().isEmpty() ? "Khám tổng quát" : appt.getReason();
        String statusLabel = "completed".equalsIgnoreCase(appt.getStatus()) ? "Đã khám" : "Chờ khám";
        tvSub.setText(reason + " · " + statusLabel);
        tvSub.setTextColor(getColor(R.color.text_muted));
        tvSub.setTextSize(13f);

        infoBox.addView(tvName);
        infoBox.addView(tvSub);

        TextView tvArrow = new TextView(this);
        tvArrow.setText("›");
        tvArrow.setTextColor(getColor(R.color.text_muted));
        tvArrow.setTextSize(20f);

        row.addView(tvTime);
        row.addView(infoBox);
        row.addView(tvArrow);

        row.setOnClickListener(v -> openExamScreen(appt));
        return row;
    }

    private void loadAllPatientsFromSupabase(Map<String, String[]> appointmentPatientsMap) {
        SupabaseClient.api().getAllPatients("*", "created_at.desc").enqueue(new Callback<>() {
            @Override
            public void onResponse(Call<List<Patient>> call, Response<List<Patient>> response) {
                Map<String, String[]> mergedMap = new LinkedHashMap<>(appointmentPatientsMap);

                if (response.isSuccessful() && response.body() != null) {
                    for (Patient p : response.body()) {
                        String pId = p.getId() != null ? p.getId() : p.getFullName();
                        if (!mergedMap.containsKey(pId)) {
                            String name = p.getFullName() != null ? p.getFullName() : "Bệnh nhân";
                            mergedMap.put(pId, new String[]{
                                    getInitialsFromName(name),
                                    name,
                                    buildPatientMeta(p),
                                    "Hồ sơ hệ thống",
                                    "Đã đăng ký",
                                    "treating"
                            });
                        }
                    }
                }

                allPatients.clear();
                allPatients.addAll(mergedMap.values());
                applyPatientFilters();
            }

            @Override
            public void onFailure(Call<List<Patient>> call, Throwable t) {
                allPatients.clear();
                allPatients.addAll(appointmentPatientsMap.values());
                applyPatientFilters();
            }
        });
    }

    private String getInitialsFromName(String name) {
        if (name == null || name.trim().isEmpty()) return "BN";
        String[] parts = name.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase();
        }
        return ("" + parts[0].charAt(0) + parts[parts.length - 1].charAt(0)).toUpperCase();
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

    private void openExamScreen(Appointment appt) {
        String name = appt.getPatientName();
        Intent intent = new Intent(DoctorActivity.this, MedicalExamActivity.class);
        intent.putExtra("appointment_id", appt.getId());
        intent.putExtra("patient_id", appt.getPatientId());
        intent.putExtra("time", appt.getDisplayTime());
        intent.putExtra("initials", getInitialsFromName(name));
        intent.putExtra("name", name);
        intent.putExtra("reason", appt.getReason());

        if (appt.getPatient() != null) {
            intent.putExtra("phone", appt.getPatient().getPhone());
            intent.putExtra("gender", appt.getPatient().getGender());
            intent.putExtra("allergies", appt.getPatient().getAllergies());
        }
        startActivity(intent);
    }

    private void setupPatientsList() {
        ListView lvDoctorPatients = findViewById(R.id.lvDoctorPatients);
        tvTotalMyPatients = findViewById(R.id.tvTotalMyPatients);
        chipFilterAll = findViewById(R.id.chipFilterAll);
        chipFilterTreating = findViewById(R.id.chipFilterTreating);
        chipFilterFollowUp = findViewById(R.id.chipFilterFollowUp);
        EditText edtSearchPatient = findViewById(R.id.edtSearchPatient);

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
                    convertView = getLayoutInflater().inflate(R.layout.item_doctor_patient, parent, false);
                }
                String[] p = filteredPatients.get(position);
                ((TextView) convertView.findViewById(R.id.tvPatientListAvatar)).setText(p[0]);
                ((TextView) convertView.findViewById(R.id.tvPatientListName)).setText(p[1]);
                ((TextView) convertView.findViewById(R.id.tvPatientListAgeGender)).setText(p[2]);
                ((TextView) convertView.findViewById(R.id.tvPatientListCondition)).setText(p[3]);
                ((TextView) convertView.findViewById(R.id.tvPatientListLastVisit)).setText(p[4]);
                return convertView;
            }
        };

        lvDoctorPatients.setAdapter(patientsAdapter);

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

    private void filterPatients(String status) {
        currentFilterStatus = status;
        applyPatientFilters();
    }

    private void applyPatientFilters() {
        filteredPatients.clear();
        for (String[] p : allPatients) {
            boolean matchStatus = currentFilterStatus.equals("all") || p[5].equals(currentFilterStatus);
            boolean matchKeyword = currentSearchKeyword.isEmpty()
                    || p[1].toLowerCase().contains(currentSearchKeyword)
                    || p[2].toLowerCase().contains(currentSearchKeyword)
                    || p[3].toLowerCase().contains(currentSearchKeyword);

            if (matchStatus && matchKeyword) {
                filteredPatients.add(p);
            }
        }
        patientsAdapter.notifyDataSetChanged();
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
        chip.setTextColor(getColor(selected ? R.color.white : R.color.text_muted));
        chip.setTypeface(null, selected ? Typeface.BOLD : Typeface.NORMAL);
    }

    private void setupWaitingList() {
        ListView lvWaitingPatients = findViewById(R.id.lvWaitingPatients);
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
                    convertView = getLayoutInflater().inflate(R.layout.item_patient_waiting, parent, false);
                }
                Appointment appt = waitingAppointments.get(position);
                String name = appt.getPatientName();

                ((TextView) convertView.findViewById(R.id.tvAppointmentTime)).setText(appt.getDisplayTime());
                ((TextView) convertView.findViewById(R.id.tvAvatarInitials)).setText(getInitialsFromName(name));
                ((TextView) convertView.findViewById(R.id.tvPatientName)).setText(name);
                ((TextView) convertView.findViewById(R.id.tvExamReason)).setText(
                        appt.getReason().isEmpty() ? "Khám bệnh theo lịch hẹn" : appt.getReason()
                );

                Button btnStart = convertView.findViewById(R.id.btnStartExam);
                btnStart.setOnClickListener(v -> openExamScreen(appt));
                return convertView;
            }
        };

        lvWaitingPatients.setAdapter(waitingAdapter);
    }

    private void setupBottomNavigation() {
        navHomeIcon = findViewById(R.id.navHomeIcon);
        navScheduleIcon = findViewById(R.id.navScheduleIcon);
        navExamIcon = findViewById(R.id.navExamIcon);
        navPeopleIcon = findViewById(R.id.navPeopleIcon);
        navProfileIcon = findViewById(R.id.navProfileIcon);

        navHomeLabel = findViewById(R.id.navHomeLabel);
        navScheduleLabel = findViewById(R.id.navScheduleLabel);
        navExamLabel = findViewById(R.id.navExamLabel);
        navPeopleLabel = findViewById(R.id.navPeopleLabel);
        navProfileLabel = findViewById(R.id.navProfileLabel);

        View navHome = findViewById(R.id.navHome);
        View navSchedule = findViewById(R.id.navSchedule);
        View navExam = findViewById(R.id.navExam);
        View navPeople = findViewById(R.id.navPeople);
        View navProfile = findViewById(R.id.navProfile);

        if (navHome != null) navHome.setOnClickListener(v -> selectBottomTab("home"));
        if (navSchedule != null) navSchedule.setOnClickListener(v -> selectBottomTab("schedule"));
        if (navExam != null) navExam.setOnClickListener(v -> selectBottomTab("exam"));
        if (navPeople != null) navPeople.setOnClickListener(v -> selectBottomTab("people"));
        if (navProfile != null) navProfile.setOnClickListener(v -> selectBottomTab("profile"));
    }

    private void selectBottomTab(String tab) {
        boolean isHome = tab.equals("home");
        boolean isSchedule = tab.equals("schedule");
        boolean isExam = tab.equals("exam");
        boolean isPeople = tab.equals("people");
        boolean isProfile = tab.equals("profile");

        int activeColor = getColor(R.color.teal);
        int inactiveColor = getColor(R.color.text_muted);

        if (tabHomeContent != null) tabHomeContent.setVisibility(isHome ? View.VISIBLE : View.GONE);
        if (tabScheduleContent != null) tabScheduleContent.setVisibility(isSchedule ? View.VISIBLE : View.GONE);
        if (tabWaitingContent != null) tabWaitingContent.setVisibility(isExam ? View.VISIBLE : View.GONE);
        if (tabPatientsContent != null) tabPatientsContent.setVisibility(isPeople ? View.VISIBLE : View.GONE);
        if (tabProfileContent != null) tabProfileContent.setVisibility(isProfile ? View.VISIBLE : View.GONE);

        if (navHomeIcon != null && navHomeLabel != null) {
            navHomeIcon.setColorFilter(isHome ? activeColor : inactiveColor);
            navHomeLabel.setTextColor(isHome ? activeColor : inactiveColor);
        }
        if (navScheduleIcon != null && navScheduleLabel != null) {
            navScheduleIcon.setColorFilter(isSchedule ? activeColor : inactiveColor);
            navScheduleLabel.setTextColor(isSchedule ? activeColor : inactiveColor);
        }
        if (navExamIcon != null && navExamLabel != null) {
            navExamIcon.setBackgroundResource(isExam ? R.drawable.bg_button : R.drawable.bg_button_secondary);
            navExamIcon.setColorFilter(isExam ? getColor(R.color.white) : activeColor);
            navExamLabel.setTextColor(isExam ? activeColor : inactiveColor);
        }
        if (navPeopleIcon != null && navPeopleLabel != null) {
            navPeopleIcon.setColorFilter(isPeople ? activeColor : inactiveColor);
            navPeopleLabel.setTextColor(isPeople ? activeColor : inactiveColor);
        }
        if (navProfileIcon != null && navProfileLabel != null) {
            navProfileIcon.setColorFilter(isProfile ? activeColor : inactiveColor);
            navProfileLabel.setTextColor(isProfile ? activeColor : inactiveColor);
        }
    }
}
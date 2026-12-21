-- ========================================================================
-- QUICK SEED ALL DATA FOR CARELY HOSPITAL
-- Chạy script này trong Supabase Dashboard -> SQL Editor -> Run
-- ========================================================================

CREATE EXTENSION IF NOT EXISTS pgcrypto;

SET search_path = public, auth, extensions;

DO $$
DECLARE
  -- UUID hợp lệ (chỉ gồm ký tự hex 0-9 và a-f)
  v_doctor_auth_id  uuid := 'd0000000-0000-0000-0000-000000000001';
  v_patient_auth_id uuid := 'b0000000-0000-0000-0000-000000000001';
  v_admin_auth_id   uuid := 'a0000000-0000-0000-0000-000000000001';
  
  v_patient_id      uuid := '11111111-1111-1111-1111-000000000001';
  v_appointment_id  uuid := '33333333-3333-3333-3333-000000000001';
  v_appointment_id2 uuid := '33333333-3333-3333-3333-000000000099';
  v_med_record_id   uuid := '44444444-4444-4444-4444-000000000001';
  v_presc_id        uuid := '55555555-5555-5555-5555-000000000001';
BEGIN

  -- 1. Tạo 3 tài khoản Auth (Mật khẩu: 123456)
  -- Doctor: doctor@carely.com
  INSERT INTO auth.users (
    id, instance_id, aud, role, email, encrypted_password, email_confirmed_at,
    raw_app_meta_data, raw_user_meta_data, created_at, updated_at
  ) VALUES (
    v_doctor_auth_id, '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
    'doctor@carely.com', crypt('123456', gen_salt('bf')), now(),
    '{"provider":"email","providers":["email"]}', '{"role":"doctor","full_name":"Dr. Maya Chen"}', now(), now()
  ) ON CONFLICT (id) DO UPDATE SET encrypted_password = crypt('123456', gen_salt('bf'));

  -- Patient: patient@carely.com
  INSERT INTO auth.users (
    id, instance_id, aud, role, email, encrypted_password, email_confirmed_at,
    raw_app_meta_data, raw_user_meta_data, created_at, updated_at
  ) VALUES (
    v_patient_auth_id, '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
    'patient@carely.com', crypt('123456', gen_salt('bf')), now(),
    '{"provider":"email","providers":["email"]}', '{"role":"patient","full_name":"Sarah Jenkins"}', now(), now()
  ) ON CONFLICT (id) DO UPDATE SET encrypted_password = crypt('123456', gen_salt('bf'));

  -- Admin: admin@carely.com
  INSERT INTO auth.users (
    id, instance_id, aud, role, email, encrypted_password, email_confirmed_at,
    raw_app_meta_data, raw_user_meta_data, created_at, updated_at
  ) VALUES (
    v_admin_auth_id, '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated',
    'admin@carely.com', crypt('123456', gen_salt('bf')), now(),
    '{"provider":"email","providers":["email"]}', '{"role":"admin","full_name":"Jordan Lee"}', now(), now()
  ) ON CONFLICT (id) DO UPDATE SET encrypted_password = crypt('123456', gen_salt('bf'));

  -- Tạo identities bắt buộc trong auth.identities để GoTrue không bị lỗi 500
  INSERT INTO auth.identities (
    provider_id, user_id, identity_data, provider, last_sign_in_at, created_at, updated_at
  ) VALUES 
    (v_doctor_auth_id::text, v_doctor_auth_id, json_build_object('sub', v_doctor_auth_id::text, 'email', 'doctor@carely.com')::jsonb, 'email', now(), now(), now()),
    (v_patient_auth_id::text, v_patient_auth_id, json_build_object('sub', v_patient_auth_id::text, 'email', 'patient@carely.com')::jsonb, 'email', now(), now(), now()),
    (v_admin_auth_id::text, v_admin_auth_id, json_build_object('sub', v_admin_auth_id::text, 'email', 'admin@carely.com')::jsonb, 'email', now(), now(), now())
  ON CONFLICT DO NOTHING;

  -- 2. Tạo Profiles
  INSERT INTO public.profiles (id, full_name, role, phone, specialty, department, consultation_fee, is_active)
  VALUES 
    (v_doctor_auth_id, 'Dr. Maya Chen', 'doctor', '0901111222', 'Cardiology', 'Khoa Tim mạch', 300000, true),
    (v_patient_auth_id, 'Sarah Jenkins', 'patient', '0912345678', null, null, 0, true),
    (v_admin_auth_id, 'Jordan Lee', 'admin', '0999888777', null, 'Ban Giám Đốc', 0, true)
  ON CONFLICT (id) DO UPDATE SET
    full_name = EXCLUDED.full_name,
    role = EXCLUDED.role,
    specialty = EXCLUDED.specialty,
    department = EXCLUDED.department,
    consultation_fee = EXCLUDED.consultation_fee,
    is_active = EXCLUDED.is_active;

  -- 3. Tạo Patients
  INSERT INTO public.patients (id, profile_id, full_name, date_of_birth, gender, phone, address, blood_type, allergies)
  VALUES (
    v_patient_id, v_patient_auth_id, 'Sarah Jenkins', '1995-04-12', 'Nữ', '0912345678', '123 Nguyễn Huệ, Q.1, TP.HCM', 'O+', 'Penicillin'
  ) ON CONFLICT (id) DO UPDATE SET
    full_name = EXCLUDED.full_name,
    phone = EXCLUDED.phone;

  -- 4. Lịch trực bác sĩ (Doctor Schedules)
  INSERT INTO public.doctor_schedules (doctor_id, day_of_week, start_time, end_time, room_number, is_available)
  VALUES 
    (v_doctor_auth_id, 1, '08:00:00', '12:00:00', 'Room 302', true),
    (v_doctor_auth_id, 3, '13:30:00', '17:00:00', 'Room 302', true),
    (v_doctor_auth_id, 5, '08:00:00', '12:00:00', 'Room 302', true)
  ON CONFLICT DO NOTHING;

  -- 5. Lịch hẹn (Appointments)
  INSERT INTO public.appointments (id, patient_id, doctor_id, appointment_date, queue_number, status, reason)
  VALUES (
    v_appointment_id, v_patient_id, v_doctor_auth_id, now() + interval '1 day', 1, 'confirmed', 'Khám tim mạch định kỳ'
  ) ON CONFLICT (id) DO NOTHING;

  -- Lịch hẹn để TEST màn hình khám: app chỉ cho khám trong khoảng ±1 giờ quanh giờ hẹn.
  -- Chạy lại script này bất cứ lúc nào để đặt lại giờ hẹn = 10 phút sau thời điểm chạy.
  INSERT INTO public.appointments (id, patient_id, doctor_id, appointment_date, queue_number, status, reason)
  VALUES (
    v_appointment_id2, v_patient_id, v_doctor_auth_id, now() + interval '10 minutes', 2, 'confirmed', 'Tái khám (lịch test)'
  ) ON CONFLICT (id) DO UPDATE SET
    appointment_date = EXCLUDED.appointment_date,
    status = 'confirmed';

  -- 6. Hồ sơ bệnh án (Medical Records)
  INSERT INTO public.medical_records (id, appointment_id, patient_id, doctor_id, diagnosis, symptoms, vital_signs, notes)
  VALUES (
    v_med_record_id, v_appointment_id, v_patient_id, v_doctor_auth_id, 'Huyết áp bình thường', 'Hơi mệt khi leo cầu thang', '{"blood_pressure": "120/80", "heart_rate": 74, "spo2": 98}', 'Ăn nhạt, vận động nhẹ'
  ) ON CONFLICT (id) DO UPDATE SET vital_signs = EXCLUDED.vital_signs;

  -- 7. Đơn thuốc (Prescriptions & Items)
  INSERT INTO public.prescriptions (id, medical_record_id, notes)
  VALUES (v_presc_id, v_med_record_id, 'Uống thuốc sau ăn')
  ON CONFLICT (id) DO NOTHING;

  INSERT INTO public.prescription_items (prescription_id, medicine_name, dosage, frequency, duration_days, price)
  VALUES 
    (v_presc_id, 'Amlodipine 5mg', '1 viên', '1 lần/ngày (sáng)', 30, 150000),
    (v_presc_id, 'Vitamin B tổng hợp', '1 viên', '2 lần/ngày', 15, 80000)
  ON CONFLICT DO NOTHING;

  -- 8. Hóa đơn (Invoices)
  INSERT INTO public.invoices (appointment_id, patient_id, doctor_id, examination_fee, medicine_fee, total_amount, payment_status, paid_at)
  VALUES (
    v_appointment_id, v_patient_id, v_doctor_auth_id, 300000, 230000, 530000, 'paid', now()
  ) ON CONFLICT (appointment_id) DO NOTHING;

END $$;

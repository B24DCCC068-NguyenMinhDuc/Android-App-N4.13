-- ============================================================================
-- CARELY HOSPITAL — UPGRADE MANAGEMENT DATABASE, HARDEN RLS & ENABLE REALTIME
-- ============================================================================
-- Hướng dẫn: Copy toàn bộ script này -> Supabase Dashboard -> SQL Editor -> Run
--
-- Mật khẩu tài khoản (theo yêu cầu hiện tại):
--   - patient : 123456
--   - doctor  : 123456
--   - admin   : admin123
--
-- Các điểm đã được sửa theo cả 2 lượt rà soát của Supabase AI Assistant:
--   1. Bỏ ghi vào cột GENERATED `public.invoices.total_amount` (tự tính).
--   2. Không ghi `role` vào `raw_user_meta_data` (dùng `raw_app_meta_data` +
--      nguồn chuẩn `public.profiles.role`); giữ nguyên `provider`/`providers`
--      của tài khoản cũ khi cập nhật.
--   3. Thêm `tmp_user_map` / `tmp_patient_map` để xử lý trùng email khác UUID.
--   4. Chỉ cập nhật mật khẩu cho 29 tài khoản trong phạm vi seed (gồm đủ 10 tài
--      khoản cũ đã export + 19 tài khoản mới), không đụng user ngoài danh sách.
--   5. Ép kiểu enum rõ ràng: `role::public.user_role`,
--      `status::public.appointment_status`, `payment_status::public.payment_status`,
--      và `role::text` trong `get_my_role()`.
--   6. Tránh vòng lặp RLS giữa `profiles` và `patients` bằng helper
--      `public.is_doctor_for_patient_profile(uuid)` (`SECURITY DEFINER`,
--      `SET search_path = ''`).
--   7. Tất cả hàm `SECURITY DEFINER` đều dùng `SET search_path = ''` và tên đầy
--      đủ schema.
--   8. Thu hẹp RLS trên `profiles`, `prescriptions`, `prescription_items` TRƯỚC
--      khi bật Realtime (giữ `role::text = 'doctor'` tạm thời để app Android
--      không bị hỏng khi đặt lịch/nhúng thông tin bác sĩ).
--   9. Chỉ bật `REPLICA IDENTITY FULL` trên 4 bảng hay đổi trạng thái
--      (`appointments`, `invoices`, `doctor_schedules`, `profiles`) để giảm WAL.
--  10. Kiểm tra view `admin_overview_stats` / `admin_revenue_stats` không giả
--      định tên cột; bọc toàn bộ trong `BEGIN; ... COMMIT;`.
-- ============================================================================

BEGIN;

CREATE EXTENSION IF NOT EXISTS pgcrypto;

SET search_path = public, auth, extensions;

-- ============================================================================
-- PHẦN 1: TÀI KHOẢN AUTH + PROFILES + PATIENTS + DEPARTMENTS
-- ============================================================================

DROP TABLE IF EXISTS pg_temp.tmp_seed_users;
DROP TABLE IF EXISTS pg_temp.tmp_user_map;
DROP TABLE IF EXISTS pg_temp.tmp_patient_map;

CREATE TEMP TABLE tmp_seed_users (
  id               uuid PRIMARY KEY,
  email            text NOT NULL,
  full_name        text NOT NULL,
  role             text NOT NULL,
  phone            text,
  specialty        text,
  department       text,
  consultation_fee numeric(12,2),
  is_active        boolean,
  gender           text,
  address          text,
  days_ago         integer
) ON COMMIT DROP;

CREATE TEMP TABLE tmp_user_map (
  seed_id   uuid PRIMARY KEY,
  actual_id uuid NOT NULL
) ON COMMIT DROP;

CREATE TEMP TABLE tmp_patient_map (
  seed_id   uuid PRIMARY KEY,
  actual_id uuid NOT NULL
) ON COMMIT DROP;

INSERT INTO tmp_seed_users VALUES
  -- ===== ADMINS (3) — mật khẩu: admin123 =====
  ('a0000000-0000-0000-0000-000000000001', 'admin@carely.com',         'Jordan Lee',              'admin',  '0999888777', 'Quản trị bệnh viện', 'Ban Giám Đốc',      0,      true,  'Nam', '01 Lê Duẩn, Q.1, TP.HCM',                  220),
  ('82077d9a-d533-44bd-9105-09697cfdeba7', 'admin.duc@carely.com',     'Nguyễn Minh Đức',         'admin',  '0988112233', 'Điều hành hệ thống', 'Ban Giám Đốc',      0,      true,  'Nam', '128 Nguyễn Trãi, Thanh Xuân, Hà Nội',      190),
  ('8ab1c8c3-9f1e-4617-a878-ae0de580ac5e', 'finance@carely.com',       'Lê Thu Hà',               'admin',  '0977223344', 'Tài chính - Kế toán','Phòng Tài chính',   0,      true,  'Nữ',  '45 Trần Phú, Ba Đình, Hà Nội',             175),

  -- ===== DOCTORS (11: 10 hoạt động + 1 tạm nghỉ) — mật khẩu: 123456 =====
  -- 5 bác sĩ có sẵn UUID cũ (đã chuẩn hóa tên, khoa, giới tính, địa chỉ)
  ('d0000000-0000-0000-0000-000000000001', 'doctor@carely.com',        'BS. Maya Chen',           'doctor', '0901111222', 'Tim mạch',           'Khoa Tim mạch',     300000, true,  'Nữ',  '15 Hai Bà Trưng, Q.1, TP.HCM',             210),
  ('2f39e655-2120-423d-b623-f5cc6f2b0a8d', 'alex.rivera@carely.com',   'BS. Alex Rivera',         'doctor', '0913456789', 'Nội tổng quát',      'Khoa Nội',          250000, true,  'Nam', '88 Võ Văn Tần, Q.3, TP.HCM',               200),
  ('bd8a0c14-dc50-4988-89fc-5a7f66d904e2', 'emma.wilson@carely.com',   'BS. Emma Wilson',         'doctor', '0914567890', 'Nhi khoa',           'Khoa Nhi',          200000, true,  'Nữ',  '22 Điện Biên Phủ, Q.Bình Thạnh, TP.HCM',   195),
  ('d55e0e52-7518-4269-a385-d9abd30111be', 'quyen.tran@carely.com',    'BS. Trần Thị Quyên',      'doctor', '0334567891', 'Nội tổng quát',      'Khoa Nội',          300000, true,  'Nữ',  '102 Lê Lợi, Q.1, TP.HCM',                  180),
  ('346aaf2b-a240-478c-8792-c6b42fdec2a3', 'lananh.nguyen@carely.com', 'BS. Nguyễn Thị Lan Anh',  'doctor', '0337971807', 'Sản phụ khoa',       'Khoa Sản',          350000, true,  'Nữ',  '54 Pasteur, Q.1, TP.HCM',                  175),
  -- 6 bác sĩ mới phủ đủ 8 khoa
  ('d0000000-0000-0000-0000-000000000006', 'huy.pham@carely.com',      'BS. Phạm Quốc Huy',       'doctor', '0905222333', 'Tim mạch',           'Khoa Tim mạch',     320000, true,  'Nam', '19 Nguyễn Đình Chiểu, Q.3, TP.HCM',        165),
  ('d0000000-0000-0000-0000-000000000007', 'thao.le@carely.com',       'BS. Lê Thu Thảo',         'doctor', '0906333444', 'Da liễu',            'Khoa Da Liễu',      280000, true,  'Nữ',  '77 Lý Tự Trọng, Q.1, TP.HCM',              160),
  ('d0000000-0000-0000-0000-000000000008', 'long.vu@carely.com',       'BS. Vũ Hoàng Long',       'doctor', '0907444555', 'Thần kinh',          'Khoa Thần kinh',    350000, true,  'Nam', '31 CMT8, Q.10, TP.HCM',                    150),
  ('d0000000-0000-0000-0000-000000000009', 'tuan.dang@carely.com',     'BS. Đặng Minh Tuấn',      'doctor', '0908555666', 'Tai Mũi Họng',       'Khoa Tai Mũi Họng', 250000, true,  'Nam', '63 Phan Xích Long, Q.Phú Nhuận, TP.HCM',   140),
  ('d0000000-0000-0000-0000-000000000010', 'mai.bui@carely.com',       'BS. Bùi Ngọc Mai',        'doctor', '0909666777', 'Răng Hàm Mặt',       'Khoa Răng Hàm Mặt', 300000, true,  'Nữ',  '90 Hoàng Văn Thụ, Q.Tân Bình, TP.HCM',     135),
  ('d0000000-0000-0000-0000-000000000011', 'dung.ho@carely.com',       'BS. Hồ Văn Dũng',         'doctor', '0904777888', 'Nhi khoa',           'Khoa Nhi',          220000, false, 'Nam', '14 Sư Vạn Hạnh, Q.10, TP.HCM',             205),

  -- ===== PATIENTS (15) — mật khẩu: 123456 =====
  -- 2 bệnh nhân cũ (giữ nguyên UUID)
  ('b0000000-0000-0000-0000-000000000001', 'patient@carely.com',       'Sarah Jenkins',           'patient','0912345678', NULL,                 NULL,                0,      true,  'Nữ',  '123 Nguyễn Huệ, Q.1, TP.HCM',              200),
  ('f933750a-40cc-4e18-ba80-3ab353672023', 'patient01@carely.com',     'Nguyễn Thị Minh Anh',     'patient','0334569981', NULL,                 NULL,                0,      true,  'Nữ',  '42 Nguyễn Thị Minh Khai, Q.1, TP.HCM',     185),
  -- 13 bệnh nhân mới
  ('b0000000-0000-0000-0000-000000000002', 'patient02@carely.com',     'Trần Quốc Huy',           'patient','0913111002', NULL,                 NULL,                0,      true,  'Nam', '18 Trần Hưng Đạo, Q.5, TP.HCM',            175),
  ('b0000000-0000-0000-0000-000000000003', 'patient03@carely.com',     'Phạm Thu Trang',          'patient','0913111003', NULL,                 NULL,                0,      true,  'Nữ',  '76 Lê Văn Sỹ, Q.3, TP.HCM',                168),
  ('b0000000-0000-0000-0000-000000000004', 'patient04@carely.com',     'Lê Hoàng Nam',            'patient','0913111004', NULL,                 NULL,                0,      true,  'Nam', '205 Cộng Hòa, Q.Tân Bình, TP.HCM',         155),
  ('b0000000-0000-0000-0000-000000000005', 'patient05@carely.com',     'Vũ Ngọc Diệp',            'patient','0913111005', NULL,                 NULL,                0,      true,  'Nữ',  '12 Nam Kỳ Khởi Nghĩa, Q.1, TP.HCM',        148),
  ('b0000000-0000-0000-0000-000000000006', 'patient06@carely.com',     'Đỗ Văn Minh',             'patient','0913111006', NULL,                 NULL,                0,      true,  'Nam', '89 Quang Trung, Q.Gò Vấp, TP.HCM',         140),
  ('b0000000-0000-0000-0000-000000000007', 'patient07@carely.com',     'Hoàng Gia Bảo',           'patient','0913111007', NULL,                 NULL,                0,      true,  'Nam', '33 Phan Văn Trị, Q.Bình Thạnh, TP.HCM',    130),
  ('b0000000-0000-0000-0000-000000000008', 'patient08@carely.com',     'Ngô Thị Bích Ngọc',       'patient','0913111008', NULL,                 NULL,                0,      true,  'Nữ',  '101 Trường Chinh, Q.12, TP.HCM',           118),
  ('b0000000-0000-0000-0000-000000000009', 'patient09@carely.com',     'Đặng Quang Khải',         'patient','0913111009', NULL,                 NULL,                0,      true,  'Nam', '66 Nguyễn Văn Cừ, Q.5, TP.HCM',            102),
  ('b0000000-0000-0000-0000-000000000010', 'patient10@carely.com',     'Bùi Hải Yến',             'patient','0913111010', NULL,                 NULL,                0,      true,  'Nữ',  '28 Hoàng Diệu, Q.4, TP.HCM',                88),
  ('b0000000-0000-0000-0000-000000000011', 'patient11@carely.com',     'Nguyễn Đức Anh',          'patient','0913111011', NULL,                 NULL,                0,      true,  'Nam', '150 Bạch Đằng, Q.Bình Thạnh, TP.HCM',       70),
  ('b0000000-0000-0000-0000-000000000012', 'patient12@carely.com',     'Lý Thanh Tâm',            'patient','0913111012', NULL,                 NULL,                0,      true,  'Nữ',  '59 Tôn Đức Thắng, Q.1, TP.HCM',             52),
  ('b0000000-0000-0000-0000-000000000013', 'patient13@carely.com',     'Trương Gia Hân',          'patient','0913111013', NULL,                 NULL,                0,      true,  'Nữ',  '74 Võ Thị Sáu, Q.3, TP.HCM',                30),
  ('b0000000-0000-0000-0000-000000000014', 'patient14@carely.com',     'Phan Thành Đạt',          'patient','0913111014', NULL,                 NULL,                0,      true,  'Nam', '211 Xa Lộ Hà Nội, TP.Thủ Đức, TP.HCM',      14);

DO $$
DECLARE
  v_pwd_user  text := crypt('123456', gen_salt('bf'));
  v_pwd_admin text := crypt('admin123', gen_salt('bf'));
  v_rec       record;
  v_actual_id uuid;
  v_pat_id    uuid;
BEGIN
  -- --------------------------------------------------------------------------
  -- 1.1. BẢNG DEPARTMENTS (8 khoa: giữ 5 khoa cũ + thêm 3 khoa mới)
  -- --------------------------------------------------------------------------
  FOR v_rec IN
    SELECT * FROM (VALUES
      ('c4380392-2ce4-4b5f-b23d-2658ba55bd8a'::uuid, 'Khoa Tim mạch'),
      ('5060a0b1-3532-4d9d-b076-a69f198fe703'::uuid, 'Khoa Nội'),
      ('f84add1c-ff67-41d1-bacd-56c67600d667'::uuid, 'Khoa Nhi'),
      ('a0272a4a-8765-4529-9631-8063916a9b8f'::uuid, 'Khoa Sản'),
      ('03610156-b465-42ad-b28f-5679a00bd88f'::uuid, 'Khoa Da Liễu'),
      ('22222222-2222-2222-2222-000000000006'::uuid, 'Khoa Thần kinh'),
      ('22222222-2222-2222-2222-000000000007'::uuid, 'Khoa Tai Mũi Họng'),
      ('22222222-2222-2222-2222-000000000008'::uuid, 'Khoa Răng Hàm Mặt')
    ) AS d(id, name)
  LOOP
    IF NOT EXISTS (SELECT 1 FROM public.departments WHERE name = v_rec.name) THEN
      INSERT INTO public.departments (id, name, created_at)
      VALUES (v_rec.id, v_rec.name, now() - interval '180 days')
      ON CONFLICT (id) DO UPDATE SET name = EXCLUDED.name;
    END IF;
  END LOOP;

  -- --------------------------------------------------------------------------
  -- 1.2. TÀI KHOẢN AUTH + PROFILES
  -- - Xử lý an toàn cả trường hợp ID đã tồn tại lẫn trường hợp EMAIL đã tồn
  --   tại dưới UUID khác (ánh xạ vào tmp_user_map).
  -- - Không ghi `role` vào `raw_user_meta_data` (vì user có thể tự sửa).
  --   Lưu `role` ở `raw_app_meta_data` và nguồn chuẩn `public.profiles.role`.
  -- --------------------------------------------------------------------------
  FOR v_rec IN SELECT * FROM tmp_seed_users LOOP
    v_actual_id := NULL;

    -- Ưu tiên tìm theo UUID seed cũ
    SELECT id INTO v_actual_id FROM auth.users WHERE id = v_rec.id LIMIT 1;

    -- Nếu không có theo UUID thì tìm theo email (tránh bỏ sót user trùng email)
    IF v_actual_id IS NULL THEN
      SELECT id INTO v_actual_id FROM auth.users WHERE lower(email) = lower(v_rec.email) LIMIT 1;
    END IF;

    IF v_actual_id IS NULL THEN
      -- User hoàn toàn mới
      INSERT INTO auth.users (
        id, instance_id, aud, role, email, encrypted_password,
        email_confirmed_at, raw_app_meta_data, raw_user_meta_data,
        created_at, updated_at,
        confirmation_token, email_change, email_change_token_new, recovery_token
      ) VALUES (
        v_rec.id,
        '00000000-0000-0000-0000-000000000000',
        'authenticated',
        'authenticated',
        v_rec.email,
        CASE WHEN v_rec.role = 'admin' THEN v_pwd_admin ELSE v_pwd_user END,
        now() - (v_rec.days_ago || ' days')::interval,
        jsonb_build_object('provider', 'email', 'providers', jsonb_build_array('email'), 'role', v_rec.role),
        jsonb_build_object('full_name', v_rec.full_name),
        now() - (v_rec.days_ago || ' days')::interval,
        now(),
        '', '', '', ''
      );
      v_actual_id := v_rec.id;
    ELSE
      -- User đã tồn tại (theo ID hoặc email): giữ nguyên email & provider/providers cũ, chỉ merge role
      UPDATE auth.users
      SET encrypted_password = CASE WHEN v_rec.role = 'admin' THEN v_pwd_admin ELSE v_pwd_user END,
          email_confirmed_at = COALESCE(email_confirmed_at, now()),
          raw_app_meta_data  = COALESCE(raw_app_meta_data, '{}'::jsonb)
                               || jsonb_build_object('role', v_rec.role),
          raw_user_meta_data = (COALESCE(raw_user_meta_data, '{}'::jsonb) - 'role')
                               || jsonb_build_object('full_name', v_rec.full_name),
          updated_at         = now()
      WHERE id = v_actual_id;
    END IF;

    -- Lưu ánh xạ seed_id -> actual_id
    INSERT INTO tmp_user_map (seed_id, actual_id)
    VALUES (v_rec.id, v_actual_id);

    -- Đảm bảo auth.identities tồn tại (tránh GoTrue lỗi 500 khi đăng nhập)
    IF NOT EXISTS (SELECT 1 FROM auth.identities WHERE user_id = v_actual_id AND provider = 'email') THEN
      INSERT INTO auth.identities (
        provider_id, user_id, identity_data, provider, last_sign_in_at, created_at, updated_at
      )
      SELECT
        u.id::text,
        u.id,
        jsonb_build_object('sub', u.id::text, 'email', u.email),
        'email',
        now(),
        u.created_at,
        now()
      FROM auth.users u
      WHERE u.id = v_actual_id;
    END IF;

    -- Upsert public.profiles theo actual_id (ép kiểu enum user_role rõ ràng)
    INSERT INTO public.profiles (
      id, full_name, role, phone, specialty, department,
      consultation_fee, is_active, gender, address, created_at
    ) VALUES (
      v_actual_id, v_rec.full_name, v_rec.role::public.user_role, v_rec.phone, v_rec.specialty,
      v_rec.department, v_rec.consultation_fee, v_rec.is_active,
      v_rec.gender, v_rec.address,
      now() - (v_rec.days_ago || ' days')::interval
    )
    ON CONFLICT (id) DO UPDATE SET
      full_name        = EXCLUDED.full_name,
      role             = EXCLUDED.role,
      phone            = EXCLUDED.phone,
      specialty        = EXCLUDED.specialty,
      department       = EXCLUDED.department,
      consultation_fee = EXCLUDED.consultation_fee,
      is_active        = EXCLUDED.is_active,
      gender           = EXCLUDED.gender,
      address          = EXCLUDED.address;
  END LOOP;

  -- Ghi chú: Mật khẩu chỉ được đặt lại cho 29 tài khoản trong tmp_seed_users /
  -- tmp_user_map (bao gồm toàn bộ 10 tài khoản cũ trong bản export + 19 tài khoản mới).
  -- Không tác động đến bất kỳ người dùng nào nằm ngoài danh sách seed.

  -- --------------------------------------------------------------------------
  -- 1.3. BẢNG PATIENTS (15 hồ sơ bệnh nhân đầy đủ thông tin y tế)
  -- Ánh xạ seed_patient_id -> actual_patient_id vào tmp_patient_map
  -- --------------------------------------------------------------------------
  FOR v_rec IN
    SELECT * FROM (VALUES
      ('11111111-1111-1111-1111-000000000001'::uuid, 'b0000000-0000-0000-0000-000000000001'::uuid, 'Sarah Jenkins',       '1995-04-12'::date, 'Nữ',  '0912345678', '123 Nguyễn Huệ, Q.1, TP.HCM',             'O+',  'Penicillin',           200),
      ('d8f2593d-735f-49a7-b105-0a78c2e0951e'::uuid, 'f933750a-40cc-4e18-ba80-3ab353672023'::uuid, 'Nguyễn Thị Minh Anh', '1998-08-22'::date, 'Nữ',  '0334569981', '42 Nguyễn Thị Minh Khai, Q.1, TP.HCM',    'A+',  'Không',                185),
      ('11111111-1111-1111-1111-000000000002'::uuid, 'b0000000-0000-0000-0000-000000000002'::uuid, 'Trần Quốc Huy',       '1968-11-05'::date, 'Nam', '0913111002', '18 Trần Hưng Đạo, Q.5, TP.HCM',           'B+',  'Aspirin',              175),
      ('11111111-1111-1111-1111-000000000003'::uuid, 'b0000000-0000-0000-0000-000000000003'::uuid, 'Phạm Thu Trang',      '1992-03-19'::date, 'Nữ',  '0913111003', '76 Lê Văn Sỹ, Q.3, TP.HCM',               'O+',  'Hải sản',              168),
      ('11111111-1111-1111-1111-000000000004'::uuid, 'b0000000-0000-0000-0000-000000000004'::uuid, 'Lê Hoàng Nam',        '1985-07-14'::date, 'Nam', '0913111004', '205 Cộng Hòa, Q.Tân Bình, TP.HCM',        'AB+', 'Không',                155),
      ('11111111-1111-1111-1111-000000000005'::uuid, 'b0000000-0000-0000-0000-000000000005'::uuid, 'Vũ Ngọc Diệp',        '1996-12-02'::date, 'Nữ',  '0913111005', '12 Nam Kỳ Khởi Nghĩa, Q.1, TP.HCM',       'A+',  'Phấn hoa',             148),
      ('11111111-1111-1111-1111-000000000006'::uuid, 'b0000000-0000-0000-0000-000000000006'::uuid, 'Đỗ Văn Minh',         '1959-01-27'::date, 'Nam', '0913111006', '89 Quang Trung, Q.Gò Vấp, TP.HCM',        'O-',  'Sulfonamides',         140),
      ('11111111-1111-1111-1111-000000000007'::uuid, 'b0000000-0000-0000-0000-000000000007'::uuid, 'Hoàng Gia Bảo',       '2019-06-10'::date, 'Nam', '0913111007', '33 Phan Văn Trị, Q.Bình Thạnh, TP.HCM',   'B+',  'Không',                130),
      ('11111111-1111-1111-1111-000000000008'::uuid, 'b0000000-0000-0000-0000-000000000008'::uuid, 'Ngô Thị Bích Ngọc',   '1989-09-30'::date, 'Nữ',  '0913111008', '101 Trường Chinh, Q.12, TP.HCM',          'O+',  'Ibuprofen',            118),
      ('11111111-1111-1111-1111-000000000009'::uuid, 'b0000000-0000-0000-0000-000000000009'::uuid, 'Đặng Quang Khải',     '1977-05-08'::date, 'Nam', '0913111009', '66 Nguyễn Văn Cừ, Q.5, TP.HCM',           'A-',  'Không',                102),
      ('11111111-1111-1111-1111-000000000010'::uuid, 'b0000000-0000-0000-0000-000000000010'::uuid, 'Bùi Hải Yến',         '2001-02-17'::date, 'Nữ',  '0913111010', '28 Hoàng Diệu, Q.4, TP.HCM',              'B+',  'Paracetamol liều cao',  88),
      ('11111111-1111-1111-1111-000000000011'::uuid, 'b0000000-0000-0000-0000-000000000011'::uuid, 'Nguyễn Đức Anh',      '2021-10-12'::date, 'Nam', '0913111011', '150 Bạch Đằng, Q.Bình Thạnh, TP.HCM',     'O+',  'Sữa bò (nhẹ)',          70),
      ('11111111-1111-1111-1111-000000000012'::uuid, 'b0000000-0000-0000-0000-000000000012'::uuid, 'Lý Thanh Tâm',        '1982-04-03'::date, 'Nữ',  '0913111012', '59 Tôn Đức Thắng, Q.1, TP.HCM',           'AB+', 'Không',                 52),
      ('11111111-1111-1111-1111-000000000013'::uuid, 'b0000000-0000-0000-0000-000000000013'::uuid, 'Trương Gia Hân',      '1999-11-25'::date, 'Nữ',  '0913111013', '74 Võ Thị Sáu, Q.3, TP.HCM',              'A+',  'Amoxicillin',           30),
      ('11111111-1111-1111-1111-000000000014'::uuid, 'b0000000-0000-0000-0000-000000000014'::uuid, 'Phan Thành Đạt',      '1972-08-09'::date, 'Nam', '0913111014', '211 Xa Lộ Hà Nội, TP.Thủ Đức, TP.HCM',   'O+',  'Không',                 14)
    ) AS p(id, profile_seed_id, full_name, date_of_birth, gender, phone, address, blood_type, allergies, days_ago)
  LOOP
    SELECT actual_id INTO v_actual_id FROM tmp_user_map WHERE seed_id = v_rec.profile_seed_id;
    SELECT id INTO v_pat_id FROM public.patients WHERE profile_id = v_actual_id LIMIT 1;

    IF v_pat_id IS NOT NULL THEN
      UPDATE public.patients
      SET full_name     = v_rec.full_name,
          date_of_birth = v_rec.date_of_birth,
          gender        = v_rec.gender,
          phone         = v_rec.phone,
          address       = v_rec.address,
          blood_type    = v_rec.blood_type,
          allergies     = v_rec.allergies
      WHERE id = v_pat_id;
    ELSE
      INSERT INTO public.patients (
        id, profile_id, full_name, date_of_birth, gender, phone, address, blood_type, allergies, created_at
      ) VALUES (
        v_rec.id, v_actual_id, v_rec.full_name, v_rec.date_of_birth,
        v_rec.gender, v_rec.phone, v_rec.address, v_rec.blood_type, v_rec.allergies,
        now() - (v_rec.days_ago || ' days')::interval
      )
      ON CONFLICT (id) DO UPDATE SET
        profile_id    = EXCLUDED.profile_id,
        full_name     = EXCLUDED.full_name,
        date_of_birth = EXCLUDED.date_of_birth,
        gender        = EXCLUDED.gender,
        phone         = EXCLUDED.phone,
        address       = EXCLUDED.address,
        blood_type    = EXCLUDED.blood_type,
        allergies     = EXCLUDED.allergies;
      v_pat_id := v_rec.id;
    END IF;

    INSERT INTO tmp_patient_map (seed_id, actual_id)
    VALUES (v_rec.id, v_pat_id);
  END LOOP;
END $$;

-- ============================================================================
-- PHẦN 2: LỊCH TRỰC BÁC SĨ (doctor_schedules) — 31 ca phủ đủ 7 ngày/tuần
-- Quy ước day_of_week của app: 0 = Chủ nhật, 1 = Thứ 2, ..., 6 = Thứ 7
-- ============================================================================

INSERT INTO public.doctor_schedules (
  id, doctor_id, day_of_week, start_time, end_time, room_number, is_available, created_at
)
SELECT
  s.id,
  um.actual_id,
  s.day_of_week,
  s.start_time,
  s.end_time,
  s.room_number,
  s.is_available,
  s.created_at
FROM (VALUES
  -- BS. Maya Chen (Tim mạch) — giữ 4 ID cũ
  ('41433741-a1c8-40ed-8f2e-4e72daff0414'::uuid, 'd0000000-0000-0000-0000-000000000001'::uuid, 1, '08:00:00'::time, '12:00:00'::time, 'Phòng 301', true,  now() - interval '120 days'),
  ('05668a66-99a9-45fb-94e8-d8b1da0849c1'::uuid, 'd0000000-0000-0000-0000-000000000001'::uuid, 3, '13:30:00'::time, '17:00:00'::time, 'Phòng 301', true,  now() - interval '120 days'),
  ('c22b2085-6181-4f89-a58c-b3d399ae953d'::uuid, 'd0000000-0000-0000-0000-000000000001'::uuid, 5, '08:00:00'::time, '12:00:00'::time, 'Phòng 301', true,  now() - interval '120 days'),
  ('ccfb1418-d629-4287-860a-e332621ad622'::uuid, 'd0000000-0000-0000-0000-000000000001'::uuid, 6, '08:00:00'::time, '16:00:00'::time, 'Phòng 301', true,  now() - interval '90 days'),
  -- BS. Alex Rivera (Nội tổng quát) — giữ 3 ID cũ
  ('1c2c1cdc-0d2e-4b94-bf7a-715a00a472da'::uuid, '2f39e655-2120-423d-b623-f5cc6f2b0a8d'::uuid, 2, '08:00:00'::time, '12:00:00'::time, 'Phòng 105', true,  now() - interval '110 days'),
  ('1aaf3c2f-9d12-4b29-8b51-7d38323d9e72'::uuid, '2f39e655-2120-423d-b623-f5cc6f2b0a8d'::uuid, 3, '08:00:00'::time, '16:00:00'::time, 'Phòng 105', true,  now() - interval '110 days'),
  ('ce357d38-b18f-411d-b805-3fbaad2270f9'::uuid, '2f39e655-2120-423d-b623-f5cc6f2b0a8d'::uuid, 4, '13:30:00'::time, '17:00:00'::time, 'Phòng 105', true,  now() - interval '110 days'),
  ('25000000-0000-0000-0000-000000000001'::uuid, '2f39e655-2120-423d-b623-f5cc6f2b0a8d'::uuid, 0, '08:00:00'::time, '12:00:00'::time, 'Phòng 105', true,  now() - interval '90 days'),
  -- BS. Emma Wilson (Nhi khoa) — giữ 3 ID cũ
  ('3c2ad873-f782-45ab-b36f-82c33185c382'::uuid, 'bd8a0c14-dc50-4988-89fc-5a7f66d904e2'::uuid, 1, '08:00:00'::time, '16:00:00'::time, 'Phòng 204', true,  now() - interval '110 days'),
  ('0c5eb398-0b5b-4d6c-bc52-2b7d58b178d5'::uuid, 'bd8a0c14-dc50-4988-89fc-5a7f66d904e2'::uuid, 3, '08:30:00'::time, '15:30:00'::time, 'Phòng 204', true,  now() - interval '110 days'),
  ('fa585cc2-f6e5-4cca-946d-3f6d0def40bc'::uuid, 'bd8a0c14-dc50-4988-89fc-5a7f66d904e2'::uuid, 5, '08:30:00'::time, '15:30:00'::time, 'Phòng 204', true,  now() - interval '110 days'),
  -- BS. Trần Thị Quyên (Nội tổng quát)
  ('25000000-0000-0000-0000-000000000002'::uuid, 'd55e0e52-7518-4269-a385-d9abd30111be'::uuid, 1, '13:30:00'::time, '17:00:00'::time, 'Phòng 106', true,  now() - interval '90 days'),
  ('25000000-0000-0000-0000-000000000003'::uuid, 'd55e0e52-7518-4269-a385-d9abd30111be'::uuid, 4, '08:00:00'::time, '12:00:00'::time, 'Phòng 106', true,  now() - interval '90 days'),
  ('25000000-0000-0000-0000-000000000004'::uuid, 'd55e0e52-7518-4269-a385-d9abd30111be'::uuid, 6, '08:00:00'::time, '12:00:00'::time, 'Phòng 106', true,  now() - interval '90 days'),
  -- BS. Nguyễn Thị Lan Anh (Sản phụ khoa)
  ('25000000-0000-0000-0000-000000000005'::uuid, '346aaf2b-a240-478c-8792-c6b42fdec2a3'::uuid, 2, '08:00:00'::time, '16:30:00'::time, 'Phòng 401', true,  now() - interval '85 days'),
  ('25000000-0000-0000-0000-000000000006'::uuid, '346aaf2b-a240-478c-8792-c6b42fdec2a3'::uuid, 4, '08:00:00'::time, '16:30:00'::time, 'Phòng 401', true,  now() - interval '85 days'),
  ('25000000-0000-0000-0000-000000000007'::uuid, '346aaf2b-a240-478c-8792-c6b42fdec2a3'::uuid, 6, '13:30:00'::time, '17:00:00'::time, 'Phòng 401', true,  now() - interval '85 days'),
  -- BS. Phạm Quốc Huy (Tim mạch)
  ('25000000-0000-0000-0000-000000000008'::uuid, 'd0000000-0000-0000-0000-000000000006'::uuid, 1, '08:00:00'::time, '17:00:00'::time, 'Phòng 302', true,  now() - interval '80 days'),
  ('25000000-0000-0000-0000-000000000009'::uuid, 'd0000000-0000-0000-0000-000000000006'::uuid, 2, '13:30:00'::time, '17:00:00'::time, 'Phòng 302', true,  now() - interval '80 days'),
  ('25000000-0000-0000-0000-000000000010'::uuid, 'd0000000-0000-0000-0000-000000000006'::uuid, 5, '13:30:00'::time, '17:00:00'::time, 'Phòng 302', true,  now() - interval '80 days'),
  -- BS. Lê Thu Thảo (Da liễu)
  ('25000000-0000-0000-0000-000000000011'::uuid, 'd0000000-0000-0000-0000-000000000007'::uuid, 2, '08:00:00'::time, '12:00:00'::time, 'Phòng 501', true,  now() - interval '75 days'),
  ('25000000-0000-0000-0000-000000000012'::uuid, 'd0000000-0000-0000-0000-000000000007'::uuid, 4, '08:00:00'::time, '12:00:00'::time, 'Phòng 501', true,  now() - interval '75 days'),
  ('25000000-0000-0000-0000-000000000013'::uuid, 'd0000000-0000-0000-0000-000000000007'::uuid, 0, '13:30:00'::time, '17:00:00'::time, 'Phòng 501', true,  now() - interval '75 days'),
  -- BS. Vũ Hoàng Long (Thần kinh)
  ('25000000-0000-0000-0000-000000000014'::uuid, 'd0000000-0000-0000-0000-000000000008'::uuid, 1, '08:00:00'::time, '12:00:00'::time, 'Phòng 305', true,  now() - interval '70 days'),
  ('25000000-0000-0000-0000-000000000015'::uuid, 'd0000000-0000-0000-0000-000000000008'::uuid, 3, '08:00:00'::time, '12:00:00'::time, 'Phòng 305', true,  now() - interval '70 days'),
  ('25000000-0000-0000-0000-000000000016'::uuid, 'd0000000-0000-0000-0000-000000000008'::uuid, 5, '08:00:00'::time, '12:00:00'::time, 'Phòng 305', false, now() - interval '70 days'),
  -- BS. Đặng Minh Tuấn (Tai Mũi Họng)
  ('25000000-0000-0000-0000-000000000017'::uuid, 'd0000000-0000-0000-0000-000000000009'::uuid, 2, '13:30:00'::time, '17:00:00'::time, 'Phòng 208', true,  now() - interval '65 days'),
  ('25000000-0000-0000-0000-000000000018'::uuid, 'd0000000-0000-0000-0000-000000000009'::uuid, 4, '13:30:00'::time, '17:00:00'::time, 'Phòng 208', true,  now() - interval '65 days'),
  ('25000000-0000-0000-0000-000000000019'::uuid, 'd0000000-0000-0000-0000-000000000009'::uuid, 0, '08:00:00'::time, '12:00:00'::time, 'Phòng 208', true,  now() - interval '65 days'),
  -- BS. Bùi Ngọc Mai (Răng Hàm Mặt)
  ('25000000-0000-0000-0000-000000000020'::uuid, 'd0000000-0000-0000-0000-000000000010'::uuid, 1, '13:30:00'::time, '17:00:00'::time, 'Phòng 502', true,  now() - interval '60 days'),
  ('25000000-0000-0000-0000-000000000021'::uuid, 'd0000000-0000-0000-0000-000000000010'::uuid, 5, '08:00:00'::time, '16:30:00'::time, 'Phòng 502', true,  now() - interval '60 days')
) AS s(id, doctor_seed_id, day_of_week, start_time, end_time, room_number, is_available, created_at)
JOIN tmp_user_map um ON um.seed_id = s.doctor_seed_id
ON CONFLICT (id) DO UPDATE SET
  doctor_id    = EXCLUDED.doctor_id,
  day_of_week  = EXCLUDED.day_of_week,
  start_time   = EXCLUDED.start_time,
  end_time     = EXCLUDED.end_time,
  room_number  = EXCLUDED.room_number,
  is_available = EXCLUDED.is_available;

-- ============================================================================
-- PHẦN 3: LỊCH HẸN (appointments) — 41 lịch hẹn
-- ============================================================================

INSERT INTO public.appointments (
  id, patient_id, doctor_id, appointment_date, queue_number, status, reason, created_at
)
SELECT
  a.id,
  pm.actual_id,
  um.actual_id,
  a.appointment_date,
  a.queue_number,
  a.status::public.appointment_status,
  a.reason,
  a.created_at
FROM (VALUES
  -- 4 lịch hẹn cũ (giữ nguyên ID, chuẩn hóa nội dung)
  ('33333333-3333-3333-3333-000000000001'::uuid, '11111111-1111-1111-1111-000000000001'::uuid, 'd0000000-0000-0000-0000-000000000001'::uuid, date_trunc('month', now()) - interval '1 month' + interval '16 days 09:00', 1, 'completed', 'Khám tim mạch định kỳ',             date_trunc('month', now()) - interval '1 month' + interval '15 days'),
  ('33333333-3333-3333-3333-000000000099'::uuid, '11111111-1111-1111-1111-000000000001'::uuid, 'd0000000-0000-0000-0000-000000000001'::uuid, date_trunc('month', now()) + interval '6 days 09:30',                    1, 'completed', 'Tái khám theo dõi huyết áp độ 1',   date_trunc('month', now()) + interval '5 days'),
  ('ec70ac60-dc9c-4c4a-b94a-6112ebb51395'::uuid, '11111111-1111-1111-1111-000000000001'::uuid, 'd0000000-0000-0000-0000-000000000001'::uuid, date_trunc('month', now()) + interval '14 days 10:00',                   1, 'completed', 'Đánh giá đáp ứng thuốc hạ áp',      date_trunc('month', now()) + interval '12 days'),
  ('a8fb4919-e576-4028-85fc-83e355fb4bb9'::uuid, '11111111-1111-1111-1111-000000000001'::uuid, 'd0000000-0000-0000-0000-000000000001'::uuid, date_trunc('day', now()) + interval '1 day 02:00',                       1, 'confirmed', 'Tái khám định kỳ sau điều trị',     now() - interval '2 days'),

  -- Tháng T-6
  ('33333333-3333-3333-3333-000000000002'::uuid, '11111111-1111-1111-1111-000000000002'::uuid, 'd0000000-0000-0000-0000-000000000001'::uuid, date_trunc('month', now()) - interval '6 months' + interval '4 days 08:30',  1, 'completed', 'Đau tức ngực nhẹ khi gắng sức',     date_trunc('month', now()) - interval '6 months' + interval '2 days'),
  ('33333333-3333-3333-3333-000000000003'::uuid, '11111111-1111-1111-1111-000000000004'::uuid, '2f39e655-2120-423d-b623-f5cc6f2b0a8d'::uuid, date_trunc('month', now()) - interval '6 months' + interval '12 days 14:00', 1, 'completed', 'Đau thượng vị, ợ chua sau ăn',      date_trunc('month', now()) - interval '6 months' + interval '10 days'),
  ('33333333-3333-3333-3333-000000000004'::uuid, '11111111-1111-1111-1111-000000000007'::uuid, 'bd8a0c14-dc50-4988-89fc-5a7f66d904e2'::uuid, date_trunc('month', now()) - interval '6 months' + interval '20 days 09:30', 1, 'completed', 'Bé ho nhiều, sốt nhẹ 2 ngày',       date_trunc('month', now()) - interval '6 months' + interval '19 days'),

  -- Tháng T-5
  ('33333333-3333-3333-3333-000000000005'::uuid, '11111111-1111-1111-1111-000000000003'::uuid, '346aaf2b-a240-478c-8792-c6b42fdec2a3'::uuid, date_trunc('month', now()) - interval '5 months' + interval '5 days 09:00',  1, 'completed', 'Khám sức khỏe phụ khoa định kỳ',    date_trunc('month', now()) - interval '5 months' + interval '3 days'),
  ('33333333-3333-3333-3333-000000000006'::uuid, '11111111-1111-1111-1111-000000000005'::uuid, 'd0000000-0000-0000-0000-000000000007'::uuid, date_trunc('month', now()) - interval '5 months' + interval '11 days 10:00', 1, 'completed', 'Nổi mẩn đỏ ngứa vùng cổ tay',       date_trunc('month', now()) - interval '5 months' + interval '9 days'),
  ('33333333-3333-3333-3333-000000000007'::uuid, '11111111-1111-1111-1111-000000000006'::uuid, 'd0000000-0000-0000-0000-000000000006'::uuid, date_trunc('month', now()) - interval '5 months' + interval '18 days 14:30', 1, 'completed', 'Hồi hộp, huyết áp dao động buổi tối', date_trunc('month', now()) - interval '5 months' + interval '16 days'),
  ('33333333-3333-3333-3333-000000000008'::uuid, '11111111-1111-1111-1111-000000000009'::uuid, 'd0000000-0000-0000-0000-000000000009'::uuid, date_trunc('month', now()) - interval '5 months' + interval '24 days 15:00', 1, 'cancelled', 'Nghẹt mũi kéo dài (bận công tác)',  date_trunc('month', now()) - interval '5 months' + interval '20 days'),

  -- Tháng T-4
  ('33333333-3333-3333-3333-000000000009'::uuid, '11111111-1111-1111-1111-000000000008'::uuid, 'd0000000-0000-0000-0000-000000000008'::uuid, date_trunc('month', now()) - interval '4 months' + interval '6 days 08:30',  1, 'completed', 'Đau nửa đầu kèm buồn nôn',          date_trunc('month', now()) - interval '4 months' + interval '4 days'),
  ('33333333-3333-3333-3333-000000000010'::uuid, '11111111-1111-1111-1111-000000000010'::uuid, 'd0000000-0000-0000-0000-000000000010'::uuid, date_trunc('month', now()) - interval '4 months' + interval '13 days 14:00', 1, 'completed', 'Ê buốt răng hàm dưới bên trái',     date_trunc('month', now()) - interval '4 months' + interval '11 days'),
  ('33333333-3333-3333-3333-000000000011'::uuid, '11111111-1111-1111-1111-000000000011'::uuid, 'bd8a0c14-dc50-4988-89fc-5a7f66d904e2'::uuid, date_trunc('month', now()) - interval '4 months' + interval '19 days 09:00', 1, 'completed', 'Khám dinh dưỡng và biếng ăn cho bé', date_trunc('month', now()) - interval '4 months' + interval '17 days'),
  ('33333333-3333-3333-3333-000000000012'::uuid, '11111111-1111-1111-1111-000000000012'::uuid, 'd55e0e52-7518-4269-a385-d9abd30111be'::uuid, date_trunc('month', now()) - interval '4 months' + interval '25 days 10:30', 1, 'completed', 'Đau mỏi vai gáy, chóng mặt nhẹ',    date_trunc('month', now()) - interval '4 months' + interval '23 days'),

  -- Tháng T-3
  ('33333333-3333-3333-3333-000000000013'::uuid, '11111111-1111-1111-1111-000000000002'::uuid, 'd0000000-0000-0000-0000-000000000001'::uuid, date_trunc('month', now()) - interval '3 months' + interval '4 days 09:00',  1, 'completed', 'Tái khám kiểm tra điện tâm đồ',     date_trunc('month', now()) - interval '3 months' + interval '2 days'),
  ('33333333-3333-3333-3333-000000000014'::uuid, '11111111-1111-1111-1111-000000000009'::uuid, 'd0000000-0000-0000-0000-000000000009'::uuid, date_trunc('month', now()) - interval '3 months' + interval '10 days 14:30', 1, 'completed', 'Đau họng, nghẹt mũi buổi sáng',     date_trunc('month', now()) - interval '3 months' + interval '8 days'),
  ('33333333-3333-3333-3333-000000000015'::uuid, 'd8f2593d-735f-49a7-b105-0a78c2e0951e'::uuid, 'd0000000-0000-0000-0000-000000000007'::uuid, date_trunc('month', now()) - interval '3 months' + interval '17 days 09:30', 1, 'completed', 'Tư vấn điều trị mụn trứng cá',      date_trunc('month', now()) - interval '3 months' + interval '15 days'),
  ('33333333-3333-3333-3333-000000000016'::uuid, '11111111-1111-1111-1111-000000000014'::uuid, '2f39e655-2120-423d-b623-f5cc6f2b0a8d'::uuid, date_trunc('month', now()) - interval '3 months' + interval '22 days 08:30', 1, 'completed', 'Khám sức khỏe tổng quát định kỳ',   date_trunc('month', now()) - interval '3 months' + interval '20 days'),
  ('33333333-3333-3333-3333-000000000017'::uuid, '11111111-1111-1111-1111-000000000013'::uuid, 'd0000000-0000-0000-0000-000000000010'::uuid, date_trunc('month', now()) - interval '3 months' + interval '26 days 15:30', 1, 'cancelled', 'Lấy cao răng định kỳ (đổi lịch)',   date_trunc('month', now()) - interval '3 months' + interval '24 days'),

  -- Tháng T-2
  ('33333333-3333-3333-3333-000000000018'::uuid, '11111111-1111-1111-1111-000000000003'::uuid, '346aaf2b-a240-478c-8792-c6b42fdec2a3'::uuid, date_trunc('month', now()) - interval '2 months' + interval '5 days 09:00',  1, 'completed', 'Khám thai định kỳ tuần 16',         date_trunc('month', now()) - interval '2 months' + interval '3 days'),
  ('33333333-3333-3333-3333-000000000019'::uuid, '11111111-1111-1111-1111-000000000006'::uuid, 'd0000000-0000-0000-0000-000000000006'::uuid, date_trunc('month', now()) - interval '2 months' + interval '11 days 14:00', 1, 'completed', 'Tái khám kiểm tra mỡ máu & tim mạch', date_trunc('month', now()) - interval '2 months' + interval '9 days'),
  ('33333333-3333-3333-3333-000000000020'::uuid, '11111111-1111-1111-1111-000000000012'::uuid, 'd0000000-0000-0000-0000-000000000008'::uuid, date_trunc('month', now()) - interval '2 months' + interval '18 days 09:30', 1, 'completed', 'Mất ngủ kéo dài, mệt mỏi ban ngày', date_trunc('month', now()) - interval '2 months' + interval '15 days'),
  ('33333333-3333-3333-3333-000000000021'::uuid, '11111111-1111-1111-1111-000000000013'::uuid, 'd0000000-0000-0000-0000-000000000010'::uuid, date_trunc('month', now()) - interval '2 months' + interval '24 days 10:00', 1, 'completed', 'Lấy cao răng và kiểm tra nha chu',  date_trunc('month', now()) - interval '2 months' + interval '21 days'),

  -- Tháng T-1
  ('33333333-3333-3333-3333-000000000022'::uuid, '11111111-1111-1111-1111-000000000004'::uuid, '2f39e655-2120-423d-b623-f5cc6f2b0a8d'::uuid, date_trunc('month', now()) - interval '1 month' + interval '3 days 08:30',  1, 'completed', 'Tái khám dạ dày sau 1 đợt thuốc',   date_trunc('month', now()) - interval '1 month' + interval '1 day'),
  ('33333333-3333-3333-3333-000000000023'::uuid, '11111111-1111-1111-1111-000000000005'::uuid, 'd0000000-0000-0000-0000-000000000007'::uuid, date_trunc('month', now()) - interval '1 month' + interval '9 days 10:00',  1, 'completed', 'Tái khám viêm da cơ địa',           date_trunc('month', now()) - interval '1 month' + interval '7 days'),
  ('33333333-3333-3333-3333-000000000024'::uuid, '11111111-1111-1111-1111-000000000007'::uuid, 'bd8a0c14-dc50-4988-89fc-5a7f66d904e2'::uuid, date_trunc('month', now()) - interval '1 month' + interval '14 days 09:00', 1, 'completed', 'Bé sốt siêu vi kèm phát ban nhẹ',   date_trunc('month', now()) - interval '1 month' + interval '13 days'),
  ('33333333-3333-3333-3333-000000000025'::uuid, '11111111-1111-1111-1111-000000000010'::uuid, 'd0000000-0000-0000-0000-000000000009'::uuid, date_trunc('month', now()) - interval '1 month' + interval '21 days 14:30', 1, 'completed', 'Khàn tiếng, đau rát họng',          date_trunc('month', now()) - interval '1 month' + interval '19 days'),
  ('33333333-3333-3333-3333-000000000026'::uuid, '11111111-1111-1111-1111-000000000008'::uuid, 'd55e0e52-7518-4269-a385-d9abd30111be'::uuid, date_trunc('month', now()) - interval '1 month' + interval '26 days 15:00', 1, 'cancelled', 'Đau khớp gối (bệnh nhân xin hủy)',  date_trunc('month', now()) - interval '1 month' + interval '24 days'),

  -- Tháng hiện tại (trước hôm nay)
  ('33333333-3333-3333-3333-000000000027'::uuid, '11111111-1111-1111-1111-000000000003'::uuid, '346aaf2b-a240-478c-8792-c6b42fdec2a3'::uuid, date_trunc('month', now()) + interval '3 days 09:00',  1, 'completed', 'Khám thai định kỳ tuần 24',         date_trunc('month', now()) + interval '1 day'),
  ('33333333-3333-3333-3333-000000000028'::uuid, '11111111-1111-1111-1111-000000000002'::uuid, 'd0000000-0000-0000-0000-000000000006'::uuid, date_trunc('month', now()) + interval '8 days 14:00',  1, 'completed', 'Theo dõi huyết áp và cholesterol',  date_trunc('month', now()) + interval '6 days'),
  ('33333333-3333-3333-3333-000000000029'::uuid, '11111111-1111-1111-1111-000000000014'::uuid, 'd0000000-0000-0000-0000-000000000008'::uuid, date_trunc('month', now()) + interval '12 days 08:30', 1, 'completed', 'Tê bì tay chân, đau lưng dưới',     date_trunc('month', now()) + interval '10 days'),
  ('33333333-3333-3333-3333-000000000030'::uuid, '11111111-1111-1111-1111-000000000009'::uuid, 'd0000000-0000-0000-0000-000000000009'::uuid, date_trunc('month', now()) + interval '18 days 15:00', 1, 'completed', 'Tái khám viêm xoang mạn tính',      date_trunc('month', now()) + interval '16 days'),

  -- HÔM NAY (5 lịch hẹn: giờ UTC tương ứng 08:30–16:00 GMT+7)
  ('33333333-3333-3333-3333-000000000031'::uuid, 'd8f2593d-735f-49a7-b105-0a78c2e0951e'::uuid, 'd55e0e52-7518-4269-a385-d9abd30111be'::uuid, date_trunc('day', now()) + interval '01:30', 1, 'completed', 'Khám sức khỏe tổng quát đầu năm',   now() - interval '3 days'),
  ('33333333-3333-3333-3333-000000000032'::uuid, '11111111-1111-1111-1111-000000000011'::uuid, 'bd8a0c14-dc50-4988-89fc-5a7f66d904e2'::uuid, date_trunc('day', now()) + interval '02:30', 1, 'completed', 'Kiểm tra ho kéo dài cho bé',        now() - interval '2 days'),
  ('33333333-3333-3333-3333-000000000033'::uuid, '11111111-1111-1111-1111-000000000006'::uuid, 'd0000000-0000-0000-0000-000000000001'::uuid, date_trunc('day', now()) + interval '07:00', 1, 'confirmed', 'Đo huyết áp và tái khám tim mạch',  now() - interval '1 day'),
  ('33333333-3333-3333-3333-000000000034'::uuid, '11111111-1111-1111-1111-000000000013'::uuid, 'd0000000-0000-0000-0000-000000000007'::uuid, date_trunc('day', now()) + interval '08:00', 1, 'confirmed', 'Dị ứng thời tiết, nổi mề đay',      now() - interval '1 day'),
  ('33333333-3333-3333-3333-000000000035'::uuid, '11111111-1111-1111-1111-000000000010'::uuid, 'd0000000-0000-0000-0000-000000000010'::uuid, date_trunc('day', now()) + interval '09:00', 1, 'pending',   'Đau nướu răng khi nhai',            now() - interval '4 hours'),

  -- SẮP TỚI (2–4 ngày tới)
  ('33333333-3333-3333-3333-000000000036'::uuid, '11111111-1111-1111-1111-000000000004'::uuid, '2f39e655-2120-423d-b623-f5cc6f2b0a8d'::uuid, date_trunc('day', now()) + interval '2 days 02:30', 1, 'confirmed', 'Kiểm tra men gan định kỳ',          now() - interval '12 hours'),
  ('33333333-3333-3333-3333-000000000037'::uuid, '11111111-1111-1111-1111-000000000008'::uuid, 'd0000000-0000-0000-0000-000000000008'::uuid, date_trunc('day', now()) + interval '3 days 03:00', 1, 'pending',   'Tái khám đau nửa đầu',              now() - interval '6 hours'),
  ('33333333-3333-3333-3333-000000000038'::uuid, '11111111-1111-1111-1111-000000000005'::uuid, '346aaf2b-a240-478c-8792-c6b42fdec2a3'::uuid, date_trunc('day', now()) + interval '4 days 07:30', 1, 'pending',   'Tư vấn khám sức khỏe tiền hôn nhân', now() - interval '3 hours')
) AS a(id, patient_seed_id, doctor_seed_id, appointment_date, queue_number, status, reason, created_at)
JOIN tmp_patient_map pm ON pm.seed_id = a.patient_seed_id
JOIN tmp_user_map    um ON um.seed_id = a.doctor_seed_id
ON CONFLICT (id) DO UPDATE SET
  patient_id       = EXCLUDED.patient_id,
  doctor_id        = EXCLUDED.doctor_id,
  appointment_date = EXCLUDED.appointment_date,
  queue_number     = EXCLUDED.queue_number,
  status           = EXCLUDED.status,
  reason           = EXCLUDED.reason;

-- ============================================================================
-- PHẦN 4: HỒ SƠ BỆNH ÁN (medical_records) — 31 hồ sơ (khớp 1-1 với 'completed')
-- ============================================================================

INSERT INTO public.medical_records (
  id, appointment_id, patient_id, doctor_id, diagnosis, symptoms, vital_signs, notes, created_at
)
SELECT
  mr.id,
  a.id,
  a.patient_id,
  a.doctor_id,
  mr.diagnosis,
  mr.symptoms,
  mr.vital_signs::jsonb,
  mr.notes,
  a.appointment_date + interval '30 minutes'
FROM (VALUES
  -- 3 bản ghi cũ (giữ nguyên ID, chuẩn hóa nội dung và vital_signs)
  ('44444444-4444-4444-4444-000000000001'::uuid, '33333333-3333-3333-3333-000000000001'::uuid, 'Huyết áp ổn định',                 'Hơi mệt khi leo cầu thang',                        '{"blood_pressure":"122/80","heart_rate":74,"spo2":98,"temperature":36.6}', 'Duy trì ăn nhạt, đi bộ 30 phút/ngày'),
  ('405e6d37-8b21-45c0-aebf-2195c6ff025f'::uuid, '33333333-3333-3333-3333-000000000099'::uuid, 'Tăng huyết áp độ 1',               'Hồi hộp, tim đập nhanh, đau đầu nhẹ buổi sáng',    '{"blood_pressure":"145/92","heart_rate":86,"spo2":98,"temperature":36.7}', 'Theo dõi huyết áp tại nhà 2 lần/ngày, tái khám sau 2 tuần'),
  ('f7b0dfa5-5e11-4c24-b987-cf3ea40156f4'::uuid, 'ec70ac60-dc9c-4c4a-b94a-6112ebb51395'::uuid, 'Tăng huyết áp kiểm soát tốt',      'Giảm hẳn hồi hộp, hết đau đầu buổi sáng',          '{"blood_pressure":"126/82","heart_rate":76,"spo2":99,"temperature":36.5}', 'Tiếp tục duy trì liều Amlodipin hiện tại, ăn nhạt ngủ đủ giấc'),

  -- Tháng T-6
  ('44444444-4444-4444-4444-000000000002'::uuid, '33333333-3333-3333-3333-000000000002'::uuid, 'Thiếu máu cơ tim nhẹ',             'Đau tức ngực nhẹ khi đi bộ nhanh',                 '{"blood_pressure":"138/88","heart_rate":82,"spo2":97,"temperature":36.6}', 'Hạn chế gắng sức, tránh căng thẳng, tái khám sau 3 tháng'),
  ('44444444-4444-4444-4444-000000000003'::uuid, '33333333-3333-3333-3333-000000000003'::uuid, 'Viêm dạ dày cấp',                  'Đau thượng vị, ợ chua, đầy hơi sau ăn',            '{"blood_pressure":"120/78","heart_rate":75,"spo2":99,"temperature":36.7}', 'Ăn đúng giờ, kiêng cay nóng và cà phê'),
  ('44444444-4444-4444-4444-000000000004'::uuid, '33333333-3333-3333-3333-000000000004'::uuid, 'Viêm phế quản cấp ở trẻ',          'Ho có đờm, sốt 38.2°C, quấy khóc',                 '{"blood_pressure":"95/60","heart_rate":105,"spo2":97,"temperature":38.2}', 'Giữ ấm ngực cổ, cho bé uống đủ nước ấm'),

  -- Tháng T-5
  ('44444444-4444-4444-4444-000000000005'::uuid, '33333333-3333-3333-3333-000000000005'::uuid, 'Sức khỏe phụ khoa bình thường',    'Khám định kỳ, không có triệu chứng bất thường',    '{"blood_pressure":"118/76","heart_rate":72,"spo2":99,"temperature":36.5}', 'Khám định kỳ mỗi 6 tháng'),
  ('44444444-4444-4444-4444-000000000006'::uuid, '33333333-3333-3333-3333-000000000006'::uuid, 'Viêm da cơ địa',                   'Nổi mẩn đỏ ngứa, khô da vùng cổ tay',              '{"blood_pressure":"116/74","heart_rate":70,"spo2":99,"temperature":36.6}', 'Tránh xà phòng mạnh, dưỡng ẩm da ngày 2 lần'),
  ('44444444-4444-4444-4444-000000000007'::uuid, '33333333-3333-3333-3333-000000000007'::uuid, 'Rối loạn nhịp tim nhẹ',            'Hồi hộp, cảm giác đánh trống ngực về tối',         '{"blood_pressure":"142/90","heart_rate":94,"spo2":97,"temperature":36.6}', 'Giảm muối, theo dõi điện tâm đồ khi tái khám'),

  -- Tháng T-4
  ('44444444-4444-4444-4444-000000000009'::uuid, '33333333-3333-3333-3333-000000000009'::uuid, 'Đau nửa đầu (Migraine)',           'Đau nhói nửa đầu phải, sợ ánh sáng, buồn nôn nhẹ', '{"blood_pressure":"122/80","heart_rate":78,"spo2":98,"temperature":36.6}', 'Ngủ đủ giấc, tránh thức khuya và màn hình kéo dài'),
  ('44444444-4444-4444-4444-000000000010'::uuid, '33333333-3333-3333-3333-000000000010'::uuid, 'Sâu răng hàm dưới độ 2',           'Ê buốt khi ăn đồ lạnh, đau nhẹ hàm dưới trái',     '{"blood_pressure":"114/72","heart_rate":71,"spo2":99,"temperature":36.5}', 'Đã hàn thẩm mỹ răng 36, súc miệng nước muối sinh lý'),
  ('44444444-4444-4444-4444-000000000011'::uuid, '33333333-3333-3333-3333-000000000011'::uuid, 'Thiếu vi chất nhẹ ở trẻ',          'Bé biếng ăn, tăng cân chậm 3 tháng gần đây',       '{"blood_pressure":"92/58","heart_rate":102,"spo2":99,"temperature":36.6}', 'Chia nhỏ bữa ăn, bổ sung kẽm và vitamin tổng hợp'),
  ('44444444-4444-4444-4444-000000000012'::uuid, '33333333-3333-3333-3333-000000000012'::uuid, 'Rối loạn tiền đình nhẹ',           'Đau mỏi vai gáy, chóng mặt khi thay đổi tư thế',   '{"blood_pressure":"118/78","heart_rate":74,"spo2":98,"temperature":36.6}', 'Tập giãn cơ cổ vai gáy 15 phút mỗi ngày'),

  -- Tháng T-3
  ('44444444-4444-4444-4444-000000000013'::uuid, '33333333-3333-3333-3333-000000000013'::uuid, 'Bệnh mạch vành ổn định',           'Hết đau tức ngực, ECG nhịp xoang đều',             '{"blood_pressure":"128/82","heart_rate":72,"spo2":98,"temperature":36.5}', 'Tiếp tục dùng thuốc theo toa và tái khám định kỳ'),
  ('44444444-4444-4444-4444-000000000014'::uuid, '33333333-3333-3333-3333-000000000014'::uuid, 'Viêm xoang cấp',                   'Nghẹt mũi, đau vùng trán, dịch mũi vàng nhạt',     '{"blood_pressure":"124/80","heart_rate":76,"spo2":98,"temperature":37.2}', 'Rửa mũi nước muối sinh lý 2-3 lần/ngày'),
  ('44444444-4444-4444-4444-000000000015'::uuid, '33333333-3333-3333-3333-000000000015'::uuid, 'Mụn trứng cá mức độ trung bình',   'Mụn viêm vùng má và trán, da dầu nhiều',           '{"blood_pressure":"115/74","heart_rate":72,"spo2":99,"temperature":36.5}', 'Rửa mặt dịu nhẹ, bôi thuốc vào buổi tối, tránh nặn mụn'),
  ('44444444-4444-4444-4444-000000000016'::uuid, '33333333-3333-3333-3333-000000000016'::uuid, 'Rối loạn lipid máu nhẹ',           'Không triệu chứng, mỡ máu LDL hơi tăng',           '{"blood_pressure":"130/84","heart_rate":75,"spo2":98,"temperature":36.6}', 'Giảm chất béo bão hòa, tăng rau xanh, kiểm tra lại sau 3 tháng'),

  -- Tháng T-2
  ('44444444-4444-4444-4444-000000000018'::uuid, '33333333-3333-3333-3333-000000000018'::uuid, 'Thai kỳ 16 tuần phát triển tốt',   'Nghén giảm nhiều, ăn uống tốt hơn',                '{"blood_pressure":"112/70","heart_rate":80,"spo2":99,"temperature":36.6}', 'Uống sắt và axit folic đều đặn, siêu âm lại tuần 24'),
  ('44444444-4444-4444-4444-000000000019'::uuid, '33333333-3333-3333-3333-000000000019'::uuid, 'Tăng huyết áp & mỡ máu cải thiện', 'Ngủ ngon hơn, ít hồi hộp về tối',                  '{"blood_pressure":"130/84","heart_rate":78,"spo2":98,"temperature":36.6}', 'Tiếp tục duy trì thuốc và đo huyết áp mỗi sáng'),
  ('44444444-4444-4444-4444-000000000020'::uuid, '33333333-3333-3333-3333-000000000020'::uuid, 'Rối loạn giấc ngủ',                'Khó vào giấc, hay thức giấc giữa đêm 2 tuần nay',  '{"blood_pressure":"116/76","heart_rate":73,"spo2":99,"temperature":36.5}', 'Không dùng caffeine sau 14h, thư giãn trước khi ngủ'),
  ('44444444-4444-4444-4444-000000000021'::uuid, '33333333-3333-3333-3333-000000000021'::uuid, 'Viêm nướu nhẹ',                    'Chảy máu chân răng nhẹ khi đánh răng',             '{"blood_pressure":"112/72","heart_rate":70,"spo2":99,"temperature":36.5}', 'Đã lấy cao răng 2 hàm, dùng chỉ nha khoa mỗi ngày'),

  -- Tháng T-1
  ('44444444-4444-4444-4444-000000000022'::uuid, '33333333-3333-3333-3333-000000000022'::uuid, 'Viêm dạ dày đã cải thiện',         'Giảm đau thượng vị, không còn ợ chua',             '{"blood_pressure":"120/78","heart_rate":72,"spo2":99,"temperature":36.5}', 'Duy trì chế độ ăn điều độ, ngưng thuốc sau khi hết đợt'),
  ('44444444-4444-4444-4444-000000000023'::uuid, '33333333-3333-3333-3333-000000000023'::uuid, 'Viêm da cơ địa ổn định',           'Hết đỏ da, còn hơi khô vùng cổ tay',               '{"blood_pressure":"114/74","heart_rate":70,"spo2":99,"temperature":36.5}', 'Tiếp tục dùng kem dưỡng ẩm phục hồi hàng rào da'),
  ('44444444-4444-4444-4444-000000000024'::uuid, '33333333-3333-3333-3333-000000000024'::uuid, 'Sốt siêu vi',                      'Sốt 38.5°C, phát ban nhẹ, vẫn chơi được',          '{"blood_pressure":"96/62","heart_rate":108,"spo2":98,"temperature":38.5}', 'Hạ sốt đúng liều, chườm ấm, theo dõi dấu hiệu cảnh báo'),
  ('44444444-4444-4444-4444-000000000025'::uuid, '33333333-3333-3333-3333-000000000025'::uuid, 'Viêm họng cấp',                    'Khàn tiếng, đau rát khi nuốt, không sốt',          '{"blood_pressure":"116/74","heart_rate":74,"spo2":99,"temperature":36.9}', 'Hạn chế nói nhiều, uống nước ấm mật ong chanh'),

  -- Tháng hiện tại (trước hôm nay)
  ('44444444-4444-4444-4444-000000000027'::uuid, '33333333-3333-3333-3333-000000000027'::uuid, 'Thai kỳ 24 tuần bình thường',      'Thai máy tốt, cân nặng tăng hợp lý',               '{"blood_pressure":"115/72","heart_rate":82,"spo2":99,"temperature":36.6}', 'Làm nghiệm pháp đường huyết ở lần khám tiếp theo'),
  ('44444444-4444-4444-4444-000000000028'::uuid, '33333333-3333-3333-3333-000000000028'::uuid, 'Tăng huyết áp & rối loạn lipid',   'Huyết áp buổi sáng 135/85 mmHg',                   '{"blood_pressure":"134/84","heart_rate":76,"spo2":98,"temperature":36.6}', 'Giữ liều thuốc hiện tại, tập thể dục 4 ngày/tuần'),
  ('44444444-4444-4444-4444-000000000029'::uuid, '33333333-3333-3333-3333-000000000029'::uuid, 'Đau thần kinh tọa nhẹ',            'Tê bì mặt sau đùi trái khi ngồi lâu',              '{"blood_pressure":"128/80","heart_rate":74,"spo2":98,"temperature":36.6}', 'Tránh mang vác nặng, vật lý trị liệu kéo giãn lưng'),
  ('44444444-4444-4444-4444-000000000030'::uuid, '33333333-3333-3333-3333-000000000030'::uuid, 'Viêm xoang mạn tính đợt nhẹ',      'Nghẹt mũi khi trời lạnh, ít đau đầu',              '{"blood_pressure":"122/78","heart_rate":73,"spo2":98,"temperature":36.6}', 'Giữ ấm mũi họng khi ra ngoài sáng sớm'),

  -- Hôm nay (2 ca đã khám xong)
  ('44444444-4444-4444-4444-000000000031'::uuid, '33333333-3333-3333-3333-000000000031'::uuid, 'Sức khỏe tổng quát tốt',           'Không đau mỏi, ăn ngủ bình thường',                '{"blood_pressure":"118/76","heart_rate":72,"spo2":99,"temperature":36.5}', 'Các chỉ số sinh hiệu ổn định, tái khám định kỳ sau 1 năm'),
  ('44444444-4444-4444-4444-000000000032'::uuid, '33333333-3333-3333-3333-000000000032'::uuid, 'Viêm họng phế quản nhẹ ở trẻ',     'Ho khan về đêm, không sốt, ăn uống bình thường',   '{"blood_pressure":"94/60","heart_rate":100,"spo2":98,"temperature":36.8}', 'Theo dõi nhịp thở của bé, tái khám nếu sốt cao')
) AS mr(id, appointment_id, diagnosis, symptoms, vital_signs, notes)
JOIN public.appointments a ON a.id = mr.appointment_id
ON CONFLICT (id) DO UPDATE SET
  appointment_id = EXCLUDED.appointment_id,
  patient_id     = EXCLUDED.patient_id,
  doctor_id      = EXCLUDED.doctor_id,
  diagnosis      = EXCLUDED.diagnosis,
  symptoms       = EXCLUDED.symptoms,
  vital_signs    = EXCLUDED.vital_signs,
  notes          = EXCLUDED.notes,
  created_at     = EXCLUDED.created_at;

-- ============================================================================
-- PHẦN 5: ĐƠN THUỐC (prescriptions) & CHI TIẾT THUỐC (prescription_items)
-- 29 đơn thuốc / 50 dòng thuốc — mọi loại thuốc đều có giá VND thực tế (> 0)
-- ============================================================================

INSERT INTO public.prescriptions (id, medical_record_id, notes, created_at)
SELECT p.id, mr.id, p.notes, mr.created_at + interval '5 minutes'
FROM (VALUES
  ('55555555-5555-5555-5555-000000000001'::uuid, '44444444-4444-4444-4444-000000000001'::uuid, 'Uống thuốc sau ăn sáng'),
  ('a07bc783-12a9-4760-8f8b-55340674c4a0'::uuid, '405e6d37-8b21-45c0-aebf-2195c6ff025f'::uuid, 'Ăn nhạt, ngủ đủ giấc, tái khám sau 2 tuần'),
  ('55555555-5555-5555-5555-000000000098'::uuid, 'f7b0dfa5-5e11-4c24-b987-cf3ea40156f4'::uuid, 'Duy trì đều đặn mỗi sáng'),
  ('55555555-5555-5555-5555-000000000002'::uuid, '44444444-4444-4444-4444-000000000002'::uuid, 'Uống đúng giờ, không tự ý ngưng thuốc'),
  ('55555555-5555-5555-5555-000000000003'::uuid, '44444444-4444-4444-4444-000000000003'::uuid, 'Uống trước bữa ăn 30 phút'),
  ('55555555-5555-5555-5555-000000000004'::uuid, '44444444-4444-4444-4444-000000000004'::uuid, 'Pha gói với nước ấm, uống sau ăn'),
  ('55555555-5555-5555-5555-000000000006'::uuid, '44444444-4444-4444-4444-000000000006'::uuid, 'Bôi lớp mỏng vùng da tổn thương'),
  ('55555555-5555-5555-5555-000000000007'::uuid, '44444444-4444-4444-4444-000000000007'::uuid, 'Uống sau ăn sáng, theo dõi mạch'),
  ('55555555-5555-5555-5555-000000000009'::uuid, '44444444-4444-4444-4444-000000000009'::uuid, 'Uống khi mới khởi phát cơn đau'),
  ('55555555-5555-5555-5555-000000000010'::uuid, '44444444-4444-4444-4444-000000000010'::uuid, 'Súc miệng nhẹ nhàng, hạn chế đồ lạnh'),
  ('55555555-5555-5555-5555-000000000011'::uuid, '44444444-4444-4444-4444-000000000011'::uuid, 'Dùng sau bữa ăn trưa'),
  ('55555555-5555-5555-5555-000000000012'::uuid, '44444444-4444-4444-4444-000000000012'::uuid, 'Uống sau ăn sáng và tối'),
  ('55555555-5555-5555-5555-000000000013'::uuid, '44444444-4444-4444-4444-000000000013'::uuid, 'Uống thuốc duy trì mỗi ngày'),
  ('55555555-5555-5555-5555-000000000014'::uuid, '44444444-4444-4444-4444-000000000014'::uuid, 'Xịt mũi sau khi rửa sạch bằng nước muối'),
  ('55555555-5555-5555-5555-000000000015'::uuid, '44444444-4444-4444-4444-000000000015'::uuid, 'Bôi buổi tối và chống nắng ban ngày'),
  ('55555555-5555-5555-5555-000000000016'::uuid, '44444444-4444-4444-4444-000000000016'::uuid, 'Uống buổi tối sau ăn'),
  ('55555555-5555-5555-5555-000000000018'::uuid, '44444444-4444-4444-4444-000000000018'::uuid, 'Bổ sung vitamin thai kỳ đều đặn'),
  ('55555555-5555-5555-5555-000000000019'::uuid, '44444444-4444-4444-4444-000000000019'::uuid, 'Theo dõi huyết áp mỗi ngày'),
  ('55555555-5555-5555-5555-000000000020'::uuid, '44444444-4444-4444-4444-000000000020'::uuid, 'Uống trước khi đi ngủ 30 phút'),
  ('55555555-5555-5555-5555-000000000021'::uuid, '44444444-4444-4444-4444-000000000021'::uuid, 'Súc miệng sau khi đánh răng'),
  ('55555555-5555-5555-5555-000000000022'::uuid, '44444444-4444-4444-4444-000000000022'::uuid, 'Uống trước ăn sáng'),
  ('55555555-5555-5555-5555-000000000023'::uuid, '44444444-4444-4444-4444-000000000023'::uuid, 'Dưỡng ẩm ngày 2 lần'),
  ('55555555-5555-5555-5555-000000000024'::uuid, '44444444-4444-4444-4444-000000000024'::uuid, 'Chỉ dùng thuốc hạ sốt khi >= 38.5°C'),
  ('55555555-5555-5555-5555-000000000025'::uuid, '44444444-4444-4444-4444-000000000025'::uuid, 'Ngậm thuốc chậm trong miệng'),
  ('55555555-5555-5555-5555-000000000027'::uuid, '44444444-4444-4444-4444-000000000027'::uuid, 'Uống cách nhau tối thiểu 2 giờ'),
  ('55555555-5555-5555-5555-000000000028'::uuid, '44444444-4444-4444-4444-000000000028'::uuid, 'Uống sau ăn theo đúng cữ'),
  ('55555555-5555-5555-5555-000000000029'::uuid, '44444444-4444-4444-4444-000000000029'::uuid, 'Uống sau ăn no'),
  ('55555555-5555-5555-5555-000000000030'::uuid, '44444444-4444-4444-4444-000000000030'::uuid, 'Xịt mũi đều đặn mỗi ngày'),
  ('55555555-5555-5555-5555-000000000032'::uuid, '44444444-4444-4444-4444-000000000032'::uuid, 'Uống siro sau ăn')
) AS p(id, medical_record_id, notes)
JOIN public.medical_records mr ON mr.id = p.medical_record_id
ON CONFLICT (id) DO UPDATE SET
  medical_record_id = EXCLUDED.medical_record_id,
  notes             = EXCLUDED.notes,
  created_at        = EXCLUDED.created_at;

INSERT INTO public.prescription_items (
  id, prescription_id, medicine_name, dosage, frequency, duration_days, price
) VALUES
  ('2f9d9042-7acf-47da-8575-23af1c05274c', '55555555-5555-5555-5555-000000000001', 'Amlodipine 5mg',        '1 viên',   '1 lần/ngày (sáng)',      30, 150000),
  ('61a14fcf-e4f9-41c3-b639-3fe4a77e236b', '55555555-5555-5555-5555-000000000001', 'Vitamin B tổng hợp',    '1 viên',   '2 lần/ngày',             15,  80000),
  ('222a2390-0edb-4ce2-8f27-02cc6962b1be', 'a07bc783-12a9-4760-8f8b-55340674c4a0', 'Amlodipine 5mg',        '1 viên',   '1 lần/ngày (sáng)',      30, 150000),
  ('66666666-6666-6666-6666-000000000099', 'a07bc783-12a9-4760-8f8b-55340674c4a0', 'Omega-3 1000mg',        '1 viên',   '1 lần/ngày (trưa)',      30, 120000),
  ('66666666-6666-6666-6666-000000000098', '55555555-5555-5555-5555-000000000098', 'Amlodipine 5mg',        '1 viên',   '1 lần/ngày (sáng)',      30, 150000),
  ('66666666-6666-6666-6666-000000000002', '55555555-5555-5555-5555-000000000002', 'Atorvastatin 20mg',     '1 viên',   '1 lần/ngày (tối)',       30, 180000),
  ('66666666-6666-6666-6666-000000000003', '55555555-5555-5555-5555-000000000002', 'Aspirin 81mg',          '1 viên',   '1 lần/ngày (sau ăn)',    30,  65000),
  ('66666666-6666-6666-6666-000000000004', '55555555-5555-5555-5555-000000000003', 'Esomeprazole 40mg',     '1 viên',   '1 lần/ngày (trước ăn)',  14, 165000),
  ('66666666-6666-6666-6666-000000000005', '55555555-5555-5555-5555-000000000003', 'Phosphalugel (gói)',    '1 gói',    '2 lần/ngày',             10,  95000),
  ('66666666-6666-6666-6666-000000000006', '55555555-5555-5555-5555-000000000004', 'Acetylcysteine 100mg',  '1 gói',    '2 lần/ngày',              7,  55000),
  ('66666666-6666-6666-6666-000000000007', '55555555-5555-5555-5555-000000000004', 'Hapacol 250mg',         '1 gói',    'Khi sốt > 38.5°C',        5,  35000),
  ('66666666-6666-6666-6666-000000000008', '55555555-5555-5555-5555-000000000006', 'Fexofenadine 180mg',    '1 viên',   '1 lần/ngày (tối)',       10,  90000),
  ('66666666-6666-6666-6666-000000000009', '55555555-5555-5555-5555-000000000006', 'Kem dưỡng ẩm Cetaphil', 'Thoa đều', '2 lần/ngày',             30, 190000),
  ('66666666-6666-6666-6666-000000000010', '55555555-5555-5555-5555-000000000007', 'Bisoprolol 2.5mg',      '1 viên',   '1 lần/ngày (sáng)',      30, 145000),
  ('66666666-6666-6666-6666-000000000011', '55555555-5555-5555-5555-000000000007', 'Magne B6',              '1 viên',   '2 lần/ngày',             20, 110000),
  ('66666666-6666-6666-6666-000000000012', '55555555-5555-5555-5555-000000000009', 'Sumatriptan 50mg',      '1 viên',   'Khi đau đầu',             6, 180000),
  ('66666666-6666-6666-6666-000000000013', '55555555-5555-5555-5555-000000000009', 'Paracetamol 500mg',     '1 viên',   '2 lần/ngày khi đau',      5,  25000),
  ('66666666-6666-6666-6666-000000000014', '55555555-5555-5555-5555-000000000010', 'Nước súc miệng Kin',    '15ml',     '2 lần/ngày',             14, 130000),
  ('66666666-6666-6666-6666-000000000015', '55555555-5555-5555-5555-000000000011', 'Siro kẽm ZinC Kid',     '5ml',      '1 lần/ngày (trưa)',      30, 125000),
  ('66666666-6666-6666-6666-000000000016', '55555555-5555-5555-5555-000000000011', 'Multivitamin cho bé',   '5ml',      '1 lần/ngày (sáng)',      30, 140000),
  ('66666666-6666-6666-6666-000000000017', '55555555-5555-5555-5555-000000000012', 'Betahistine 16mg',      '1 viên',   '2 lần/ngày',             14, 135000),
  ('66666666-6666-6666-6666-000000000018', '55555555-5555-5555-5555-000000000012', 'Ginkgo Biloba 120mg',   '1 viên',   '1 lần/ngày',             30, 160000),
  ('66666666-6666-6666-6666-000000000019', '55555555-5555-5555-5555-000000000013', 'Atorvastatin 20mg',     '1 viên',   '1 lần/ngày (tối)',       30, 180000),
  ('66666666-6666-6666-6666-000000000020', '55555555-5555-5555-5555-000000000013', 'Clopidogrel 75mg',      '1 viên',   '1 lần/ngày (sáng)',      30, 210000),
  ('66666666-6666-6666-6666-000000000021', '55555555-5555-5555-5555-000000000014', 'Amoxicillin/Clav 875mg','1 viên',   '2 lần/ngày',              7, 175000),
  ('66666666-6666-6666-6666-000000000022', '55555555-5555-5555-5555-000000000014', 'Xịt mũi Fluticasone',   '1 nhát',   '2 lần/ngày',             14, 155000),
  ('66666666-6666-6666-6666-000000000023', '55555555-5555-5555-5555-000000000015', 'Adapalene 0.1% gel',    'Thoa mỏng','1 lần/ngày (tối)',       30, 220000),
  ('66666666-6666-6666-6666-000000000024', '55555555-5555-5555-5555-000000000015', 'Kẽm Zinc 15mg',         '1 viên',   '1 lần/ngày (trưa)',      30,  95000),
  ('66666666-6666-6666-6666-000000000025', '55555555-5555-5555-5555-000000000016', 'Rosuvastatin 10mg',     '1 viên',   '1 lần/ngày (tối)',       30, 240000),
  ('66666666-6666-6666-6666-000000000026', '55555555-5555-5555-5555-000000000018', 'Elevit Prenatal',       '1 viên',   '1 lần/ngày (sáng)',      30, 320000),
  ('66666666-6666-6666-6666-000000000027', '55555555-5555-5555-5555-000000000019', 'Bisoprolol 2.5mg',      '1 viên',   '1 lần/ngày (sáng)',      30, 145000),
  ('66666666-6666-6666-6666-000000000028', '55555555-5555-5555-5555-000000000019', 'Rosuvastatin 10mg',     '1 viên',   '1 lần/ngày (tối)',       30, 240000),
  ('66666666-6666-6666-6666-000000000029', '55555555-5555-5555-5555-000000000020', 'Melatonin 3mg',         '1 viên',   '1 lần/ngày (tối)',       30, 150000),
  ('66666666-6666-6666-6666-000000000030', '55555555-5555-5555-5555-000000000020', 'Magne B6',              '1 viên',   '1 lần/ngày (tối)',       30, 110000),
  ('66666666-6666-6666-6666-000000000031', '55555555-5555-5555-5555-000000000021', 'Nước súc miệng Kin',    '15ml',     '2 lần/ngày',             14, 130000),
  ('66666666-6666-6666-6666-000000000032', '55555555-5555-5555-5555-000000000022', 'Esomeprazole 20mg',     '1 viên',   '1 lần/ngày (sáng)',      14, 115000),
  ('66666666-6666-6666-6666-000000000033', '55555555-5555-5555-5555-000000000023', 'Kem dưỡng ẩm Cetaphil', 'Thoa đều', '2 lần/ngày',             30, 190000),
  ('66666666-6666-6666-6666-000000000034', '55555555-5555-5555-5555-000000000024', 'Hapacol 250mg',         '1 gói',    'Khi sốt >= 38.5°C',       5,  35000),
  ('66666666-6666-6666-6666-000000000035', '55555555-5555-5555-5555-000000000024', 'Oresol gói',            '1 gói',    'Pha 200ml nước uống dần', 5,  25000),
  ('66666666-6666-6666-6666-000000000036', '55555555-5555-5555-5555-000000000025', 'Viên ngậm Strepsils',   '1 viên',   '3 lần/ngày',              5,  45000),
  ('66666666-6666-6666-6666-000000000037', '55555555-5555-5555-5555-000000000025', 'Alpha Choay',           '2 viên',   '2 lần/ngày',              7,  60000),
  ('66666666-6666-6666-6666-000000000038', '55555555-5555-5555-5555-000000000027', 'Elevit Prenatal',       '1 viên',   '1 lần/ngày (sáng)',      30, 320000),
  ('66666666-6666-6666-6666-000000000039', '55555555-5555-5555-5555-000000000027', 'Canxi Corbiere 10ml',   '1 ống',    '1 lần/ngày (trưa)',      30, 175000),
  ('66666666-6666-6666-6666-000000000040', '55555555-5555-5555-5555-000000000028', 'Losartan 50mg',         '1 viên',   '1 lần/ngày (sáng)',      30, 160000),
  ('66666666-6666-6666-6666-000000000041', '55555555-5555-5555-5555-000000000028', 'Atorvastatin 20mg',     '1 viên',   '1 lần/ngày (tối)',       30, 180000),
  ('66666666-6666-6666-6666-000000000042', '55555555-5555-5555-5555-000000000029', 'Meloxicam 7.5mg',       '1 viên',   '1 lần/ngày (sau ăn)',    10,  95000),
  ('66666666-6666-6666-6666-000000000043', '55555555-5555-5555-5555-000000000029', 'Vitamin B1-B6-B12',     '1 viên',   '2 lần/ngày',             20, 120000),
  ('66666666-6666-6666-6666-000000000044', '55555555-5555-5555-5555-000000000030', 'Xịt mũi Fluticasone',   '1 nhát',   '2 lần/ngày',             14, 155000),
  ('66666666-6666-6666-6666-000000000045', '55555555-5555-5555-5555-000000000030', 'Cetirizine 10mg',       '1 viên',   '1 lần/ngày (tối)',       10,  40000),
  ('66666666-6666-6666-6666-000000000046', '55555555-5555-5555-5555-000000000032', 'Siro ho Prospan 100ml', '5ml',      '3 lần/ngày',              7,  95000)
ON CONFLICT (id) DO UPDATE SET
  prescription_id = EXCLUDED.prescription_id,
  medicine_name   = EXCLUDED.medicine_name,
  dosage          = EXCLUDED.dosage,
  frequency       = EXCLUDED.frequency,
  duration_days   = EXCLUDED.duration_days,
  price           = EXCLUDED.price;

-- ============================================================================
-- PHẦN 6: HÓA ĐƠN (invoices) — 31 hóa đơn
-- LƯU Ý: `total_amount` là GENERATED COLUMN (examination_fee + medicine_fee)
-- nên KHÔNG ghi trực tiếp vào cột đó; PostgreSQL sẽ tự tính.
-- ============================================================================

WITH med_totals AS (
  SELECT
    mr.appointment_id,
    COALESCE(SUM(pi.price), 0)::numeric(12,2) AS medicine_fee
  FROM public.medical_records mr
  LEFT JOIN public.prescriptions pr ON pr.medical_record_id = mr.id
  LEFT JOIN public.prescription_items pi ON pi.prescription_id = pr.id
  GROUP BY mr.appointment_id
),
invoice_meta AS (
  SELECT * FROM (VALUES
    ('33333333-3333-3333-3333-000000000001'::uuid, 'paid',   'bank_transfer'),
    ('33333333-3333-3333-3333-000000000099'::uuid, 'paid',   'cash'),
    ('ec70ac60-dc9c-4c4a-b94a-6112ebb51395'::uuid, 'paid',   'momo'),
    ('33333333-3333-3333-3333-000000000002'::uuid, 'paid',   'card'),
    ('33333333-3333-3333-3333-000000000003'::uuid, 'paid',   'cash'),
    ('33333333-3333-3333-3333-000000000004'::uuid, 'paid',   'momo'),
    ('33333333-3333-3333-3333-000000000005'::uuid, 'paid',   'bank_transfer'),
    ('33333333-3333-3333-3333-000000000006'::uuid, 'paid',   'vnpay'),
    ('33333333-3333-3333-3333-000000000007'::uuid, 'paid',   'card'),
    ('33333333-3333-3333-3333-000000000009'::uuid, 'paid',   'bank_transfer'),
    ('33333333-3333-3333-3333-000000000010'::uuid, 'paid',   'cash'),
    ('33333333-3333-3333-3333-000000000011'::uuid, 'paid',   'momo'),
    ('33333333-3333-3333-3333-000000000012'::uuid, 'paid',   'card'),
    ('33333333-3333-3333-3333-000000000013'::uuid, 'paid',   'bank_transfer'),
    ('33333333-3333-3333-3333-000000000014'::uuid, 'paid',   'cash'),
    ('33333333-3333-3333-3333-000000000015'::uuid, 'paid',   'vnpay'),
    ('33333333-3333-3333-3333-000000000016'::uuid, 'paid',   'card'),
    ('33333333-3333-3333-3333-000000000018'::uuid, 'paid',   'bank_transfer'),
    ('33333333-3333-3333-3333-000000000019'::uuid, 'paid',   'card'),
    ('33333333-3333-3333-3333-000000000020'::uuid, 'paid',   'momo'),
    ('33333333-3333-3333-3333-000000000021'::uuid, 'paid',   'cash'),
    ('33333333-3333-3333-3333-000000000022'::uuid, 'paid',   'vnpay'),
    ('33333333-3333-3333-3333-000000000023'::uuid, 'paid',   'bank_transfer'),
    ('33333333-3333-3333-3333-000000000024'::uuid, 'paid',   'cash'),
    ('33333333-3333-3333-3333-000000000025'::uuid, 'paid',   'momo'),
    ('33333333-3333-3333-3333-000000000027'::uuid, 'paid',   'bank_transfer'),
    ('33333333-3333-3333-3333-000000000028'::uuid, 'unpaid', NULL),
    ('33333333-3333-3333-3333-000000000029'::uuid, 'paid',   'card'),
    ('33333333-3333-3333-3333-000000000030'::uuid, 'unpaid', NULL),
    ('33333333-3333-3333-3333-000000000031'::uuid, 'unpaid', NULL),
    ('33333333-3333-3333-3333-000000000032'::uuid, 'unpaid', NULL)
  ) AS m(appointment_id, payment_status, payment_method)
)
INSERT INTO public.invoices (
  appointment_id, patient_id, doctor_id,
  examination_fee, medicine_fee,
  payment_status, paid_at, created_at, payment_method
)
SELECT
  a.id,
  a.patient_id,
  a.doctor_id,
  COALESCE(d.consultation_fee, 250000)::numeric(12,2),
  COALESCE(mt.medicine_fee, 0)::numeric(12,2),
  im.payment_status::public.payment_status,
  CASE WHEN im.payment_status = 'paid' THEN a.appointment_date + interval '1 hour' ELSE NULL END,
  a.appointment_date + interval '40 minutes',
  im.payment_method
FROM invoice_meta im
JOIN public.appointments a ON a.id = im.appointment_id
JOIN public.profiles d ON d.id = a.doctor_id
LEFT JOIN med_totals mt ON mt.appointment_id = a.id
ON CONFLICT (appointment_id) DO UPDATE SET
  patient_id      = EXCLUDED.patient_id,
  doctor_id       = EXCLUDED.doctor_id,
  examination_fee = EXCLUDED.examination_fee,
  medicine_fee    = EXCLUDED.medicine_fee,
  payment_status  = EXCLUDED.payment_status,
  paid_at         = EXCLUDED.paid_at,
  created_at      = EXCLUDED.created_at,
  payment_method  = EXCLUDED.payment_method;

-- ============================================================================
-- PHẦN 7: CHI PHÍ VẬN HÀNH (expenses) — 18 khoản chi trong 6 tháng gần đây
-- ============================================================================

INSERT INTO public.expenses (id, category, description, amount, expense_date, created_at) VALUES
  ('e2acfaa8-5a4b-4ffc-a54c-29a09c9949bf', 'Thuốc',                'Nhập thuốc định kỳ tháng này',            1250000, (date_trunc('month', now()) + interval '2 days')::date,                      date_trunc('month', now()) + interval '2 days'),
  ('b388f449-7887-4ae7-81f9-af9c6e73fc01', 'Vật tư y tế',          'Mua găng tay, khẩu trang & bông băng',     480000, (date_trunc('month', now()) + interval '5 days')::date,                      date_trunc('month', now()) + interval '5 days'),
  ('046209d9-6df4-4150-b7a7-328b19586408', 'Thiết bị',             'Bảo trì máy đo điện tâm đồ định kỳ',       650000, (date_trunc('month', now()) + interval '10 days')::date,                     date_trunc('month', now()) + interval '10 days'),
  ('88888888-8888-8888-8888-000000000001', 'Thuốc',                'Nhập lô thuốc tim mạch & dạ dày',          980000, (date_trunc('month', now()) - interval '5 months' + interval '6 days')::date,  date_trunc('month', now()) - interval '5 months' + interval '6 days'),
  ('88888888-8888-8888-8888-000000000002', 'Điện nước & vận hành', 'Chi phí điện, nước, internet phòng khám',  420000, (date_trunc('month', now()) - interval '5 months' + interval '20 days')::date, date_trunc('month', now()) - interval '5 months' + interval '20 days'),
  ('88888888-8888-8888-8888-000000000003', 'Vật tư y tế',          'Bổ sung kim tiêm, ống xét nghiệm',         360000, (date_trunc('month', now()) - interval '4 months' + interval '4 days')::date,  date_trunc('month', now()) - interval '4 months' + interval '4 days'),
  ('88888888-8888-8888-8888-000000000004', 'Điện nước & vận hành', 'Chi phí điện, nước, vệ sinh',              440000, (date_trunc('month', now()) - interval '4 months' + interval '18 days')::date, date_trunc('month', now()) - interval '4 months' + interval '18 days'),
  ('88888888-8888-8888-8888-000000000005', 'Thuốc',                'Nhập thuốc nhi khoa & da liễu',           1120000, (date_trunc('month', now()) - interval '3 months' + interval '5 days')::date,  date_trunc('month', now()) - interval '3 months' + interval '5 days'),
  ('88888888-8888-8888-8888-000000000006', 'Thiết bị',             'Hiệu chuẩn máy siêu âm & huyết áp kế',     580000, (date_trunc('month', now()) - interval '3 months' + interval '15 days')::date, date_trunc('month', now()) - interval '3 months' + interval '15 days'),
  ('88888888-8888-8888-8888-000000000007', 'Điện nước & vận hành', 'Chi phí điện, nước, xử lý rác y tế',       490000, (date_trunc('month', now()) - interval '3 months' + interval '24 days')::date, date_trunc('month', now()) - interval '3 months' + interval '24 days'),
  ('88888888-8888-8888-8888-000000000008', 'Vật tư y tế',          'Vật tư nha khoa & sát khuẩn phòng khám',   620000, (date_trunc('month', now()) - interval '2 months' + interval '7 days')::date,  date_trunc('month', now()) - interval '2 months' + interval '7 days'),
  ('88888888-8888-8888-8888-000000000009', 'Marketing',            'Chiến dịch nhắc lịch khám định kỳ',       350000, (date_trunc('month', now()) - interval '2 months' + interval '14 days')::date, date_trunc('month', now()) - interval '2 months' + interval '14 days'),
  ('88888888-8888-8888-8888-000000000010', 'Điện nước & vận hành', 'Chi phí điện, nước, phần mềm quản lý',     510000, (date_trunc('month', now()) - interval '2 months' + interval '23 days')::date, date_trunc('month', now()) - interval '2 months' + interval '23 days'),
  ('88888888-8888-8888-8888-000000000011', 'Thuốc',                'Nhập thuốc hô hấp & vitamin thai kỳ',     1350000, (date_trunc('month', now()) - interval '1 month'  + interval '4 days')::date,  date_trunc('month', now()) - interval '1 month'  + interval '4 days'),
  ('88888888-8888-8888-8888-000000000012', 'Thiết bị',             'Thay thế đèn khám Tai Mũi Họng',           410000, (date_trunc('month', now()) - interval '1 month'  + interval '16 days')::date, date_trunc('month', now()) - interval '1 month'  + interval '16 days'),
  ('88888888-8888-8888-8888-000000000013', 'Điện nước & vận hành', 'Chi phí điện, nước, xử lý rác y tế',       520000, (date_trunc('month', now()) - interval '1 month'  + interval '25 days')::date, date_trunc('month', now()) - interval '1 month'  + interval '25 days'),
  ('88888888-8888-8888-8888-000000000014', 'Vệ sinh & bảo trì',    'Khử khuẩn toàn khu khám định kỳ',          390000, (date_trunc('month', now()) + interval '12 days')::date,                     date_trunc('month', now()) + interval '12 days'),
  ('88888888-8888-8888-8888-000000000015', 'Điện nước & vận hành', 'Chi phí điện, nước, internet tháng này',   530000, (date_trunc('month', now()) + interval '18 days')::date,                     date_trunc('month', now()) + interval '18 days')
ON CONFLICT (id) DO UPDATE SET
  category     = EXCLUDED.category,
  description  = EXCLUDED.description,
  amount       = EXCLUDED.amount,
  expense_date = EXCLUDED.expense_date;

-- ============================================================================
-- PHẦN 8: SIẾT CHẶT RLS & CHỐNG TỰ NÂNG QUYỀN TRƯỚC KHI BẬT REALTIME
-- ============================================================================

-- 8.1. Helper đọc role của user hiện tại
-- (ép kiểu enum user_role -> text, SECURITY DEFINER + search_path rỗng)
CREATE OR REPLACE FUNCTION public.get_my_role()
RETURNS text
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = ''
AS $$
  SELECT role::text
  FROM public.profiles
  WHERE id = auth.uid();
$$;

REVOKE ALL ON FUNCTION public.get_my_role() FROM PUBLIC;
GRANT EXECUTE ON FUNCTION public.get_my_role() TO authenticated;

-- 8.1b. Helper kiểm tra quan hệ bác sĩ - bệnh nhân (tránh vòng lặp RLS giữa profiles và patients)
CREATE OR REPLACE FUNCTION public.is_doctor_for_patient_profile(p_profile_id uuid)
RETURNS boolean
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = ''
AS $$
  SELECT EXISTS (
    SELECT 1
    FROM public.patients p
    JOIN public.appointments a ON a.patient_id = p.id
    WHERE p.profile_id = p_profile_id
      AND a.doctor_id = auth.uid()
  );
$$;

REVOKE ALL ON FUNCTION public.is_doctor_for_patient_profile(uuid) FROM PUBLIC;
GRANT EXECUTE ON FUNCTION public.is_doctor_for_patient_profile(uuid) TO authenticated;

-- 8.2. Trigger chặn user thường tự sửa role / is_active / consultation_fee
CREATE OR REPLACE FUNCTION public.protect_profile_privileged_cols()
RETURNS trigger
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = ''
AS $$
BEGIN
  -- Cho phép SQL Editor / service_role / Edge Function (auth.uid() IS NULL) và admin
  IF auth.uid() IS NULL
     OR COALESCE(pg_catalog.current_setting('request.jwt.claim.role', true), '') = 'service_role'
     OR public.get_my_role() = 'admin' THEN
    RETURN NEW;
  END IF;

  IF NEW.role IS DISTINCT FROM OLD.role THEN
    RAISE EXCEPTION 'Không được phép tự thay đổi vai trò (role)';
  END IF;
  IF NEW.is_active IS DISTINCT FROM OLD.is_active THEN
    RAISE EXCEPTION 'Không được phép tự thay đổi trạng thái hoạt động (is_active)';
  END IF;
  IF NEW.consultation_fee IS DISTINCT FROM OLD.consultation_fee THEN
    RAISE EXCEPTION 'Không được phép tự thay đổi phí khám (consultation_fee)';
  END IF;

  RETURN NEW;
END;
$$;

REVOKE ALL ON FUNCTION public.protect_profile_privileged_cols() FROM PUBLIC;

DROP TRIGGER IF EXISTS trg_protect_profile_privileged_cols ON public.profiles;
CREATE TRIGGER trg_protect_profile_privileged_cols
  BEFORE UPDATE ON public.profiles
  FOR EACH ROW
  EXECUTE FUNCTION public.protect_profile_privileged_cols();

-- 8.3. Bật RLS & thay thế policy quá rộng trên profiles, prescriptions, prescription_items
ALTER TABLE public.profiles           ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.prescriptions      ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.prescription_items ENABLE ROW LEVEL SECURITY;

DO $$
DECLARE
  v_pol record;
BEGIN
  FOR v_pol IN
    SELECT schemaname, tablename, policyname
    FROM pg_catalog.pg_policies
    WHERE schemaname = 'public'
      AND tablename IN ('profiles', 'prescriptions', 'prescription_items')
  LOOP
    EXECUTE format('DROP POLICY IF EXISTS %I ON %I.%I', v_pol.policyname, v_pol.schemaname, v_pol.tablename);
  END LOOP;
END $$;

-- --- POLICIES CHO public.profiles ---
-- Lưu ý: điều kiện `role::text = 'doctor'` được giữ lại để app Android hiện tại
-- vẫn hoạt động (đặt lịch, hiển thị tên bác sĩ trong appointments/schedules/records).
-- Về lâu dài, nên tạo view công khai `public.doctors_public` chỉ gồm cột không nhạy cảm
-- (bỏ phone/address) và chuyển app sang đọc view đó.
CREATE POLICY profiles_select_scoped ON public.profiles
  FOR SELECT TO authenticated
  USING (
    id = auth.uid()
    OR role::text = 'doctor'
    OR public.get_my_role() = 'admin'
    OR (
      public.get_my_role() = 'doctor'
      AND public.is_doctor_for_patient_profile(id)
    )
  );

CREATE POLICY profiles_insert_self_or_admin ON public.profiles
  FOR INSERT TO authenticated
  WITH CHECK (
    public.get_my_role() = 'admin'
    OR (id = auth.uid() AND role::text = 'patient')
  );

CREATE POLICY profiles_update_self_or_admin ON public.profiles
  FOR UPDATE TO authenticated
  USING (id = auth.uid() OR public.get_my_role() = 'admin')
  WITH CHECK (id = auth.uid() OR public.get_my_role() = 'admin');

CREATE POLICY profiles_delete_admin ON public.profiles
  FOR DELETE TO authenticated
  USING (public.get_my_role() = 'admin');

-- --- POLICIES CHO public.prescriptions ---
CREATE POLICY prescriptions_select_scoped ON public.prescriptions
  FOR SELECT TO authenticated
  USING (
    public.get_my_role() = 'admin'
    OR EXISTS (
      SELECT 1
      FROM public.medical_records mr
      LEFT JOIN public.patients p ON p.id = mr.patient_id
      WHERE mr.id = prescriptions.medical_record_id
        AND (mr.doctor_id = auth.uid() OR p.profile_id = auth.uid())
    )
  );

CREATE POLICY prescriptions_insert_doctor_or_admin ON public.prescriptions
  FOR INSERT TO authenticated
  WITH CHECK (
    public.get_my_role() = 'admin'
    OR EXISTS (
      SELECT 1
      FROM public.medical_records mr
      WHERE mr.id = prescriptions.medical_record_id
        AND mr.doctor_id = auth.uid()
    )
  );

CREATE POLICY prescriptions_update_doctor_or_admin ON public.prescriptions
  FOR UPDATE TO authenticated
  USING (
    public.get_my_role() = 'admin'
    OR EXISTS (
      SELECT 1
      FROM public.medical_records mr
      WHERE mr.id = prescriptions.medical_record_id
        AND mr.doctor_id = auth.uid()
    )
  )
  WITH CHECK (
    public.get_my_role() = 'admin'
    OR EXISTS (
      SELECT 1
      FROM public.medical_records mr
      WHERE mr.id = prescriptions.medical_record_id
        AND mr.doctor_id = auth.uid()
    )
  );

CREATE POLICY prescriptions_delete_doctor_or_admin ON public.prescriptions
  FOR DELETE TO authenticated
  USING (
    public.get_my_role() = 'admin'
    OR EXISTS (
      SELECT 1
      FROM public.medical_records mr
      WHERE mr.id = prescriptions.medical_record_id
        AND mr.doctor_id = auth.uid()
    )
  );

-- --- POLICIES CHO public.prescription_items ---
CREATE POLICY prescription_items_select_scoped ON public.prescription_items
  FOR SELECT TO authenticated
  USING (
    public.get_my_role() = 'admin'
    OR EXISTS (
      SELECT 1
      FROM public.prescriptions pr
      JOIN public.medical_records mr ON mr.id = pr.medical_record_id
      LEFT JOIN public.patients p ON p.id = mr.patient_id
      WHERE pr.id = prescription_items.prescription_id
        AND (mr.doctor_id = auth.uid() OR p.profile_id = auth.uid())
    )
  );

CREATE POLICY prescription_items_insert_doctor_or_admin ON public.prescription_items
  FOR INSERT TO authenticated
  WITH CHECK (
    public.get_my_role() = 'admin'
    OR EXISTS (
      SELECT 1
      FROM public.prescriptions pr
      JOIN public.medical_records mr ON mr.id = pr.medical_record_id
      WHERE pr.id = prescription_items.prescription_id
        AND mr.doctor_id = auth.uid()
    )
  );

CREATE POLICY prescription_items_update_doctor_or_admin ON public.prescription_items
  FOR UPDATE TO authenticated
  USING (
    public.get_my_role() = 'admin'
    OR EXISTS (
      SELECT 1
      FROM public.prescriptions pr
      JOIN public.medical_records mr ON mr.id = pr.medical_record_id
      WHERE pr.id = prescription_items.prescription_id
        AND mr.doctor_id = auth.uid()
    )
  )
  WITH CHECK (
    public.get_my_role() = 'admin'
    OR EXISTS (
      SELECT 1
      FROM public.prescriptions pr
      JOIN public.medical_records mr ON mr.id = pr.medical_record_id
      WHERE pr.id = prescription_items.prescription_id
        AND mr.doctor_id = auth.uid()
    )
  );

CREATE POLICY prescription_items_delete_doctor_or_admin ON public.prescription_items
  FOR DELETE TO authenticated
  USING (
    public.get_my_role() = 'admin'
    OR EXISTS (
      SELECT 1
      FROM public.prescriptions pr
      JOIN public.medical_records mr ON mr.id = pr.medical_record_id
      WHERE pr.id = prescription_items.prescription_id
        AND mr.doctor_id = auth.uid()
    )
  );

-- ============================================================================
-- PHẦN 9: BẬT REALTIME (supabase_realtime publication)
-- Chỉ bật REPLICA IDENTITY FULL trên 4 bảng hay thay đổi trạng thái để tối ưu WAL
-- ============================================================================

DO $$
DECLARE
  v_all_tables text[] := ARRAY[
    'appointments',
    'departments',
    'doctor_schedules',
    'expenses',
    'invoices',
    'medical_records',
    'patients',
    'prescription_items',
    'prescriptions',
    'profiles'
  ];
  v_full_identity_tables text[] := ARRAY[
    'appointments',
    'invoices',
    'doctor_schedules',
    'profiles'
  ];
  v_tbl text;
BEGIN
  IF NOT EXISTS (SELECT 1 FROM pg_publication WHERE pubname = 'supabase_realtime') THEN
    CREATE PUBLICATION supabase_realtime;
  END IF;

  FOREACH v_tbl IN ARRAY v_all_tables LOOP
    IF NOT EXISTS (
      SELECT 1
      FROM pg_publication_tables
      WHERE pubname = 'supabase_realtime'
        AND schemaname = 'public'
        AND tablename = v_tbl
    ) THEN
      EXECUTE format('ALTER PUBLICATION supabase_realtime ADD TABLE public.%I', v_tbl);
    END IF;
  END LOOP;

  FOREACH v_tbl IN ARRAY v_full_identity_tables LOOP
    EXECUTE format('ALTER TABLE public.%I REPLICA IDENTITY FULL', v_tbl);
  END LOOP;
END $$;

-- ============================================================================
-- PHẦN 10: KIỂM TRA AN TOÀN (KHÔNG LỖI DÙ VIEW CHƯA TỒN TẠI)
-- ============================================================================

DO $$
DECLARE
  v_cnt bigint;
BEGIN
  IF to_regclass('public.admin_overview_stats') IS NOT NULL THEN
    EXECUTE 'SELECT count(*) FROM public.admin_overview_stats' INTO v_cnt;
    RAISE NOTICE 'View public.admin_overview_stats tồn tại (% dòng). Chạy SELECT * FROM public.admin_overview_stats; để xem dạng bảng.', v_cnt;
  ELSE
    RAISE NOTICE 'View public.admin_overview_stats không tồn tại (bỏ qua).';
  END IF;

  IF to_regclass('public.admin_revenue_stats') IS NOT NULL THEN
    EXECUTE 'SELECT count(*) FROM public.admin_revenue_stats' INTO v_cnt;
    RAISE NOTICE 'View public.admin_revenue_stats tồn tại (% dòng). Chạy SELECT * FROM public.admin_revenue_stats; để xem dạng bảng.', v_cnt;
  ELSE
    RAISE NOTICE 'View public.admin_revenue_stats không tồn tại (bỏ qua).';
  END IF;
END $$;

SELECT 'departments'        AS table_name, count(*) AS row_count FROM public.departments
UNION ALL SELECT 'profiles (admin)',    count(*) FROM public.profiles WHERE role = 'admin'
UNION ALL SELECT 'profiles (doctor)',   count(*) FROM public.profiles WHERE role = 'doctor'
UNION ALL SELECT 'profiles (patient)',  count(*) FROM public.profiles WHERE role = 'patient'
UNION ALL SELECT 'patients',            count(*) FROM public.patients
UNION ALL SELECT 'doctor_schedules',    count(*) FROM public.doctor_schedules
UNION ALL SELECT 'appointments',        count(*) FROM public.appointments
UNION ALL SELECT 'medical_records',     count(*) FROM public.medical_records
UNION ALL SELECT 'prescriptions',       count(*) FROM public.prescriptions
UNION ALL SELECT 'prescription_items',  count(*) FROM public.prescription_items
UNION ALL SELECT 'invoices',            count(*) FROM public.invoices
UNION ALL SELECT 'expenses',            count(*) FROM public.expenses;

SELECT schemaname, tablename
FROM pg_publication_tables
WHERE pubname = 'supabase_realtime'
  AND schemaname = 'public'
ORDER BY tablename;

COMMIT;

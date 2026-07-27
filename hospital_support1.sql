CREATE DATABASE IF NOT EXISTS hospital_support;
USE hospital_support;

SET NAMES utf8mb4;

CREATE TABLE tai_khoan (
    id INT AUTO_INCREMENT PRIMARY KEY,
    so_dien_thoai VARCHAR(15),
    email VARCHAR(100),       
    mat_khau VARCHAR(255) NOT NULL,
    vai_tro VARCHAR(30) NOT NULL,
    trang_thai TINYINT DEFAULT 1,
    ngay_tao TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_vai_tro CHECK (vai_tro IN ('BENH_NHAN', 'DIEU_DUONG', 'BAC_SI', 'DUOC_SI', 'THU_KHO', 'GIAM_DOC'))
);

CREATE TABLE benh_nhan (
    id INT AUTO_INCREMENT PRIMARY KEY,
    ma_tai_khoan INT UNIQUE,
    ho_ten VARCHAR(100) NOT NULL,
    gioi_tinh VARCHAR(10),
    ngay_sinh DATE,
    dia_chi TEXT,
    CONSTRAINT chk_gioi_tinh_bn CHECK (gioi_tinh IN ('Nam', 'Nu', 'Khac')),
    FOREIGN KEY (ma_tai_khoan) REFERENCES tai_khoan(id) ON DELETE CASCADE
);

CREATE TABLE nhan_vien (
    id INT AUTO_INCREMENT PRIMARY KEY,
    ma_tai_khoan INT UNIQUE,
    ho_ten VARCHAR(100) NOT NULL,
    gioi_tinh VARCHAR(10),
    dia_chi TEXT,
    ngay_sinh DATE,
    ngay_lam DATE,
    anh_nhan_vien VARCHAR(200),
    CONSTRAINT chk_gioi_tinh_nv CHECK (gioi_tinh IN ('Nam', 'Nu', 'Khac')),
    FOREIGN KEY (ma_tai_khoan) REFERENCES tai_khoan(id) ON DELETE CASCADE
);

CREATE TABLE bio_bacsi (
    id INT AUTO_INCREMENT PRIMARY KEY,
    ma_tai_khoan INT UNIQUE,
    noidung LONGTEXT,
    FOREIGN KEY (ma_tai_khoan) REFERENCES tai_khoan(id) ON DELETE CASCADE
);

CREATE TABLE ca_lam_viec (
    id INT AUTO_INCREMENT PRIMARY KEY,
    ma_bac_si INT NOT NULL,
    ngay_lam DATE NOT NULL,
    ca_lam VARCHAR(20) NOT NULL,
    CONSTRAINT chk_ca_lam CHECK (ca_lam IN ('SANG', 'CHIEU', 'CA_NGAY')),
    phong_kham VARCHAR(50) NOT NULL,
    trang_thai VARCHAR(20) NOT NULL DEFAULT 'CHO_BAT_DAU',
    CONSTRAINT chk_tt_ca CHECK (trang_thai IN ('CHO_BAT_DAU', 'DANG_KHAM', 'KET_THUC')),
    UNIQUE KEY uq_bacsi_ngay_ca (ma_bac_si, ngay_lam, ca_lam),
    FOREIGN KEY (ma_bac_si) REFERENCES nhan_vien(id) ON DELETE CASCADE
);

CREATE TABLE lich_hen (
    id INT AUTO_INCREMENT PRIMARY KEY,
    ma_benh_nhan INT NOT NULL,
    ma_bac_si INT NOT NULL,
    ngay_hen DATE NOT NULL,
    khung_gio VARCHAR(50),
    trieu_chung TEXT,
    trang_thai VARCHAR(30) DEFAULT 'CHO_XAC_NHAN',
    nguon_tao VARCHAR(20) NOT NULL DEFAULT 'ONLINE',
    CONSTRAINT chk_nguon_tao CHECK (nguon_tao IN ('ONLINE', 'TAI_QUAY')),
    ngay_tao TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_trang_thai_lh CHECK (trang_thai IN ('CHO_XAC_NHAN', 'DA_XAC_NHAN', 'DA_HUY')),
    FOREIGN KEY (ma_benh_nhan) REFERENCES benh_nhan(id),
    FOREIGN KEY (ma_bac_si) REFERENCES nhan_vien(id)
);

CREATE TABLE benh_an (
    id INT AUTO_INCREMENT PRIMARY KEY,
    ma_lich_hen INT UNIQUE,
    ma_benh_nhan INT NOT NULL,
    ma_bac_si INT NOT NULL,
    trieu_chung TEXT,
    chan_doan TEXT,
    ket_luan TEXT,
    trang_thai VARCHAR(30) DEFAULT 'CHO_KHAM',
    ngay_tao TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_trang_thai_ba CHECK (trang_thai IN ('CHO_KHAM', 'DANG_KHAM', 'CHO_XET_NGHIEM', 'CHO_KE_DON', 'HOAN_THANH')),
    FOREIGN KEY (ma_lich_hen) REFERENCES lich_hen(id) ON DELETE SET NULL,
    FOREIGN KEY (ma_benh_nhan) REFERENCES benh_nhan(id),
    FOREIGN KEY (ma_bac_si) REFERENCES nhan_vien(id)
);

CREATE TABLE yeu_cau_dich_vu (
    id INT AUTO_INCREMENT PRIMARY KEY,
    ma_benh_an INT NOT NULL,
    ma_bac_si INT NOT NULL,
    ten_dich_vu VARCHAR(200) NOT NULL,
    ket_qua TEXT,
    trang_thai VARCHAR(30) DEFAULT 'CHO_THUC_HIEN',
    CONSTRAINT chk_trang_thai_dv CHECK (trang_thai IN ('CHO_THUC_HIEN', 'DA_CO_KET_QUA')),
    FOREIGN KEY (ma_benh_an) REFERENCES benh_an(id) ON DELETE CASCADE,
    FOREIGN KEY (ma_bac_si) REFERENCES nhan_vien(id)
);

CREATE TABLE thuoc (
    id INT AUTO_INCREMENT PRIMARY KEY,
    ten_thuoc VARCHAR(150) NOT NULL,
    don_vi_tinh VARCHAR(20) NOT NULL,
    don_gia DECIMAL(12,2) DEFAULT 0,
    so_luong_ton INT DEFAULT 0,          
    so_luong_kha_dung INT DEFAULT 0,    
    so_luong_toi_thieu INT DEFAULT 10   
);

CREATE TABLE don_thuoc (
    id INT AUTO_INCREMENT PRIMARY KEY,
    ma_benh_an INT NOT NULL UNIQUE,
    ma_bac_si INT NOT NULL,
    ma_benh_nhan INT NOT NULL,
    trang_thai VARCHAR(30) NOT NULL DEFAULT 'CHO_PHAT_THUOC',
    CONSTRAINT chk_trang_thai_dt CHECK (trang_thai IN (
        'CHO_PHAT_THUOC',
        'DANG_CHUAN_BI',
        'CHO_THANH_TOAN',
        'YEU_CAU_SUA_DON',
        'DA_PHAT_THUOC'
    )),
    tong_tien DECIMAL(12,2) DEFAULT 0,  
    ngay_tao TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (ma_benh_an) REFERENCES benh_an(id) ON DELETE CASCADE,
    FOREIGN KEY (ma_bac_si) REFERENCES nhan_vien(id),
    FOREIGN KEY (ma_benh_nhan) REFERENCES benh_nhan(id)
);

CREATE TABLE chi_tiet_don_thuoc (
    id INT AUTO_INCREMENT PRIMARY KEY,
    ma_don_thuoc INT NOT NULL,
    ma_thuoc INT NOT NULL,
    so_luong INT NOT NULL,             
    so_luong_thuc_phat INT,             
    huong_dan_su_dung VARCHAR(255),
    loai VARCHAR(20) NOT NULL DEFAULT 'TRONG_DON',
    CONSTRAINT chk_loai_thuoc CHECK (loai IN ('TRONG_DON', 'NGOAI_DON')),
    FOREIGN KEY (ma_don_thuoc) REFERENCES don_thuoc(id) ON DELETE CASCADE,
    FOREIGN KEY (ma_thuoc) REFERENCES thuoc(id)
);

CREATE TABLE nhap_kho_thuoc (
    id INT AUTO_INCREMENT PRIMARY KEY,
    ma_thuoc INT NOT NULL,
    ma_nhan_vien INT NOT NULL,          
    so_lo VARCHAR(50) NOT NULL,        
    so_luong_nhap INT NOT NULL,        
    so_luong_con_lai INT NOT NULL,     
    don_gia_nhap DECIMAL(12,2),
    han_su_dung DATE NOT NULL,           
    ngay_nhap DATETIME DEFAULT CURRENT_TIMESTAMP,
    trang_thai VARCHAR(20) NOT NULL DEFAULT 'HOAT_DONG',
    CONSTRAINT chk_tt_lo CHECK (trang_thai IN (
        'HOAT_DONG',   
        'HET_HANG',   
        'HET_HAN',     
        'DA_XUAT'      
    )),
    FOREIGN KEY (ma_thuoc) REFERENCES thuoc(id),
    FOREIGN KEY (ma_nhan_vien) REFERENCES nhan_vien(id)
);

CREATE TABLE xuat_kho_thuoc (
    id INT AUTO_INCREMENT PRIMARY KEY,
    ma_lo_thuoc INT NOT NULL,
    ma_nhan_vien INT NOT NULL,
    so_luong_xuat INT NOT NULL,
    ly_do VARCHAR(30) NOT NULL DEFAULT 'HET_HAN',
    CONSTRAINT chk_ly_do_xuat CHECK (ly_do IN ('HET_HAN', 'HU_HONG', 'KIEM_KE')),
    ghi_chu TEXT,
    ngay_xuat DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (ma_lo_thuoc) REFERENCES nhap_kho_thuoc(id),
    FOREIGN KEY (ma_nhan_vien) REFERENCES nhan_vien(id)
);

CREATE TABLE danh_muc_tin_tuc (
    id INT AUTO_INCREMENT PRIMARY KEY,
    ten_danh_muc VARCHAR(100) NOT NULL,
    slug VARCHAR(120) UNIQUE NOT NULL
);

CREATE TABLE tin_tuc (
    id INT AUTO_INCREMENT PRIMARY KEY,
    ma_danh_muc INT,
    tieu_de VARCHAR(300) NOT NULL,
    slug VARCHAR(320) UNIQUE NOT NULL,
    anh_dai_dien VARCHAR(500),
    noi_dung LONGTEXT,
    ghim TINYINT DEFAULT 0,
    ngay_tao TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (ma_danh_muc) REFERENCES danh_muc_tin_tuc(id) ON DELETE SET NULL
);

CREATE TABLE gioi_thieu (
    id INT PRIMARY KEY DEFAULT 1,  
    tieu_de VARCHAR(200) NOT NULL,
    noi_dung LONGTEXT,
    ngay_cap_nhat TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);
CREATE TABLE cai_dat_he_thong (
    id INT PRIMARY KEY DEFAULT 1,
    ten_benh_vien VARCHAR(200),        
    duong_dan_logo VARCHAR(500),        
    banner1 LONGTEXT,
    banner2 LONGTEXT,
    banner3 LONGTEXT,
    ngay_cap_nhat TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

CREATE TABLE so_do_benh_vien (
    id INT AUTO_INCREMENT PRIMARY KEY,
    ten_tang VARCHAR(100) NOT NULL 
);

CREATE TABLE vi_tri_phong (
    id INT AUTO_INCREMENT PRIMARY KEY,
    ma_so_do INT NOT NULL,
    so_phong VARCHAR(20),
    ten_phong VARCHAR(100) NOT NULL,
    mo_ta TEXT,
    loai_phong VARCHAR(20), 
    FOREIGN KEY (ma_so_do) REFERENCES so_do_benh_vien(id) ON DELETE CASCADE
);

CREATE TABLE khoa (
    id INT AUTO_INCREMENT PRIMARY KEY,
    ten_khoa VARCHAR(150) NOT NULL,
    slug VARCHAR(170) UNIQUE NOT NULL,
    mo_ta_ngan VARCHAR(300),
    noi_dung_gioi_thieu LONGTEXT, 
    trang_thiet_bi LONGTEXT,     
    thu_tu INT DEFAULT 0,
    trang_thai TINYINT DEFAULT 1,
    ngay_tao TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE bac_si_khoa (
    id INT AUTO_INCREMENT PRIMARY KEY,
    ma_nhan_vien INT NOT NULL,
    ma_khoa INT NOT NULL,
    chuc_vu VARCHAR(100) COMMENT 'VD: Trưởng khoa, Bác sĩ điều trị',
    UNIQUE KEY uq_bacsi_khoa (ma_nhan_vien, ma_khoa),
    FOREIGN KEY (ma_nhan_vien) REFERENCES nhan_vien(id) ON DELETE CASCADE,
    FOREIGN KEY (ma_khoa) REFERENCES khoa(id) ON DELETE CASCADE
);

CREATE TABLE thong_tin_lien_he (
    id INT AUTO_INCREMENT PRIMARY KEY,
    dia_chi TEXT,
    so_dien_thoai VARCHAR(50),
    email VARCHAR(150),
    gio_lam_viec VARCHAR(255) COMMENT 'VD: Thứ 2 - Thứ 7: 7:00 - 17:00',
    link_ban_do VARCHAR(500) COMMENT 'Google Maps embed URL'
);

CREATE TABLE yeu_cau_lien_he (
    id INT AUTO_INCREMENT PRIMARY KEY,
    ho_ten VARCHAR(100) NOT NULL,
    email VARCHAR(150),
    so_dien_thoai VARCHAR(20),
    chu_de VARCHAR(200),
    noi_dung TEXT NOT NULL,
    ngay_gui TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE danh_muc_faq (
    id INT AUTO_INCREMENT PRIMARY KEY,
    ten_danh_muc VARCHAR(150) NOT NULL
);

CREATE TABLE cau_hoi_thuong_gap (
    id INT AUTO_INCREMENT PRIMARY KEY,
    ma_danh_muc INT,
    cau_hoi VARCHAR(400) NOT NULL,
    tra_loi TEXT NOT NULL,
    FOREIGN KEY (ma_danh_muc) REFERENCES danh_muc_faq(id) ON DELETE SET NULL
);

CREATE TABLE danh_muc_huong_dan (
    id INT AUTO_INCREMENT PRIMARY KEY,
    ten_danh_muc VARCHAR(150) NOT NULL,
    thu_tu INT DEFAULT 0
);

CREATE TABLE huong_dan (
    id INT AUTO_INCREMENT PRIMARY KEY,
    ma_danh_muc INT,
    tieu_de VARCHAR(300) NOT NULL,
    noi_dung LONGTEXT NOT NULL,
    thu_tu INT DEFAULT 0,
    trang_thai TINYINT DEFAULT 1,   
    ngay_tao TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (ma_danh_muc) REFERENCES danh_muc_huong_dan(id) ON DELETE SET NULL
);

CREATE TABLE thanh_toan_lich_hen (
    id INT AUTO_INCREMENT PRIMARY KEY,
    ma_lich_hen INT NOT NULL UNIQUE,
    so_tien DECIMAL(12,2) NOT NULL DEFAULT 0,
    phuong_thuc VARCHAR(30) NOT NULL DEFAULT 'TAI_QUAY',
    CONSTRAINT chk_phuong_thuc CHECK (phuong_thuc IN ('ONLINE', 'TAI_QUAY')),
    trang_thai VARCHAR(30) NOT NULL DEFAULT 'CHO_THANH_TOAN',
    CONSTRAINT chk_tt_thanh_toan CHECK (trang_thai IN ('CHO_THANH_TOAN', 'DA_THANH_TOAN')),
    ma_nhan_vien_thu INT,
    ngay_tao TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (ma_lich_hen) REFERENCES lich_hen(id) ON DELETE CASCADE,
    FOREIGN KEY (ma_nhan_vien_thu) REFERENCES nhan_vien(id) ON DELETE SET NULL
);

CREATE TABLE so_thu_tu (
    id INT AUTO_INCREMENT PRIMARY KEY,
    ma_lich_hen INT NOT NULL,       
    ma_benh_nhan INT NOT NULL,
    ma_bac_si INT NOT NULL,        
    ngay_kham DATE NOT NULL,
    so_thu_tu INT NOT NULL,
    lan_kham VARCHAR(20) NOT NULL DEFAULT 'KHAM_MOI',
    CONSTRAINT chk_lan_kham CHECK (lan_kham IN ('KHAM_MOI', 'KHAM_LAI')),
    trang_thai VARCHAR(30) NOT NULL DEFAULT 'CHO_GOI',
    CONSTRAINT chk_trang_thai_stt CHECK (trang_thai IN (
        'CHO_GOI',
        'DANG_KHAM',  
        'HOAN_THANH'  
    )),
    ngay_tao TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uq_stt_bacsi_ngay (ma_bac_si, ngay_kham, so_thu_tu),
    FOREIGN KEY (ma_lich_hen) REFERENCES lich_hen(id),
    FOREIGN KEY (ma_benh_nhan) REFERENCES benh_nhan(id),
    FOREIGN KEY (ma_bac_si) REFERENCES nhan_vien(id)
);

INSERT INTO tai_khoan (so_dien_thoai, email, mat_khau, vai_tro) VALUES
('0901111111','bacsi1@benhvien.vn','$2a$10$KY.n9SiFwsTq3Uaaik5SteJJvE39tytBcCpewgCRtiK0KoAtAK.qW','BAC_SI'),
('0901111112','bacsi2@benhvien.vn','$2a$10$KY.n9SiFwsTq3Uaaik5SteJJvE39tytBcCpewgCRtiK0KoAtAK.qW','BAC_SI'),
('0901111113','bacsi3@benhvien.vn','$2a$10$KY.n9SiFwsTq3Uaaik5SteJJvE39tytBcCpewgCRtiK0KoAtAK.qW','BAC_SI'),
('0901111114','bacsi4@benhvien.vn','$2a$10$KY.n9SiFwsTq3Uaaik5SteJJvE39tytBcCpewgCRtiK0KoAtAK.qW','BAC_SI'),
('0901111115','bacsi5@benhvien.vn','$2a$10$KY.n9SiFwsTq3Uaaik5SteJJvE39tytBcCpewgCRtiK0KoAtAK.qW','BAC_SI'),

('0902222221','dieuduong1@benhvien.vn','$2a$10$KY.n9SiFwsTq3Uaaik5SteJJvE39tytBcCpewgCRtiK0KoAtAK.qW','DIEU_DUONG'),
('0902222222','dieuduong2@benhvien.vn','$2a$10$KY.n9SiFwsTq3Uaaik5SteJJvE39tytBcCpewgCRtiK0KoAtAK.qW','DIEU_DUONG'),
('0902222223','dieuduong3@benhvien.vn','$2a$10$KY.n9SiFwsTq3Uaaik5SteJJvE39tytBcCpewgCRtiK0KoAtAK.qW','DIEU_DUONG'),
('0902222224','dieuduong4@benhvien.vn','$2a$10$KY.n9SiFwsTq3Uaaik5SteJJvE39tytBcCpewgCRtiK0KoAtAK.qW','DIEU_DUONG'),

('0903333331','duocsi1@benhvien.vn','$2a$10$KY.n9SiFwsTq3Uaaik5SteJJvE39tytBcCpewgCRtiK0KoAtAK.qW','DUOC_SI'),
('0903333332','duocsi2@benhvien.vn','$2a$10$KY.n9SiFwsTq3Uaaik5SteJJvE39tytBcCpewgCRtiK0KoAtAK.qW','DUOC_SI'),
('0903333333','duocsi3@benhvien.vn','$2a$10$KY.n9SiFwsTq3Uaaik5SteJJvE39tytBcCpewgCRtiK0KoAtAK.qW','DUOC_SI'),

('0904444441','thukho1@benhvien.vn','$2a$10$KY.n9SiFwsTq3Uaaik5SteJJvE39tytBcCpewgCRtiK0KoAtAK.qW','THU_KHO'),
('0904444442','thukho2@benhvien.vn','$2a$10$KY.n9SiFwsTq3Uaaik5SteJJvE39tytBcCpewgCRtiK0KoAtAK.qW','THU_KHO');

INSERT INTO nhan_vien
(ma_tai_khoan, ho_ten, gioi_tinh, dia_chi, ngay_sinh, ngay_lam)
VALUES

-- ===== BÁC SĨ =====
(1,'BS. Nguyễn Minh Anh','Nam','TP.HCM','1983-04-12','2015-08-10'),
(2,'BS. Trần Thị Thu Hà','Nu','Hà Nội','1986-11-20','2016-03-15'),
(3,'BS. Lê Quốc Bảo','Nam','Đà Nẵng','1980-01-18','2012-09-01'),
(4,'BS. Phạm Ngọc Lan','Nu','Cần Thơ','1988-06-02','2018-07-10'),
(5,'BS. Võ Thành Công','Nam','TP.HCM','1985-09-09','2017-05-12'),

-- ===== ĐIỀU DƯỠNG =====
(6,'Nguyễn Thị Hạnh','Nu','TP.HCM','1994-02-10','2020-03-01'),
(7,'Lê Văn Nam','Nam','Đồng Nai','1993-08-20','2019-11-15'),
(8,'Trần Minh Tâm','Nu','Bình Dương','1995-05-18','2021-01-10'),
(9,'Phạm Quốc Đạt','Nam','Long An','1992-12-01','2018-09-20'),

-- ===== DƯỢC SĨ =====
(10,'DS. Nguyễn Thanh Bình','Nam','TP.HCM','1991-03-15','2018-04-01'),
(11,'DS. Trần Mỹ Linh','Nu','Bến Tre','1992-10-12','2019-08-01'),
(12,'DS. Hoàng Gia Hân','Nu','Tiền Giang','1996-07-30','2022-05-01'),

-- ===== THỦ KHO =====
(13,'Nguyễn Văn Khôi','Nam','TP.HCM','1989-09-25','2017-01-05'),
(14,'Lê Thị Hồng','Nu','Tây Ninh','1990-04-16','2018-06-12');

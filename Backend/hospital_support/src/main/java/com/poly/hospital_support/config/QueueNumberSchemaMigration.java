package com.poly.hospital_support.config;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** Keeps existing MySQL installations compatible with per-shift queue numbering. */
@Component
@Order(1)
@RequiredArgsConstructor
public class QueueNumberSchemaMigration implements ApplicationRunner {

    private final JdbcTemplate jdbcTemplate;

    @Override
    public void run(ApplicationArguments args) {
        if (!exists("SELECT COUNT(*) FROM information_schema.columns " +
                "WHERE table_schema = DATABASE() AND table_name = 'so_thu_tu' AND column_name = 'ca_lam'")) {
            jdbcTemplate.execute("ALTER TABLE so_thu_tu ADD COLUMN ca_lam VARCHAR(10) NULL AFTER ngay_kham");
        }

        jdbcTemplate.execute("UPDATE so_thu_tu st JOIN lich_hen lh ON lh.id = st.ma_lich_hen " +
                "SET st.ca_lam = CASE WHEN CAST(SUBSTRING_INDEX(TRIM(lh.khung_gio), ':', 1) AS UNSIGNED) >= 12 " +
                "THEN 'CHIEU' ELSE 'SANG' END WHERE st.ca_lam IS NULL");
        if (exists("SELECT COUNT(*) FROM information_schema.columns " +
                "WHERE table_schema = DATABASE() AND table_name = 'so_thu_tu' " +
                "AND column_name = 'ca_lam' AND is_nullable = 'YES'")) {
            jdbcTemplate.execute("ALTER TABLE so_thu_tu MODIFY ca_lam VARCHAR(10) NOT NULL");
        }

        if (exists("SELECT COUNT(*) FROM information_schema.statistics " +
                "WHERE table_schema = DATABASE() AND table_name = 'so_thu_tu' AND index_name = 'uq_stt_bacsi_ngay'")) {
            if (!exists("SELECT COUNT(*) FROM information_schema.statistics " +
                    "WHERE table_schema = DATABASE() AND table_name = 'so_thu_tu' AND index_name = 'idx_stt_ma_bac_si'")) {
                // MySQL cần một index riêng để giữ khóa ngoại ma_bac_si trước khi bỏ unique index cũ.
                jdbcTemplate.execute("ALTER TABLE so_thu_tu ADD INDEX idx_stt_ma_bac_si (ma_bac_si)");
            }
            jdbcTemplate.execute("ALTER TABLE so_thu_tu DROP INDEX uq_stt_bacsi_ngay");
        }
        if (!exists("SELECT COUNT(*) FROM information_schema.statistics " +
                "WHERE table_schema = DATABASE() AND table_name = 'so_thu_tu' AND index_name = 'uq_stt_bacsi_ngay_ca'")) {
            jdbcTemplate.execute("ALTER TABLE so_thu_tu ADD CONSTRAINT uq_stt_bacsi_ngay_ca " +
                    "UNIQUE (ma_bac_si, ngay_kham, ca_lam, so_thu_tu)");
        }

        boolean hasStatusConstraint = exists("SELECT COUNT(*) FROM information_schema.table_constraints " +
                "WHERE constraint_schema = DATABASE() AND table_name = 'so_thu_tu' " +
                "AND constraint_name = 'chk_trang_thai_stt' AND constraint_type = 'CHECK'");
        boolean acceptsPendingConfirmation = exists("SELECT COUNT(*) FROM information_schema.check_constraints " +
                "WHERE constraint_schema = DATABASE() AND constraint_name = 'chk_trang_thai_stt' " +
                "AND check_clause LIKE '%CHO_XAC_NHAN%'");
        if (!acceptsPendingConfirmation) {
            if (hasStatusConstraint) {
                jdbcTemplate.execute("ALTER TABLE so_thu_tu DROP CHECK chk_trang_thai_stt");
            }
            jdbcTemplate.execute("ALTER TABLE so_thu_tu ADD CONSTRAINT chk_trang_thai_stt " +
                    "CHECK (trang_thai IN ('CHO_XAC_NHAN', 'CHO_GOI', 'DANG_KHAM', 'HOAN_THANH'))");
        }
    }

    private boolean exists(String sql) {
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class);
        return count != null && count > 0;
    }
}

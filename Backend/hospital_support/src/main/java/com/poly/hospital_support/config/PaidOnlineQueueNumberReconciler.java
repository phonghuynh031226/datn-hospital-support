package com.poly.hospital_support.config;

import com.poly.hospital_support.entity.ThanhToanLichHen;
import com.poly.hospital_support.repository.ThanhToanLichHenRepository;
import com.poly.hospital_support.service.SoThuTuAllocator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@Order(2)
@RequiredArgsConstructor
public class PaidOnlineQueueNumberReconciler implements ApplicationRunner {

    private final ThanhToanLichHenRepository paymentRepository;
    private final SoThuTuAllocator allocator;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        for (ThanhToanLichHen payment : paymentRepository.findPaidOnlineWithoutQueueNumber()) {
            allocator.allocate(payment.getLichHen(), "CHO_XAC_NHAN");
            log.info("Đã cấp bù STT cho lịch online ID {}", payment.getLichHen().getId());
        }
    }
}

package com.poly.hospital_support.repository;

import com.poly.hospital_support.entity.QueueSync;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface QueueSyncRepository extends JpaRepository<QueueSync, Integer> {
    Optional<QueueSync> findByQueueKey(String queueKey);
}

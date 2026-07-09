package com.poly.hospital_support.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "queue_sync")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QueueSync {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "queue_key", nullable = false, unique = true, length = 100)
    private String queueKey;

    @Lob
    @Column(name = "queue_data", columnDefinition = "LONGTEXT")
    private String queueData;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}

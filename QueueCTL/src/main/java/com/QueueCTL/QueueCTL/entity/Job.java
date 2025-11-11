package com.QueueCTL.QueueCTL.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class Job {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String command;
    private String state;
    private int attempts;
    private int maxRetries;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

}

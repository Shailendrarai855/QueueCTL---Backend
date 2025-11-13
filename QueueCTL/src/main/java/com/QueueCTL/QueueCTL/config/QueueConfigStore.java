package com.QueueCTL.QueueCTL.config;

import jakarta.persistence.Entity;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import org.springframework.stereotype.Component;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Component
@AllArgsConstructor
@NoArgsConstructor
public class QueueConfigStore {
    private int maxRetries = -1;
    private int baseBackoff = 1000;


}

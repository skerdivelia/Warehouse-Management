package com.warehouse.service;

import com.warehouse.entity.SystemConfig;
import com.warehouse.repository.SystemConfigRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SystemConfigService {

    private static final String SCHEDULING_WINDOW_KEY = "SCHEDULING_WINDOW_DAYS";
    private static final int MAX_WINDOW_DAYS = 30;

    private final SystemConfigRepository configRepository;

    @Value("${app.scheduling.default-window-days}")
    private int defaultWindowDays;

    public int getSchedulingWindowDays() {
        return configRepository.findById(SCHEDULING_WINDOW_KEY)
                .map(c -> Integer.parseInt(c.getValue()))
                .orElse(defaultWindowDays);
    }

    @Transactional
    public int setSchedulingWindowDays(int days) {
        if (days < 1 || days > MAX_WINDOW_DAYS) {
            throw new IllegalArgumentException("Scheduling window must be between 1 and " + MAX_WINDOW_DAYS + " days");
        }
        configRepository.save(SystemConfig.builder()
                .key(SCHEDULING_WINDOW_KEY)
                .value(String.valueOf(days))
                .build());
        return days;
    }
}

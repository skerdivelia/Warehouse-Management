package com.warehouse.service;

import com.warehouse.entity.SystemConfig;
import com.warehouse.repository.SystemConfigRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SystemConfigServiceTest {

    @Mock
    private SystemConfigRepository configRepository;

    @InjectMocks
    private SystemConfigService systemConfigService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(systemConfigService, "defaultWindowDays", 7);
    }

    @Test
    void getSchedulingWindowDaysReturnsPersistedValue() {
        when(configRepository.findById("SCHEDULING_WINDOW_DAYS"))
                .thenReturn(Optional.of(SystemConfig.builder()
                        .key("SCHEDULING_WINDOW_DAYS")
                        .value("14")
                        .build()));

        assertThat(systemConfigService.getSchedulingWindowDays()).isEqualTo(14);
    }

    @Test
    void getSchedulingWindowDaysFallsBackToDefault() {
        when(configRepository.findById("SCHEDULING_WINDOW_DAYS")).thenReturn(Optional.empty());

        assertThat(systemConfigService.getSchedulingWindowDays()).isEqualTo(7);
    }

    @Test
    void setSchedulingWindowDaysRejectsAboveMax() {
        assertThatThrownBy(() -> systemConfigService.setSchedulingWindowDays(31))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("between 1 and 30");

        verify(configRepository, never()).save(any());
    }

    @Test
    void setSchedulingWindowDaysPersistsValidValue() {
        when(configRepository.save(any(SystemConfig.class))).thenAnswer(inv -> inv.getArgument(0));

        int saved = systemConfigService.setSchedulingWindowDays(10);

        assertThat(saved).isEqualTo(10);
        verify(configRepository).save(argThat(config -> "10".equals(config.getValue())));
    }
}

package com.pranav.incidentmanager.service;

import com.pranav.incidentmanager.entity.Impact;
import com.pranav.incidentmanager.entity.Priority;
import com.pranav.incidentmanager.entity.Urgency;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PriorityCalculationServiceTest {

    private final PriorityCalculationService service = new PriorityCalculationService();

    @Test
    void shouldCalculateFullImpactUrgencyMatrix() {
        assertThat(service.calculate(Impact.ENTERPRISE, Urgency.HIGH)).isEqualTo(Priority.P1);
        assertThat(service.calculate(Impact.HIGH, Urgency.HIGH)).isEqualTo(Priority.P1);
        assertThat(service.calculate(Impact.ENTERPRISE, Urgency.MEDIUM)).isEqualTo(Priority.P1);
        assertThat(service.calculate(Impact.HIGH, Urgency.MEDIUM)).isEqualTo(Priority.P2);
        assertThat(service.calculate(Impact.MEDIUM, Urgency.HIGH)).isEqualTo(Priority.P2);
        assertThat(service.calculate(Impact.MEDIUM, Urgency.MEDIUM)).isEqualTo(Priority.P3);
        assertThat(service.calculate(Impact.LOW, Urgency.HIGH)).isEqualTo(Priority.P3);
        assertThat(service.calculate(Impact.LOW, Urgency.MEDIUM)).isEqualTo(Priority.P4);
        assertThat(service.calculate(Impact.LOW, Urgency.LOW)).isEqualTo(Priority.P4);
        assertThat(service.calculate(Impact.MEDIUM, Urgency.LOW)).isEqualTo(Priority.P4);
        assertThat(service.calculate(Impact.HIGH, Urgency.LOW)).isEqualTo(Priority.P3);
        assertThat(service.calculate(Impact.ENTERPRISE, Urgency.LOW)).isEqualTo(Priority.P2);
    }

    @Test
    void shouldRejectMissingInputs() {
        assertThatThrownBy(() -> service.calculate(null, Urgency.HIGH))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Impact is required");
        assertThatThrownBy(() -> service.calculate(Impact.HIGH, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Urgency is required");
    }
}

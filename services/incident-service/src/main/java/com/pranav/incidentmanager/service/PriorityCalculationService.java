package com.pranav.incidentmanager.service;

import com.pranav.incidentmanager.entity.Impact;
import com.pranav.incidentmanager.entity.Priority;
import com.pranav.incidentmanager.entity.Urgency;
import org.springframework.stereotype.Service;

@Service
public class PriorityCalculationService {

    public Priority calculate(Impact impact, Urgency urgency) {
        if (impact == null) {
            throw new IllegalArgumentException("Impact is required to calculate priority");
        }
        if (urgency == null) {
            throw new IllegalArgumentException("Urgency is required to calculate priority");
        }

        return switch (impact) {
            case ENTERPRISE -> switch (urgency) {
                case HIGH, MEDIUM -> Priority.P1;
                case LOW -> Priority.P2;
            };
            case HIGH -> switch (urgency) {
                case HIGH -> Priority.P1;
                case MEDIUM -> Priority.P2;
                case LOW -> Priority.P3;
            };
            case MEDIUM -> switch (urgency) {
                case HIGH -> Priority.P2;
                case MEDIUM -> Priority.P3;
                case LOW -> Priority.P4;
            };
            case LOW -> switch (urgency) {
                case HIGH -> Priority.P3;
                case MEDIUM, LOW -> Priority.P4;
            };
        };
    }
}

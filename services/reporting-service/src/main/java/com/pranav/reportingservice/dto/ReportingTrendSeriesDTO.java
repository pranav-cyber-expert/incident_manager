package com.pranav.reportingservice.dto;

import java.util.List;

public class ReportingTrendSeriesDTO {

    private final int days;
    private final List<ReportingTrendPointDTO> points;

    public ReportingTrendSeriesDTO(int days, List<ReportingTrendPointDTO> points) {
        this.days = days;
        this.points = points;
    }

    public int getDays() { return days; }
    public List<ReportingTrendPointDTO> getPoints() { return points; }
}

package com.pranav.incidentmanager.dto;

public class CaseRcaRequestDTO {

    private String interimSummary;
    private String finalSummary;
    private String owner;

    public String getInterimSummary() {
        return interimSummary;
    }

    public void setInterimSummary(String interimSummary) {
        this.interimSummary = interimSummary;
    }

    public String getFinalSummary() {
        return finalSummary;
    }

    public void setFinalSummary(String finalSummary) {
        this.finalSummary = finalSummary;
    }

    public String getOwner() {
        return owner;
    }

    public void setOwner(String owner) {
        this.owner = owner;
    }
}

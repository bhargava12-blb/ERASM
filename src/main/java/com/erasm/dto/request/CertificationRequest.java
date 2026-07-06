package com.erasm.dto.request;

import jakarta.validation.constraints.NotBlank;
import java.time.LocalDate;

public class CertificationRequest {

    @NotBlank(message = "Certification name is required")
    private String name;

    private String issuingOrganization;

    private LocalDate issuedDate;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getIssuingOrganization() {
        return issuingOrganization;
    }

    public void setIssuingOrganization(String issuingOrganization) {
        this.issuingOrganization = issuingOrganization;
    }

    public LocalDate getIssuedDate() {
        return issuedDate;
    }

    public void setIssuedDate(LocalDate issuedDate) {
        this.issuedDate = issuedDate;
    }
}

package kz.teethtech.crm.domain.clinic.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ClinicUserCardRole {
    DOCTOR("doctor"),
    PATIENT("patient");

    private final String name;
}

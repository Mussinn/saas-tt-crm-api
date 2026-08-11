package kz.teethtech.crm.domain.integration.dto;

public record TelegramConversation(
        Step step,
        long startedAt,
        String customerName,
        String username,
        String phone,
        String clinicName,
        String doctorName,
        String patientName,
        String workType,
        String tooth,
        String deadline
) {
    public enum Step { PHONE, CLINIC, DOCTOR, PATIENT, WORK_TYPE, TOOTH, DEADLINE, CONFIRM }

    public TelegramConversation withStep(Step value) { return copy(value, phone, clinicName, doctorName, patientName, workType, tooth, deadline); }
    public TelegramConversation withPhone(String value) { return copy(Step.CLINIC, value, clinicName, doctorName, patientName, workType, tooth, deadline); }
    public TelegramConversation withClinic(String value) { return copy(Step.DOCTOR, phone, value, doctorName, patientName, workType, tooth, deadline); }
    public TelegramConversation withDoctor(String value) { return copy(Step.PATIENT, phone, clinicName, value, patientName, workType, tooth, deadline); }
    public TelegramConversation withPatient(String value) { return copy(Step.WORK_TYPE, phone, clinicName, doctorName, value, workType, tooth, deadline); }
    public TelegramConversation withWorkType(String value) { return copy(Step.TOOTH, phone, clinicName, doctorName, patientName, value, tooth, deadline); }
    public TelegramConversation withTooth(String value) { return copy(Step.DEADLINE, phone, clinicName, doctorName, patientName, workType, value, deadline); }
    public TelegramConversation withDeadline(String value) { return copy(Step.CONFIRM, phone, clinicName, doctorName, patientName, workType, tooth, value); }

    private TelegramConversation copy(Step next, String p, String clinic, String doctor, String patient,
                                      String work, String toothValue, String deadlineValue) {
        return new TelegramConversation(next, startedAt, customerName, username, p, clinic, doctor, patient,
                work, toothValue, deadlineValue);
    }
}

package kz.teethtech.crm.domain.finance.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record BillingSummaryDto(
        UUID orderId,
        String orderNumber,
        UUID clinicId,
        String clinicName,
        String patientName,
        BigDecimal orderTotalAmount,
        BigDecimal invoicedAmount,
        BigDecimal paidAmount,
        BigDecimal remainingToInvoice,
        BigDecimal outstandingAmount,
        List<InvoiceDto> invoices
) {
}

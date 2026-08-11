package kz.teethtech.crm.domain.finance.dto;

import jakarta.validation.constraints.NotBlank;

public final class DocumentRuleDtos {
    private DocumentRuleDtos() {}

    public record InvoiceStatus(@NotBlank String code, @NotBlank String name, boolean initial,
                                boolean issued, boolean partial, boolean paid,
                                boolean cancelled, boolean active) {}

    public record PaymentMethod(@NotBlank String code, @NotBlank String name, boolean active) {}

    public record PurchaseStatus(@NotBlank String code, @NotBlank String name, boolean initial,
                                 boolean ordered, boolean partial, boolean allowsReceipt,
                                 boolean complete, boolean cancelled, boolean active) {}
}

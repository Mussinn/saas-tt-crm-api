package kz.teethtech.crm.domain.warehouse.service;

import kz.teethtech.crm.domain.warehouse.dto.PurchaseReceiptDto;
import kz.teethtech.crm.domain.warehouse.dto.PurchaseReceiptItemDto;
import kz.teethtech.crm.domain.warehouse.entity.*;
import kz.teethtech.crm.domain.warehouse.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProcurementServiceTest {
    @Mock SupplierRepository suppliers;
    @Mock PurchaseOrderRepository purchases;
    @Mock PurchaseStatusRuleRepository statuses;
    @Mock NomenclatureRepository nomenclatures;
    @Mock StockLotRepository lots;
    @Mock StockService stock;
    @InjectMocks ProcurementService service;

    @Test
    void receiptCreatesCostedLotAndDedicatedPurchaseMovement() {
        Fixture f = fixture();
        UUID receiptId = UUID.randomUUID();
        PurchaseStatusRule current = status("ORDERED"); current.setAllowsReceipt(true);
        PurchaseStatusRule complete = status("RECEIVED"); complete.setComplete(true);
        when(purchases.findForUpdate(f.purchase.getId())).thenReturn(Optional.of(f.purchase));
        when(lots.findFirstByReceiptId(receiptId)).thenReturn(Optional.empty());
        when(statuses.findById("ORDERED")).thenReturn(Optional.of(current));
        when(statuses.findByCompleteTrueAndActiveTrue()).thenReturn(Optional.of(complete));
        when(lots.save(any())).thenAnswer(invocation -> {
            StockLot lot = invocation.getArgument(0); lot.setId(UUID.randomUUID()); return lot;
        });

        var result = service.receive(f.purchase.getId(), new PurchaseReceiptDto(receiptId,
                List.of(new PurchaseReceiptItemDto(f.item.getId(), new BigDecimal("5"), "LOT-1", null))));

        ArgumentCaptor<StockLot> lot = ArgumentCaptor.forClass(StockLot.class);
        verify(lots).save(lot.capture());
        assertThat(lot.getValue().getReceiptId()).isEqualTo(receiptId);
        assertThat(lot.getValue().getUnitCost()).isEqualByComparingTo("12");
        verify(stock).receive(f.nomenclature.getId(), new BigDecimal("5"),
                "Приёмка закупки PO-1, партия LOT-1", "PURCHASE_RECEIPT", lot.getValue().getId(),
                new BigDecimal("12"));
        assertThat(result.receivedAmount()).isEqualByComparingTo("60");
        assertThat(result.status()).isEqualTo("RECEIVED");
    }

    @Test
    void repeatedReceiptIdDoesNotIncreaseStockTwice() {
        Fixture f = fixture();
        UUID receiptId = UUID.randomUUID();
        StockLot prior = new StockLot(); prior.setReceiptId(receiptId); prior.setPurchaseItem(f.item);
        when(purchases.findForUpdate(f.purchase.getId())).thenReturn(Optional.of(f.purchase));
        when(lots.findFirstByReceiptId(receiptId)).thenReturn(Optional.of(prior));

        service.receive(f.purchase.getId(), new PurchaseReceiptDto(receiptId,
                List.of(new PurchaseReceiptItemDto(f.item.getId(), BigDecimal.ONE, "LOT-1", null))));

        verify(stock, never()).receive(any(), any(), any(), any(), any(), any());
        verify(lots, never()).save(any());
    }

    private Fixture fixture() {
        Supplier supplier = new Supplier(); supplier.setId(UUID.randomUUID()); supplier.setName("Supplier");
        Nomenclature n = new Nomenclature(); n.setId(UUID.randomUUID()); n.setName("Ceramic");
        PurchaseOrder p = new PurchaseOrder(); p.setId(UUID.randomUUID()); p.setNumber("PO-1");
        p.setSupplier(supplier); p.setStatus("ORDERED"); p.setTotalAmount(new BigDecimal("60"));
        PurchaseOrderItem item = new PurchaseOrderItem(); item.setId(UUID.randomUUID()); item.setPurchaseOrder(p);
        item.setNomenclature(n); item.setOrderedQuantity(new BigDecimal("5"));
        item.setReceivedQuantity(BigDecimal.ZERO); item.setUnitPrice(new BigDecimal("12"));
        p.getItems().add(item);
        return new Fixture(p, item, n);
    }

    private PurchaseStatusRule status(String code) {
        PurchaseStatusRule rule = new PurchaseStatusRule(); rule.setCode(code); rule.setActive(true); return rule;
    }

    private record Fixture(PurchaseOrder purchase, PurchaseOrderItem item, Nomenclature nomenclature) {}
}

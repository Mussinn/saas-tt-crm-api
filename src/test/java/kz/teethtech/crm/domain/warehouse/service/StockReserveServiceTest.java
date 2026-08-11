package kz.teethtech.crm.domain.warehouse.service;

import kz.teethtech.crm.domain.dictionary.entity.Material;
import kz.teethtech.crm.domain.dictionary.entity.WorkType;
import kz.teethtech.crm.domain.order.entity.Order;
import kz.teethtech.crm.domain.order.entity.OrderTask;
import kz.teethtech.crm.domain.warehouse.entity.NomenclatureConsumptionNorm;
import kz.teethtech.crm.domain.warehouse.entity.StockReserve;
import kz.teethtech.crm.domain.warehouse.exception.InsufficientStockException;
import kz.teethtech.crm.domain.warehouse.repository.NomenclatureConsumptionNormRepository;
import kz.teethtech.crm.domain.warehouse.repository.StockReserveRepository;
import kz.teethtech.crm.domain.warehouse.repository.TaskMaterialPlanRepository;
import kz.teethtech.crm.domain.warehouse.repository.NomenclatureRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StockReserveServiceTest {
    @Mock NomenclatureConsumptionNormRepository norms;
    @Mock StockReserveRepository reserves;
    @Mock StockService stock;
    @Mock WarehouseLockStatusService warehouseLockStatusService;
    @Mock TaskMaterialPlanRepository materialPlans;
    @Mock NomenclatureRepository nomenclatures;
    @InjectMocks StockReserveService service;

    @Test
    void reservesOnlyAvailableQuantity() {
        var fixture = fixture();
        when(norms.findAllByWorkTypeIdAndMaterialIdInOrderByNomenclatureId(eq(fixture.workTypeId), anyCollection()))
                .thenReturn(List.of(fixture.norm));
        when(stock.lockAndGetCurrentBalance(fixture.nomenclatureId)).thenReturn(new BigDecimal("10"));
        when(reserves.getTotalReservedQuantity(fixture.nomenclatureId)).thenReturn(new BigDecimal("3"));

        service.reserveForOrder(fixture.order);

        verify(warehouseLockStatusService).lockAndAssertUnlocked();
        ArgumentCaptor<StockReserve> captor = ArgumentCaptor.forClass(StockReserve.class);
        verify(reserves).save(captor.capture());
        verify(materialPlans).save(any());
        assertThat(captor.getValue().getReservedQuantity()).isEqualByComparingTo("4");
        assertThat(captor.getValue().getStandardQuantity()).isEqualByComparingTo("4");
        assertThat(captor.getValue().getWasteQuantity()).isEqualByComparingTo("0");
    }

    @Test
    void rejectsOverReservation() {
        var fixture = fixture();
        when(norms.findAllByWorkTypeIdAndMaterialIdInOrderByNomenclatureId(eq(fixture.workTypeId), anyCollection()))
                .thenReturn(List.of(fixture.norm));
        when(stock.lockAndGetCurrentBalance(fixture.nomenclatureId)).thenReturn(new BigDecimal("5"));
        when(reserves.getTotalReservedQuantity(fixture.nomenclatureId)).thenReturn(new BigDecimal("2"));

        assertThatThrownBy(() -> service.reserveForOrder(fixture.order))
                .isInstanceOf(InsufficientStockException.class);
        verify(reserves, never()).save(any());
    }

    @Test
    void reservesEveryRecipeComponentIncludingWaste() {
        var fixture = fixture();
        UUID secondNomenclatureId = UUID.randomUUID();
        fixture.norm.setWastePercent(new BigDecimal("10"));
        NomenclatureConsumptionNorm second = new NomenclatureConsumptionNorm();
        second.setMaterialId(fixture.materialId);
        second.setNomenclatureId(secondNomenclatureId);
        second.setNormQuantity(new BigDecimal("0.5"));
        second.setWastePercent(new BigDecimal("20"));

        when(norms.findAllByWorkTypeIdAndMaterialIdInOrderByNomenclatureId(eq(fixture.workTypeId), anyCollection()))
                .thenReturn(List.of(fixture.norm, second));
        when(stock.lockAndGetCurrentBalance(any())).thenReturn(new BigDecimal("100"));
        when(reserves.getTotalReservedQuantity(any())).thenReturn(BigDecimal.ZERO);

        service.reserveForOrder(fixture.order);

        ArgumentCaptor<StockReserve> captor = ArgumentCaptor.forClass(StockReserve.class);
        verify(reserves, times(2)).save(captor.capture());
        assertThat(captor.getAllValues()).extracting(StockReserve::getReservedQuantity)
                .usingElementComparator(BigDecimal::compareTo)
                .containsExactly(new BigDecimal("4.4000"), new BigDecimal("1.2000"));
        assertThat(captor.getAllValues()).extracting(StockReserve::getWasteQuantity)
                .usingElementComparator(BigDecimal::compareTo)
                .containsExactly(new BigDecimal("0.4000"), new BigDecimal("0.2000"));
    }

    @Test
    void aggregatesSharedNomenclatureAcrossMultipleSelectedMaterials() {
        var fixture = fixture();
        UUID secondMaterialId = UUID.randomUUID();
        Material secondMaterial = new Material();
        secondMaterial.setId(secondMaterialId);
        fixture.order.getTasks().get(0).getMaterials().add(secondMaterial);

        NomenclatureConsumptionNorm secondNorm = new NomenclatureConsumptionNorm();
        secondNorm.setMaterialId(secondMaterialId);
        secondNorm.setNomenclatureId(fixture.nomenclatureId);
        secondNorm.setNormQuantity(new BigDecimal("0.5"));
        secondNorm.setWastePercent(new BigDecimal("20"));
        when(norms.findAllByWorkTypeIdAndMaterialIdInOrderByNomenclatureId(
                eq(fixture.workTypeId), anyCollection())).thenReturn(List.of(fixture.norm, secondNorm));
        when(stock.lockAndGetCurrentBalance(fixture.nomenclatureId)).thenReturn(new BigDecimal("100"));
        when(reserves.getTotalReservedQuantity(fixture.nomenclatureId)).thenReturn(BigDecimal.ZERO);

        service.reserveForOrder(fixture.order);

        ArgumentCaptor<StockReserve> captor = ArgumentCaptor.forClass(StockReserve.class);
        verify(reserves).save(captor.capture());
        assertThat(captor.getValue().getStandardQuantity()).isEqualByComparingTo("5.0");
        assertThat(captor.getValue().getWasteQuantity()).isEqualByComparingTo("0.2000");
        assertThat(captor.getValue().getReservedQuantity()).isEqualByComparingTo("5.2000");
    }

    private Fixture fixture() {
        UUID workTypeId = UUID.randomUUID();
        UUID materialId = UUID.randomUUID();
        UUID nomenclatureId = UUID.randomUUID();
        WorkType workType = new WorkType(); workType.setId(workTypeId);
        Material material = new Material(); material.setId(materialId);
        OrderTask task = new OrderTask(); task.setId(UUID.randomUUID()); task.setWorkType(workType);
        task.setMaterials(new java.util.LinkedHashSet<>(List.of(material))); task.setQuantity(2);
        Order order = new Order(); order.setId(UUID.randomUUID()); order.setOrderNumber("ORD-TEST");
        order.setTasks(List.of(task));
        NomenclatureConsumptionNorm norm = new NomenclatureConsumptionNorm();
        norm.setMaterialId(materialId); norm.setNomenclatureId(nomenclatureId); norm.setNormQuantity(new BigDecimal("2"));
        norm.setWastePercent(BigDecimal.ZERO);
        return new Fixture(order, norm, workTypeId, materialId, nomenclatureId);
    }

    private record Fixture(Order order, NomenclatureConsumptionNorm norm, UUID workTypeId,
                           UUID materialId, UUID nomenclatureId) {}
}

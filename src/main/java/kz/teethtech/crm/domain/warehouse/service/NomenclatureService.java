package kz.teethtech.crm.domain.warehouse.service;

import kz.teethtech.crm.domain.warehouse.dto.NomenclatureDto;
import kz.teethtech.crm.domain.warehouse.entity.Nomenclature;
import kz.teethtech.crm.domain.warehouse.entity.StockBalance;
import kz.teethtech.crm.domain.warehouse.exception.NomenclatureNotFoundException;
import kz.teethtech.crm.domain.warehouse.repository.NomenclatureRepository;
import kz.teethtech.crm.domain.warehouse.repository.StockBalanceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class NomenclatureService {

    private final NomenclatureRepository nomenclatureRepository;
    private final StockBalanceRepository stockBalanceRepository;
    // StockService подключаю ради getCurrentBalance() в toDto.
    // Цикла зависимостей нет: StockService знает только про
    // NomenclatureRepository/StockBalanceRepository/StockMovementRepository,
    // про NomenclatureService он не знает.
    private final StockService stockService;

    @Transactional(readOnly = true)
    public List<NomenclatureDto> getAll(Boolean activeOnly) {
        List<Nomenclature> list = (activeOnly != null && activeOnly)
                ? nomenclatureRepository.findAllByActiveTrue()
                : nomenclatureRepository.findAll();
        return list.stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public Slice<NomenclatureDto> getAll(Boolean activeOnly, Pageable pageable) {
        boolean active = activeOnly != null && activeOnly;
        return nomenclatureRepository.findAllAsDto(active, pageable);
    }

    @Transactional(readOnly = true)
    public NomenclatureDto getById(UUID id) {
        Nomenclature nomenclature = nomenclatureRepository.findById(id)
                .orElseThrow(() -> new NomenclatureNotFoundException(id));
        return toDto(nomenclature);
    }

    /**
     * Создаёт номенклатуру вместе с нулевым остатком в той же транзакции.
     * Вызывается из MaterialService.create() — пользователь не работает
     * с номенклатурой напрямую, она существует как тень материала.
     */
    @Transactional
    public Nomenclature createWithZeroBalance(String code, String name, String unit, BigDecimal minStockLevel) {
        Nomenclature nomenclature = new Nomenclature();
        nomenclature.setCode(code);
        nomenclature.setName(name);
        nomenclature.setUnit(unit);
        nomenclature.setMinStockLevel(minStockLevel);
        nomenclature.setActive(true);

        Nomenclature saved = nomenclatureRepository.save(nomenclature);

        StockBalance balance = new StockBalance();
        balance.setNomenclature(saved);
        balance.setQuantity(BigDecimal.ZERO);
        stockBalanceRepository.save(balance);

        return saved;
    }

    @Transactional
    public Nomenclature updateNameAndUnit(UUID nomenclatureId, String name, String unit) {
        Nomenclature nomenclature = nomenclatureRepository.findById(nomenclatureId)
                .orElseThrow(() -> new NomenclatureNotFoundException(nomenclatureId));
        nomenclature.setName(name);
        nomenclature.setUnit(unit);
        return nomenclature;
    }

    @Transactional
    public void deactivate(UUID nomenclatureId) {
        Nomenclature nomenclature = nomenclatureRepository.findById(nomenclatureId)
                .orElseThrow(() -> new NomenclatureNotFoundException(nomenclatureId));
        nomenclature.setActive(false);
    }

    private NomenclatureDto toDto(Nomenclature n) {
        return new NomenclatureDto(
                n.getId(),
                n.getCode(),
                n.getName(),
                n.getUnit(),
                n.getMinStockLevel(),
                n.isActive(),
                stockService.getCurrentBalance(n.getId())
        );
    }
}
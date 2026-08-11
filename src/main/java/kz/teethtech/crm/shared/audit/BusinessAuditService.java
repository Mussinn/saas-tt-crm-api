package kz.teethtech.crm.shared.audit;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service @RequiredArgsConstructor
public class BusinessAuditService {
    private final BusinessAuditRepository repository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(BusinessAuditEvent event) { repository.save(event); }

    @Transactional(readOnly = true)
    public Page<BusinessAuditDto> getAll(Pageable pageable) {
        return repository.findAllByOrderByOccurredAtDesc(pageable).map(BusinessAuditDto::from);
    }
}

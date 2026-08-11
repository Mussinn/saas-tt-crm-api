package kz.teethtech.crm.shared.repository;

import jakarta.persistence.EntityManager;
import kz.teethtech.crm.shared.entity.SoftDeleteBaseEntity;
import org.springframework.data.jpa.repository.support.JpaEntityInformation;
import org.springframework.data.jpa.repository.support.SimpleJpaRepository;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;

/** Единая реализация delete: soft-delete для поддерживающих сущностей, физический delete для остальных. */
public class SoftDeleteJpaRepository<T, ID> extends SimpleJpaRepository<T, ID> {
    private final EntityManager entityManager;

    public SoftDeleteJpaRepository(JpaEntityInformation<T, ?> entityInformation, EntityManager entityManager) {
        super(entityInformation, entityManager);
        this.entityManager = entityManager;
    }

    @Override
    @Transactional
    public void delete(T entity) {
        if (entity instanceof SoftDeleteBaseEntity softDeleteEntity) {
            softDeleteEntity.setDeletedAt(OffsetDateTime.now());
            entityManager.merge(entity);
            return;
        }
        super.delete(entity);
    }

    @Override
    @Transactional
    public void deleteById(ID id) {
        findById(id).ifPresent(this::delete);
    }

    @Override
    @Transactional
    public void deleteAll(Iterable<? extends T> entities) {
        entities.forEach(this::delete);
    }
}

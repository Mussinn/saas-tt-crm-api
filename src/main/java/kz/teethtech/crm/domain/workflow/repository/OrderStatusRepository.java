package kz.teethtech.crm.domain.workflow.repository;

import kz.teethtech.crm.domain.workflow.entity.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OrderStatusRepository extends JpaRepository<OrderStatus, UUID> {

    List<OrderStatus> findAllByOrderBySortOrderAsc();

    boolean existsByName(String name);

    boolean existsByCode(String code);

    Optional<OrderStatus> findByCode(String needToDo);

}

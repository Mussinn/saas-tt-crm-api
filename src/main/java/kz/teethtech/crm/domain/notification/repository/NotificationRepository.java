package kz.teethtech.crm.domain.notification.repository;
import kz.teethtech.crm.domain.notification.entity.Notification;import org.springframework.data.domain.*;import org.springframework.data.jpa.repository.JpaRepository;import java.util.*;
public interface NotificationRepository extends JpaRepository<Notification,UUID>{Page<Notification> findByUser_IdOrderByCreatedAtDesc(UUID userId,Pageable pageable);long countByUser_IdAndReadAtIsNull(UUID userId);}

package tn.tp.dev.notification.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.tp.dev.notification.model.Notification;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findByRecipientIdOrderBySentAtDesc(Long recipientId);
}

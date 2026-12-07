package tn.tp.dev.notification.web;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.tp.dev.common.security.CurrentUserService;
import tn.tp.dev.notification.model.Notification;
import tn.tp.dev.notification.repo.NotificationRepository;

import java.util.List;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationRepository repository;
    private final CurrentUserService currentUserService;

    public NotificationController(NotificationRepository repository, CurrentUserService currentUserService) {
        this.repository = repository;
        this.currentUserService = currentUserService;
    }

    /** History of the notifications sent to the current user (recipientId = token user id). */
    @GetMapping("/me")
    public List<Notification> myNotifications() {
        Long userId = currentUserService.getCurrentUser().getUserId();
        return repository.findByRecipientIdOrderBySentAtDesc(userId);
    }
}

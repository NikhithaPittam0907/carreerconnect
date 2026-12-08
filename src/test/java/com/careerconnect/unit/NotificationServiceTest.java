package com.careerconnect.unit;

import com.careerconnect.dto.NotificationResponse;
import com.careerconnect.exception.ForbiddenException;
import com.careerconnect.model.Notification;
import com.careerconnect.model.NotificationType;
import com.careerconnect.model.User;
import com.careerconnect.repository.NotificationRepository;
import com.careerconnect.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock private NotificationRepository notificationRepository;
    @InjectMocks private NotificationService notificationService;

    @Test
    void markAsRead_owner_updatesReadFlag() {
        User u = new User();
        u.setId(5L);
        Notification n = new Notification();
        n.setId(12L);
        n.setUser(u);
        n.setTitle("Update");
        n.setMessage("Shortlisted");
        n.setType(NotificationType.STATUS_UPDATE);
        n.setReadFlag(false);

        when(notificationRepository.findById(12L)).thenReturn(Optional.of(n));
        when(notificationRepository.save(any(Notification.class))).thenAnswer(inv -> inv.getArgument(0));

        NotificationResponse res = notificationService.markAsRead(12L, 5L);
        assertTrue(res.isReadFlag());
    }

    @Test
    void markAsRead_anotherUser_throwsForbidden() {
        User u = new User();
        u.setId(5L);
        Notification n = new Notification();
        n.setId(12L);
        n.setUser(u);

        when(notificationRepository.findById(12L)).thenReturn(Optional.of(n));

        assertThrows(ForbiddenException.class, () -> notificationService.markAsRead(12L, 99L));
    }
}

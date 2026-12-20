package org.performancemanagement.infrastructure.persistence;

import org.performancemanagement.application.port.NotificationRepository;
import org.performancemanagement.domain.Notification;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface JpaNotificationRepository
        extends JpaRepository<Notification, UUID>, NotificationRepository {
}

package org.performancemanagement.application.port;

import org.performancemanagement.domain.Notification;

import java.util.List;
import java.util.UUID;

public interface NotificationRepository {
    <S extends Notification> S save(S notification);

    List<Notification> findByRecipientOrderBySentAtDesc(UUID recipient);

    void deleteByRecipientAndId(UUID recipient, UUID id);

    void deleteByRecipient(UUID recipient);
}

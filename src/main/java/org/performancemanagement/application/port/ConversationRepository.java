package org.performancemanagement.application.port;

import org.performancemanagement.domain.Conversation;

import java.util.List;
import java.util.UUID;

public interface ConversationRepository {
    List<Conversation> findByOwnerAndYear(UUID owner, int year);

    <S extends Conversation> S save(S conversation);

    void deleteById(UUID id);

    void deleteByOwner(UUID owner);
}

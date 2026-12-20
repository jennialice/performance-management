package org.performancemanagement.infrastructure.persistence;

import org.performancemanagement.application.port.ConversationRepository;
import org.performancemanagement.domain.Conversation;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface JpaConversationRepository
        extends JpaRepository<Conversation, UUID>, ConversationRepository {
}

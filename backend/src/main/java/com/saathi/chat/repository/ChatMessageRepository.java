package com.saathi.chat.repository;

import com.saathi.chat.entity.ChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ChatMessageRepository extends JpaRepository<ChatMessage, UUID> {
    List<ChatMessage> findBySenderIdAndReceiverIdOrderByCreatedAtAsc(UUID senderId, UUID receiverId);
}

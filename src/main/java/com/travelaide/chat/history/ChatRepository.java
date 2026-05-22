package com.travelaide.chat.history;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
interface ChatRepository extends JpaRepository<Chat, UUID> {

  @Query("SELECT c FROM Chat c WHERE c.user.id = :userId ORDER BY c.updatedAt DESC")
  List<Chat> findAllByUserIdOrderByUpdatedAtDesc(@Param("userId") String userId);

  @Query("SELECT c FROM Chat c WHERE c.user.id = :userId AND c.messageCount IN :counts AND c.finished = false ORDER BY c.updatedAt DESC")
  Optional<Chat> findFirstByUserIdAndMessageCountInAndFinishedFalse(@Param("userId") String userId, @Param("counts") List<Integer> counts);

  @Query(
      value = "SELECT EXISTS(SELECT 1 FROM chats WHERE id = :chatId AND user_id = :userId)",
      nativeQuery = true)
  boolean existsByIdAndUserId(@Param("chatId") UUID chatId, @Param("userId") String userId);
}

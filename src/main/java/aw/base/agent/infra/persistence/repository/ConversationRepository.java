package aw.base.agent.infra.persistence.repository;

import aw.base.agent.infra.persistence.entity.ConversationEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ConversationRepository extends JpaRepository<ConversationEntity, String> {

    List<ConversationEntity> findByUserIdOrderByUpdatedAtDesc(String userId);

    List<ConversationEntity> findTop10ByUserIdOrderByUpdatedAtDesc(String userId);
}
package com.example.meet.infrastructure.repository;

import com.example.meet.api.post.application.domain.entity.PostNotification;
import com.example.meet.api.post.application.domain.entity.PostNotificationStatus;
import com.example.meet.api.post.application.domain.entity.PostNotificationType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PostNotificationRepository extends JpaRepository<PostNotification, Long> {
    List<PostNotification> findByPost_IdOrderByScheduledAtAsc(Long postId);

    Optional<PostNotification> findByPost_IdAndType(Long postId, PostNotificationType type);

    List<PostNotification> findByStatus(PostNotificationStatus status);
}

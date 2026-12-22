package com.autolos.notification.repository;

import com.autolos.notification.domain.NotificationLogDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface NotificationLogRepository extends MongoRepository<NotificationLogDocument, String> {
    boolean existsByEventIdAndTemplateCode(String eventId, String templateCode);
    List<NotificationLogDocument> findByApplicationIdOrderByCreatedAtDesc(String applicationId);
}

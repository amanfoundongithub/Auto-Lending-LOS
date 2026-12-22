package com.autolos.notification.domain;

import com.autolos.contracts.enums.NotificationChannel;
import com.autolos.contracts.enums.NotificationStatus;
import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Builder
@AllArgsConstructor
@Getter
@Setter
@Document(collection = "notification_logs")
@CompoundIndex(name = "idx_event_template_unique", def = "{'eventId': 1, 'templateCode': 1}", unique = true)
public class NotificationLogDocument {

    @Id
    private String id;
    private String eventId;
    private String correlationId;
    private String applicationId;
    private NotificationChannel channel;
    private String recipient;
    private String templateCode;
    private String renderedSubject;
    private String renderedBody;
    private NotificationStatus status;
    private int retryCount;
    private String lastError;
    private Instant sentAt;
    private Instant createdAt;

}

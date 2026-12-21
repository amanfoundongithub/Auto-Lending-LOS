package com.autolos.contracts.notification;

import com.autolos.contracts.enums.NotificationChannel;

public record EmailSenderRequest(
    String recipient,
    String subject,
    String body
) implements ChannelSenderRequest {

    public NotificationChannel supportedChannel() {
        return NotificationChannel.EMAIL;
    }
}

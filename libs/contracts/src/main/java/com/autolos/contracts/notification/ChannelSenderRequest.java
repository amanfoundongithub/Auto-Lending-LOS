package com.autolos.contracts.notification;

import com.autolos.contracts.enums.NotificationChannel;

public sealed interface ChannelSenderRequest permits EmailSenderRequest {
    String recipient();
    NotificationChannel supportedChannel();
}

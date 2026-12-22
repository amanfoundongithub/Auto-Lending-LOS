package com.autolos.notification.channels;

import com.autolos.contracts.enums.NotificationChannel;

public interface ChannelSender {
    NotificationChannel supports();
    void send(String recipient, String subject, String email);
}

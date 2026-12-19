package com.autolos.notification.channels.impl;

import com.autolos.contracts.enums.NotificationChannel;
import com.autolos.notification.channels.ChannelSender;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class EmailChannelSender implements ChannelSender {

    @Override
    public NotificationChannel supports() {
        return NotificationChannel.EMAIL;
    }

    @Override
    public void send(String recipient, String subject, String email) {
        // TODO: Add a method to send email using smtp
        log.info("[EMAIL DISPATCH] Sent email to  = {}", recipient);
    }
}

package com.autolos.contracts.notification;

public sealed interface ChannelSenderRequest permits EmailSenderRequest {
    String recipient();
}

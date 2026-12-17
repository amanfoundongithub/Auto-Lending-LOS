package com.autolos.fraud.config;

import com.autolos.messaging.EventPublisher;
import com.autolos.messaging.MessagingConstants;
import com.autolos.messaging.impl.RabbitEventPublisher;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class FraudRabbitConfig {

    @Bean
    EventPublisher eventPublisher(RabbitTemplate rabbitTemplate) {
        return new RabbitEventPublisher(rabbitTemplate, MessagingConstants.AUTO_LOS_TOPIC_EXCHANGE);
    }

}

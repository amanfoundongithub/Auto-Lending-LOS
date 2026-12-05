package com.autolos.application.listener;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.autolos.application.service.LoanApplicationService;
import com.autolos.contracts.enums.ApplicationStatus;
import com.autolos.contracts.events.DecisionRenderedPayload;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.messaging.RabbitMqAutoConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.listener.adapter.HandlerAdapter;
import org.springframework.amqp.rabbit.listener.adapter.MessagingMessageListenerAdapter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.messaging.handler.annotation.support.DefaultMessageHandlerMethodFactory;

class DecisionRenderedListenerTest {

    @Test
    @SuppressWarnings("removal")
    void consumesPublishedDecisionEvent() throws Exception {
        LoanApplicationService service = mock(LoanApplicationService.class);
        DecisionRenderedListener listener = new DecisionRenderedListener(service);
        var method = DecisionRenderedListener.class.getMethod("onDecisionRendered", DomainEvent.class, String.class);
        var handlerFactory = new DefaultMessageHandlerMethodFactory();
        handlerFactory.afterPropertiesSet();
        var adapter = new MessagingMessageListenerAdapter(listener, method);
        adapter.setHandlerAdapter(new HandlerAdapter(handlerFactory.createInvocableHandlerMethod(listener, method)));
        var configuration = new RabbitMqAutoConfiguration();
        MessageConverter converter = configuration.jsonMessageConverter(configuration.objectMapper());
        adapter.setMessageConverter(converter);

        DecisionRenderedPayload payload = new DecisionRenderedPayload("app-1", "dealer", "customer",
                ApplicationStatus.DECIDED_APPROVED, null, null, null, null, null, null, null, null, null, null);
        Message message = converter.toMessage(DomainEvent.of("DECISION_RENDERED", "app-1", "correlation", payload),
                new MessageProperties());
        adapter.onMessage(message, null);

        verify(service).updateDecision("app-1", ApplicationStatus.DECIDED_APPROVED);
    }
}

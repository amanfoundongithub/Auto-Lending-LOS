package com.autolos.decision.listener;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.autolos.contracts.events.ApplicationSubmittedPayload;
import com.autolos.contracts.events.DecisionRenderedPayload;
import com.autolos.contracts.events.DomainEvent;
import com.autolos.decision.service.UnderwritingEngine;
import com.autolos.logging.CorrelationIdFilter;
import com.autolos.messaging.EventPublisher;
import com.autolos.messaging.RabbitMqAutoConfiguration;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.listener.adapter.HandlerAdapter;
import org.springframework.amqp.rabbit.listener.adapter.MessagingMessageListenerAdapter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.messaging.handler.annotation.support.DefaultMessageHandlerMethodFactory;

class ApplicationSubmittedListenerTest {

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = "header-correlation")
    @SuppressWarnings("removal")
    void consumesPublishedEventAndPublishesDecision(String correlationId) throws Exception {
        UnderwritingEngine engine = mock(UnderwritingEngine.class);
        EventPublisher publisher = mock(EventPublisher.class);
        ApplicationSubmittedPayload payload = new ApplicationSubmittedPayload("app-1", "dealer", "customer",
                null, null, null, null);
        DecisionRenderedPayload decision = new DecisionRenderedPayload("app-1", "dealer", "customer",
                null, null, null, null, null, null, null, null, null, null, null);
        when(engine.evaluate(payload)).thenReturn(decision);
        ApplicationSubmittedListener listener = new ApplicationSubmittedListener(engine, publisher);
        var method = ApplicationSubmittedListener.class.getMethod("onApplicationSubmitted", DomainEvent.class,
                String.class);
        var handlerFactory = new DefaultMessageHandlerMethodFactory();
        handlerFactory.afterPropertiesSet();
        var adapter = new MessagingMessageListenerAdapter(listener, method);
        adapter.setHandlerAdapter(new HandlerAdapter(handlerFactory.createInvocableHandlerMethod(listener, method)));
        var configuration = new RabbitMqAutoConfiguration();
        MessageConverter converter = configuration.jsonMessageConverter(configuration.objectMapper());
        adapter.setMessageConverter(converter);

        MessageProperties properties = new MessageProperties();
        if (correlationId != null) {
            properties.setHeader(CorrelationIdFilter.CORRELATION_ID_HEADER, correlationId);
        }
        Message message = converter.toMessage(DomainEvent.of("APPLICATION_SUBMITTED", "app-1",
                "event-correlation", payload), properties);
        adapter.onMessage(message, null);

        verify(engine).evaluate(payload);
        ArgumentCaptor<DomainEvent<DecisionRenderedPayload>> captured = ArgumentCaptor.captor();
        verify(publisher).publish(captured.capture());
        assertEquals("DECISION_RENDERED", captured.getValue().eventType());
        assertEquals(correlationId != null ? correlationId : "event-correlation", captured.getValue().correlationId());
        assertEquals(decision, captured.getValue().payload());
    }
}

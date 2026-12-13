package edu.platform.enrollment.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.CachingConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE_NAME = "enrollment.exchange";
    public static final String QUEUE_NAME = "enrollment.queue";
    public static final String ROUTING_KEY = "enrollment.created";
    public static final String DLX_EXCHANGE_NAME = "enrollment.dlx";
    public static final String DLQ_QUEUE_NAME = "enrollment.dlq";
    public static final String DLQ_ROUTING_KEY = "enrollment.dlq.created";

    @Value("${spring.rabbitmq.host:localhost}")
    private String host;

    @Value("${spring.rabbitmq.port:5672}")
    private int port;

    @Value("${spring.rabbitmq.username:guest}")
    private String username;

    @Value("${spring.rabbitmq.password:guest}")
    private String password;

    @Bean
    public CachingConnectionFactory connectionFactory() {
        CachingConnectionFactory factory = new CachingConnectionFactory();
        factory.setHost(host);
        factory.setPort(port);
        factory.setUsername(username);
        factory.setPassword(password);
        
        // --- ВКЛЮЧАЕМ PUBLISHER CONFIRMS И RETURNS ---
        factory.setPublisherConfirmType(CachingConnectionFactory.ConfirmType.CORRELATED);
        factory.setPublisherReturns(true);
        
        return factory;
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(CachingConnectionFactory connectionFactory, MessageConverter jsonMessageConverter) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(jsonMessageConverter);
        
        // --- НАСТРОЙКА ОБРАБОТКИ ПОДТВЕРЖДЕНИЙ ---
        template.setMandatory(true); // Требуем возврат, если сообщение не найдет очередь

        // 1. Колбэк подтверждения (пришло ли сообщение в брокер?)
        template.setConfirmCallback((correlationData, ack, cause) -> {
            if (ack) {
                System.out.println("✅ [PUBLISHER CONFIRM] Сообщение успешно принято RabbitMQ. ID: " + 
                    (correlationData != null ? correlationData.getId() : "unknown"));
            } else {
                System.out.println("❌ [PUBLISHER CONFIRM] Сообщение ОТКЛОНЕНО RabbitMQ. Причина: " + cause);
            }
        });

        // 2. Колбэк возврата (если routing key неверный и очередь не найдена)
        template.setReturnsCallback(returned -> {
            System.out.println("⚠️ [PUBLISHER RETURN] Сообщение НЕ МАРШРУТИЗИРОВАНО! RoutingKey: " + 
                returned.getRoutingKey() + 
                ", ReplyText: " + returned.getReplyText() + 
                ", Body: " + new String(returned.getMessage().getBody()));
        });

        return template;
    }

    @Bean
    public RabbitAdmin rabbitAdmin(CachingConnectionFactory connectionFactory) {
        RabbitAdmin admin = new RabbitAdmin(connectionFactory);
        admin.setAutoStartup(true);
        return admin;
    }

    @Bean
    public TopicExchange exchange() {
        return new TopicExchange(EXCHANGE_NAME);
    }

    @Bean
    public Queue queue() {
        return QueueBuilder.durable(QUEUE_NAME)
                .withArgument("x-dead-letter-exchange", DLX_EXCHANGE_NAME)
                .withArgument("x-dead-letter-routing-key", DLQ_ROUTING_KEY)
                .build();
    }

    @Bean
    public Binding binding(Queue queue, TopicExchange exchange) {
        return BindingBuilder.bind(queue).to(exchange).with(ROUTING_KEY);
    }

    @Bean
    public TopicExchange dlxExchange() {
        return new TopicExchange(DLX_EXCHANGE_NAME);
    }

    @Bean
    public Queue dlqQueue() {
        return QueueBuilder.durable(DLQ_QUEUE_NAME).build();
    }

    @Bean
    public Binding dlqBinding(Queue dlqQueue, TopicExchange dlxExchange) {
        return BindingBuilder.bind(dlqQueue).to(dlxExchange).with(DLQ_ROUTING_KEY);
    }
}
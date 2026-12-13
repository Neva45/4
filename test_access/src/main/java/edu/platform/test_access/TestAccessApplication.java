package edu.platform.test_access;

import org.springframework.amqp.rabbit.annotation.EnableRabbit;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@EnableRabbit
public class TestAccessApplication {
    public static void main(String[] args) {
        SpringApplication.run(TestAccessApplication.class, args);
    }
}
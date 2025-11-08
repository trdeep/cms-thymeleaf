package com.treedeep.cms;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.event.ApplicationStartedEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.context.annotation.Bean;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.env.ConfigurableEnvironment;

@SpringBootApplication
public class Application implements ApplicationListener<ApplicationStartedEvent> {

    public static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }

    @Bean
    public ObjectMapper objectMapper() {
        return new ObjectMapper();
    }


    @Override
    public void onApplicationEvent(ApplicationStartedEvent event) {
        Logger logger = LoggerFactory.getLogger(Application.class);
        ConfigurableEnvironment environment = event.getApplicationContext().getEnvironment();
        logger.info("Application started at http://127.0.0.1:{}/", environment.getProperty("server.port"));
    }
}

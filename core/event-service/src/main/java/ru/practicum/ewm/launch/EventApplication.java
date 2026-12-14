package ru.practicum.ewm.launch;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import ru.practicum.ewm.main.client.RequestsClient;
import ru.practicum.ewm.main.client.UsersClient;

@SpringBootApplication(scanBasePackages = "ru.practicum.ewm.main")
@EntityScan("ru.practicum.ewm.main.model")
@EnableJpaRepositories("ru.practicum.ewm.main.repository")
@EnableFeignClients(clients = {UsersClient.class, RequestsClient.class})
public class EventApplication {
    public static void main(String[] args) {
        SpringApplication.run(EventApplication.class, args);
    }
}

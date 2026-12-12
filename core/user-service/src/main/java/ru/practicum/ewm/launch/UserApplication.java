package ru.practicum.ewm.launch;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import ru.practicum.ewm.main.client.CommentsClient;
import ru.practicum.ewm.main.client.EventsClient;
import ru.practicum.ewm.main.client.RequestsClient;

@SpringBootApplication(scanBasePackages = "ru.practicum.ewm.main")
@EntityScan("ru.practicum.ewm.main.model")
@EnableJpaRepositories("ru.practicum.ewm.main.repository")
@EnableFeignClients(clients = {EventsClient.class, RequestsClient.class, CommentsClient.class})
public class UserApplication {
    public static void main(String[] args) {
        SpringApplication.run(UserApplication.class, args);
    }
}

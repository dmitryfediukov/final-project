package ru.practicum.ewm.main.controller;

import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication(scanBasePackages = "ru.practicum.ewm.main")
@EntityScan("ru.practicum.ewm.main")
@EnableJpaRepositories("ru.practicum.ewm.main")
class ApiTestApplication {
}

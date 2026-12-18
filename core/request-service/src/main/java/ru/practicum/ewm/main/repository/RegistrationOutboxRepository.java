package ru.practicum.ewm.main.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.practicum.ewm.main.model.RegistrationAction;

public interface RegistrationOutboxRepository extends JpaRepository<RegistrationAction, Long> {
    List<RegistrationAction> findTop50ByOrderByIdAsc();
}

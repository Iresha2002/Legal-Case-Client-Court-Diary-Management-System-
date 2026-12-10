package com.legal.diary_backend.repository;

import com.legal.diary_backend.entity.Reminder;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReminderRepository extends JpaRepository<Reminder, Long> {
    List<Reminder> findByUser_IdOrderByReminderDateAscReminderTimeAscIdDesc(Long userId);
}

package com.pa.agent.config;

import com.pa.agent.model.CalendarEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface CalendarRepository extends JpaRepository<CalendarEvent, Long> {
    List<CalendarEvent> findByStartTimeBetweenOrderByStartTimeAsc(LocalDateTime from, LocalDateTime to);
    List<CalendarEvent> findAllByOrderByStartTimeAsc();
}

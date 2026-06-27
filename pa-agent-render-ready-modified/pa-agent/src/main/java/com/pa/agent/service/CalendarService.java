package com.pa.agent.service;

import com.pa.agent.config.CalendarRepository;
import com.pa.agent.model.CalendarEvent;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class CalendarService {

    private final CalendarRepository calendarRepository;

    public CalendarService(CalendarRepository calendarRepository) {
        this.calendarRepository = calendarRepository;
    }

    public CalendarEvent createEvent(CalendarEvent event) {
        return calendarRepository.save(event);
    }

    public List<CalendarEvent> getAllEvents() {
        return calendarRepository.findAllByOrderByStartTimeAsc();
    }

    public List<CalendarEvent> getUpcomingEvents(int days) {
        LocalDateTime from = LocalDateTime.now();
        LocalDateTime to = from.plusDays(days);
        return calendarRepository.findByStartTimeBetweenOrderByStartTimeAsc(from, to);
    }

    public CalendarEvent updateEvent(Long id, CalendarEvent updated) {
        CalendarEvent e = calendarRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Event not found: " + id));
        if (updated.getTitle() != null)       e.setTitle(updated.getTitle());
        if (updated.getDescription() != null) e.setDescription(updated.getDescription());
        if (updated.getStartTime() != null)   e.setStartTime(updated.getStartTime());
        if (updated.getEndTime() != null)     e.setEndTime(updated.getEndTime());
        if (updated.getLocation() != null)    e.setLocation(updated.getLocation());
        return calendarRepository.save(e);
    }

    public void deleteEvent(Long id) {
        calendarRepository.deleteById(id);
    }
}

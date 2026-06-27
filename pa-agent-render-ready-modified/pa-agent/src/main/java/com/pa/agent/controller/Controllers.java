package com.pa.agent.controller;

import com.pa.agent.model.*;
import com.pa.agent.service.AIAssistantService;
import com.pa.agent.service.CalendarService;
import com.pa.agent.service.TaskService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Controller
class UiController {
    @GetMapping("/")
    public String index() { return "index"; }
}

@RestController
@RequestMapping("/api/chat")
class ChatController {
    private static final Logger log = LoggerFactory.getLogger(ChatController.class);
    private final AIAssistantService aiService;
    ChatController(AIAssistantService aiService) { this.aiService = aiService; }

    @PostMapping
    public ResponseEntity<ChatResponse> chat(@RequestBody ChatRequest req) {
        if (req.getMessage() == null || req.getMessage().isBlank())
            return ResponseEntity.badRequest().body(ChatResponse.error("Message cannot be empty"));
        try {
            return ResponseEntity.ok(ChatResponse.ok(aiService.chat(req.getMessage().trim())));
        } catch (Exception e) {
            log.error("Chat error", e);
            return ResponseEntity.internalServerError().body(ChatResponse.error(e.getMessage()));
        }
    }
}

@RestController
@RequestMapping("/api/tasks")
class TaskController {
    private final TaskService taskService;
    TaskController(TaskService taskService) { this.taskService = taskService; }

    @GetMapping
    public List<Task> getAll() { return taskService.getAllTasks(); }

    @PostMapping
    public Task create(@RequestBody Task task) { return taskService.createTask(task); }

    @PutMapping("/{id}")
    public Task update(@PathVariable Long id, @RequestBody Task task) { return taskService.updateTask(id, task); }

    @PatchMapping("/{id}/complete")
    public Task complete(@PathVariable Long id) { return taskService.completeTask(id); }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> delete(@PathVariable Long id) {
        taskService.deleteTask(id);
        return ResponseEntity.ok(Map.of("message", "Deleted"));
    }
}

@RestController
@RequestMapping("/api/events")
class CalendarController {
    private final CalendarService calendarService;
    CalendarController(CalendarService calendarService) { this.calendarService = calendarService; }

    @GetMapping
    public List<CalendarEvent> getAll() { return calendarService.getAllEvents(); }

    @GetMapping("/upcoming")
    public List<CalendarEvent> upcoming(@RequestParam(defaultValue = "7") int days) {
        return calendarService.getUpcomingEvents(days);
    }

    @PostMapping
    public CalendarEvent create(@RequestBody CalendarEvent event) { return calendarService.createEvent(event); }

    @PutMapping("/{id}")
    public CalendarEvent update(@PathVariable Long id, @RequestBody CalendarEvent event) {
        return calendarService.updateEvent(id, event);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> delete(@PathVariable Long id) {
        calendarService.deleteEvent(id);
        return ResponseEntity.ok(Map.of("message", "Deleted"));
    }
}

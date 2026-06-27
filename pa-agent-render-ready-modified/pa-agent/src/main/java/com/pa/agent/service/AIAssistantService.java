package com.pa.agent.service;

import com.pa.agent.config.ChatRepository;
import com.pa.agent.model.CalendarEvent;
import com.pa.agent.model.ChatMessage;
import com.pa.agent.model.Task;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class AIAssistantService {

    private static final Logger log = LoggerFactory.getLogger(AIAssistantService.class);

    private final WebClient groqWebClient;
    private final TaskService taskService;
    private final CalendarService calendarService;
    private final ChatRepository chatRepository;

    @Value("${groq.api.model}")
    private String model;

    @Value("${groq.api.max-tokens}")
    private int maxTokens;

    public AIAssistantService(WebClient groqWebClient, TaskService taskService,
                               CalendarService calendarService, ChatRepository chatRepository) {
        this.groqWebClient = groqWebClient;
        this.taskService = taskService;
        this.calendarService = calendarService;
        this.chatRepository = chatRepository;
    }

    private String buildSystemPrompt() {
        String now = LocalDateTime.now().format(DateTimeFormatter.ofPattern("EEEE, dd MMM yyyy HH:mm"));

        String taskSummary = taskService.getAllTasks().stream()
                .filter(t -> !"DONE".equals(t.getStatus()))
                .map(t -> "- [" + t.getPriority() + "] " + t.getTitle() + " (" + t.getStatus() + ")")
                .collect(Collectors.joining("\n"));
        if (taskSummary.isBlank()) taskSummary = "(none)";

        String eventSummary = calendarService.getUpcomingEvents(7).stream()
                .map(e -> "- " + e.getTitle() + " on " +
                        (e.getStartTime() != null ? e.getStartTime().format(DateTimeFormatter.ofPattern("dd MMM HH:mm")) : "TBD"))
                .collect(Collectors.joining("\n"));
        if (eventSummary.isBlank()) eventSummary = "(none)";

        return "You are a friendly Personal AI Assistant. Today is " + now + ".\n" +
                "Help with tasks, scheduling, studying, productivity, advice, writing, and daily life.\n\n" +
                "PENDING TASKS:\n" + taskSummary + "\n\n" +
                "UPCOMING EVENTS (7 days):\n" + eventSummary + "\n\n" +
                "To create a task, include at the END of your reply:\n" +
                "```action\n{\"type\":\"CREATE_TASK\",\"title\":\"task name\",\"description\":\"details\",\"priority\":\"HIGH\"}\n```\n" +
                "To create an event:\n" +
                "```action\n{\"type\":\"CREATE_EVENT\",\"title\":\"event name\",\"startTime\":\"2026-06-27T10:00\",\"endTime\":\"2026-06-27T11:00\"}\n```\n" +
                "Be warm and concise.";
    }

    public String chat(String userMessage) {
        chatRepository.save(new ChatMessage("user", userMessage));

        List<ChatMessage> history = chatRepository.findTop30ByOrderByTimestampDesc();
        Collections.reverse(history);

        // Build messages array - system prompt first, then history
        List<Map<String, String>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", buildSystemPrompt()));
        for (ChatMessage m : history) {
            messages.add(Map.of("role", m.getRole(), "content", m.getContent()));
        }

        // Groq request - use only supported fields
        Map<String, Object> requestBody = new LinkedHashMap<>();
        requestBody.put("model", model);
        requestBody.put("messages", messages);
        requestBody.put("max_tokens", maxTokens);
        requestBody.put("temperature", 0.7);

        log.debug("Sending to Groq: model={}, messages={}", model, messages.size());

        String rawReply;
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> response = groqWebClient
                    .post()
                    .bodyValue(requestBody)
                    .retrieve()
                    .onStatus(
                        status -> status.is4xxClientError() || status.is5xxServerError(),
                        clientResponse -> clientResponse.bodyToMono(String.class)
                            .map(body -> {
                                log.error("Groq rejected request. Status: {}. Body: {}", clientResponse.statusCode(), body);
                                return new RuntimeException(body);
                            })
                    )
                    .bodyToMono(Map.class)
                    .block();

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> choices = (List<Map<String, Object>>) response.get("choices");
            @SuppressWarnings("unchecked")
            Map<String, Object> msg = (Map<String, Object>) choices.get(0).get("message");
            rawReply = (String) msg.get("content");
            log.debug("Groq replied successfully");

        } catch (Exception e) {
            log.error("Groq API error: {}", e.getMessage());
            return "API Error: " + e.getMessage();
        }

        String displayReply = processActions(rawReply);
        chatRepository.save(new ChatMessage("assistant", displayReply));
        return displayReply;
    }

    private String processActions(String rawReply) {
        if (!rawReply.contains("```action")) return rawReply;
        try {
            int start = rawReply.indexOf("```action") + 9;
            int end = rawReply.indexOf("```", start);
            if (end < 0) return rawReply;
            String json = rawReply.substring(start, end).trim();
            String type = extract(json, "type");

            if ("CREATE_TASK".equals(type)) {
                Task t = new Task();
                t.setTitle(extract(json, "title"));
                t.setDescription(extract(json, "description"));
                t.setPriority(extract(json, "priority"));
                String due = extract(json, "dueDate");
                if (!due.isBlank()) t.setDueDate(LocalDateTime.parse(due));
                taskService.createTask(t);
                log.info("Created task: {}", t.getTitle());
            } else if ("CREATE_EVENT".equals(type)) {
                CalendarEvent ev = new CalendarEvent();
                ev.setTitle(extract(json, "title"));
                ev.setDescription(extract(json, "description"));
                ev.setLocation(extract(json, "location"));
                String s = extract(json, "startTime");
                String e2 = extract(json, "endTime");
                if (!s.isBlank()) ev.setStartTime(LocalDateTime.parse(s));
                if (!e2.isBlank()) ev.setEndTime(LocalDateTime.parse(e2));
                calendarService.createEvent(ev);
                log.info("Created event: {}", ev.getTitle());
            } else if ("COMPLETE_TASK".equals(type)) {
                String idStr = extract(json, "taskId");
                if (!idStr.isBlank()) taskService.completeTask(Long.parseLong(idStr));
                else taskService.completeTaskByTitle(extract(json, "title"));
            }
        } catch (Exception e) {
            log.warn("Action parse error: {}", e.getMessage());
        }
        return rawReply.replaceAll("```action[\\s\\S]*?```", "").trim();
    }

    private String extract(String json, String key) {
        Matcher m = Pattern.compile("\"" + key + "\"\\s*:\\s*\"([^\"]*)\"").matcher(json);
        if (m.find()) return m.group(1);
        Matcher m2 = Pattern.compile("\"" + key + "\"\\s*:\\s*([\\d]+)").matcher(json);
        if (m2.find()) return m2.group(1);
        return "";
    }
}

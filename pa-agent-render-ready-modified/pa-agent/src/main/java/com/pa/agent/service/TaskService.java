package com.pa.agent.service;

import com.pa.agent.config.TaskRepository;
import com.pa.agent.model.Task;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class TaskService {

    private final TaskRepository taskRepository;

    public TaskService(TaskRepository taskRepository) {
        this.taskRepository = taskRepository;
    }

    public Task createTask(Task task) {
        return taskRepository.save(task);
    }

    public List<Task> getAllTasks() {
        return taskRepository.findAllByOrderByCreatedAtDesc();
    }

    public Task completeTask(Long id) {
        Task t = taskRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Task not found: " + id));
        t.setStatus("DONE");
        return taskRepository.save(t);
    }

    public void completeTaskByTitle(String title) {
        taskRepository.findAllByOrderByCreatedAtDesc().stream()
                .filter(t -> t.getTitle() != null && t.getTitle().toLowerCase().contains(title.toLowerCase()))
                .findFirst()
                .ifPresent(t -> {
                    t.setStatus("DONE");
                    taskRepository.save(t);
                });
    }

    public Task updateTask(Long id, Task updated) {
        Task t = taskRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Task not found: " + id));
        if (updated.getTitle() != null)       t.setTitle(updated.getTitle());
        if (updated.getDescription() != null) t.setDescription(updated.getDescription());
        if (updated.getPriority() != null)    t.setPriority(updated.getPriority());
        if (updated.getStatus() != null)      t.setStatus(updated.getStatus());
        if (updated.getDueDate() != null)     t.setDueDate(updated.getDueDate());
        return taskRepository.save(t);
    }

    public void deleteTask(Long id) {
        taskRepository.deleteById(id);
    }
}

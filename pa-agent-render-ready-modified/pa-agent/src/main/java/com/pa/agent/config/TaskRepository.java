package com.pa.agent.config;

import com.pa.agent.model.Task;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface TaskRepository extends JpaRepository<Task, Long> {
    List<Task> findByStatusOrderByCreatedAtDesc(String status);
    List<Task> findAllByOrderByCreatedAtDesc();
}

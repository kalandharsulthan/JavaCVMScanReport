package com.kalandhar.todo.repository;

import com.kalandhar.todo.domain.TodoItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TodoRepository extends JpaRepository<TodoItem, Long> {

    List<TodoItem> findByCompleted(boolean completed);

    List<TodoItem> findByPriority(int priority);
}

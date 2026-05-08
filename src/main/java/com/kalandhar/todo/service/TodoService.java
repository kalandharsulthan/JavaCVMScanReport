package com.kalandhar.todo.service;

import com.kalandhar.todo.domain.TodoItem;
import com.kalandhar.todo.dto.TodoRequest;
import com.kalandhar.todo.dto.TodoResponse;
import com.kalandhar.todo.exception.TodoNotFoundException;
import com.kalandhar.todo.repository.TodoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
@RequiredArgsConstructor
public class TodoService {

    private final TodoRepository todoRepository;

    @Transactional(readOnly = true)
    public List<TodoResponse> findAll() {
        return todoRepository.findAll().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public TodoResponse findById(Long id) {
        return toResponse(getOrThrow(id));
    }

    public TodoResponse create(TodoRequest request) {
        TodoItem item = new TodoItem();
        applyRequest(item, request);
        return toResponse(todoRepository.save(item));
    }

    public TodoResponse update(Long id, TodoRequest request) {
        TodoItem item = getOrThrow(id);
        applyRequest(item, request);
        return toResponse(todoRepository.save(item));
    }

    public void delete(Long id) {
        if (!todoRepository.existsById(id)) {
            throw new TodoNotFoundException(id);
        }
        todoRepository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public List<TodoResponse> findByStatus(boolean completed) {
        return todoRepository.findByCompleted(completed).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    private TodoItem getOrThrow(Long id) {
        return todoRepository.findById(id)
                .orElseThrow(() -> new TodoNotFoundException(id));
    }

    private void applyRequest(TodoItem item, TodoRequest request) {
        item.setTitle(request.getTitle());
        item.setDescription(request.getDescription());
        item.setCompleted(request.isCompleted());
        item.setPriority(request.getPriority());
    }

    private TodoResponse toResponse(TodoItem item) {
        return TodoResponse.builder()
                .id(item.getId())
                .title(item.getTitle())
                .description(item.getDescription())
                .completed(item.isCompleted())
                .priority(item.getPriority())
                .createdAt(item.getCreatedAt())
                .updatedAt(item.getUpdatedAt())
                .build();
    }
}

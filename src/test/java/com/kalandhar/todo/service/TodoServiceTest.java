package com.kalandhar.todo.service;

import com.kalandhar.todo.domain.TodoItem;
import com.kalandhar.todo.dto.TodoRequest;
import com.kalandhar.todo.dto.TodoResponse;
import com.kalandhar.todo.exception.TodoNotFoundException;
import com.kalandhar.todo.repository.TodoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TodoServiceTest {

    @Mock
    private TodoRepository todoRepository;

    @InjectMocks
    private TodoService todoService;

    private TodoItem sampleItem;
    private TodoRequest sampleRequest;

    @BeforeEach
    void setUp() {
        sampleItem = new TodoItem();
        sampleItem.setId(1L);
        sampleItem.setTitle("Test Todo");
        sampleItem.setDescription("Test description");
        sampleItem.setCompleted(false);
        sampleItem.setPriority(1);
        sampleItem.setCreatedAt(LocalDateTime.now());
        sampleItem.setUpdatedAt(LocalDateTime.now());

        sampleRequest = new TodoRequest();
        sampleRequest.setTitle("Test Todo");
        sampleRequest.setDescription("Test description");
        sampleRequest.setCompleted(false);
        sampleRequest.setPriority(1);
    }

    @Test
    void findAll_returnsAllTodos() {
        when(todoRepository.findAll()).thenReturn(List.of(sampleItem));

        List<TodoResponse> result = todoService.findAll();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getTitle()).isEqualTo("Test Todo");
    }

    @Test
    void findById_existingId_returnsTodo() {
        when(todoRepository.findById(1L)).thenReturn(Optional.of(sampleItem));

        TodoResponse result = todoService.findById(1L);

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getTitle()).isEqualTo("Test Todo");
    }

    @Test
    void findById_missingId_throwsNotFoundException() {
        when(todoRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> todoService.findById(99L))
                .isInstanceOf(TodoNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    void create_savesAndReturnsTodo() {
        when(todoRepository.save(any(TodoItem.class))).thenReturn(sampleItem);

        TodoResponse result = todoService.create(sampleRequest);

        assertThat(result.getTitle()).isEqualTo("Test Todo");
        verify(todoRepository).save(any(TodoItem.class));
    }

    @Test
    void update_existingId_updatesAndReturns() {
        when(todoRepository.findById(1L)).thenReturn(Optional.of(sampleItem));
        when(todoRepository.save(any(TodoItem.class))).thenReturn(sampleItem);

        sampleRequest.setTitle("Updated Title");
        TodoResponse result = todoService.update(1L, sampleRequest);

        assertThat(result).isNotNull();
        verify(todoRepository).save(any(TodoItem.class));
    }

    @Test
    void update_missingId_throwsNotFoundException() {
        when(todoRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> todoService.update(99L, sampleRequest))
                .isInstanceOf(TodoNotFoundException.class);
    }

    @Test
    void delete_existingId_deletesItem() {
        when(todoRepository.existsById(1L)).thenReturn(true);

        todoService.delete(1L);

        verify(todoRepository).deleteById(1L);
    }

    @Test
    void delete_missingId_throwsNotFoundException() {
        when(todoRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> todoService.delete(99L))
                .isInstanceOf(TodoNotFoundException.class);
        verify(todoRepository, never()).deleteById(any());
    }

    @Test
    void findByStatus_returnsFilteredList() {
        when(todoRepository.findByCompleted(false)).thenReturn(List.of(sampleItem));

        List<TodoResponse> result = todoService.findByStatus(false);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).isCompleted()).isFalse();
    }
}

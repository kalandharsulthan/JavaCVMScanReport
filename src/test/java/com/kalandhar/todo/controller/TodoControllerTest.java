package com.kalandhar.todo.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kalandhar.todo.dto.TodoRequest;
import com.kalandhar.todo.dto.TodoResponse;
import com.kalandhar.todo.exception.GlobalExceptionHandler;
import com.kalandhar.todo.exception.TodoNotFoundException;
import com.kalandhar.todo.service.TodoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TodoController.class)
@Import(GlobalExceptionHandler.class)
class TodoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private TodoService todoService;

    @Autowired
    private ObjectMapper objectMapper;

    private TodoResponse sampleResponse;
    private TodoRequest validRequest;

    @BeforeEach
    void setUp() {
        sampleResponse = TodoResponse.builder()
                .id(1L)
                .title("Test Todo")
                .description("Test description")
                .completed(false)
                .priority(1)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        validRequest = new TodoRequest();
        validRequest.setTitle("Test Todo");
        validRequest.setDescription("Test description");
        validRequest.setPriority(1);
    }

    @Test
    void getAll_returns200WithList() throws Exception {
        when(todoService.findAll()).thenReturn(List.of(sampleResponse));

        mockMvc.perform(get("/api/v1/todos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Test Todo"));
    }

    @Test
    void create_validRequest_returns201() throws Exception {
        when(todoService.create(any(TodoRequest.class))).thenReturn(sampleResponse);

        mockMvc.perform(post("/api/v1/todos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(header().exists("Location"));
    }

    @Test
    void create_blankTitle_returns400() throws Exception {
        TodoRequest invalid = new TodoRequest();
        invalid.setTitle("  ");

        mockMvc.perform(post("/api/v1/todos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void getById_existingId_returns200() throws Exception {
        when(todoService.findById(1L)).thenReturn(sampleResponse);

        mockMvc.perform(get("/api/v1/todos/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1L));
    }

    @Test
    void getById_missingId_returns404() throws Exception {
        when(todoService.findById(99L)).thenThrow(new TodoNotFoundException(99L));

        mockMvc.perform(get("/api/v1/todos/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void update_existingId_returns200() throws Exception {
        when(todoService.update(eq(1L), any(TodoRequest.class))).thenReturn(sampleResponse);

        mockMvc.perform(put("/api/v1/todos/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1L));
    }

    @Test
    void delete_existingId_returns204() throws Exception {
        mockMvc.perform(delete("/api/v1/todos/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    void delete_missingId_returns404() throws Exception {
        doThrow(new TodoNotFoundException(99L)).when(todoService).delete(99L);

        mockMvc.perform(delete("/api/v1/todos/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    void health_returns200() throws Exception {
        mockMvc.perform(get("/api/v1/todos/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void getAll_withCompletedFilter_returns200() throws Exception {
        when(todoService.findByStatus(true)).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/todos?completed=true"))
                .andExpect(status().isOk());
    }
}

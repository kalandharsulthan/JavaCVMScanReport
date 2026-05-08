package com.kalandhar.todo.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TodoRequest {

    @NotBlank(message = "Title must not be blank")
    @Size(max = 255, message = "Title must not exceed 255 characters")
    private String title;

    @Size(max = 2000, message = "Description must not exceed 2000 characters")
    private String description;

    private boolean completed = false;

    @Min(value = 0, message = "Priority must be 0 (LOW), 1 (MEDIUM), or 2 (HIGH)")
    @Max(value = 2, message = "Priority must be 0 (LOW), 1 (MEDIUM), or 2 (HIGH)")
    private int priority = 0;
}

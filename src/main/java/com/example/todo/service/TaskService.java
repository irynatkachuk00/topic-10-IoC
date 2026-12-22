package com.example.todo.service;

import com.example.todo.model.Priority;
import com.example.todo.model.Task;
import java.util.List;

public interface TaskService {
    Task create(Long toDoId, String name, Priority priority);
    Task complete(Long taskId);
    List<Task> getByToDo(Long toDoId);
}
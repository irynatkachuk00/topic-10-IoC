package com.example.todo.service;

import com.example.todo.model.Priority;
import com.example.todo.model.Task;
import com.example.todo.repository.TaskRepository;
import java.util.List;

// TODO: Store dependencies in private final fields and add @Service in step 5.
public class TaskServiceImpl implements TaskService {
    public TaskServiceImpl(TaskRepository taskRepository, ToDoService toDoService) {
        // TODO: Store the dependencies.
    }

    @Override
    public Task create(Long toDoId, String name, Priority priority) { throw new UnsupportedOperationException("TODO"); }

    @Override
    public Task complete(Long taskId) { throw new UnsupportedOperationException("TODO"); }

    @Override
    public List<Task> getByToDo(Long toDoId) { throw new UnsupportedOperationException("TODO"); }
}
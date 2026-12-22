package com.example.todo.service;

import com.example.todo.model.ToDo;
import com.example.todo.repository.ToDoRepository;
import java.util.List;

// TODO: Store dependencies in private final fields and add @Service in step 5.
public class ToDoServiceImpl implements ToDoService {
    public ToDoServiceImpl(ToDoRepository toDoRepository, UserService userService) {
        // TODO: Store the dependencies.
    }

    @Override
    public ToDo create(String title, Long ownerId) { throw new UnsupportedOperationException("TODO"); }

    @Override
    public ToDo getById(Long id) { throw new UnsupportedOperationException("TODO"); }

    @Override
    public List<ToDo> getByOwner(Long ownerId) { throw new UnsupportedOperationException("TODO"); }
}
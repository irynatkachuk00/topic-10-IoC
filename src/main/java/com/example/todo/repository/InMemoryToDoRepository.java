package com.example.todo.repository;

import com.example.todo.model.ToDo;
import java.util.List;
import java.util.Optional;

// TODO: Implement storage in a Map and add @Repository in step 5.
public class InMemoryToDoRepository implements ToDoRepository {
    @Override
    public ToDo save(ToDo toDo) { throw new UnsupportedOperationException("TODO"); }

    @Override
    public Optional<ToDo> findById(Long id) { throw new UnsupportedOperationException("TODO"); }

    @Override
    public List<ToDo> findAll() { throw new UnsupportedOperationException("TODO"); }
}
package com.example.todo.repository;

import com.example.todo.model.Task;
import java.util.List;
import java.util.Optional;

// TODO: Implement storage in a Map and add @Repository in step 5.
public class InMemoryTaskRepository implements TaskRepository {
    @Override
    public Task save(Task task) { throw new UnsupportedOperationException("TODO"); }

    @Override
    public Optional<Task> findById(Long id) { throw new UnsupportedOperationException("TODO"); }

    @Override
    public List<Task> findAll() { throw new UnsupportedOperationException("TODO"); }
}
package com.example.todo.repository;

import com.example.todo.model.ToDo;
import java.util.List;
import java.util.Optional;

public interface ToDoRepository {
    ToDo save(ToDo toDo);
    Optional<ToDo> findById(Long id);
    List<ToDo> findAll();
}
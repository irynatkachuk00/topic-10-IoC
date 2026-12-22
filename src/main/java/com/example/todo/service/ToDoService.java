package com.example.todo.service;

import com.example.todo.model.ToDo;
import java.util.List;

public interface ToDoService {
    ToDo create(String title, Long ownerId);
    ToDo getById(Long id);
    List<ToDo> getByOwner(Long ownerId);
}
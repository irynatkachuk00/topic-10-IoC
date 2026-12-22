package com.example.todo.service;

import com.example.todo.model.User;
import java.util.List;

public interface UserService {
    User create(String name, String email);

    User getById(Long id);

    List<User> getAll();
}
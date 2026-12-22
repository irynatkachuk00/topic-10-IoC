package com.example.todo;

import com.example.todo.model.User;
import com.example.todo.repository.InMemoryUserRepository;
import com.example.todo.repository.UserRepository;
import com.example.todo.service.UserService;
import com.example.todo.service.UserServiceImpl;
import java.util.NoSuchElementException;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import static org.junit.jupiter.api.Assertions.*;

class UserExampleTest {
    @Test
    void repositoryAssignsIdsAndUpdatesExistingUsers() {
        UserRepository repository = new InMemoryUserRepository();
        User first = repository.save(new User("Olena", "olena@example.com"));
        User second = repository.save(new User("Ivan", "ivan@example.com"));

        assertNotNull(first.getId());
        assertNotEquals(first.getId(), second.getId());
        assertSame(first, repository.findById(first.getId()).orElseThrow());
        repository.save(first);
        assertEquals(2, repository.findAll().size());
        assertTrue(repository.findById(-1L).isEmpty());
    }

    @Test
    void manualWiringUsesTheProvidedRepository() {
        UserRepository repository = new InMemoryUserRepository();
        UserService service = new UserServiceImpl(repository);
        User user = service.create("Olena", "olena@example.com");

        assertSame(user, service.getById(user.getId()));
        assertEquals("Olena", user.getName());
        assertEquals("olena@example.com", user.getEmail());
        assertEquals(1, service.getAll().size());
        assertThrows(NoSuchElementException.class, () -> service.getById(-1L));
    }

    @Test
    void springWiresTheExampleThroughInterfaces() {
        try (var context = new AnnotationConfigApplicationContext()) {
            context.scan("com.example.todo");
            context.refresh();
            UserService service = context.getBean(UserService.class);
            User user = service.create("Olena", "olena@example.com");
            assertSame(user, context.getBean(UserRepository.class).findById(user.getId()).orElseThrow());
        }
    }
}
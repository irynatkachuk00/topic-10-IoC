package com.example.todo;

import com.example.todo.model.Priority;
import com.example.todo.model.Task;
import com.example.todo.model.ToDo;
import com.example.todo.model.User;
import com.example.todo.repository.InMemoryTaskRepository;
import com.example.todo.repository.InMemoryToDoRepository;
import com.example.todo.repository.InMemoryUserRepository;
import com.example.todo.repository.TaskRepository;
import com.example.todo.repository.ToDoRepository;
import com.example.todo.repository.UserRepository;
import com.example.todo.service.TaskService;
import com.example.todo.service.TaskServiceImpl;
import com.example.todo.service.ToDoService;
import com.example.todo.service.ToDoServiceImpl;
import com.example.todo.service.UserService;
import com.example.todo.service.UserServiceImpl;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Controller;
import org.springframework.stereotype.Repository;
import org.springframework.stereotype.Service;

import static org.junit.jupiter.api.Assertions.*;

class StudentAssignmentTest {
    private static final String EXPECTED_OUTPUT = """
            ToDo: Learn Spring, owner: Olena
            [x] Read about IoC (HIGH)
            [ ] Write AppConfig (MEDIUM)""";

    @Test
    void priorityHasLowMediumAndHigh() {
        Set<String> names = Arrays.stream(Priority.values())
                .map(Enum::name)
                .collect(Collectors.toSet());
        assertEquals(Set.of("LOW", "MEDIUM", "HIGH"), names);
    }

    @Test
    void toDoAndTaskExposeRequiredFields() {
        User owner = new User("Olena", "olena@example.com");
        owner.setId(1L);
        ToDo toDo = new ToDo("Learn Spring", owner);
        toDo.setId(10L);

        assertEquals(10L, toDo.getId());
        assertEquals("Learn Spring", toDo.getTitle());
        assertNotNull(toDo.getCreatedAt());
        assertSame(owner, toDo.getOwner());

        Task task = new Task("Read about IoC", priority("HIGH"), toDo);
        task.setId(20L);
        assertEquals(20L, task.getId());
        assertEquals("Read about IoC", task.getName());
        assertEquals(priority("HIGH"), task.getPriority());
        assertFalse(task.isDone());
        assertSame(toDo, task.getToDo());

        task.setDone(true);
        assertTrue(task.isDone());
    }

    @Test
    void entitiesAreOrdinaryClassesNotSpringBeans() {
        for (Class<?> type : List.of(User.class, ToDo.class, Task.class, Priority.class)) {
            assertNull(type.getAnnotation(Component.class), type.getSimpleName() + " must not be a Spring component");
            assertNull(type.getAnnotation(Service.class), type.getSimpleName() + " must not be a Spring service");
            assertNull(type.getAnnotation(Repository.class), type.getSimpleName() + " must not be a Spring repository");
            assertNull(type.getAnnotation(Controller.class), type.getSimpleName() + " must not be a Spring controller");
            assertNull(type.getAnnotation(Configuration.class), type.getSimpleName() + " must not be a Spring configuration");
        }
    }

    @Test
    void toDoRepositoryAssignsIdsAndUpdatesExistingLists() {
        ToDoRepository repository = new InMemoryToDoRepository();
        User owner = new User("Olena", "olena@example.com");
        owner.setId(1L);

        ToDo first = repository.save(new ToDo("First", owner));
        ToDo second = repository.save(new ToDo("Second", owner));

        assertNotNull(first.getId());
        assertNotEquals(first.getId(), second.getId());
        assertSame(first, repository.findById(first.getId()).orElseThrow());
        repository.save(first);
        assertEquals(2, repository.findAll().size());
        assertEquals(first.getId(), repository.findById(first.getId()).orElseThrow().getId());
        assertTrue(repository.findById(-1L).isEmpty());
    }

    @Test
    void taskRepositoryAssignsIdsAndUpdatesExistingTasks() {
        TaskRepository repository = new InMemoryTaskRepository();
        User owner = new User("Olena", "olena@example.com");
        owner.setId(1L);
        ToDo toDo = new ToDo("Learn Spring", owner);
        toDo.setId(1L);

        Task first = repository.save(new Task("One", priority("HIGH"), toDo));
        Task second = repository.save(new Task("Two", priority("MEDIUM"), toDo));

        assertNotNull(first.getId());
        assertNotEquals(first.getId(), second.getId());
        assertSame(first, repository.findById(first.getId()).orElseThrow());
        first.setDone(true);
        repository.save(first);
        assertEquals(2, repository.findAll().size());
        assertTrue(repository.findById(first.getId()).orElseThrow().isDone());
        assertTrue(repository.findById(-1L).isEmpty());
    }

    @Test
    void manuallyWiredServicesUseTheProvidedRepositories() throws Exception {
        UserRepository userRepository = new InMemoryUserRepository();
        ToDoRepository toDoRepository = new InMemoryToDoRepository();
        TaskRepository taskRepository = new InMemoryTaskRepository();
        UserService users = new UserServiceImpl(userRepository);
        ToDoService toDos = new ToDoServiceImpl(toDoRepository, users);
        TaskService tasks = new TaskServiceImpl(taskRepository, toDos);

        User alice = users.create("Alice", "alice@example.com");
        User bob = users.create("Bob", "bob@example.com");
        ToDo first = toDos.create("First", alice.getId());
        ToDo second = toDos.create("Second", alice.getId());
        ToDo other = toDos.create("Other", bob.getId());

        assertEquals("First", first.getTitle());
        assertNotNull(first.getCreatedAt());
        assertEquals(alice.getId(), first.getOwner().getId());
        assertEquals(first.getId(), toDos.getById(first.getId()).getId());
        assertEquals(Set.of(first.getId(), second.getId()), Set.copyOf(ids(toDos.getByOwner(alice.getId()))));
        assertEquals(Set.of(other.getId()), Set.copyOf(ids(toDos.getByOwner(bob.getId()))));
        assertEquals(3, toDoRepository.findAll().size());

        Task task = tasks.create(first.getId(), "Task one", priority("HIGH"));
        Task otherTask = tasks.create(second.getId(), "Task two", priority("MEDIUM"));
        assertEquals("Task one", task.getName());
        assertEquals(priority("HIGH"), task.getPriority());
        assertFalse(task.isDone());
        assertEquals(first.getId(), task.getToDo().getId());
        assertEquals(Set.of(task.getId()), Set.copyOf(ids(tasks.getByToDo(first.getId()))));
        assertEquals(Set.of(otherTask.getId()), Set.copyOf(ids(tasks.getByToDo(second.getId()))));
        assertEquals(2, taskRepository.findAll().size());

        Task completed = tasks.complete(task.getId());
        assertTrue(completed.isDone());
        assertTrue(taskRepository.findById(task.getId()).orElseThrow().isDone());
        assertTrue(tasks.getByToDo(first.getId()).get(0).isDone());
        assertFalse(tasks.getByToDo(second.getId()).get(0).isDone());
    }

    @Test
    void missingIdsThrowNoSuchElementException() {
        UserService users = new UserServiceImpl(new InMemoryUserRepository());
        ToDoService toDos = new ToDoServiceImpl(new InMemoryToDoRepository(), users);
        TaskService tasks = new TaskServiceImpl(new InMemoryTaskRepository(), toDos);

        assertThrows(NoSuchElementException.class, () -> users.getById(-1L));
        assertThrows(NoSuchElementException.class, () -> toDos.getById(-1L));
        assertThrows(NoSuchElementException.class, () -> toDos.create("Missing", -1L));
        assertThrows(NoSuchElementException.class, () -> toDos.getByOwner(-1L));
        assertThrows(NoSuchElementException.class, () -> tasks.create(-1L, "Missing", priority("HIGH")));
        assertThrows(NoSuchElementException.class, () -> tasks.complete(-1L));
        assertThrows(NoSuchElementException.class, () -> tasks.getByToDo(-1L));
    }

    @Test
    void servicesUseConstructorInjectionWithPrivateFinalInterfaceFields() throws Exception {
        assertConstructor(ToDoServiceImpl.class, ToDoRepository.class, UserService.class);
        assertConstructor(TaskServiceImpl.class, TaskRepository.class, ToDoService.class);
        assertInjectedFields(UserServiceImpl.class, UserRepository.class);
        assertInjectedFields(ToDoServiceImpl.class, ToDoRepository.class, UserService.class);
        assertInjectedFields(TaskServiceImpl.class, TaskRepository.class, ToDoService.class);
    }

    @Test
    void springConfigurationWiresServicesThroughInterfaces() throws Exception {
        Class<?> config = findAppConfig();
        assertNotNull(config.getAnnotation(Configuration.class), "AppConfig must be annotated with @Configuration");
        ComponentScan scan = config.getAnnotation(ComponentScan.class);
        assertNotNull(scan, "AppConfig must be annotated with @ComponentScan");
        assertTrue(
                containsPackage(scan.value()) || containsPackage(scan.basePackages()),
                "@ComponentScan must include com.example.todo");

        assertNotNull(InMemoryToDoRepository.class.getAnnotation(Repository.class));
        assertNotNull(InMemoryTaskRepository.class.getAnnotation(Repository.class));
        assertNotNull(ToDoServiceImpl.class.getAnnotation(Service.class));
        assertNotNull(TaskServiceImpl.class.getAnnotation(Service.class));

        try (var context = new AnnotationConfigApplicationContext(config)) {
            UserService users = context.getBean(UserService.class);
            ToDoService toDos = context.getBean(ToDoService.class);
            TaskService tasks = context.getBean(TaskService.class);
            ToDoRepository toDoRepository = context.getBean(ToDoRepository.class);
            TaskRepository taskRepository = context.getBean(TaskRepository.class);

            User owner = users.create("Olena", "olena@example.com");
            ToDo toDo = toDos.create("Learn Spring", owner.getId());
            Task task = tasks.create(toDo.getId(), "Read about IoC", priority("HIGH"));
            tasks.complete(task.getId());

            assertSame(toDo, toDoRepository.findById(toDo.getId()).orElseThrow());
            assertTrue(taskRepository.findById(task.getId()).orElseThrow().isDone());
            assertInjectedFieldValues(context.getBean(ToDoServiceImpl.class));
            assertInjectedFieldValues(context.getBean(TaskServiceImpl.class));

            assertTrue(context.getBeansOfType(User.class).isEmpty(), "User must not be a Spring bean");
            assertTrue(context.getBeansOfType(ToDo.class).isEmpty(), "ToDo must not be a Spring bean");
            assertTrue(context.getBeansOfType(Task.class).isEmpty(), "Task must not be a Spring bean");
            assertTrue(context.getBeansOfType(Priority.class).isEmpty(), "Priority must not be a Spring bean");
        }
    }

    @Test
    void mainPrintsTheDemoUsingTheSpringContext() throws Exception {
        MainGetBeanInspector.Result usage = MainGetBeanInspector.inspect();
        assertTrue(usage.createdAnnotationConfigContext,
                "Main must create an AnnotationConfigApplicationContext");
        assertTrue(usage.calledGetBean, "Main must obtain services with getBean");
        assertTrue(
                usage.getBeanTypes.containsAll(Set.of(
                        "com.example.todo.service.UserService",
                        "com.example.todo.service.ToDoService",
                        "com.example.todo.service.TaskService")),
                "Main must call getBean with the UserService, ToDoService and TaskService interfaces");
        assertTrue(
                usage.getBeanTypes.stream().noneMatch(type -> type.endsWith("ServiceImpl")),
                "Main must call getBean with service interfaces, not implementation classes");
        assertTrue(usage.manualConstruction.isEmpty(),
                "Submitted Main must obtain services from the Spring context, not construct repositories or service implementations with new");

        PrintStream original = System.out;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try (PrintStream captured = new PrintStream(buffer, true, StandardCharsets.UTF_8)) {
            System.setOut(captured);
            Main.main(new String[0]);
        } finally {
            System.setOut(original);
        }

        assertEquals(EXPECTED_OUTPUT, normalize(buffer.toString(StandardCharsets.UTF_8)));
    }

    private static Class<?> findAppConfig() throws ClassNotFoundException {
        try {
            return Class.forName("com.example.todo.AppConfig");
        } catch (ClassNotFoundException ignored) {
            return Class.forName("com.example.todo.config.AppConfig");
        }
    }

    private static boolean containsPackage(String[] packages) {
        return Arrays.asList(packages).contains("com.example.todo");
    }

    private static void assertConstructor(Class<?> type, Class<?>... parameterTypes) throws Exception {
        Constructor<?> constructor = type.getConstructor(parameterTypes);
        assertTrue(Modifier.isPublic(constructor.getModifiers()), type.getSimpleName() + " constructor must be public");
    }

    private static void assertInjectedFields(Class<?> type, Class<?>... requiredTypes) throws Exception {
        Set<Class<?>> remaining = Arrays.stream(requiredTypes).collect(Collectors.toSet());
        for (Field field : type.getDeclaredFields()) {
            if (field.isSynthetic() || Modifier.isStatic(field.getModifiers())) {
                continue;
            }
            assertNull(field.getAnnotation(Autowired.class), field + " must not use @Autowired");
            assertNotEquals(ApplicationContext.class, field.getType(), field + " must not store an ApplicationContext");
            if (remaining.remove(field.getType())) {
                assertTrue(field.getType().isInterface(), field + " must be typed as an interface");
                assertTrue(Modifier.isPrivate(field.getModifiers()), field + " must be private");
                assertTrue(Modifier.isFinal(field.getModifiers()), field + " must be final");
            }
        }
        assertTrue(remaining.isEmpty(), type.getSimpleName() + " must declare fields for " + remaining);
    }

    private static void assertInjectedFieldValues(Object service) throws Exception {
        for (Field field : service.getClass().getDeclaredFields()) {
            if (field.isSynthetic() || Modifier.isStatic(field.getModifiers()) || !field.getType().isInterface()) {
                continue;
            }
            field.setAccessible(true);
            assertNotNull(field.get(service), field + " must be injected");
        }
    }

    private static List<Long> ids(List<?> items) {
        return items.stream()
                .map(item -> {
                    if (item instanceof ToDo toDo) {
                        return toDo.getId();
                    }
                    if (item instanceof Task task) {
                        return task.getId();
                    }
                    throw new AssertionError("Unexpected item type: " + item);
                })
                .toList();
    }

    private static String normalize(String text) {
        return text.replace("\r\n", "\n").strip();
    }

    private static Priority priority(String name) {
        return Priority.valueOf(name);
    }
}

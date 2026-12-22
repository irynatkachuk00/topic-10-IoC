### Dependency Injection in Spring IoC

Build the foundation of a to-do list application. The completed `User` domain demonstrates an entity, an in-memory repository, a service, and constructor injection. The remaining classes are already in the project as a scaffold with placeholders and `TODO` markers. Implement those stubs; do not create duplicate types. Java 21 and Maven are required; the project uses Spring Framework 7.1.1 (`spring-context`) and JUnit 6.1.3. Spring Boot, a database, and a web layer are not required.

`UnsupportedOperationException` in the scaffold is a temporary placeholder indicating that an unimplemented method was called. While completing the exercise, remove the corresponding `throw` and replace it with an implementation.

### Domain

| Entity | Fields |
| --- | --- |
| `User` | `Long id`, `String name`, `String email` |
| `ToDo` | `Long id`, `String title`, `LocalDateTime createdAt`, `User owner` |
| `Task` | `Long id`, `String name`, `Priority priority`, `boolean done`, `ToDo toDo` |

`Priority` has exactly the values `LOW`, `MEDIUM`, and `HIGH`. A new task always has `done = false`. `ToDo.createdAt` is set when the list is created. Entities are ordinary Java classes created with `new`, not Spring beans. Add public getters for the fields, including `isDone()` and `getToDo()`. Keep the constructors already declared on the stubs: `ToDo(String title, User owner)` and `Task(String name, Priority priority, ToDo toDo)`.

### Assignment

1. Study the completed `User` example in the `model`, `repository`, and `service` packages. Implement `ToDo`, `Task`, and `Priority` in `com.example.todo.model`.
2. Implement `InMemoryToDoRepository` and `InMemoryTaskRepository`. `ToDoRepository` and `TaskRepository` already declare `save`, `findById`, and `findAll`, like `UserRepository`. Store data in a `Map`. `save` assigns an `id` to a new object and preserves the existing `id` when updating it. `findById` returns an empty `Optional` when the id is unknown.
3. Implement `ToDoServiceImpl` and `TaskServiceImpl`. The interfaces already declare:

```java
public interface ToDoService {
    ToDo create(String title, Long ownerId);
    ToDo getById(Long id);
    List<ToDo> getByOwner(Long ownerId);
}

public interface TaskService {
    Task create(Long toDoId, String name, Priority priority);
    Task complete(Long taskId);
    List<Task> getByToDo(Long toDoId);
}
```

`ToDoServiceImpl` depends on `ToDoRepository` and `UserService`. `TaskServiceImpl` depends on `TaskRepository` and `ToDoService`. Keep the constructors already declared on those stubs. Each service works only with its own repository and obtains other data through the corresponding service. If an object cannot be found by `id`, throw `NoSuchElementException`. That includes `getById`, `create` when the owner or to-do is missing, `complete` when the task is missing, `getByOwner` when the owner is missing, and `getByToDo` when the to-do is missing. `complete` marks the task as done and stores the update.

4. In `Main`, first create repositories and services with `new`, passing dependencies to their constructors. Move the demo logic into separate methods that return values. `main` only calls them and prints the result: create user `Olena` with email `olena@example.com`, a list titled `Learn Spring`, tasks `Read about IoC` (`HIGH`) and `Write AppConfig` (`MEDIUM`), then mark the first task as complete. Print the two task lines in that creation order.
5. Annotate repository implementations with `@Repository` and service implementations with `@Service`. The completed example already has these annotations. Implement `AppConfig` in `com.example.todo` or `com.example.todo.config` with `@Configuration` and `@ComponentScan("com.example.todo")`. In `Main`, replace manual assembly with `AnnotationConfigApplicationContext`; obtain services using `getBean` with their interface types and close the context. Apart from annotations, the service code does not change in this step. The submitted `Main` uses the Spring context.

The printed result is:

```text
ToDo: Learn Spring, owner: Olena
[x] Read about IoC (HIGH)
[ ] Write AppConfig (MEDIUM)
```

Inject dependencies only through constructors and store them in `private final` fields typed as interfaces. Do not create repositories or other services with `new` inside services; do not pass them an `ApplicationContext` or use `@Autowired` on fields.

### Verification

Run `mvn test`. `UserExampleTest` checks the completed example. `StudentAssignmentTest` checks the domain classes, that entities are not Spring beans, repositories, manually wired services, Spring configuration, injection rules, missing-id errors, and that `Main` obtains `UserService`, `ToDoService`, and `TaskService` with `getBean` and prints the demo text. The student tests are expected to fail until the assignment is complete because the scaffold is not yet implemented. To test only the example, use `mvn -Dtest=UserExampleTest test`.

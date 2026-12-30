package id.training.bni.sesi2.todo;

import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class TodoService {
    private final TodoRepository repository;

    TodoService(TodoRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    List<TodoResponse> list(long userId, boolean administrator, int pageNumber) {
        var page = PageRequest.of(pageNumber, 25, Sort.by("id"));
        var todos = administrator ? repository.findAll(page).getContent()
            : repository.findAllByUserIdOrderByIdAsc(userId, page);
        return todos.stream().map(Todo::response).toList();
    }

    @Transactional
    TodoResponse create(long userId, TodoRequest input) {
        return repository.save(new Todo(userId, input)).response();
    }

    @Transactional
    TodoResponse update(long userId, long todoId, TodoRequest input) {
        Todo todo = ownedTodo(userId, todoId);
        todo.update(input);
        return todo.response();
    }

    @Transactional
    void delete(long userId, long todoId) {
        repository.delete(ownedTodo(userId, todoId));
    }

    private Todo ownedTodo(long userId, long todoId) {
        return repository.findByIdAndUserId(todoId, userId).orElseThrow(TodoNotFoundException::new);
    }
}

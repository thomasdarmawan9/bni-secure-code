package id.training.bni.sesi2.todo;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/todos")
class TodoController {
    private final TodoService todos;

    TodoController(TodoService todos) {
        this.todos = todos;
    }

    @GetMapping
    List<TodoResponse> list(JwtAuthenticationToken caller,
            @RequestParam(defaultValue = "0") @PositiveOrZero @Max(10000) int page) {
        boolean administrator = caller.getAuthorities().stream()
            .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMINISTRATOR"));
        return todos.list(userId(caller), administrator, page);
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    TodoResponse create(JwtAuthenticationToken caller, @Valid @RequestBody TodoRequest input) {
        return todos.create(userId(caller), input);
    }

    @PutMapping(path = "/{todoId}", consumes = MediaType.APPLICATION_JSON_VALUE)
    TodoResponse update(JwtAuthenticationToken caller, @PathVariable @Positive long todoId,
            @Valid @RequestBody TodoRequest input) {
        return todos.update(userId(caller), todoId, input);
    }

    @DeleteMapping("/{todoId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(JwtAuthenticationToken caller, @PathVariable @Positive long todoId) {
        todos.delete(userId(caller), todoId);
    }

    private long userId(JwtAuthenticationToken caller) {
        return Long.parseLong(caller.getToken().getSubject());
    }
}

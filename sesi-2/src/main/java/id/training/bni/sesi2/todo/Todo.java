package id.training.bni.sesi2.todo;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "todos")
class Todo {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private long userId;

    @Column(nullable = false, length = 120)
    private String activity;

    @Column(nullable = false)
    private LocalDate startDate;

    private LocalDate endDate;

    protected Todo() {}

    Todo(long userId, TodoRequest input) {
        this.userId = userId;
        update(input);
    }

    void update(TodoRequest input) {
        activity = input.activity();
        startDate = input.startDate();
        endDate = input.endDate();
    }

    TodoResponse response() {
        return new TodoResponse(id, userId, activity, startDate, endDate);
    }
}

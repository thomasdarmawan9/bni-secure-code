package id.training.bni.sesi2.todo;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

interface TodoRepository extends JpaRepository<Todo, Long> {
    List<Todo> findAllByUserIdOrderByIdAsc(long userId, Pageable page);

    Optional<Todo> findByIdAndUserId(long id, long userId);
}

package id.training.bni.sesi2.todo;

import java.time.LocalDate;

record TodoResponse(long id, long userId, String activity, LocalDate startDate, LocalDate endDate) {}

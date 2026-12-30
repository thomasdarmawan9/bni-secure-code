package id.training.bni.sesi2.todo;

import java.time.LocalDate;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

record TodoRequest(
    @NotBlank @Size(max = 120) @Pattern(regexp = "[^$%#@^*]+") String activity,
    @NotNull LocalDate startDate,
    LocalDate endDate
) {
    @AssertTrue(message = "End date harus sesudah start date.")
    @JsonIgnore
    public boolean isDateRangeValid() {
        return startDate == null || endDate == null || endDate.isAfter(startDate);
    }
}

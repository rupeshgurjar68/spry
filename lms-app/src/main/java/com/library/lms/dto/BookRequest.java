package com.library.lms.dto;

import com.library.lms.model.AvailabilityStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class BookRequest {

    @NotBlank
    private String title;

    @NotBlank
    private String author;

    @NotBlank
    @Pattern(regexp = "^[0-9Xx-]+$", message = "isbn has invalid format")
    private String isbn;

    @NotNull
    @Min(value = 1450, message = "publishedYear is too old")
    @Max(value = 3000, message = "publishedYear is invalid")
    private Integer publishedYear;

    @NotNull
    private AvailabilityStatus availabilityStatus;

}

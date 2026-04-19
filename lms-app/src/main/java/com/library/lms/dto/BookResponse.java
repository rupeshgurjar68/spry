package com.library.lms.dto;

import com.library.lms.model.AvailabilityStatus;
import java.time.LocalDateTime;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class BookResponse {
    Long id;
    String title;
    String author;
    String isbn;
    Integer publishedYear;
    AvailabilityStatus availabilityStatus;
    LocalDateTime createdAt;
    LocalDateTime updatedAt;
}

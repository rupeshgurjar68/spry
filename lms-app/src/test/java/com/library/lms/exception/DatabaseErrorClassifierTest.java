package com.library.lms.exception;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.SQLException;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;

class DatabaseErrorClassifierTest {

    @Test
    void duplicateKeyMapsToConflict() {
        assertThat(DatabaseErrorClassifier.statusForIntegrityViolation(
                        new DuplicateKeyException("duplicate", new SQLException())))
                .isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void referentialMessageMapsToBadRequest() {
        var sqlEx = new SQLException("Referential integrity constraint violation");
        var ex = new DataIntegrityViolationException("wrap", sqlEx);
        assertThat(DatabaseErrorClassifier.statusForIntegrityViolation(ex)).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void genericIntegrityViolationDefaultsToConflict() {
        var ex = new DataIntegrityViolationException("wrap", new SQLException("unknown driver issue"));
        assertThat(DatabaseErrorClassifier.statusForIntegrityViolation(ex)).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void publicMessageForBadRequest() {
        assertThat(DatabaseErrorClassifier.publicMessageFor(HttpStatus.BAD_REQUEST))
                .contains("related data");
    }

    @Test
    void publicMessageForConflict() {
        assertThat(DatabaseErrorClassifier.publicMessageFor(HttpStatus.CONFLICT))
                .contains("duplicate");
    }
}

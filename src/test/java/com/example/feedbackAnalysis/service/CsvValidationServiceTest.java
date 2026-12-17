package com.example.feedbackAnalysis.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import com.example.feedbackAnalysis.exception.InvalidCsvException;

class CsvValidationServiceTest {

    private final CsvValidationService service = new CsvValidationService();

    private static MockMultipartFile csv(String name, String content) {
        return new MockMultipartFile("file", name, "text/csv", content.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void acceptsCsvWithMessageColumn() {
        assertDoesNotThrow(() -> service.validateFile(csv("f.csv", "message,date\nhello,2026-01-01\n")));
    }

    @Test
    void headerMatchIgnoresCaseAndSpaces() {
        assertDoesNotThrow(() -> service.validateFile(csv("f.csv", "id, Message \n1,hi\n")));
    }

    @Test
    void rejectsNullFile() {
        InvalidCsvException e = assertThrows(InvalidCsvException.class, () -> service.validateFile(null));
        assertEquals("file is empty", e.getMessage());
    }

    @Test
    void rejectsEmptyFile() {
        assertThrows(InvalidCsvException.class, () -> service.validateFile(csv("f.csv", "")));
    }

    @Test
    void rejectsNonCsvExtension() {
        InvalidCsvException e = assertThrows(InvalidCsvException.class,
                () -> service.validateFile(csv("f.txt", "message\nhi\n")));
        assertEquals("Invalid file type", e.getMessage());
    }

    @Test
    void rejectsFileWithoutMessageColumn() {
        InvalidCsvException e = assertThrows(InvalidCsvException.class,
                () -> service.validateFile(csv("f.csv", "text,date\nhi,2026-01-01\n")));
        assertEquals("column is missing", e.getMessage());
    }
}

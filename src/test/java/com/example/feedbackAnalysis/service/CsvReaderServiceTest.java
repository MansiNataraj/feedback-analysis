package com.example.feedbackAnalysis.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import com.example.feedbackAnalysis.entity.Feedback;
import com.example.feedbackAnalysis.exception.InvalidCsvException;

class CsvReaderServiceTest {

    private final CsvReaderService service = new CsvReaderService();

    private static MockMultipartFile csv(String content) {
        return new MockMultipartFile("file", "f.csv", "text/csv", content.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void readsMessagesFromRows() {
        List<Feedback> result = service.csvReader(csv("message\nGreat app\nToo slow\n"));

        assertEquals(2, result.size());
        assertEquals("Great app", result.get(0).getMessage());
        assertEquals("Too slow", result.get(1).getMessage());
        assertNull(result.get(0).getFeedbackDate());
    }

    @Test
    void headerCaseDoesNotMatter() {
        List<Feedback> result = service.csvReader(csv("Message,Date\nhello,2026-06-28\n"));

        assertEquals(1, result.size());
        assertEquals("hello", result.get(0).getMessage());
    }

    @Test
    void parsesFullDateTime() {
        List<Feedback> result = service.csvReader(csv("message,date\nhi,2026-06-28T10:30:00\n"));

        assertEquals(LocalDateTime.of(2026, 6, 28, 10, 30), result.get(0).getFeedbackDate());
    }

    @Test
    void plainDateBecomesMidnight() {
        List<Feedback> result = service.csvReader(csv("message,date\nhi,2026-06-28\n"));

        assertEquals(LocalDateTime.of(2026, 6, 28, 0, 0), result.get(0).getFeedbackDate());
    }

    @Test
    void blankDateCellLeavesDateEmpty() {
        List<Feedback> result = service.csvReader(csv("message,date\nhi,\n"));

        assertNull(result.get(0).getFeedbackDate());
    }

    @Test
    void invalidDateIsReportedWithRowAndValue() {
        InvalidCsvException e = assertThrows(InvalidCsvException.class,
                () -> service.csvReader(csv("message,date\nok,2026-01-01\nbad,2026-13-45\n")));

        assertTrue(e.getMessage().startsWith("Row "));
        assertTrue(e.getMessage().contains("2026-13-45"));
    }

    @Test
    void blankMessageIsRejected() {
        InvalidCsvException e = assertThrows(InvalidCsvException.class,
                () -> service.csvReader(csv("message\n   \n")));

        assertTrue(e.getMessage().contains("message is empty"));
    }

    @Test
    void messageLongerThan2000CharactersIsRejected() {
        String longMessage = "a".repeat(2001);

        InvalidCsvException e = assertThrows(InvalidCsvException.class,
                () -> service.csvReader(csv("message\n" + longMessage + "\n")));

        assertTrue(e.getMessage().contains("too long"));
    }

    @Test
    void messageOfExactly2000CharactersIsAccepted() {
        List<Feedback> result = service.csvReader(csv("message\n" + "a".repeat(2000) + "\n"));

        assertEquals(1, result.size());
    }

    @Test
    void quotedCommasStayInsideTheMessage() {
        List<Feedback> result = service.csvReader(csv("message\n\"Slow, buggy, and confusing\"\n"));

        assertEquals("Slow, buggy, and confusing", result.get(0).getMessage());
    }
}

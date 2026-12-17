package com.example.feedbackAnalysis.enums;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class CategoryTest {

    @Test
    void displayNamesAreHumanReadable() {
        assertEquals("Technical Issue", Category.TECHNICAL_ISSUE.getDisplayName());
        assertEquals("Login & Account (IAM)", Category.IAM.getDisplayName());
        assertEquals("UI/UX", Category.UI_UX.getDisplayName());
    }

    @Test
    void everyCategoryHasADisplayName() {
        for (Category category : Category.values()) {
            assertEquals(false, category.getDisplayName().isBlank());
        }
    }
}

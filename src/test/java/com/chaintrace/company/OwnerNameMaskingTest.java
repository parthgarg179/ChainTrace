package com.chaintrace.company;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Unit tests for the masking rules: pure string logic, no Spring, no database. */
class OwnerNameMaskingTest {

    @Test
    void masksSingleWordName() {
        assertEquals("K****", OwnerNameMasking.mask("Karan"));
    }

    @Test
    void masksEveryWordOfMultiWordName() {
        assertEquals("P**** S*****", OwnerNameMasking.mask("Priya Sharma"));
        assertEquals("A**** K**** M****", OwnerNameMasking.mask("Arjun Kumar Mehta"));
    }

    @Test
    void collapsesExtraSpacesAndKeepsOneLetterWords() {
        assertEquals("V***** R**", OwnerNameMasking.mask("  Vikram   Rao "));
        assertEquals("A K****", OwnerNameMasking.mask("A Kumar"));
    }

    @Test
    void nullAndBlankNamesAreReturnedUnchanged() {
        assertNull(OwnerNameMasking.mask(null));
        assertEquals("", OwnerNameMasking.mask(""));
        assertEquals("   ", OwnerNameMasking.mask("   "));
        assertNull(OwnerNameMasking.FULL_MASK.apply(null, false));
    }

    @Test
    void noneShowsEveryNameInFull() {
        assertEquals("Meera Joshi", OwnerNameMasking.NONE.apply("Meera Joshi", false));
        assertEquals("Karan Singh", OwnerNameMasking.NONE.apply("Karan Singh", true));
    }

    @Test
    void currentOwnerOnlyMasksPreviousOwners() {
        assertEquals("M**** J****", OwnerNameMasking.CURRENT_OWNER_ONLY.apply("Meera Joshi", false));
        assertEquals("Karan Singh", OwnerNameMasking.CURRENT_OWNER_ONLY.apply("Karan Singh", true));
    }

    @Test
    void fullMaskMasksEveryone() {
        assertEquals("M**** J****", OwnerNameMasking.FULL_MASK.apply("Meera Joshi", false));
        assertEquals("K**** S****", OwnerNameMasking.FULL_MASK.apply("Karan Singh", true));
    }

    @Test
    void companyWithoutTheSettingDefaultsToNone() {
        CompanyConfig company = new CompanyConfig("test", "Test Co", ProductType.OTHER, "ID", null, ".+", false,
                "key", PasswordEncoding.SHA256, null, null, null);

        assertEquals(OwnerNameMasking.NONE, company.ownerNameMasking());
    }
}

package com.krishisaarthi.backend.schemes.pmkisan.normalization;

import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AssessmentPinTest {

    @Test
    void pinMatchesCorrectRelease() {
        AssessmentPin pin = new AssessmentPin("mapping-1", "mapping-v1", "release-1", "release-v1",
                Optional.of("assessment-1"), "normalizer-v1");
        MappingRelease release = new MappingRelease("release-1", "release-v1");
        assertTrue(pin.matches(release));
    }

    @Test
    void pinDoesNotMatchDifferentReleaseReference() {
        AssessmentPin pin = new AssessmentPin("mapping-1", "mapping-v1", "release-1", "release-v1",
                Optional.of("assessment-1"), "normalizer-v1");
        MappingRelease release = new MappingRelease("release-other", "release-v1");
        assertFalse(pin.matches(release));
    }

    @Test
    void pinDoesNotMatchDifferentReleaseVersion() {
        AssessmentPin pin = new AssessmentPin("mapping-1", "mapping-v1", "release-1", "release-v1",
                Optional.of("assessment-1"), "normalizer-v1");
        MappingRelease release = new MappingRelease("release-1", "release-other");
        assertFalse(pin.matches(release));
    }

    @Test
    void pinRequiresAllFields() {
        assertThrows(IllegalArgumentException.class, () -> new AssessmentPin(
                null, "mapping-v1", "release-1", "release-v1", Optional.of("a"), "nv"));
        assertThrows(IllegalArgumentException.class, () -> new AssessmentPin(
                "mapping-1", null, "release-1", "release-v1", Optional.of("a"), "nv"));
        assertThrows(IllegalArgumentException.class, () -> new AssessmentPin(
                "mapping-1", "mapping-v1", null, "release-v1", Optional.of("a"), "nv"));
        assertThrows(IllegalArgumentException.class, () -> new AssessmentPin(
                "mapping-1", "mapping-v1", "release-1", null, Optional.of("a"), "nv"));
        assertThrows(IllegalArgumentException.class, () -> new AssessmentPin(
                "mapping-1", "mapping-v1", "release-1", "release-v1", null, "nv"));
        assertThrows(IllegalArgumentException.class, () -> new AssessmentPin(
                "mapping-1", "mapping-v1", "release-1", "release-v1", Optional.of("a"), null));
    }

    @Test
    void blankFieldsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new AssessmentPin(
                " ", "mapping-v1", "release-1", "release-v1", Optional.of("a"), "nv"));
    }

    @Test
    void emptyAssessmentReferenceIsAllowedButRecorded() {
        AssessmentPin pin = new AssessmentPin("mapping-1", "mapping-v1", "release-1", "release-v1",
                Optional.empty(), "normalizer-v1");
        assertFalse(pin.assessmentReference().isPresent());
    }

    @Test
    void instantIsNotUsedImplicitly() {
        AssessmentPin pin = new AssessmentPin("mapping-1", "mapping-v1", "release-1", "release-v1",
                Optional.of("a"), "normalizer-v1");
        assertEquals("normalizer-v1", pin.normalizerVersion());
    }
}

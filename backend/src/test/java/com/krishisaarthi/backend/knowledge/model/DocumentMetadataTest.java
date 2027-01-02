package com.krishisaarthi.backend.knowledge.model;

import com.krishisaarthi.backend.knowledge.repository.InMemoryDocumentMetadataRepository;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DocumentMetadataTest {

    @Test
    void parsesSupportedLanguagesAndRejectsUnsupportedOnes() {
        assertEquals(Language.ENGLISH, Language.fromCodeOrName("en"));
        assertEquals(Language.HINDI, Language.fromCodeOrName("Hindi"));
        assertEquals(Language.MARATHI, Language.fromCodeOrName("mr"));
        assertThrows(IllegalArgumentException.class, () -> Language.fromCodeOrName("fr"));
        assertThrows(IllegalArgumentException.class, () -> Language.fromCodeOrName(" "));
    }

    @Test
    void parsesSupportedOfficialSourcesAndRejectsInvalidOnes() {
        assertEquals(KnowledgeSource.ICAR, KnowledgeSource.fromValue("icar"));
        assertEquals(KnowledgeSource.IMD, KnowledgeSource.fromValue("IMD"));
        assertEquals(KnowledgeSource.PM_KISAN, KnowledgeSource.fromValue("PM-KISAN"));
        assertEquals(KnowledgeSource.PM_KISAN, KnowledgeSource.fromValue("PM_KISAN"));
        assertEquals(KnowledgeSource.PMFBY, KnowledgeSource.fromValue("pmfby"));
        assertEquals(KnowledgeSource.MOAFW, KnowledgeSource.fromValue("MOAFW"));
        assertEquals(KnowledgeSource.MOAFW, KnowledgeSource.fromValue("MoA&FW"));
        assertThrows(IllegalArgumentException.class, () -> KnowledgeSource.fromValue("RANDOM_BLOG"));
    }

    @Test
    void allowsNullableSourceUrlAndPublicationDateForLocalDocuments() {
        LocalDate verified = LocalDate.of(2026, 12, 30);
        DocumentMetadata localDoc = new DocumentMetadata(
                "sca-2025-26",
                "Special Central Assistance (SCA) to States for Capital Investment 2025-26 ??? Guidelines for Incentives for Digital Public Infrastructure for Agriculture (Agri Stack)",
                KnowledgeSource.MOAFW,
                null,
                "Digital Agriculture / Agri Stack",
                Language.ENGLISH,
                null,
                verified,
                "2025-26",
                true,
                "checksum",
                0,
                Instant.now()
        );

        assertNull(localDoc.officialSourceUrl());
        assertNull(localDoc.publicationDate());
        assertEquals("MoA&FW", localDoc.sourceName());
        assertTrue(localDoc.hasCompleteCitationMetadata());
        assertTrue(localDoc.isEligibleForCitation(verified));

        DocumentMetadata blankUrlDoc = new DocumentMetadata(
                "sca-blank", "Title", KnowledgeSource.MOAFW, "   ",
                "Digital Agriculture / Agri Stack", Language.ENGLISH,
                null, verified, "2025-26", true, "checksum", 0, Instant.now()
        );
        assertNull(blankUrlDoc.officialSourceUrl());

        assertThrows(IllegalArgumentException.class, () -> new DocumentMetadata(
                "bad-url", "Title", KnowledgeSource.MOAFW, "ftp://invalid.example",
                "Digital Agriculture / Agri Stack", Language.ENGLISH,
                null, verified, "2025-26", true, "checksum", 0, Instant.now()
        ));
    }

    @Test
    void validatesUrlsAndVerificationDates() {
        LocalDate pub = LocalDate.of(2025, 1, 1);
        LocalDate verified = LocalDate.of(2025, 6, 1);

        DocumentMetadata valid = new DocumentMetadata(
                "doc-1", "PMFBY Guidelines", KnowledgeSource.PMFBY,
                "https://pmfby.gov.in/example", "Crop Insurance", Language.ENGLISH,
                pub, verified, "v1", true, "abc123", 2, Instant.now()
        );
        assertTrue(valid.hasCompleteCitationMetadata());
        assertTrue(valid.isEligibleForCitation(LocalDate.of(2025, 12, 1)));

        assertThrows(IllegalArgumentException.class, () -> new DocumentMetadata(
                "doc-2", "Title", KnowledgeSource.ICAR, "ftp://invalid.example",
                "Advisory", Language.ENGLISH, pub, verified, "v1", true, "abc", 1, Instant.now()
        ));
        assertThrows(IllegalArgumentException.class, () -> new DocumentMetadata(
                "doc-3", "Title", KnowledgeSource.ICAR, "https://icar.org.in/example",
                "Advisory", Language.ENGLISH, verified, pub, "v1", true, "abc", 1, Instant.now()
        ));
    }

    @Test
    void storesAndFiltersActiveMetadataInMemory() {
        InMemoryDocumentMetadataRepository repository = new InMemoryDocumentMetadataRepository();
        LocalDate date = LocalDate.of(2025, 5, 1);
        DocumentMetadata active = new DocumentMetadata(
                "doc-a", "Active Doc", KnowledgeSource.ICAR, "https://icar.org.in/a",
                "Crop", Language.ENGLISH, date, date, "v1", true, "hash-a", 1, Instant.now()
        );
        DocumentMetadata inactive = new DocumentMetadata(
                "doc-b", "Inactive Doc", KnowledgeSource.IMD, "https://mausam.imd.gov.in/b",
                "Weather", Language.HINDI, date, date, "v1", false, "hash-b", 1, Instant.now()
        );

        repository.save(active);
        repository.save(inactive);

        assertEquals(2, repository.findAll().size());
        assertEquals(1, repository.findAllActive().size());
        assertTrue(repository.findActiveByChecksum("hash-a").isPresent());
        assertFalse(repository.findActiveByChecksum("hash-b").isPresent());
        assertTrue(repository.deleteById("doc-a"));
        assertTrue(repository.findById("doc-a").isEmpty());
    }
}

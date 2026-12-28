package com.krishisaarthi.backend.schemes.pmkisan.domain;

import com.krishisaarthi.backend.schemes.pmkisan.domain.DomainIds.*;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DomainFoundationTest {
    private static PersonId person() { return new PersonId(UUID.randomUUID()); }

    @Test
    void knownFalseIsDifferentFromMissingAndConflicting() {
        var known = Fact.known(false, List.of("record-1"));
        var missing = Fact.<Boolean>unresolved(KnowledgeState.NOT_PROVIDED, List.of());
        var conflicting = Fact.<Boolean>unresolved(KnowledgeState.CONFLICTING, List.of("record-1", "record-2"));
        assertEquals(Optional.of(false), known.value());
        assertTrue(missing.value().isEmpty());
        assertTrue(conflicting.value().isEmpty());
        assertNotEquals(missing.state(), conflicting.state());
        assertEquals(2, conflicting.evidenceReferences().size());
    }

    @Test
    void unresolvedFactsCannotContainResolvedValues() {
        for (var state : KnowledgeState.values()) {
            if (state != KnowledgeState.KNOWN) {
                assertThrows(IllegalArgumentException.class,
                        () -> new Fact<>(state, Optional.of(false), List.of()));
            }
        }
        assertThrows(IllegalArgumentException.class,
                () -> Fact.unresolved(KnowledgeState.KNOWN, List.of()));
        assertThrows(IllegalArgumentException.class, () -> Fact.known(true, List.of(" ")));
    }

    @Test
    void caseCanExistWithUnknownFamilyWithoutAssigningAnOutcome() {
        var applicant = new Applicant(person());
        var schemeCase = new SchemeCase(new CaseId(UUID.randomUUID()), applicant,
                Fact.unresolved(KnowledgeState.NOT_PROVIDED, List.of()));
        assertEquals(applicant, schemeCase.applicant());
        assertEquals(KnowledgeState.NOT_PROVIDED, schemeCase.family().state());
    }

    @Test
    void familyRetainsRolesAndRejectsDuplicatePeople() {
        var member = new FarmerFamily.Member(person(), Fact.known(FarmerFamily.Role.HUSBAND, List.of("family-record")));
        var id = new FamilyId(UUID.randomUUID());
        var family = new FarmerFamily(id, List.of(member));
        assertEquals(List.of(member), family.members());
        assertThrows(IllegalArgumentException.class, () -> new FarmerFamily(id, List.of(member, member)));
        assertThrows(UnsupportedOperationException.class, () -> family.members().clear());
    }

    @Test
    void landRecordAndEventDatesRemainSeparate() {
        var parcelId = new ParcelId(UUID.randomUUID());
        var interestId = new InterestId(UUID.randomUUID());
        var parcel = new LandParcel(parcelId, Fact.known("State record", List.of()),
                Fact.unresolved(KnowledgeState.CONFLICTING, List.of("record-a", "record-b")));
        var interest = new LandInterest(interestId, parcel.id(), Fact.known(person(), List.of("record-a")),
                Fact.known(LocalDate.of(2019, 2, 1), List.of("record-a")), List.of("record-a"));
        var event = new OwnershipEvent(Fact.known(OwnershipEvent.Type.DEATH_SUCCESSION, List.of()),
                Fact.known(LocalDate.of(2019, 1, 31), List.of()), List.of(interest.id()));
        assertEquals(KnowledgeState.CONFLICTING, parcel.classification().state());
        assertNotEquals(event.eventDate().value(), interest.recordEntryDate().value());
        assertThrows(IllegalArgumentException.class, () ->
                new OwnershipEvent(event.type(), event.eventDate(), List.of(interestId, interestId)));
    }

    @Test
    void outcomeVocabularyIsSeparateFromKnowledgeStates() {
        assertEquals(5, EligibilityOutcome.values().length);
        assertNotEquals(EligibilityOutcome.INSUFFICIENT_EVIDENCE, EligibilityOutcome.INELIGIBLE);
        assertNotEquals(EligibilityOutcome.MANUAL_REVIEW_REQUIRED, EligibilityOutcome.CONDITIONAL);
        assertThrows(NullPointerException.class, () -> new PersonId(null));
    }
}

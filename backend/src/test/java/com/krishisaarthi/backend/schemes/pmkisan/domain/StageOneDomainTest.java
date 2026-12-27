package com.krishisaarthi.backend.schemes.pmkisan.domain;

import com.krishisaarthi.backend.schemes.pmkisan.domain.DomainIds.*;
import com.krishisaarthi.backend.schemes.pmkisan.rules.FactKey;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class StageOneDomainTest {
    private final LocalDate start = LocalDate.of(2019, 1, 31);
    private final LocalDate end = LocalDate.of(2019, 2, 1);
    private final DateWindow window = new DateWindow(Optional.of(start), Optional.of(end));
    private final Instant observed = Instant.parse("2020-01-01T00:00:00Z");

    @Test
    void boundsAreInclusiveAndUnknownBoundsDoNotEstablishCurrency() {
        assertEquals(DateWindow.Relation.WITHIN, window.at(start));
        assertEquals(DateWindow.Relation.WITHIN, window.at(end));
        assertEquals(DateWindow.Relation.OUTSIDE, window.at(end.plusDays(1)));
        assertEquals(DateWindow.Relation.OUTSIDE, window.at(start.minusDays(1)));
        assertEquals(DateWindow.Relation.UNKNOWN, DateWindow.unknown().at(start));
        assertEquals(DateWindow.Relation.UNKNOWN,
                new DateWindow(Optional.of(start), Optional.empty()).at(end));
        assertThrows(IllegalArgumentException.class, () -> new DateWindow(Optional.of(end), Optional.of(start)));
    }

    @Test
    void observationsPreserveConflictsStalenessAndNamedVerification() {
        var context = new FactContext(FactKey.CULTIVABLE_LAND, Optional.of(observed), window,
                Optional.of("test jurisdiction"), Optional.of("normalizer-test"), Optional.empty());
        var knownFalse = Fact.known(false, List.of("record-a")).withContext(context);
        var other = Fact.known(true, List.of("record-b")).withContext(context);
        var conflict = Fact.<Boolean>unresolved(KnowledgeState.CONFLICTING,
                List.of("record-a", "record-b")).withContext(context);
        var observations = new FactObservations<>(FactKey.CULTIVABLE_LAND, List.of(knownFalse, other, conflict));
        assertEquals(Optional.of(false), observations.observations().getFirst().value());
        assertTrue(conflict.value().isEmpty());
        assertTrue(knownFalse.context().orElseThrow().verification().isEmpty());
        assertEquals(DateWindow.Relation.OUTSIDE, context.validity().at(end.plusDays(1)));
        var stale = Fact.<Boolean>unresolved(KnowledgeState.STALE, List.of("record-a")).withContext(context);
        assertTrue(stale.value().isEmpty());
        assertThrows(IllegalArgumentException.class, () -> new FactObservations<>(FactKey.TAX_PAYMENT, List.of(knownFalse)));
        assertThrows(IllegalArgumentException.class, () -> new FactContext.Verification("check", "subject", "provider", "v1", observed, List.of()));
        var verification = new FactContext.Verification("named check", "subject", "provider", "v1", observed, List.of("receipt"));
        assertEquals("named check", verification.check());
        assertEquals("subject", verification.subjectReference());
    }

    @Test
    void familyHistoryRetainsChangesAndUncertainRelationships() {
        var person = new PersonId(UUID.randomUUID());
        var old = new FamilyHistory.Membership(new VersionReference("membership", "1"), person,
                Fact.known(FarmerFamily.Role.MINOR_CHILD, List.of("old")), window, Optional.of(observed));
        var later = new FamilyHistory.Membership(new VersionReference("membership", "2"), person,
                Fact.unresolved(KnowledgeState.CONFLICTING, List.of("a", "b")),
                DateWindow.unknown(), Optional.empty());
        var history = new FamilyHistory(new FamilyId(UUID.randomUUID()), List.of(old, later));
        assertEquals(2, history.memberships().size());
        assertEquals(KnowledgeState.CONFLICTING, history.memberships().getLast().relationship().state());
        assertEquals(DateWindow.Relation.UNKNOWN, later.validity().at(end));
        assertThrows(IllegalArgumentException.class, () -> new FamilyHistory(history.familyId(), List.of(old, old)));
    }

    @Test
    void successionRetainsMultipleInterestsAndSeparateDates() {
        var parcel = new ParcelId(UUID.randomUUID());
        var first = new LandInterest(new InterestId(UUID.randomUUID()), parcel,
                Fact.known(new PersonId(UUID.randomUUID()), List.of("a")),
                Fact.known(end, List.of("record")), List.of("record"), window,
                Optional.of(new VersionReference("interest-a", "1")));
        var second = new LandInterest(new InterestId(UUID.randomUUID()), parcel,
                Fact.known(new PersonId(UUID.randomUUID()), List.of("b")),
                Fact.known(end, List.of("record")), List.of("record"), window, Optional.empty());
        var details = new OwnershipEvent.Details(new VersionReference("event", "1"),
                Fact.known(end, List.of("record")), Fact.unresolved(KnowledgeState.UNAVAILABLE, List.of()),
                List.of(new OwnershipEvent.InterestLink(first.id(), OwnershipEvent.Role.POST_EVENT),
                        new OwnershipEvent.InterestLink(second.id(), OwnershipEvent.Role.POST_EVENT)),
                Fact.unresolved(KnowledgeState.CONFLICTING, List.of("a", "b")));
        var event = new OwnershipEvent(Fact.known(OwnershipEvent.Type.DEATH_SUCCESSION, List.of("a")),
                Fact.known(start, List.of("a")), List.of(first.id(), second.id()), Optional.of(details));
        assertNotEquals(event.eventDate().value(), details.recordEntryDate().value());
        assertTrue(details.operationalDate().value().isEmpty());
        assertEquals(2, event.interests().size());
        assertEquals(DateWindow.Relation.OUTSIDE, first.validity().at(end.plusDays(1)));
        assertThrows(IllegalArgumentException.class, () -> new OwnershipEvent(event.type(), event.eventDate(),
                List.of(first.id()), Optional.of(details)));
    }

    @Test
    void paymentAndTechnicalReportsDoNotProduceEligibility() {
        var failed = Fact.known("source-reported failure", List.of("payment-record"));
        var observations = new SchemeObservations(
                List.of(new SchemeObservations.Administrative(SchemeObservations.AdministrativeTopic.SCHEME_E_KYC,
                        Fact.known("reported complete", List.of("check")))),
                List.of(new SchemeObservations.Payment(SchemeObservations.PaymentTopic.TRANSACTION, failed)),
                List.of(new SchemeObservations.Technical(SchemeObservations.TechnicalTopic.NPCI_MAPPER,
                        Fact.unresolved(KnowledgeState.NOT_PROVIDED, List.of()))));
        assertEquals(failed, observations.payment().getFirst().reportedStatus());
        assertTrue(observations.technical().getFirst().reportedStatus().value().isEmpty());
        assertNotEquals(EligibilityOutcome.INSUFFICIENT_EVIDENCE, EligibilityOutcome.INELIGIBLE);
        assertEquals(5, EligibilityOutcome.values().length);
    }

    @Test
    void assessmentContextPinsVersionsWithoutPersistingOrDeciding() {
        var version = new VersionReference("case", "1");
        var context = new AssessmentContext(version, List.of(), List.of(), List.of(version), List.of(),
                end, "test jurisdiction", "test scope", new VersionReference("release", "1"),
                "evaluator-test", "normalizer-test", List.of("source"), Optional.empty());
        assertEquals(version, context.caseVersion());
        assertThrows(UnsupportedOperationException.class, () -> context.factVersions().clear());
        assertThrows(IllegalArgumentException.class, () -> new VersionReference("case", " "));
    }
}

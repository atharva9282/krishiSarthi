package com.krishisaarthi.backend.schemes.pmkisan.domain;

import java.util.List;
import java.util.Objects;

/** Independent source observations. Labels are local topics, not government status codes. */
public record SchemeObservations(List<Administrative> administrative, List<Payment> payment,
                                 List<Technical> technical) {
    public SchemeObservations {
        administrative = List.copyOf(administrative);
        payment = List.copyOf(payment);
        technical = List.copyOf(technical);
    }

    public record Administrative(AdministrativeTopic topic, Fact<String> reportedStatus) {
        public Administrative {
            Objects.requireNonNull(topic, "topic");
            Objects.requireNonNull(reportedStatus, "reportedStatus");
        }
    }
    public record Payment(PaymentTopic topic, Fact<String> reportedStatus) {
        public Payment {
            Objects.requireNonNull(topic, "topic");
            Objects.requireNonNull(reportedStatus, "reportedStatus");
        }
    }
    public record Technical(TechnicalTopic topic, Fact<String> reportedStatus) {
        public Technical {
            Objects.requireNonNull(topic, "topic");
            Objects.requireNonNull(reportedStatus, "reportedStatus");
        }
    }
    public enum AdministrativeTopic { REGISTRATION, LAND_VERIFICATION, SCHEME_E_KYC, IDENTITY_CHECK }
    public enum PaymentTopic { FTO, PROCESSING, TRANSACTION, ACCOUNT_CREDIT, RECOVERY }
    public enum TechnicalTopic { BANK_CBS_LINK, NPCI_MAPPER, APBS_ROUTING, FILE_RESPONSE }
}

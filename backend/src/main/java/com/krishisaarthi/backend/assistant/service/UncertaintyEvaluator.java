package com.krishisaarthi.backend.assistant.service;

import com.krishisaarthi.backend.knowledge.model.Language;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;

/**
 * Performs deterministic checks for clarification needs, case-specific escalation,
 * and safe localized fallback messages across English, Hindi, and Marathi.
 */
@Service
public class UncertaintyEvaluator {

    private static final List<String> ESCALATION_KEYWORDS = List.of(
            // English case-specific / high-risk triggers
            "my claim", "claim rejected", "claim dispute", "my payment", "installment not received",
            "payment failed", "my account", "bank account", "aadhaar", "ekyc", "e-kyc",
            "rejected application", "legal", "court", "poison", "poisoning", "emergency",
            "overdose", "exact dosage for my field",
            // Hindi triggers
            "मेरा क्लेम", "दावा खारिज", "किस्त नहीं आई", "भुगतान नहीं", "बैंक खाता",
            "आधार", "ई-केवाईसी", "जहर", "विषाक्तता", "आपातकाल",
            // Marathi triggers
            "माझा क्लेम", "दावा फेटाळला", "हप्ता आला नाही", "बँक खाते",
            "आधार", "ई-केवायसी", "विषबाधा", "तातडीची"
    );

    private static final List<String> KNOWN_TOPIC_HINTS = List.of(
            "pmfby", "pm-kisan", "pmkisan", "icar", "imd", "fasal bima",
            "wheat", "rice", "paddy", "cotton", "soybean", "sugarcane", "maize", "onion", "tomato",
            "monsoon", "rainfall", "rain", "weather", "drought", "irrigation", "soil", "fertilizer",
            "insurance", "premium", "claim", "installment", "subsidy", "eligibility", "deadline",
            "pest", "disease", "fungus", "bollworm", "blight", "sowing", "harvest", "rotation",
            "कापूस", "भात", "गहू", "सोयाबीन", "ऊस", "कांदा", "विमा", "हप्ता", "पाऊस", "हवामान",
            "रोग", "कीड", "फवारणी", "बोंडअळी",
            "कपास", "धान", "गेहूं", "सोयाबीन", "गन्ना", "प्याज", "बीमा", "किस्त", "बारिश", "मौसम",
            "रोग", "कीट", "छिड़काव", "फसल"
    );

    public boolean requiresCaseSpecificEscalation(String question) {
        if (question == null || question.isBlank()) {
            return false;
        }
        String normalized = question.toLowerCase(Locale.ROOT);
        for (String keyword : ESCALATION_KEYWORDS) {
            if (normalized.contains(keyword.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    public boolean needsClarification(String question) {
        if (question == null || question.isBlank()) {
            return true;
        }
        String normalized = question.strip().toLowerCase(Locale.ROOT);
        String[] words = normalized.split("\\s+");
        if (words.length <= 2) {
            return true;
        }
        boolean mentionsSpecificTopic = KNOWN_TOPIC_HINTS.stream()
                .anyMatch(normalized::contains);
        return !mentionsSpecificTopic && words.length < 5;
    }

    public String noEvidenceMessage(Language language, boolean clarify, boolean escalate) {
        return switch (language) {
            case MARATHI -> buildMarathiNoEvidence(clarify, escalate);
            case HINDI -> buildHindiNoEvidence(clarify, escalate);
            case ENGLISH -> buildEnglishNoEvidence(clarify, escalate);
        };
    }

    public String insufficientEvidenceMessage(Language language) {
        return switch (language) {
            case MARATHI -> "सध्या उपलब्ध असलेल्या प्रमाणित दस्तऐवजांमध्ये या प्रश्नासाठी पुरेशी अधिकृत माहिती आढळली नाही. "
                    + "कृपया अचूक मार्गदर्शनासाठी आपल्या स्थानिक कृषी अधिकारी किंवा कृषी विज्ञान केंद्राशी (KVK) संपर्क साधा.";
            case HINDI -> "वर्तमान में उपलब्ध प्रमाणित दस्तावेज़ों में इस प्रश्न के लिए पर्याप्त आधिकारिक जानकारी नहीं मिली। "
                    + "सटीक मार्गदर्शन के लिए कृपया अपने स्थानीय कृषि अधिकारी या कृषि विज्ञान केंद्र (KVK) से संपर्क करें।";
            case ENGLISH -> "The currently indexed verified official documents do not contain enough information "
                    + "to answer this question reliably. Please consult your local agricultural officer or "
                    + "Krishi Vigyan Kendra (KVK) for verified guidance.";
        };
    }

    public String escalationSuffix(Language language) {
        return switch (language) {
            case MARATHI -> "वैयक्तिक प्रकरण, खाते, दावा किंवा तातडीच्या निर्णयासाठी कृपया आपल्या स्थानिक कृषी अधिकारी, "
                    + "कृषी विज्ञान केंद्र (KVK) किंवा संबंधित अधिकृत हेल्पलाइनशी संपर्क साधा.";
            case HINDI -> "व्यक्तिगत मामले, खाते, दावे या आपातकालीन निर्णय के लिए कृपया अपने स्थानीय कृषि अधिकारी, "
                    + "कृषि विज्ञान केंद्र (KVK) या संबंधित आधिकारिक हेल्पलाइन से संपर्क करें।";
            case ENGLISH -> "For case-specific decisions, account or claim issues, or emergencies, please contact "
                    + "your local agricultural officer, Krishi Vigyan Kendra (KVK), or the official scheme helpline.";
        };
    }

    private String buildEnglishNoEvidence(boolean clarify, boolean escalate) {
        StringBuilder message = new StringBuilder(
                "I could not find verified information matching your question in the currently indexed "
                        + "official documents (ICAR, IMD, PM-KISAN, PMFBY)."
        );
        if (clarify) {
            message.append(" Please share more details such as the crop name, scheme name, district/state, or specific issue.");
        }
        if (escalate) {
            message.append(" ").append(escalationSuffix(Language.ENGLISH));
        }
        return message.toString();
    }

    private String buildHindiNoEvidence(boolean clarify, boolean escalate) {
        StringBuilder message = new StringBuilder(
                "वर्तमान में उपलब्ध प्रमाणित आधिकारिक दस्तावेज़ों (ICAR, IMD, PM-KISAN, PMFBY) में "
                        + "आपके प्रश्न से संबंधित सत्यापित जानकारी नहीं मिली।"
        );
        if (clarify) {
            message.append(" कृपया फसल का नाम, योजना का नाम, जिला/राज्य या अपनी समस्या का स्पष्ट विवरण दें।");
        }
        if (escalate) {
            message.append(" ").append(escalationSuffix(Language.HINDI));
        }
        return message.toString();
    }

    private String buildMarathiNoEvidence(boolean clarify, boolean escalate) {
        StringBuilder message = new StringBuilder(
                "सध्या उपलब्ध असलेल्या प्रमाणित अधिकृत दस्तऐवजांमध्ये (ICAR, IMD, PM-KISAN, PMFBY) "
                        + "तुमच्या प्रश्नाशी संबंधित सत्यापित माहिती आढळली नाही."
        );
        if (clarify) {
            message.append(" कृपया पिकाचे नाव, योजनेचे नाव, जिल्हा/राज्य किंवा समस्येचा अधिक तपशील द्या.");
        }
        if (escalate) {
            message.append(" ").append(escalationSuffix(Language.MARATHI));
        }
        return message.toString();
    }
}

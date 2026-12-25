package com.krishisaarthi.backend.assistant.service;

import com.krishisaarthi.backend.knowledge.model.Language;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Resolves the response language for a farmer's question without modifying or translating
 * the original query text.
 */
@Service
public class LanguageDetectionService {

    private static final List<String> MARATHI_MARKERS = List.of(
            "आहे", "आहेत", "नाही", "काय", "कसे", "कधी", "कोणती", "मिळेल",
            "सांगा", "माझ्या", "पीक", "शेती", "कापूस", "विमा", "साठी",
            "मध्ये", "होईल", "करावे", "फवारणी", "शेतकरी", "हवामान", "पाऊस"
    );

    private static final List<String> HINDI_MARKERS = List.of(
            "है", "हैं", "नहीं", "क्या", "कैसे", "कब", "कौनसी", "मिलेगा",
            "बताएं", "बताइए", "मेरे", "मेरी", "फसल", "खेती", "बीमा",
            "के लिए", "में", "होगा", "करें", "छिड़काव", "किसान", "मौसम", "बारिश"
    );

    /**
     * Resolves the target {@link Language} using an explicit override if provided,
     * otherwise detecting it deterministically from the question text.
     */
    public Language resolveLanguage(String question, String requestedLanguage) {
        if (requestedLanguage != null && !requestedLanguage.isBlank()) {
            return Language.fromCodeOrName(requestedLanguage);
        }
        return detectLanguage(question);
    }

    /**
     * Detects Marathi, Hindi, or English from Unicode script and common lexical markers.
     */
    public Language detectLanguage(String question) {
        if (question == null || question.isBlank()) {
            return Language.ENGLISH;
        }

        boolean hasDevanagari = question.codePoints()
                .anyMatch(cp -> cp >= 0x0900 && cp <= 0x097F);
        if (!hasDevanagari) {
            return Language.ENGLISH;
        }

        // 'ळ' (U+0933) is standard in Marathi and rare in modern Hindi
        if (question.indexOf('\u0933') >= 0) {
            return Language.MARATHI;
        }

        int marathiScore = countMarkerMatches(question, MARATHI_MARKERS);
        int hindiScore = countMarkerMatches(question, HINDI_MARKERS);

        if (marathiScore > hindiScore) {
            return Language.MARATHI;
        }
        return Language.HINDI;
    }

    private int countMarkerMatches(String text, List<String> markers) {
        int score = 0;
        for (String marker : markers) {
            if (text.contains(marker)) {
                score++;
            }
        }
        return score;
    }
}

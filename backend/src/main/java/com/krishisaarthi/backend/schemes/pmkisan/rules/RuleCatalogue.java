package com.krishisaarthi.backend.schemes.pmkisan.rules;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/** Loads the reviewed research index as metadata. No rules are evaluated or activated. */
public final class RuleCatalogue {
    private static final String ROOT = "/pmkisan/";
    private static final Pattern SOURCE_KEY = Pattern.compile("[A-E]-S\\d+");
    private final Map<RuleId, RuleDefinition> definitions;

    public RuleCatalogue(List<RuleDefinition> rules) {
        Map<RuleId, RuleDefinition> byId = new LinkedHashMap<>();
        Set<String> originalIds = new HashSet<>();
        for (RuleDefinition rule : rules) {
            if (byId.putIfAbsent(rule.id(), rule) != null || !originalIds.add(rule.originalId())) {
                throw new IllegalArgumentException("Duplicate rule identifier: " + rule.id().value());
            }
        }
        definitions = Collections.unmodifiableMap(byId);
    }

    public static RuleCatalogue load() {
        Map<String, SourceDocument> sources = new LinkedHashMap<>();
        for (String[] row : rows("sources.tsv", 3)) {
            SourceDocument source = new SourceDocument(row[0], row[1], row[2]);
            if (sources.putIfAbsent(source.key(), source) != null) {
                throw new IllegalStateException("Duplicate source: " + source.key());
            }
        }
        List<RuleDefinition> rules = new ArrayList<>();
        for (String[] row : rows("rules.tsv", 10)) {
            Set<FactKey> inputs = new LinkedHashSet<>();
            for (String input : row[5].split(",")) {
                if (!inputs.add(FactKey.valueOf(input))) throw new IllegalStateException("Duplicate input");
            }
            List<SourceDocument> references = new ArrayList<>();
            List<RuleSourceReference> citations = new ArrayList<>();
            var matcher = SOURCE_KEY.matcher(row[6]);
            Set<String> seen = new HashSet<>();
            List<Integer> starts = new ArrayList<>();
            List<String> keys = new ArrayList<>();
            while (matcher.find()) {
                starts.add(matcher.start());
                keys.add(matcher.group());
            }
            for (int i = 0; i < keys.size(); i++) {
                String key = keys.get(i);
                SourceDocument source = sources.get(key);
                if (source == null) throw new IllegalStateException("Unknown source: " + key);
                if (!seen.add(key)) throw new IllegalStateException("Repeated source key: " + key);
                references.add(source);
                int end = i + 1 < starts.size() ? starts.get(i + 1) : row[6].length();
                String locator = row[6].substring(starts.get(i) + key.length(), end)
                        .split("; Batch E", 2)[0].strip().replaceFirst(";\\s*$", "").strip();
                citations.add(new RuleSourceReference(source, locator.isEmpty() ? Optional.empty() : Optional.of(locator)));
            }
            rules.add(new RuleDefinition(new RuleId(row[0]), row[1], row[2],
                    RuleCategory.valueOf(row[3]), RuleDimension.valueOf(row[4]), inputs, references,
                    row[6], row[7], row[8], row[9], "research-1", RuleGovernance.draft(), citations));
        }
        RuleCatalogue catalogue = new RuleCatalogue(rules);
        for (int i = 1; i <= rules.size(); i++) {
            if (!catalogue.definitions.containsKey(new RuleId("PMK-MASTER-%03d".formatted(i)))) {
                throw new IllegalStateException("Master rule IDs must be contiguous");
            }
        }
        return catalogue;
    }

    public List<RuleDefinition> all() { return List.copyOf(definitions.values()); }

    public Optional<RuleDefinition> find(RuleId id) {
        return Optional.ofNullable(definitions.get(id));
    }

    private static List<String[]> rows(String name, int columns) {
        InputStream stream = RuleCatalogue.class.getResourceAsStream(ROOT + name);
        if (stream == null) throw new IllegalStateException("Missing catalogue resource: " + name);
        try (var reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            List<String[]> rows = new ArrayList<>();
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank() || line.startsWith("#")) continue;
                String[] row = line.split("\\t", -1);
                if (row.length != columns) throw new IllegalStateException("Invalid row in " + name);
                rows.add(row);
            }
            return rows;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}

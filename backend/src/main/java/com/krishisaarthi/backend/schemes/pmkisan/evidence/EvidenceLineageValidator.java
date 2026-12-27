package com.krishisaarthi.backend.schemes.pmkisan.evidence;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Deterministically reports structural issues in supplied lineage without resolving conflicts. */
public final class EvidenceLineageValidator {
    private EvidenceLineageValidator() { }

    public static List<EvidenceLineageIssue> inspect(Collection<EvidenceObservation> observations) {
        Objects.requireNonNull(observations, "observations");
        Map<String, EvidenceObservation> byId = new HashMap<>();
        List<EvidenceLineageIssue> issues = new ArrayList<>();
        for (EvidenceObservation observation : observations) {
            Objects.requireNonNull(observation, "observation");
            String id = observation.id().value();
            if (byId.putIfAbsent(id, observation) != null) {
                issues.add(issue(EvidenceLineageIssue.Type.DUPLICATE_OBSERVATION_ID, id, id,
                        "Input contains the same observation ID more than once"));
            }
        }
        Map<String, Set<String>> graph = new HashMap<>();
        Map<String, Map<String, Set<String>>> claims = new HashMap<>();
        for (EvidenceObservation observation : byId.values()) {
            String current = observation.id().value();
            for (EvidenceSupersession relation : observation.supersessionClaims()) {
                String predecessor = relation.predecessorId().value();
                if (!byId.containsKey(predecessor)) {
                    issues.add(issue(EvidenceLineageIssue.Type.PREDECESSOR_NOT_IN_INPUT, current, predecessor,
                            "Claim references a predecessor absent from the supplied observations"));
                }
                claims.computeIfAbsent(predecessor, ignored -> new HashMap<>())
                        .computeIfAbsent(relation.status().name(), ignored -> new HashSet<>()).add(current);
                if (relation.status() == SupersessionStatus.RECORDED) {
                    graph.computeIfAbsent(current, ignored -> new HashSet<>()).add(predecessor);
                }
            }
        }
        claims.forEach((predecessor, statuses) -> {
            if (statuses.size() > 1) {
                issues.add(issue(EvidenceLineageIssue.Type.CONFLICTING_CLAIMS, predecessor, predecessor,
                        "Different relationship statuses claim supersession of this predecessor"));
            }
        });
        Set<String> visited = new HashSet<>();
        Set<String> active = new HashSet<>();
        Set<String> cycleKeys = new HashSet<>();
        for (String id : new java.util.TreeSet<>(byId.keySet())) {
            findCycles(id, graph, visited, active, cycleKeys, issues);
        }
        return issues.stream().distinct().sorted(Comparator.comparing((EvidenceLineageIssue i) -> i.type().name())
                .thenComparing(EvidenceLineageIssue::observationId).thenComparing(EvidenceLineageIssue::relatedId)
                .thenComparing(EvidenceLineageIssue::detail)).toList();
    }

    private static void findCycles(String id, Map<String, Set<String>> graph, Set<String> visited,
            Set<String> active, Set<String> emitted, List<EvidenceLineageIssue> issues) {
        if (active.contains(id)) {
            if (emitted.add(id)) issues.add(issue(EvidenceLineageIssue.Type.CYCLE, id, id,
                    "Recorded supersession relationships contain a cycle"));
            return;
        }
        if (!visited.add(id)) return;
        active.add(id);
        for (String next : new java.util.TreeSet<>(graph.getOrDefault(id, Set.of()))) {
            findCycles(next, graph, visited, active, emitted, issues);
        }
        active.remove(id);
    }

    private static EvidenceLineageIssue issue(EvidenceLineageIssue.Type type, String id, String related, String detail) {
        return new EvidenceLineageIssue(type, id, related, detail);
    }
}

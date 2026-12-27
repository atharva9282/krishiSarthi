package com.krishisaarthi.backend.schemes.pmkisan.evidence;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/** Iteratively reports structural issues in supplied lineage without resolving or ranking claims. */
public final class EvidenceLineageValidator {
    private EvidenceLineageValidator() { }

    public static List<EvidenceLineageIssue> inspect(Collection<EvidenceObservation> observations) {
        Objects.requireNonNull(observations, "observations");
        List<EvidenceObservation> input = observations.stream()
                .map(o -> Objects.requireNonNull(o, "observation")).toList();
        Map<String, EvidenceObservation> byId = new TreeMap<>();
        List<EvidenceLineageIssue> issues = new ArrayList<>();
        for (EvidenceObservation observation : input) {
            String id = observation.id().value();
            if (byId.putIfAbsent(id, observation) != null) {
                issues.add(issue(EvidenceLineageIssue.Type.DUPLICATE_OBSERVATION_ID, id, id,
                        "Input contains the same observation ID more than once"));
            }
        }

        Map<String, RelationshipClaim> relationshipById = new HashMap<>();
        for (EvidenceObservation successor : input) {
            for (EvidenceSupersession relation : successor.supersessionClaims()) {
                String successorId = successor.id().value();
                String predecessorId = relation.predecessorId().value();
                RelationshipClaim claim = new RelationshipClaim(successorId, predecessorId, relation);
                RelationshipClaim first = relationshipById.putIfAbsent(relation.relationshipId(), claim);
                if (first != null) {
                    issues.add(issue(EvidenceLineageIssue.Type.DUPLICATE_RELATIONSHIP_ID, successorId, first.successorId(),
                            "Relationship ID is repeated in the supplied collection"));
                    if (!first.successorId().equals(successorId) || !first.predecessorId().equals(predecessorId)) {
                        issues.add(issue(EvidenceLineageIssue.Type.RELATIONSHIP_IDENTITY_MISMATCH, successorId,
                                predecessorId, "One relationship ID is associated with different endpoints"));
                    } else if (sameInstant(first.relation().recordedAt(), relation.recordedAt())
                            && !sameClaim(first.relation(), relation)) {
                        issues.add(issue(EvidenceLineageIssue.Type.CONFLICTING_CLAIMS, successorId, predecessorId,
                                "One relationship ID has different claims at the same recorded time"));
                    }
                }
            }
        }

        Map<String, Set<String>> graph = new TreeMap<>();
        for (EvidenceObservation successor : byId.values()) {
            String successorId = successor.id().value();
            for (EvidenceSupersession relation : successor.supersessionClaims()) {
                String predecessorId = relation.predecessorId().value();
                EvidenceObservation predecessor = byId.get(predecessorId);
                if (predecessor == null) {
                    issues.add(issue(EvidenceLineageIssue.Type.PREDECESSOR_NOT_IN_INPUT, successorId, predecessorId,
                            "Claim references a predecessor absent from the supplied observations"));
                } else if (!successor.subject().equals(predecessor.subject())) {
                    issues.add(issue(EvidenceLineageIssue.Type.CROSS_SUBJECT_RELATIONSHIP, successorId, predecessorId,
                            "Lineage crosses subject references; scope is unresolved and the edge is retained"));
                }
                if (relation.status() == SupersessionStatus.RECORDED && predecessor != null) {
                    graph.computeIfAbsent(successorId, ignored -> new TreeSet<>()).add(predecessorId);
                }
            }
        }
        issues.addAll(findRecordedCycles(graph, byId.keySet()));
        return issues.stream().distinct().sorted(Comparator.comparing((EvidenceLineageIssue i) -> i.type().name())
                .thenComparing(EvidenceLineageIssue::observationId).thenComparing(EvidenceLineageIssue::relatedId)
                .thenComparing(EvidenceLineageIssue::detail)).toList();
    }

    /** Iterative DFS is O(V + E) after deterministic vertex/adjacency sorting, with O(V + E) memory. */
    private static List<EvidenceLineageIssue> findRecordedCycles(Map<String, Set<String>> graph, Set<String> allIds) {
        Map<String, List<String>> adjacency = new TreeMap<>();
        for (String id : allIds) {
            adjacency.put(id, List.copyOf(graph.getOrDefault(id, Set.of())));
        }
        Map<String, Byte> state = new HashMap<>(); // 0/unseen, 1/on current stack, 2/complete
        Map<String, Integer> nextNeighbor = new HashMap<>();
        List<EvidenceLineageIssue> issues = new ArrayList<>();
        ArrayDeque<String> stack = new ArrayDeque<>();
        for (String root : new TreeSet<>(allIds)) {
            if (state.getOrDefault(root, (byte) 0) != 0) continue;
            state.put(root, (byte) 1);
            nextNeighbor.put(root, 0);
            stack.push(root);
            while (!stack.isEmpty()) {
                String current = stack.peek();
                List<String> neighbors = adjacency.getOrDefault(current, List.of());
                int index = nextNeighbor.getOrDefault(current, 0);
                if (index >= neighbors.size()) {
                    stack.pop();
                    state.put(current, (byte) 2);
                    nextNeighbor.remove(current);
                    continue;
                }
                String next = neighbors.get(index);
                nextNeighbor.put(current, index + 1);
                byte nextState = state.getOrDefault(next, (byte) 0);
                if (nextState == 0) {
                    state.put(next, (byte) 1);
                    nextNeighbor.put(next, 0);
                    stack.push(next);
                } else if (nextState == 1) {
                    issues.add(issue(EvidenceLineageIssue.Type.CYCLE, current, next,
                            "Recorded supersession edge points to an active ancestor"));
                }
            }
        }
        return issues;
    }

    private static boolean sameInstant(Instant left, Instant right) {
        return left.equals(right);
    }

    private static boolean sameClaim(EvidenceSupersession left, EvidenceSupersession right) {
        return left.predecessorId().equals(right.predecessorId()) && left.status() == right.status()
                && left.correctionCategory() == right.correctionCategory() && left.reason().equals(right.reason())
                && left.recordedAt().equals(right.recordedAt())
                && left.actorOrProcessReference().equals(right.actorOrProcessReference());
    }

    private static EvidenceLineageIssue issue(EvidenceLineageIssue.Type type, String id, String related, String detail) {
        return new EvidenceLineageIssue(type, id, related, detail);
    }

    private record RelationshipClaim(String successorId, String predecessorId, EvidenceSupersession relation) { }
}

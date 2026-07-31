package com.ksbro.gtceucratesorter.craftingstation;

import java.util.ArrayList;
import java.util.List;

final class CraftingStationDestinationOrder {

    private CraftingStationDestinationOrder() {}

    static <T> Plan<T> create(List<Candidate<T>> candidates) {
        List<T> matchingFilters = new ArrayList<>();
        T preferredFilter = null;
        List<T> unrestricted = new ArrayList<>();
        T preferredUnrestricted = null;

        for (Candidate<T> candidate : candidates) {
            if (candidate.filtered()) {
                if (candidate.preferred()) {
                    preferredFilter = candidate.target();
                } else {
                    matchingFilters.add(candidate.target());
                }
            } else if (candidate.preferred()) {
                preferredUnrestricted = candidate.target();
            } else {
                unrestricted.add(candidate.target());
            }
        }

        if (preferredFilter != null) {
            matchingFilters.add(0, preferredFilter);
        }
        if (!matchingFilters.isEmpty()) {
            return new Plan<>(List.copyOf(matchingFilters), List.of());
        }

        List<T> prioritized = preferredUnrestricted == null
                ? List.of()
                : List.of(preferredUnrestricted);
        return new Plan<>(prioritized, List.copyOf(unrestricted));
    }

    record Candidate<T>(T target, boolean filtered, boolean preferred) {}

    record Plan<T>(List<T> prioritized, List<T> fallback) {}
}

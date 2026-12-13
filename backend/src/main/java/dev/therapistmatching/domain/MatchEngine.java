package dev.therapistmatching.domain;

import dev.therapistmatching.domain.Profiles.ClientNeeds;
import dev.therapistmatching.domain.Profiles.Provider;
import dev.therapistmatching.domain.Profiles.TimeWindow;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

/**
 * Deterministic matching in two steps: hard requirements exclude, then weighted factors rank.
 *
 * <p>A factor the client expressed no preference on is left out and the remaining weights are
 * rescaled, so silence neither rewards nor penalises a provider.
 */
public final class MatchEngine {

    public enum Exclusion {
        NOT_ACCEPTING_CLIENTS,
        NOT_LICENSED_IN_REGION,
        NO_RELEVANT_SPECIALTY,
        NO_SHARED_LANGUAGE,
        NO_SHARED_FORMAT,
        NO_USABLE_TIME,
        NOT_AFFORDABLE
    }

    public enum Factor {
        CONCERNS(0.60),
        APPROACH(0.25),
        SCHEDULE(0.15);

        final double weight;

        Factor(double weight) {
            this.weight = weight;
        }
    }

    /** {@code contribution} values add up to the match score. */
    public record FactorScore(Factor factor, double value, double weight, double contribution, String reason) {}

    public record Match(UUID providerId, String displayName, double score, List<FactorScore> factors) {}

    public record Result(List<Match> matches, Map<Exclusion, Integer> excluded) {}

    /** Number of distinct bookable slots at which the schedule factor is considered full. */
    private static final int AMPLE_SLOTS = 4;

    public Result match(ClientNeeds needs, Collection<Provider> providers, int limit) {
        if (limit < 1) {
            throw new IllegalArgumentException("limit must be positive");
        }
        Map<Exclusion, Integer> excluded = new EnumMap<>(Exclusion.class);
        List<Match> matches = new ArrayList<>();
        for (Provider provider : providers) {
            List<Exclusion> reasons = exclusions(needs, provider);
            if (reasons.isEmpty()) {
                matches.add(score(needs, provider));
            } else {
                reasons.forEach(reason -> excluded.merge(reason, 1, Integer::sum));
            }
        }
        matches.sort(Comparator.comparingDouble(Match::score).reversed().thenComparing(Match::providerId));
        return new Result(
                List.copyOf(matches.subList(0, Math.min(limit, matches.size()))),
                Collections.unmodifiableMap(excluded));
    }

    /** Every failed requirement, not just the first, so an empty result can be explained. */
    public List<Exclusion> exclusions(ClientNeeds needs, Provider provider) {
        List<Exclusion> reasons = new ArrayList<>();
        if (!provider.acceptingClients()) {
            reasons.add(Exclusion.NOT_ACCEPTING_CLIENTS);
        }
        if (needs.licenseRegion() != null && !provider.licenseRegions().contains(needs.licenseRegion())) {
            reasons.add(Exclusion.NOT_LICENSED_IN_REGION);
        }
        if (unmet(needs.concerns(), provider.specialties())) {
            reasons.add(Exclusion.NO_RELEVANT_SPECIALTY);
        }
        if (unmet(needs.languages(), provider.languages())) {
            reasons.add(Exclusion.NO_SHARED_LANGUAGE);
        }
        if (unmet(needs.formats(), provider.formats())) {
            reasons.add(Exclusion.NO_SHARED_FORMAT);
        }
        if (!needs.availability().isEmpty() && slots(needs, provider) == 0) {
            reasons.add(Exclusion.NO_USABLE_TIME);
        }
        if (!affordable(needs, provider)) {
            reasons.add(Exclusion.NOT_AFFORDABLE);
        }
        return reasons;
    }

    private static boolean affordable(ClientNeeds needs, Provider provider) {
        boolean insured = needs.insurance() != null && provider.acceptedInsurance().contains(needs.insurance());
        if (insured) {
            return true;
        }
        if (needs.maxFee() != null) {
            return provider.fee() <= needs.maxFee();
        }
        return needs.insurance() == null;
    }

    private static Match score(ClientNeeds needs, Provider provider) {
        Map<Factor, Double> values = new EnumMap<>(Factor.class);
        Map<Factor, String> reasons = new EnumMap<>(Factor.class);
        coverage(Factor.CONCERNS, needs.concerns(), provider.specialties(), values, reasons);
        coverage(Factor.APPROACH, needs.preferredApproaches(), provider.approaches(), values, reasons);
        if (!needs.availability().isEmpty()) {
            int slots = slots(needs, provider);
            values.put(Factor.SCHEDULE, Math.min(1.0, (double) slots / AMPLE_SLOTS));
            reasons.put(Factor.SCHEDULE, slots + (slots == 1 ? " session time" : " session times") + " in common each week");
        }
        double totalWeight = values.keySet().stream().mapToDouble(f -> f.weight).sum();
        List<FactorScore> factors = new ArrayList<>();
        double score = 0;
        for (Map.Entry<Factor, Double> entry : values.entrySet()) {
            double weight = entry.getKey().weight / totalWeight;
            double contribution = weight * entry.getValue();
            score += contribution;
            factors.add(new FactorScore(
                    entry.getKey(), entry.getValue(), weight, contribution, reasons.get(entry.getKey())));
        }
        return new Match(provider.id(), provider.displayName(), score, List.copyOf(factors));
    }

    private static void coverage(
            Factor factor,
            Set<String> wanted,
            Set<String> offered,
            Map<Factor, Double> values,
            Map<Factor, String> reasons) {
        if (wanted.isEmpty()) {
            return;
        }
        Set<String> shared = new TreeSet<>(wanted);
        shared.retainAll(offered);
        values.put(factor, (double) shared.size() / wanted.size());
        String names = shared.isEmpty() ? "" : ": " + String.join(", ", shared);
        reasons.put(factor, "covers " + shared.size() + " of " + wanted.size() + names);
    }

    private static int slots(ClientNeeds needs, Provider provider) {
        int slots = 0;
        for (TimeWindow wanted : needs.availability()) {
            for (TimeWindow offered : provider.availability()) {
                slots += wanted.overlapMinutes(offered) / needs.sessionMinutes();
            }
        }
        return slots;
    }

    private static boolean unmet(Set<?> wanted, Set<?> offered) {
        return !wanted.isEmpty() && Collections.disjoint(wanted, offered);
    }
}

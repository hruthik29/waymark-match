package dev.therapistmatching.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import dev.therapistmatching.domain.MatchEngine.Exclusion;
import dev.therapistmatching.domain.MatchEngine.Factor;
import dev.therapistmatching.domain.MatchEngine.FactorScore;
import dev.therapistmatching.domain.MatchEngine.Match;
import dev.therapistmatching.domain.Profiles.ClientNeeds;
import dev.therapistmatching.domain.Profiles.Provider;
import dev.therapistmatching.domain.Profiles.SessionFormat;
import dev.therapistmatching.domain.Profiles.TimeWindow;
import java.time.DayOfWeek;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class MatchEngineTest {

    private final MatchEngine engine = new MatchEngine();
    private static final TimeWindow MONDAY_9_TO_11 = new TimeWindow(DayOfWeek.MONDAY, 540, 660);

    private static Provider provider(int id, Set<String> specialties, int fee) {
        return new Provider(
                new UUID(0, id), "Provider " + id, specialties, Set.of("cbt"), Set.of("en"),
                Set.of(SessionFormat.VIDEO), Set.of(MONDAY_9_TO_11), Set.of("acme"), Set.of("NC"), fee, true);
    }

    private static ClientNeeds needs(Set<String> concerns, Set<TimeWindow> availability, String insurance, Integer maxFee) {
        return new ClientNeeds(
                concerns, Set.of("en"), Set.of(SessionFormat.VIDEO), availability, Set.of(), insurance, maxFee, "NC", 60);
    }

    @Test
    void ranksByConcernCoverageAndExplainsTheScore() {
        ClientNeeds needs = needs(Set.of("anxiety", "grief"), Set.of(MONDAY_9_TO_11), null, null);
        List<Match> matches = engine.match(
                        needs, List.of(provider(1, Set.of("anxiety"), 100), provider(2, Set.of("anxiety", "grief"), 100)), 10)
                .matches();

        assertThat(matches).extracting(Match::providerId).containsExactly(new UUID(0, 2), new UUID(0, 1));
        for (Match match : matches) {
            double sum = match.factors().stream().mapToDouble(FactorScore::contribution).sum();
            assertThat(sum).isCloseTo(match.score(), within(1e-9));
        }
        assertThat(matches.get(1).factors().getFirst().reason()).isEqualTo("covers 1 of 2: anxiety");
    }

    @Test
    void unstatedPreferencesDoNotAffectTheScore() {
        ClientNeeds needs = needs(Set.of("anxiety"), Set.of(), null, null);
        Match match = engine.match(needs, List.of(provider(1, Set.of("anxiety"), 100)), 1).matches().getFirst();

        assertThat(match.score()).isCloseTo(1.0, within(1e-9));
        assertThat(match.factors()).extracting(FactorScore::factor).containsExactly(Factor.CONCERNS);
    }

    @Test
    void reportsEveryFailedRequirement() {
        Provider unsuitable = new Provider(
                new UUID(0, 1), "P", Set.of(), Set.of(), Set.of("fr"), Set.of(SessionFormat.PHONE), Set.of(), Set.of(),
                Set.of("VA"), 300, false);
        MatchEngine.Result result =
                engine.match(needs(Set.of("grief"), Set.of(MONDAY_9_TO_11), "acme", 100), List.of(unsuitable), 5);

        assertThat(result.matches()).isEmpty();
        assertThat(result.excluded()).containsOnlyKeys(Exclusion.values());
    }

    @Test
    void insuranceOrBudgetMakesAProviderAffordable() {
        Provider provider = provider(1, Set.of(), 200);

        assertThat(engine.exclusions(needs(Set.of(), Set.of(), "acme", 50), provider)).isEmpty();
        assertThat(engine.exclusions(needs(Set.of(), Set.of(), "other", 250), provider)).isEmpty();
        assertThat(engine.exclusions(needs(Set.of(), Set.of(), "other", null), provider))
                .containsExactly(Exclusion.NOT_AFFORDABLE);
        assertThat(engine.exclusions(needs(Set.of(), Set.of(), null, 199), provider))
                .containsExactly(Exclusion.NOT_AFFORDABLE);
    }

    @Test
    void overlapShorterThanASessionIsNotUsable() {
        TimeWindow tooShort = new TimeWindow(DayOfWeek.MONDAY, 630, 720);
        assertThat(engine.exclusions(needs(Set.of(), Set.of(tooShort), null, null), provider(1, Set.of(), 1)))
                .containsExactly(Exclusion.NO_USABLE_TIME);
    }

    @Test
    void tiesAreBrokenDeterministicallyAndLimitIsApplied() {
        List<Provider> providers = List.of(provider(3, Set.of(), 1), provider(1, Set.of(), 1), provider(2, Set.of(), 1));
        assertThat(engine.match(needs(Set.of(), Set.of(), null, null), providers, 2).matches())
                .extracting(Match::providerId)
                .containsExactly(new UUID(0, 1), new UUID(0, 2));
    }

    @Test
    void rejectsInvalidInput() {
        assertThatThrownBy(() -> new TimeWindow(DayOfWeek.MONDAY, 600, 600)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> engine.match(needs(Set.of(), Set.of(), null, null), List.of(), 0))
                .isInstanceOf(IllegalArgumentException.class);
    }
}

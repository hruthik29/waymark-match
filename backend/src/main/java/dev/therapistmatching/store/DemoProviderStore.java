package dev.therapistmatching.store;

import static dev.therapistmatching.domain.Profiles.SessionFormat.IN_PERSON;
import static dev.therapistmatching.domain.Profiles.SessionFormat.PHONE;
import static dev.therapistmatching.domain.Profiles.SessionFormat.VIDEO;
import static java.time.DayOfWeek.FRIDAY;
import static java.time.DayOfWeek.MONDAY;
import static java.time.DayOfWeek.SATURDAY;
import static java.time.DayOfWeek.THURSDAY;
import static java.time.DayOfWeek.TUESDAY;
import static java.time.DayOfWeek.WEDNESDAY;

import dev.therapistmatching.domain.Profiles.Provider;
import dev.therapistmatching.domain.Profiles.SessionFormat;
import dev.therapistmatching.domain.Profiles.TimeWindow;
import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

/** In-memory store seeded with invented providers, for demos without a database. */
@Repository
@Profile("demo")
class DemoProviderStore implements ProviderStore {

    private final Map<UUID, Provider> providers = new ConcurrentHashMap<>();

    DemoProviderStore() {
        add(1, "Sample Provider A", Set.of("anxiety", "stress"), Set.of("cbt"), Set.of("english", "spanish"),
                Set.of(VIDEO), Set.of(at(MONDAY, 9, 12), at(WEDNESDAY, 13, 17)), Set.of("plan a"), Set.of("nc", "sc"), 120, true);
        add(2, "Sample Provider B", Set.of("grief", "depression", "anxiety"), Set.of("psychodynamic"), Set.of("english"),
                Set.of(VIDEO, IN_PERSON), Set.of(at(TUESDAY, 10, 16)), Set.of("plan a", "plan b"), Set.of("nc"), 160, true);
        add(3, "Sample Provider C", Set.of("trauma", "anxiety"), Set.of("emdr", "cbt"), Set.of("english", "hindi"),
                Set.of(VIDEO, PHONE), Set.of(at(MONDAY, 17, 20), at(THURSDAY, 17, 20)), Set.of("plan b"), Set.of("nc", "va"), 140, true);
        add(4, "Sample Provider D", Set.of("relationships", "stress"), Set.of("family systems"), Set.of("english"),
                Set.of(IN_PERSON), Set.of(at(SATURDAY, 9, 13)), Set.of(), Set.of("nc"), 95, true);
        add(5, "Sample Provider E", Set.of("depression", "stress"), Set.of("cbt", "mindfulness"), Set.of("english", "telugu"),
                Set.of(VIDEO), Set.of(at(MONDAY, 10, 14), at(FRIDAY, 9, 12)), Set.of("plan a"), Set.of("va", "nc"), 110, true);
        add(6, "Sample Provider F", Set.of("anxiety", "trauma", "grief"), Set.of("cbt"), Set.of("english"),
                Set.of(VIDEO), Set.of(at(MONDAY, 9, 17)), Set.of("plan a", "plan b"), Set.of("nc"), 130, false);
    }

    private static TimeWindow at(DayOfWeek day, int startHour, int endHour) {
        return new TimeWindow(day, startHour * 60, endHour * 60);
    }

    private void add(int id, String name, Set<String> specialties, Set<String> approaches, Set<String> languages,
            Set<SessionFormat> formats, Set<TimeWindow> availability, Set<String> insurance, Set<String> regions,
            int fee, boolean accepting) {
        save(new Provider(new UUID(0, id), name, specialties, approaches, languages, formats, availability,
                insurance, regions, fee, accepting));
    }

    @Override
    public List<Provider> findAll() {
        return new ArrayList<>(providers.values());
    }

    @Override
    public void save(Provider provider) {
        providers.put(provider.id(), provider);
    }
}

package dev.therapistmatching.store;

import dev.therapistmatching.domain.Profiles.Provider;
import dev.therapistmatching.domain.Profiles.SessionFormat;
import dev.therapistmatching.domain.Profiles.TimeWindow;
import java.sql.Array;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Profile("!demo")
class JdbcProviderStore implements ProviderStore {

    private final JdbcClient jdbc;

    JdbcProviderStore(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Provider> findAll() {
        Map<UUID, Set<TimeWindow>> windows = new HashMap<>();
        jdbc.sql("SELECT provider_id, day, start_minute, end_minute FROM provider_availability")
                .query((ResultSet row) -> {
                    windows.computeIfAbsent(row.getObject("provider_id", UUID.class), id -> new HashSet<>())
                            .add(new TimeWindow(
                                    DayOfWeek.of(row.getInt("day")),
                                    row.getInt("start_minute"),
                                    row.getInt("end_minute")));
                });
        return jdbc.sql("SELECT * FROM provider ORDER BY id")
                .query((row, index) -> {
                    UUID id = row.getObject("id", UUID.class);
                    return new Provider(
                            id,
                            row.getString("display_name"),
                            strings(row, "specialties"),
                            strings(row, "approaches"),
                            strings(row, "languages"),
                            strings(row, "formats").stream()
                                    .map(SessionFormat::valueOf)
                                    .collect(Collectors.toSet()),
                            windows.getOrDefault(id, Set.of()),
                            strings(row, "accepted_insurance"),
                            strings(row, "license_regions"),
                            row.getInt("fee"),
                            row.getBoolean("accepting_clients"));
                })
                .list();
    }

    @Override
    @Transactional
    public void save(Provider provider) {
        jdbc.sql("""
                        INSERT INTO provider VALUES (:id, :name, :specialties, :approaches, :languages,
                            :formats, :insurance, :regions, :fee, :accepting)
                        ON CONFLICT (id) DO UPDATE SET
                            display_name = excluded.display_name,
                            specialties = excluded.specialties,
                            approaches = excluded.approaches,
                            languages = excluded.languages,
                            formats = excluded.formats,
                            accepted_insurance = excluded.accepted_insurance,
                            license_regions = excluded.license_regions,
                            fee = excluded.fee,
                            accepting_clients = excluded.accepting_clients
                        """)
                .param("id", provider.id())
                .param("name", provider.displayName())
                .param("specialties", array(provider.specialties()))
                .param("approaches", array(provider.approaches()))
                .param("languages", array(provider.languages()))
                .param("formats", array(provider.formats()))
                .param("insurance", array(provider.acceptedInsurance()))
                .param("regions", array(provider.licenseRegions()))
                .param("fee", provider.fee())
                .param("accepting", provider.acceptingClients())
                .update();
        jdbc.sql("DELETE FROM provider_availability WHERE provider_id = :id")
                .param("id", provider.id())
                .update();
        for (TimeWindow window : provider.availability()) {
            jdbc.sql("INSERT INTO provider_availability VALUES (:id, :day, :start, :end)")
                    .param("id", provider.id())
                    .param("day", window.day().getValue())
                    .param("start", window.startMinute())
                    .param("end", window.endMinute())
                    .update();
        }
    }

    private static String[] array(Collection<?> values) {
        return values.stream().map(Object::toString).sorted().toArray(String[]::new);
    }

    private static Set<String> strings(ResultSet row, String column) throws SQLException {
        Array array = row.getArray(column);
        return Set.of((String[]) array.getArray());
    }
}

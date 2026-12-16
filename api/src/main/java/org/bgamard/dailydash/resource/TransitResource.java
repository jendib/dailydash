package org.bgamard.dailydash.resource;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.ServiceUnavailableException;
import jakarta.ws.rs.core.MediaType;
import org.bgamard.dailydash.client.GrandLyonClient;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.jboss.logging.Logger;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Path("/transit")
@ApplicationScoped
@Produces(MediaType.APPLICATION_JSON)
public class TransitResource {
    private static final Logger LOG = Logger.getLogger(TransitResource.class);
    record Platform(int id, int destinationId, String line, String stop, String destination) {}
    public record Departure(String line, String stop, String destination, String waitTime, boolean scheduled,
                            String secondWaitTime, boolean secondScheduled, Long departureAtMs, Long secondDepartureAtMs) {}

    static final List<Platform> PLATFORMS = List.of(
            new Platform(30186, 30210, "D", "Mermoz - Pinel", "Gare de Vaise"),
            new Platform(47303, 48285, "T6", "Mermoz - Moselle", "La Doua"),
            new Platform(47304, 47287, "T6", "Mermoz - Moselle", "Debourg"),
            new Platform(1041, 36375, "C25", "Général André", "Gare Part-Dieu V.Merle"));

    @Inject @RestClient GrandLyonClient client;
    @ConfigProperty(name = "dailydash.grandlyon.username") Optional<String> username;
    @ConfigProperty(name = "dailydash.grandlyon.password") Optional<String> password;

    private Instant refreshAt = Instant.MIN;
    private List<Departure> cached;

    private String authorization() {
        String credentials = username.orElseThrow() + ":" + password.orElseThrow();
        return "Basic " + Base64.getEncoder().encodeToString(credentials.getBytes(StandardCharsets.UTF_8));
    }

    public record Alert(String line, String title, String message) {}
    private static final DateTimeFormatter LOCAL_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @GET
    @Path("alerts")
    public List<Alert> alerts() {
        if (username.isEmpty() || password.isEmpty()) return List.of();
        try {
            JsonNode feed = client.alerts(authorization(), 1000);
            return activeAlerts(feed.path("values"), LocalDateTime.now(ZoneId.of("Europe/Paris")));
        } catch (RuntimeException e) {
            LOG.warnf("Grand Lyon alerts unavailable (%s)", e.getClass().getSimpleName());
            throw new ServiceUnavailableException();
        }
    }

    static List<Alert> activeAlerts(JsonNode values, LocalDateTime now) {
        if (!values.isArray()) throw new IllegalArgumentException("Invalid Grand Lyon alerts");
        var alerts = new ArrayList<Alert>();
        for (JsonNode row : values) {
            String line = row.path("ligne_cli").asText();
            if (PLATFORMS.stream().noneMatch(p -> p.line().equals(line))) continue;
            String end = row.path("fin").asText("");
            if (now.isBefore(LocalDateTime.parse(row.required("debut").asText(), LOCAL_TIME))
                    || (!end.isBlank() && !now.isBefore(LocalDateTime.parse(end, LOCAL_TIME)))) continue;
            alerts.add(new Alert(line, row.path("titre").asText("").strip(),
                    row.path("message").asText("").strip()));
        }
        return alerts.stream().distinct().toList();
    }

    @GET
    public synchronized List<Departure> get() {
        if (username.isEmpty() || password.isEmpty()) return List.of();
        if (!Instant.now().isBefore(refreshAt)) {
            String auth = authorization();
            try {
                cached = PLATFORMS.stream()
                        .map(p -> next(p, client.departures(auth, "id", p.id()).path("values"), Instant.now()))
                        .toList();
            } catch (RuntimeException e) {
                LOG.warnf("Grand Lyon departures unavailable (%s)", e.getClass().getSimpleName());
                cached = null;
            }
            refreshAt = Instant.now().plusSeconds(20);
        }
        if (cached == null) throw new ServiceUnavailableException();
        return cached;
    }

    private static Long departureAtMs(JsonNode row) {
        if (row == null) return null;
        return LocalDateTime.parse(row.required("heurepassage").asText(), LOCAL_TIME)
                .atZone(ZoneId.of("Europe/Paris")).toInstant().toEpochMilli();
    }

    static Departure next(Platform platform, JsonNode values, Instant now) {
        if (!values.isArray()) throw new IllegalArgumentException("Invalid Grand Lyon response");
        var matches = new ArrayList<JsonNode>();
        for (JsonNode value : values) {
            if (value.path("id").asInt() != platform.id()
                    || value.path("idtarretdestination").asInt() != platform.destinationId()
                    || !platform.line().equals(value.path("ligne").asText())) continue;
            if (departureAtMs(value) >= now.toEpochMilli()) matches.add(value);
        }
        matches.sort(Comparator.comparing(row -> row.required("heurepassage").asText()));
        JsonNode first = matches.isEmpty() ? null : matches.getFirst();
        JsonNode second = matches.size() < 2 ? null : matches.get(1);
        return new Departure(platform.line(), platform.stop(), platform.destination(),
                first == null ? null : first.required("delaipassage").asText(null),
                first != null && "T".equals(first.path("type").asText()),
                second == null ? null : second.required("delaipassage").asText(null),
                second != null && "T".equals(second.path("type").asText()),
                departureAtMs(first), departureAtMs(second));
    }
}

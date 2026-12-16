package org.bgamard.dailydash.resource;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class TransitResourceTest {
    @Test
    void filtersAlertsByLineAndParisTimeWithoutRepeatingT6() throws Exception {
        var rows = new ObjectMapper().readTree("""
                [
                  {"ligne_cli":"A","debut":"2026-12-16 04:00:00"},
                  {"ligne_cli":"D","debut":"2026-12-16 04:00:00","fin":"2026-12-16 20:00:00"},
                  {"ligne_cli":"C25","debut":"2026-12-17 04:00:00"},
                  {"ligne_cli":"T6","debut":"2026-12-16 20:00:00","fin":"2026-12-17 02:00:00","titre":"Travaux","message":"Déviation"}
                ]
                """);
        var alerts = TransitResource.activeAlerts(rows, LocalDateTime.parse("2026-12-16T20:00"));
        assertEquals(1, alerts.size());
        assertEquals(new TransitResource.Alert("T6", "Travaux", "Déviation"), alerts.getFirst());
    }

    @Test
    void selectsTwoEarliestMatchingDepartures() throws Exception {
        var rows = new ObjectMapper().readTree("""
                [
                  {"id":47304,"idtarretdestination":48285,"ligne":"T6","heurepassage":"2026-12-16 10:01:00","delaipassage":"1 min"},
                  {"id":47303,"idtarretdestination":48285,"ligne":"C15","heurepassage":"2026-12-16 10:02:00","delaipassage":"2 min"},
                  {"id":47303,"idtarretdestination":47305,"ligne":"T6","heurepassage":"2026-12-16 10:02:00","delaipassage":"2 min"},
                  {"id":47303,"idtarretdestination":48285,"ligne":"T6","heurepassage":"2026-12-16 10:12:00","delaipassage":"12 min"},
                  {"id":"47303","idtarretdestination":48285,"ligne":"T6","heurepassage":"2026-12-16 10:08:00","delaipassage":"8 min"},
                  {"id":47303,"idtarretdestination":48285,"ligne":"T6","heurepassage":"2026-12-16 10:03:00","delaipassage":"3 min","type":"T"}
                ]
                """);
        var departure = TransitResource.next(TransitResource.PLATFORMS.get(1), rows, Instant.parse("2026-12-16T09:00:00Z"));
        var later = TransitResource.next(TransitResource.PLATFORMS.get(1), rows, Instant.parse("2026-12-16T09:04:00Z"));
        assertEquals("8 min", later.waitTime());
        assertEquals("12 min", later.secondWaitTime());
        assertEquals("La Doua", departure.destination());
        assertEquals("3 min", departure.waitTime());
        assertTrue(departure.scheduled());
        assertEquals(Instant.parse("2026-12-16T09:03:00Z").toEpochMilli(), departure.departureAtMs());
        assertEquals(Instant.parse("2026-12-16T09:08:00Z").toEpochMilli(), departure.secondDepartureAtMs());
        assertEquals("8 min", departure.secondWaitTime());
        assertFalse(departure.secondScheduled());
        assertNull(TransitResource.next(TransitResource.PLATFORMS.getFirst(), rows, Instant.parse("2026-12-16T09:00:00Z")).waitTime());
    }

    @Test
    void omitsSecondTimeWhenOnlyOneDepartureRemains() throws Exception {
        var rows = new ObjectMapper().readTree("""
                [{"id":1041,"idtarretdestination":36375,"ligne":"C25","heurepassage":"2026-12-16 23:59:00","delaipassage":"Proche"}]
                """);
        var departure = TransitResource.next(TransitResource.PLATFORMS.getLast(), rows, Instant.parse("2026-12-16T09:00:00Z"));
        assertEquals("Proche", departure.waitTime());
        assertNull(departure.secondWaitTime());
        assertNull(departure.secondDepartureAtMs());
    }
}

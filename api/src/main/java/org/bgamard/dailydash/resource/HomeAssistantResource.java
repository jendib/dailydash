package org.bgamard.dailydash.resource;

import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.bgamard.dailydash.client.HomeAssistantClient;
import org.bgamard.dailydash.config.Config;
import org.bgamard.dailydash.model.homeassistant.HomeAssistantData;
import org.eclipse.microprofile.rest.client.inject.RestClient;

@Path("/home-assistant")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class HomeAssistantResource {
    @Inject
    @RestClient
    HomeAssistantClient homeAssistantClient;
    
    @Inject
    Config config;

    @GET
    public HomeAssistantData get() {
        String authorization = "Bearer " + config.homeassistant().token();
        int co2Level = Integer.parseInt(homeAssistantClient.getState(authorization, "sensor.awair_2nd_edition_10736_carbon_dioxide").state);
        double indoorTemperature = Double.parseDouble(homeAssistantClient.getState(authorization, "sensor.awair_2nd_edition_10736_temperature").state);
        double outdoorTemperature = Double.parseDouble(homeAssistantClient.getState(authorization, "sensor.balcony_temperature_sensor_temperature").state);
        String tempoToday = homeAssistantClient.getState(authorization, "sensor.rte_tempo_couleur_actuelle").state;
        String tempoTomorrow = homeAssistantClient.getState(authorization, "sensor.rte_tempo_prochaine_couleur").state;
        HomeAssistantData data = new HomeAssistantData(co2Level, indoorTemperature, outdoorTemperature, tempoToday, tempoTomorrow);
        data.tempoDailyCost = optionalReading(authorization, config.homeassistant().tempoCostEntity());
        data.tempoDailyEnergy = optionalReading(authorization, config.homeassistant().tempoEnergyEntity());
        return data;
    }

    private Double optionalReading(String authorization, String entityId) {
        try {
            double value = Double.parseDouble(homeAssistantClient.getState(authorization, entityId).state);
            return Double.isFinite(value) && value >= 0 ? value : null;
        } catch (jakarta.ws.rs.WebApplicationException | jakarta.ws.rs.ProcessingException | NumberFormatException e) {
            // Optional daily meters may not be configured yet; retain the other readings.
            return null;
        }
    }
}

package org.bgamard.dailydash.config;

import io.smallrye.config.ConfigMapping;
import io.smallrye.config.WithDefault;

@ConfigMapping(prefix = "dailydash.homeassistant")
public interface HomeAssistantConfig {
    String token();

    @WithDefault("sensor.tempo_daily_cost")
    String tempoCostEntity();

    @WithDefault("sensor.tempo_daily_energy")
    String tempoEnergyEntity();
}

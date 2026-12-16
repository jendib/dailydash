package org.bgamard.dailydash.client;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.HttpHeaders;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;

@RegisterRestClient(configKey = "grandlyon")
@Path("/fr/datapusher/ws/rdata")
public interface GrandLyonClient {
    @GET
    @Path("tcl_sytral.tclpassagearret/all.json")
    JsonNode departures(@HeaderParam(HttpHeaders.AUTHORIZATION) String authorization,
                        @QueryParam("field") String field, @QueryParam("value") int stop);

    @GET
    @Path("tcl_sytral.tclalertetrafic_2/all.json")
    JsonNode alerts(@HeaderParam(HttpHeaders.AUTHORIZATION) String authorization,
                    @QueryParam("maxfeatures") int limit);
}

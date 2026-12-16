package org.bgamard.dailydash.client;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.bgamard.dailydash.model.immich.SearchRequest;
import org.bgamard.dailydash.model.immich.Memory;
import org.bgamard.dailydash.model.immich.SearchResponse;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;
import org.jboss.resteasy.reactive.RestResponse;

import java.io.InputStream;
import java.util.List;

@RegisterRestClient(configKey = "immich")
@ApplicationScoped
@Path("/api")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public interface ImmichClient {
    @POST
    @Path("search/metadata")
    SearchResponse searchAssets(@HeaderParam("x-api-key") String key, SearchRequest request);

    @GET
    @Path("memories")
    List<Memory> memories(@HeaderParam("x-api-key") String key, @QueryParam("for") String date);

    @GET
    @Path("/assets/{id}/thumbnail")
    Response viewAsset(@HeaderParam("x-api-key") String key, @PathParam("id") String id, @QueryParam("size") String size);

    @GET
    @Path("/assets/{id}/video/playback")
    @Produces(MediaType.WILDCARD)
    RestResponse<InputStream> playback(@HeaderParam("x-api-key") String key, @PathParam("id") String id,
                                       @HeaderParam("Range") String range);
}

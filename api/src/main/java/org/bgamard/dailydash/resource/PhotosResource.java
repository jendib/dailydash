package org.bgamard.dailydash.resource;

import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.bgamard.dailydash.client.ImmichClient;
import org.bgamard.dailydash.config.Config;
import org.bgamard.dailydash.model.immich.SearchRequest;
import org.bgamard.dailydash.model.immich.Item;
import org.bgamard.dailydash.model.immich.Memory;
import org.bgamard.dailydash.model.immich.SearchResponse;
import org.eclipse.microprofile.rest.client.inject.RestClient;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

@Path("/photos")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class PhotosResource {
    @Inject
    @RestClient
    ImmichClient immichClient;

    @Inject
    Config config;
    
    @GET
    @Path("latest")
    public List<Item> latest() {
        SearchResponse response = immichClient.searchAssets(config.immich().key(), new SearchRequest());
        return response.assets.items.stream()
                .filter(item -> "IMAGE".equals(item.type) || "VIDEO".equals(item.type))
                .toList();
    }
    
    @GET
    @Path("memories")
    public List<Memory.Asset> memories() {
        String today = LocalDate.now(ZoneId.of("Europe/Paris")).toString();
        return immichClient.memories(config.immich().key(), today).stream()
                .flatMap(memory -> memory.assets().stream())
                .filter(asset -> "IMAGE".equals(asset.type()) || "VIDEO".equals(asset.type()))
                .distinct()
                .toList();
    }

    @GET
    @Path("{id}/preview")
    public Response preview(@PathParam("id") String id) {
        return immichClient.viewAsset(config.immich().key(), id, "preview");
    }

    @GET
    @Path("{id}/video")
    @Produces(MediaType.WILDCARD)
    public Response video(@PathParam("id") UUID id, @HeaderParam("Range") String range) {
        var upstream = immichClient.playback(config.immich().key(), id.toString(), range);
        var response = Response.status(upstream.getStatus()).entity(upstream.getEntity());
        for (String name : List.of("Content-Type", "Content-Length", "Content-Range", "Accept-Ranges")) {
            String value = upstream.getHeaderString(name);
            if (value != null) response.header(name, value);
        }
        return response.build();
    }
}

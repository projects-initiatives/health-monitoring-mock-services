package org.project.initiatives.client;

import tools.jackson.databind.JsonNode;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;

/** https://open-meteo.com/en/docs (free, no key). */
@RegisterRestClient(configKey = "open-meteo")
@Path("/v1")
public interface OpenMeteoClient {

    @GET
    @Path("/forecast")
    @Produces(MediaType.APPLICATION_JSON)
    JsonNode current(@QueryParam("latitude") double latitude,
                     @QueryParam("longitude") double longitude,
                     @QueryParam("current") String fields);
}

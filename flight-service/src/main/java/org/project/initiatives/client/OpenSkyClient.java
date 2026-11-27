package org.project.initiatives.client;

import tools.jackson.databind.JsonNode;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;

/** https://openskynetwork.github.io/opensky-api/rest.html (anonymous access, no key). */
@RegisterRestClient(configKey = "opensky")
@Path("/api")
public interface OpenSkyClient {

    @GET
    @Path("/states/all")
    @Produces(MediaType.APPLICATION_JSON)
    JsonNode states(@QueryParam("lamin") double lamin, @QueryParam("lomin") double lomin,
                    @QueryParam("lamax") double lamax, @QueryParam("lomax") double lomax);
}

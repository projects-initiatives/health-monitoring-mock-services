package org.project.initiatives.client;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;
import org.project.initiatives.model.EnrichedFlightWeather;

@RegisterRestClient(configKey = "city-service")
@Path("/api")
public interface CityClient {

    @POST
    @Path("/enrich")
    @Consumes(MediaType.APPLICATION_JSON)
    void enrich(EnrichedFlightWeather payload);
}

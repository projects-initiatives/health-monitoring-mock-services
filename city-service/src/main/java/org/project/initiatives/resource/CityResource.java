package org.project.initiatives.resource;

import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;
import org.project.initiatives.service.CityService;
import org.project.initiatives.entity.FlightRecord;
import org.project.initiatives.repository.CityStats;
import org.project.initiatives.repository.EnrichRequest;
import org.project.initiatives.repository.FlightRecordDto;

import java.util.List;

@Path("/api")
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "Flights by city", description = "Flight positions enriched with weather and the nearest city")
public class CityResource {

    @Inject
    CityService service;

    /** Called by weather-service. */
    @POST
    @Path("/enrich")
    @Consumes(MediaType.APPLICATION_JSON)
    @Operation(summary = "Enrich and store a flight",
            description = "Called by weather-service. Finds the nearest city (haversine) and saves the record.")
    @APIResponse(responseCode = "201", description = "Stored record with its nearest city")
    @APIResponse(responseCode = "400", description = "Missing flight")
    @APIResponse(responseCode = "503", description = "Database unavailable (DB_DOWN fault)")
    public Response enrich(EnrichRequest request) {
        if (request == null || request.flight() == null) {
            throw new BadRequestException("flight is required");
        }
        return Response.status(Response.Status.CREATED).entity(FlightRecordDto.of(service.enrich(request))).build();
    }

    @GET
    @Path("/records")
    @Operation(summary = "List records", description = "Newest first, optionally only records whose nearest city has this name.")
    @APIResponse(responseCode = "200", description = "A page of records")
    @APIResponse(responseCode = "503", description = "Database unavailable (DB_DOWN fault)")
    public List<FlightRecordDto> records(
            @Parameter(description = "Nearest city name, case-insensitive", example = "Zurich") @QueryParam("city") String city,
            @Parameter(description = "Zero-based page index") @QueryParam("page") @DefaultValue("0") int page,
            @Parameter(description = "Page size, 1 to 200") @QueryParam("size") @DefaultValue("20") int size) {
        return service.list(city, Math.max(page, 0), Math.clamp(size, 1, 200))
                .stream().map(FlightRecordDto::of).toList();
    }

    @GET
    @Path("/records/{id}")
    @Operation(summary = "Get one record")
    @APIResponse(responseCode = "200", description = "The record")
    @APIResponse(responseCode = "404", description = "No record with this id")
    @APIResponse(responseCode = "503", description = "Database unavailable (DB_DOWN fault)")
    public FlightRecordDto record(@Parameter(description = "Record id") @PathParam("id") long id) {
        FlightRecord r = service.get(id);
        if (r == null) throw new NotFoundException("Record " + id + " not found");
        return FlightRecordDto.of(r);
    }

    @GET
    @Path("/cities/{name}/records")
    @Operation(summary = "Records for one city", description = "Newest first, for flights whose nearest city is this one.")
    @APIResponse(responseCode = "200", description = "Records for the city")
    @APIResponse(responseCode = "503", description = "Database unavailable (DB_DOWN fault)")
    public List<FlightRecordDto> byCity(
            @Parameter(description = "City name, case-insensitive", example = "Zurich") @PathParam("name") String name,
            @Parameter(description = "Maximum number of records, 1 to 200") @QueryParam("size") @DefaultValue("20") int size) {
        return service.list(name, 0, Math.clamp(size, 1, 200)).stream().map(FlightRecordDto::of).toList();
    }

    /** Number of records and average temperature per nearest city. */
    @GET
    @Path("/stats")
    @Operation(summary = "Statistics per city")
    @APIResponse(responseCode = "200", description = "Record count and average temperature per nearest city")
    @APIResponse(responseCode = "503", description = "Database unavailable (DB_DOWN fault)")
    public List<CityStats> stats() {
        return service.stats();
    }
}

package org.project.initiatives.resource;

import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.project.initiatives.service.CityService;
import org.project.initiatives.entity.FlightRecord;
import org.project.initiatives.repository.CityStats;
import org.project.initiatives.repository.EnrichRequest;
import org.project.initiatives.repository.FlightRecordDto;

import java.util.List;

@Path("/api")
@Produces(MediaType.APPLICATION_JSON)
public class CityResource {

    @Inject
    CityService service;

    /** Called by weather-service. */
    @POST
    @Path("/enrich")
    @Consumes(MediaType.APPLICATION_JSON)
    public Response enrich(EnrichRequest request) {
        if (request == null || request.flight() == null) {
            throw new BadRequestException("flight is required");
        }
        return Response.status(Response.Status.CREATED).entity(FlightRecordDto.of(service.enrich(request))).build();
    }

    @GET
    @Path("/records")
    public List<FlightRecordDto> records(@QueryParam("city") String city,
                                         @QueryParam("page") @DefaultValue("0") int page,
                                         @QueryParam("size") @DefaultValue("20") int size) {
        return service.list(city, Math.max(page, 0), Math.clamp(size, 1, 200))
                .stream().map(FlightRecordDto::of).toList();
    }

    @GET
    @Path("/records/{id}")
    public FlightRecordDto record(@PathParam("id") long id) {
        FlightRecord r = service.get(id);
        if (r == null) throw new NotFoundException("Record " + id + " not found");
        return FlightRecordDto.of(r);
    }

    @GET
    @Path("/cities/{name}/records")
    public List<FlightRecordDto> byCity(@PathParam("name") String name,
                                        @QueryParam("size") @DefaultValue("20") int size) {
        return service.list(name, 0, Math.clamp(size, 1, 200)).stream().map(FlightRecordDto::of).toList();
    }

    /** Number of records and average temperature per nearest city. */
    @GET
    @Path("/stats")
    public List<CityStats> stats() {
        return service.stats();
    }
}

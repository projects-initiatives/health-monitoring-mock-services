package org.project.initiatives.chaos.exception;

import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

import java.util.Map;

@Provider
public class ChaosExceptionMapper implements ExceptionMapper<ChaosException> {
    @Override
    public Response toResponse(ChaosException e) {
        return Response.status(Response.Status.SERVICE_UNAVAILABLE)
                .type(MediaType.APPLICATION_JSON)
                .entity(Map.of("error", e.getMessage(), "fault", e.getFault()))
                .build();
    }
}

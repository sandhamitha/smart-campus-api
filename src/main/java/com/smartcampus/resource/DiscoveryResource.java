package com.smartcampus.resource;

import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.util.LinkedHashMap;
import java.util.Map;

@Path("/")
@Produces(MediaType.APPLICATION_JSON)
public class DiscoveryResource {

    @GET
    public Response discover() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("version", "1.0");
        body.put("title", "Smart Campus Sensor & Room Management API");
        body.put("contact", "admin@smartcampus.ac.uk");
        body.put("author", "Sandhamitha Jayasinghe");
        body.put("module", "5COSC022C.2");

        Map<String, String> resources = new LinkedHashMap<>();
        resources.put("rooms", "/api/v1/rooms");
        resources.put("sensors", "/api/v1/sensors");
        body.put("resources", resources);

        return Response.ok(body).build();
    }

    @GET
    @Path("/debug/crash")
    public Response forceCrash() {
        throw new RuntimeException("Forced demo crash");
    }
}

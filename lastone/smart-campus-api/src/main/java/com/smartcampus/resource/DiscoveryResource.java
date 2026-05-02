package com.smartcampus.resource;

import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;
import java.util.LinkedHashMap;
import java.util.Map;

@Path("/")
@Produces(MediaType.APPLICATION_JSON)
public class DiscoveryResource {

    @GET
    public Map<String, Object> discovery() {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("name", "Smart Campus Sensor & Room Management API");
        root.put("version", "1.0.0");
        root.put("documentation", "https://github.com/your-username/smart-campus-api");
        Map<String, String> contact = new LinkedHashMap<>();
        contact.put("admin", "facilities@westminster.ac.uk");
        contact.put("module", "5COSC022W Client-Server Architectures");
        root.put("contact", contact);

        Map<String, String> resources = new LinkedHashMap<>();
        resources.put("rooms", "/api/v1/rooms");
        resources.put("sensors", "/api/v1/sensors");
        resources.put("readings", "/api/v1/sensors/{sensorId}/readings");
        root.put("resources", resources);

        return root;
    }
}

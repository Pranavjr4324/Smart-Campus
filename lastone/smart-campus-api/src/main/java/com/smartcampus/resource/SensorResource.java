package com.smartcampus.resource;

import com.smartcampus.exception.LinkedResourceNotFoundException;
import com.smartcampus.model.Room;
import com.smartcampus.model.Sensor;
import com.smartcampus.store.DataStore;

import javax.ws.rs.*;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.UriBuilder;
import javax.ws.rs.core.UriInfo;
import java.net.URI;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Path("/sensors")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class SensorResource {

    private final DataStore store = DataStore.getInstance();

    @GET
    public Collection<Sensor> listSensors(@QueryParam("type") String type) {
        Collection<Sensor> all = store.sensors().values();
        if (type == null || type.isEmpty()) {
            return new ArrayList<>(all);
        }
        return all.stream()
                .filter(s -> type.equalsIgnoreCase(s.getType()))
                .collect(Collectors.toList());
    }

    @GET
    @Path("/{sensorId}")
    public Sensor getSensor(@PathParam("sensorId") String sensorId) {
        Sensor s = store.sensors().get(sensorId);
        if (s == null) {
            throw new NotFoundException("Sensor with id '" + sensorId + "' not found");
        }
        return s;
    }

    @POST
    public Response createSensor(Sensor sensor, @Context UriInfo uriInfo) {
        if (sensor == null || sensor.getRoomId() == null || sensor.getRoomId().isEmpty()) {
            throw new LinkedResourceNotFoundException("Room", "<missing>");
        }
        Room room = store.rooms().get(sensor.getRoomId());
        if (room == null) {
            throw new LinkedResourceNotFoundException("Room", sensor.getRoomId());
        }
        if (sensor.getId() == null || sensor.getId().isEmpty()) {
            sensor.setId("SEN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        }
        if (sensor.getStatus() == null || sensor.getStatus().isEmpty()) {
            sensor.setStatus("ACTIVE");
        }
        if (store.sensors().containsKey(sensor.getId())) {
            return Response.status(Response.Status.CONFLICT)
                    .entity("{\"error\":\"Sensor with id '" + sensor.getId() + "' already exists\"}").build();
        }
        store.sensors().put(sensor.getId(), sensor);
        if (!room.getSensorIds().contains(sensor.getId())) {
            room.getSensorIds().add(sensor.getId());
        }
        store.readings().putIfAbsent(sensor.getId(), new ArrayList<>());
        URI location = UriBuilder.fromUri(uriInfo.getRequestUri()).path(sensor.getId()).build();
        return Response.created(location).entity(sensor).build();
    }

    @DELETE
    @Path("/{sensorId}")
    public Response deleteSensor(@PathParam("sensorId") String sensorId) {
        Sensor s = store.sensors().remove(sensorId);
        if (s == null) {
            throw new NotFoundException("Sensor with id '" + sensorId + "' not found");
        }
        Room r = store.rooms().get(s.getRoomId());
        if (r != null) {
            r.getSensorIds().remove(sensorId);
        }
        store.readings().remove(sensorId);
        return Response.noContent().build();
    }

    /**
     * Sub-Resource Locator: delegates /sensors/{sensorId}/readings to SensorReadingResource.
     */
    @Path("/{sensorId}/readings")
    public SensorReadingResource readings(@PathParam("sensorId") String sensorId) {
        Sensor s = store.sensors().get(sensorId);
        if (s == null) {
            throw new NotFoundException("Sensor with id '" + sensorId + "' not found");
        }
        return new SensorReadingResource(sensorId);
    }
}

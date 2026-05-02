package com.smartcampus.resource;

import com.smartcampus.exception.RoomNotEmptyException;
import com.smartcampus.model.Room;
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
import java.util.UUID;

@Path("/rooms")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class SensorRoomResource {

    private final DataStore store = DataStore.getInstance();

    @GET
    public Collection<Room> listRooms() {
        return new ArrayList<>(store.rooms().values());
    }

    @GET
    @Path("/{roomId}")
    public Room getRoom(@PathParam("roomId") String roomId) {
        Room r = store.rooms().get(roomId);
        if (r == null) {
            throw new NotFoundException("Room with id '" + roomId + "' not found");
        }
        return r;
    }

    @POST
    public Response createRoom(Room room, @Context UriInfo uriInfo) {
        if (room == null || room.getName() == null || room.getName().isEmpty()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("{\"error\":\"Room name is required\"}").build();
        }
        if (room.getId() == null || room.getId().isEmpty()) {
            room.setId("ROOM-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        }
        if (store.rooms().containsKey(room.getId())) {
            return Response.status(Response.Status.CONFLICT)
                    .entity("{\"error\":\"Room with id '" + room.getId() + "' already exists\"}").build();
        }
        store.rooms().put(room.getId(), room);
        URI location = UriBuilder.fromUri(uriInfo.getRequestUri()).path(room.getId()).build();
        return Response.created(location).entity(room).build();
    }

    @DELETE
    @Path("/{roomId}")
    public Response deleteRoom(@PathParam("roomId") String roomId) {
        Room r = store.rooms().get(roomId);
        if (r == null) {
            throw new NotFoundException("Room with id '" + roomId + "' not found");
        }
        if (r.getSensorIds() != null && !r.getSensorIds().isEmpty()) {
            throw new RoomNotEmptyException(roomId, r.getSensorIds().size());
        }
        store.rooms().remove(roomId);
        return Response.noContent().build();
    }
}

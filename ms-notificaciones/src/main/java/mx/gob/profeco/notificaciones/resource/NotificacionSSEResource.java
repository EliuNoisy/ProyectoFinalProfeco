package mx.gob.profeco.notificaciones.resource;

import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.sse.Sse;
import jakarta.ws.rs.sse.SseEventSink;
import mx.gob.profeco.notificaciones.service.NotificacionBroadcaster;

@Path("/api/notificaciones")
public class NotificacionSSEResource {

    @Inject NotificacionBroadcaster broadcaster;

    @GET
    @Path("/{ciudadanoId}")
    @Produces(MediaType.SERVER_SENT_EVENTS)
    public void suscribir(@PathParam("ciudadanoId") Long ciudadanoId,
                          @Context SseEventSink sink,
                          @Context Sse sse) {
        broadcaster.suscribir(ciudadanoId, sink, sse);
        try {
            sink.send(sse.newEventBuilder()
                .name("conexion")
                .data("Conectado. Ciudadano ID: " + ciudadanoId)
                .build());
        } catch (Exception e) {
            broadcaster.desuscribir(ciudadanoId);
        }
    }
}

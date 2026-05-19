package mx.gob.profeco.notificaciones.service;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.ws.rs.sse.Sse;
import jakarta.ws.rs.sse.SseBroadcaster;
import jakarta.ws.rs.sse.SseEventSink;
import org.jboss.logging.Logger;

import java.util.concurrent.ConcurrentHashMap;

@ApplicationScoped
public class NotificacionBroadcaster {

    private static final Logger LOG = Logger.getLogger(NotificacionBroadcaster.class);

    private final ConcurrentHashMap<Long, SseBroadcaster> broadcasters = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Long, Sse>            sseInstances = new ConcurrentHashMap<>();

    public synchronized void suscribir(Long ciudadanoId, SseEventSink sink, Sse sse) {
        sseInstances.put(ciudadanoId, sse);
        SseBroadcaster bc = broadcasters.computeIfAbsent(ciudadanoId, id -> sse.newBroadcaster());
        bc.register(sink);
        LOG.info("Cliente SSE suscrito. ciudadanoId=" + ciudadanoId);
    }

    public void enviar(Long ciudadanoId, Long quejaId, String nuevoEstado) {
        SseBroadcaster bc  = broadcasters.get(ciudadanoId);
        Sse            sse = sseInstances.get(ciudadanoId);
        if (bc == null || sse == null) {
            LOG.warn("Sin suscriptores SSE para ciudadanoId=" + ciudadanoId);
            return;
        }
        String payload = "{\"quejaId\":" + quejaId + ",\"nuevoEstado\":\"" + nuevoEstado + "\"}";
        bc.broadcast(sse.newEventBuilder().name("cambio-estado").data(payload).build());
        LOG.info("SSE enviado a ciudadanoId=" + ciudadanoId + " -> " + payload);
    }

    public synchronized void desuscribir(Long ciudadanoId) {
        SseBroadcaster bc = broadcasters.remove(ciudadanoId);
        sseInstances.remove(ciudadanoId);
        if (bc != null) bc.close();
    }
}

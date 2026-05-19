package mx.gob.profeco.notificaciones;

import com.rabbitmq.client.*;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import mx.gob.profeco.notificaciones.service.NotificacionBroadcaster;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@ApplicationScoped
public class StartupInit {

    private static final Logger LOG = Logger.getLogger(StartupInit.class);

    @Inject NotificacionBroadcaster broadcaster;

    @ConfigProperty(name = "rabbitmq.host", defaultValue = "rabbitmq")
    String host;
    @ConfigProperty(name = "rabbitmq.port", defaultValue = "5672")
    int port;
    @ConfigProperty(name = "rabbitmq.user", defaultValue = "profeco")
    String user;
    @ConfigProperty(name = "rabbitmq.pass", defaultValue = "profeco_pass")
    String pass;
    @ConfigProperty(name = "rabbitmq.queue.cambio-estado", defaultValue = "profeco.cambio-estado")
    String cola;

    private volatile Channel   canal;
    private volatile Connection conexion;

    private final ScheduledExecutorService scheduler =
        Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "rabbitmq-consumer");
            t.setDaemon(true);
            return t;
        });

    void onStart(@Observes StartupEvent ev) {
        LOG.info("Iniciando conexion a RabbitMQ...");
        scheduler.scheduleWithFixedDelay(this::conectar, 3, 5, TimeUnit.SECONDS);
    }

    private void conectar() {
        if (canal != null && canal.isOpen()) return;
        try {
            LOG.info("Intentando conectar a RabbitMQ " + host + ":" + port);
            ConnectionFactory cf = new ConnectionFactory();
            cf.setHost(host);
            cf.setPort(port);
            cf.setUsername(user);
            cf.setPassword(pass);
            cf.setConnectionTimeout(5000);
            cf.setAutomaticRecoveryEnabled(true);

            conexion = cf.newConnection();
            canal    = conexion.createChannel();
            canal.queueDeclare(cola, true, false, false, null);
            canal.basicQos(1);

            canal.basicConsume(cola, false, (tag, delivery) -> {
                String body = new String(delivery.getBody(), StandardCharsets.UTF_8);
                LOG.info("Mensaje recibido: " + body);
                Long   quejaId     = extraerLong(body, "quejaId");
                Long   ciudadanoId = extraerLong(body, "ciudadanoId");
                String estado      = extraerString(body, "nuevoEstado");
                if (quejaId != null && ciudadanoId != null && estado != null) {
                    broadcaster.enviar(ciudadanoId, quejaId, estado);
                }
                canal.basicAck(delivery.getEnvelope().getDeliveryTag(), false);
            }, tag -> {});

            LOG.info("✓ Consumidor RabbitMQ listo. Cola: " + cola);

        } catch (Exception e) {
            LOG.warn("No se pudo conectar a RabbitMQ, reintentando: " + e.getMessage());
            try { if (canal != null) canal.close(); } catch (Exception ignored) {}
            try { if (conexion != null) conexion.close(); } catch (Exception ignored) {}
            canal    = null;
            conexion = null;
        }
    }

    private Long extraerLong(String json, String campo) {
        try {
            String p = "\"" + campo + "\":";
            int i = json.indexOf(p); if (i < 0) return null;
            i += p.length();
            int j = json.indexOf(",", i); if (j < 0) j = json.indexOf("}", i);
            return Long.parseLong(json.substring(i, j).trim());
        } catch (Exception e) { return null; }
    }

    private String extraerString(String json, String campo) {
        String p = "\"" + campo + "\":\"";
        int i = json.indexOf(p); if (i < 0) return null;
        i += p.length();
        int j = json.indexOf("\"", i); if (j < 0) return null;
        return json.substring(i, j);
    }
}

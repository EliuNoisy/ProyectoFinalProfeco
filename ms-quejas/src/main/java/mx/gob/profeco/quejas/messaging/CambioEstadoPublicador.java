package mx.gob.profeco.quejas.messaging;

import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.ConnectionFactory;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeoutException;
import java.util.logging.Logger;

/**
 * Publicador de eventos a RabbitMQ.
 *
 * Patron visto en clase (Sistemas de mensajeria):
 *   - Productor: ms-quejas publica el evento "cambio-estado".
 *   - Consumidor: ms-notificaciones recibe el evento y dispara SSE.
 *
 * Cuando un funcionario actualiza el estado de una queja via REST,
 * este publicador envia un mensaje JSON a la cola "profeco.cambio-estado".
 * Esto desacopla el servicio de quejas del servicio de notificaciones.
 */
@ApplicationScoped
public class CambioEstadoPublicador {

    private static final Logger LOG = Logger.getLogger(CambioEstadoPublicador.class.getName());

    @ConfigProperty(name = "rabbitmq.host", defaultValue = "localhost")
    String host;

    @ConfigProperty(name = "rabbitmq.port", defaultValue = "5672")
    int port;

    @ConfigProperty(name = "rabbitmq.user", defaultValue = "profeco")
    String user;

    @ConfigProperty(name = "rabbitmq.pass", defaultValue = "profeco_pass")
    String pass;

    @ConfigProperty(name = "rabbitmq.queue.cambio-estado", defaultValue = "profeco.cambio-estado")
    String cola;

    private Connection conexion;
    private Channel   canal;

    @PostConstruct
    void conectar() {
        try {
            ConnectionFactory factory = new ConnectionFactory();
            factory.setHost(host);
            factory.setPort(port);
            factory.setUsername(user);
            factory.setPassword(pass);

            conexion = factory.newConnection();
            canal    = conexion.createChannel();

            // Declarar la cola como durable (sobrevive reinicios del broker)
            canal.queueDeclare(cola, true, false, false, null);

            LOG.info("RabbitMQ conectado. Cola: " + cola);

        } catch (IOException | TimeoutException e) {
            LOG.warning("No se pudo conectar a RabbitMQ: " + e.getMessage()
                      + " - El sistema funcionara sin notificaciones en tiempo real.");
        }
    }

    /**
     * Publica un evento de cambio de estado a RabbitMQ.
     * Mensaje JSON: {"quejaId":1,"ciudadanoId":1,"nuevoEstado":"EN_PROCESO"}
     */
    public void publicar(Long quejaId, Long ciudadanoId, String nuevoEstado) {
        if (canal == null || !canal.isOpen()) {
            LOG.warning("RabbitMQ no disponible, evento no publicado.");
            return;
        }
        try {
            String payload = String.format(
                "{\"quejaId\":%d,\"ciudadanoId\":%d,\"nuevoEstado\":\"%s\"}",
                quejaId, ciudadanoId, nuevoEstado
            );
            canal.basicPublish(
                "",     // exchange por defecto (direct)
                cola,   // routing key = nombre de la cola
                null,
                payload.getBytes(StandardCharsets.UTF_8)
            );
            LOG.info("Evento publicado a RabbitMQ: " + payload);
        } catch (IOException e) {
            LOG.severe("Error al publicar a RabbitMQ: " + e.getMessage());
        }
    }

    @PreDestroy
    void desconectar() {
        try {
            if (canal    != null) canal.close();
            if (conexion != null) conexion.close();
        } catch (IOException | TimeoutException e) {
            LOG.warning("Error al cerrar RabbitMQ: " + e.getMessage());
        }
    }
}

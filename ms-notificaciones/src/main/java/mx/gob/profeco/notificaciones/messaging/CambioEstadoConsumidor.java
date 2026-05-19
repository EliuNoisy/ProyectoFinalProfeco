package mx.gob.profeco.notificaciones.messaging;

import jakarta.enterprise.context.ApplicationScoped;

// Clase vacía mantenida por compatibilidad. La lógica de RabbitMQ
// se movió a StartupInit para garantizar inicialización en Quarkus prod.
@ApplicationScoped
public class CambioEstadoConsumidor {
}

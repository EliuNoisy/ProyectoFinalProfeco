package mx.gob.profeco.quejas.resource;

import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import mx.gob.profeco.quejas.messaging.CambioEstadoPublicador;
import mx.gob.profeco.quejas.model.EstadoDTO;
import mx.gob.profeco.quejas.model.Queja;
import mx.gob.profeco.quejas.model.QuejaDTO;
import mx.gob.profeco.quejas.repository.QuejaRepository;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import java.sql.SQLException;
import java.util.List;

/**
 * Microservicio de Quejas  |  Puerto 8081
 *
 * Tecnologias:
 *   - JAX-RS (REST) para la API  → visto en clase: Servicios RESTful
 *   - JDBC + PreparedStatement   → visto en clase: repositorio
 *   - RabbitMQ (AMQP)            → visto en clase: Sistemas de mensajeria
 *   - OpenAPI (Swagger)          → visto en clase: Open_API.pptx
 *
 * Al actualizar el estado de una queja, este microservicio
 * publica un evento a RabbitMQ. El ms-notificaciones consume
 * ese evento y dispara el SSE al ciudadano. Esto aplica el
 * patron Publish/Subscribe visto en clase.
 */
@Path("/api/quejas")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tag(name = "Quejas", description = "Gestion de quejas de ciudadanos")
public class QuejaResource {

    @Inject QuejaRepository quejaRepository;
    @Inject CambioEstadoPublicador publicador;

    // POST /api/quejas - Registrar nueva queja
    @POST
    @Operation(summary = "Registrar nueva queja")
    public Response registrarQueja(QuejaDTO dto) {
        if (dto == null || dto.getCiudadanoId() == null
                || dto.getDescripcion() == null || dto.getDescripcion().isBlank()) {
            return Response.status(Response.Status.BAD_REQUEST)
                .entity("{\"error\":\"ciudadanoId y descripcion son obligatorios\"}")
                .build();
        }
        try {
            Queja queja = quejaRepository.guardar(dto);
            return Response.status(Response.Status.CREATED).entity(queja).build();
        } catch (SQLException e) {
            return Response.serverError()
                .entity("{\"error\":\"" + e.getMessage() + "\"}").build();
        }
    }

    // GET /api/quejas/{id} - Consultar queja
    @GET
    @Path("/{id}")
    @Operation(summary = "Consultar queja por ID")
    public Response consultarQueja(@PathParam("id") Long id) {
        try {
            Queja queja = quejaRepository.buscarPorId(id);
            if (queja == null)
                return Response.status(Response.Status.NOT_FOUND)
                    .entity("{\"error\":\"Queja no encontrada\"}").build();
            return Response.ok(queja).build();
        } catch (SQLException e) {
            return Response.serverError()
                .entity("{\"error\":\"" + e.getMessage() + "\"}").build();
        }
    }

    // GET /api/quejas/ciudadano/{ciudadanoId} - Listar por ciudadano
    @GET
    @Path("/ciudadano/{ciudadanoId}")
    @Operation(summary = "Listar quejas de un ciudadano")
    public Response listarPorCiudadano(@PathParam("ciudadanoId") Long ciudadanoId) {
        try {
            List<Queja> lista = quejaRepository.listarPorCiudadano(ciudadanoId);
            return Response.ok(lista).build();
        } catch (SQLException e) {
            return Response.serverError()
                .entity("{\"error\":\"" + e.getMessage() + "\"}").build();
        }
    }

    // PUT /api/quejas/{id}/estado - Actualizar estado (solo FUNCIONARIO)
    @PUT
    @Path("/{id}/estado")
    @Operation(summary = "Actualizar estado de una queja (solo FUNCIONARIO)")
    public Response actualizarEstado(@PathParam("id") Long id, EstadoDTO estadoDTO,
                                     @Context ContainerRequestContext ctx) {
        // Seguridad: solo FUNCIONARIO puede cambiar el estado
        // El rol viene del JWT validado por JwtFiltro (visto en clase: Manejo_de_identidad.pptx)
        String rol = (String) ctx.getProperty("jwt.rol");
        if (!"FUNCIONARIO".equals(rol)) {
            return Response.status(Response.Status.FORBIDDEN)
                .entity("{\"error\":\"Acceso denegado. Solo los funcionarios pueden actualizar el estado de una queja.\"}")
                .build();
        }
        if (estadoDTO == null || estadoDTO.getEstado() == null)
            return Response.status(Response.Status.BAD_REQUEST)
                .entity("{\"error\":\"El campo estado es obligatorio\"}").build();

        String estado = estadoDTO.getEstado().toUpperCase();
        if (!List.of("EN_PROCESO", "RESUELTA", "CERRADA").contains(estado))
            return Response.status(Response.Status.BAD_REQUEST)
                .entity("{\"error\":\"Estado invalido. Use: EN_PROCESO, RESUELTA, CERRADA\"}").build();

        try {
            Queja queja = quejaRepository.buscarPorId(id);
            if (queja == null)
                return Response.status(Response.Status.NOT_FOUND)
                    .entity("{\"error\":\"Queja no encontrada\"}").build();

            // Actualizar en BD
            quejaRepository.actualizarEstado(id, estado, estadoDTO.getComentario());

            // Publicar evento a RabbitMQ (desacoplado de SSE)
            // ms-notificaciones consumira este mensaje y enviara el SSE
            publicador.publicar(id, queja.getCiudadanoId(), estado);

            return Response.ok("{\"mensaje\":\"Estado actualizado a " + estado + "\"}").build();
        } catch (SQLException e) {
            return Response.serverError()
                .entity("{\"error\":\"" + e.getMessage() + "\"}").build();
        }
    }

    // GET /api/quejas - Listar todas (para el funcionario)
    @GET
    @Operation(summary = "Listar todas las quejas")
    public Response listarTodas(@Context ContainerRequestContext ctx) {
        // Seguridad: solo FUNCIONARIO puede listar todas las quejas
        String rol = (String) ctx.getProperty("jwt.rol");
        if (!"FUNCIONARIO".equals(rol)) {
            return Response.status(Response.Status.FORBIDDEN)
                .entity("{\"error\":\"Acceso denegado. Solo funcionarios pueden ver todas las quejas.\"}")
                .build();
        }
        try {
            List<Queja> lista = quejaRepository.listarTodas();
            return Response.ok(lista).build();
        } catch (SQLException e) {
            return Response.serverError()
                .entity("{\"error\":\"" + e.getMessage() + "\"}").build();
        }
    }
}

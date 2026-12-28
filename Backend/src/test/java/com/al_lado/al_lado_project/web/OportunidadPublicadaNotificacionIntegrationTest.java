package com.al_lado.al_lado_project.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.al_lado.al_lado_project.dto.trabajo.EtiquetaDTO;
import com.al_lado.al_lado_project.dto.trabajo.OportunidadLaboralDTO;
import com.al_lado.al_lado_project.dto.usuario.UsuarioResumenDTO;
import com.al_lado.al_lado_project.entity.comunidad.Notificacion;
import com.al_lado.al_lado_project.entity.perfil.PreferenciaNotificacion;
import com.al_lado.al_lado_project.entity.trabajo.Etiqueta;
import com.al_lado.al_lado_project.entity.usuario.Empleador;
import com.al_lado.al_lado_project.entity.usuario.Trabajador;
import com.al_lado.al_lado_project.repository.comunidad.NotificacionRepository;
import com.al_lado.al_lado_project.repository.trabajo.EtiquetaRepository;
import com.al_lado.al_lado_project.repository.trabajo.OportunidadLaboralRepository;
import com.al_lado.al_lado_project.repository.usuario.EmpleadorRepository;
import com.al_lado.al_lado_project.repository.usuario.TrabajadorRepository;
import com.al_lado.al_lado_project.service.trabajo.OportunidadLaboralService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * #72/#52 (RF-12, HU-09 CA-01): al publicar una oferta nueva, cada trabajador
 * cuyas especialidades coinciden recibe un aviso dentro de la app.
 *
 * <p>Corre sobre la aplicación completa (H2, sin transacción de test) para que
 * el commit sea real: el aviso se genera después del commit y nunca si la
 * transacción del alta se revierte. Los datos usan nombres únicos y se borran
 * al terminar, porque la base en memoria se comparte con otras clases.</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
class OportunidadPublicadaNotificacionIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private PlatformTransactionManager transactionManager;
    @Autowired private OportunidadLaboralService oportunidadService;
    @Autowired private EmpleadorRepository empleadorRepository;
    @Autowired private TrabajadorRepository trabajadorRepository;
    @Autowired private EtiquetaRepository etiquetaRepository;
    @Autowired private OportunidadLaboralRepository oportunidadRepository;
    @Autowired private NotificacionRepository notificacionRepository;

    private TransactionTemplate tx;
    private String sufijo;
    private Empleador empleador;
    private Etiqueta plomeria;
    private Etiqueta jardineria;
    /** Plomería, sin preferencias guardadas (por defecto recibe alertas). */
    private Trabajador ana;
    /** Plomería, con alertas de nuevas ofertas activas. */
    private Trabajador eva;
    /** "PLOMERIA" sin tilde (otra etiqueta del catálogo): coincide como en el matching. */
    private Trabajador fran;
    private Etiqueta plomeriaSinTilde;
    /** Sólo Jardinería: no coincide. */
    private Trabajador beto;
    /** Plomería, pero desactivó las alertas de nuevas ofertas. */
    private Trabajador ceci;
    /** Plomería, cuenta deshabilitada. */
    private Trabajador dani;

    @BeforeEach
    void setUp() {
        tx = new TransactionTemplate(transactionManager);
        sufijo = UUID.randomUUID().toString().substring(0, 8);
        tx.executeWithoutResult(s -> {
            empleador = empleadorRepository.save(new Empleador("Empleador", correo("empleador"), "x"));
            plomeria = etiquetaRepository.save(new Etiqueta("Plomería " + sufijo));
            jardineria = etiquetaRepository.save(new Etiqueta("Jardinería " + sufijo));
            plomeriaSinTilde = etiquetaRepository.save(new Etiqueta("PLOMERIA " + sufijo));
            fran = trabajador("fran", plomeriaSinTilde, null, true);
            ana = trabajador("ana", plomeria, null, true);
            eva = trabajador("eva", plomeria, true, true);
            beto = trabajador("beto", jardineria, null, true);
            ceci = trabajador("ceci", plomeria, false, true);
            dani = trabajador("dani", plomeria, null, false);
        });
    }

    @AfterEach
    void limpiar() {
        SecurityContextHolder.clearContext();
        tx.executeWithoutResult(s -> {
            List<Long> usuarios = List.of(empleador.getId(), ana.getId(), eva.getId(), beto.getId(),
                    ceci.getId(), dani.getId(), fran.getId());
            usuarios.forEach(id -> notificacionRepository.deleteAll(
                    notificacionRepository.findByDestinatarioIdOrderByFechaCreacionDesc(id)));
            oportunidadRepository.deleteAll(oportunidadRepository.findAll().stream()
                    .filter(o -> o.getAutor() != null && empleador.getId().equals(o.getAutor().getId()))
                    .toList());
            trabajadorRepository.deleteAllById(List.of(ana.getId(), eva.getId(), beto.getId(),
                    ceci.getId(), dani.getId(), fran.getId()));
            etiquetaRepository.deleteAllById(List.of(plomeria.getId(), jardineria.getId(),
                    plomeriaSinTilde.getId()));
            empleadorRepository.deleteById(empleador.getId());
        });
    }

    private String correo(String nombre) {
        return nombre + "-" + sufijo + "@test.com";
    }

    private Trabajador trabajador(String nombre, Etiqueta especialidad, Boolean alertasNuevasOfertas,
                                  boolean habilitado) {
        Trabajador t = new Trabajador(nombre, correo(nombre), "x");
        t.setHabilitado(habilitado);
        t.addEspecialidad(especialidad);
        if (alertasNuevasOfertas != null) {
            t.setPreferenciaNotificacion(new PreferenciaNotificacion(t, true, false,
                    alertasNuevasOfertas, true));
        }
        return trabajadorRepository.save(t);
    }

    private RequestPostProcessor comoEmpleador() {
        return authentication(new UsernamePasswordAuthenticationToken(
                empleador, null, empleador.getAuthorities()));
    }

    private String cuerpo(Long etiquetaId, Long otraEtiquetaId) {
        String etiquetas = "{\"id\":" + etiquetaId + "}"
                + (otraEtiquetaId != null ? ",{\"id\":" + otraEtiquetaId + "}" : "");
        return """
            {"titulo":"Arreglo de cañería","contenido":"Pérdida en la cocina",
             "modalidad":"PRESENCIAL","activa":true,
             "autor":{"id":%d},"etiquetas":[%s]}
            """.formatted(empleador.getId(), etiquetas);
    }

    private Long publicar(Long etiquetaId) throws Exception {
        String respuesta = mockMvc.perform(post("/oportunidades")
                        .with(comoEmpleador())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo(etiquetaId, null)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        JsonNode json = objectMapper.readTree(respuesta);
        return json.get("id").asLong();
    }

    private List<Notificacion> avisos(Trabajador t) {
        return avisos(t.getId());
    }

    private List<Notificacion> avisos(Long usuarioId) {
        return notificacionRepository.findByDestinatarioIdOrderByFechaCreacionDesc(usuarioId).stream()
                .filter(n -> Notificacion.TIPO_NUEVA_OPORTUNIDAD.equals(n.getTipo()))
                .toList();
    }

    @Test
    void publicar_avisaSoloATrabajadoresCompatiblesAlVolverLaPeticion() throws Exception {
        long inicio = System.nanoTime();
        Long ofertaId = publicar(plomeria.getId());
        Duration demora = Duration.ofNanos(System.nanoTime() - inicio);

        // Los avisos ya existen cuando la petición devuelve la respuesta (< 30 s, HU-09).
        assertThat(demora).isLessThan(Duration.ofSeconds(30));
        for (Trabajador compatible : List.of(ana, eva, fran)) {
            List<Notificacion> recibidos = avisos(compatible);
            assertThat(recibidos).hasSize(1);
            Notificacion aviso = recibidos.get(0);
            assertThat(aviso.getReferenciaId()).isEqualTo(ofertaId);
            assertThat(aviso.isLeida()).isFalse();
            assertThat(aviso.getTitulo()).isEqualTo("Nueva oportunidad compatible");
            assertThat(aviso.getMensaje())
                    .isEqualTo("Se publicó \"Arreglo de cañería\", que coincide con tus especialidades.");
        }
        assertThat(avisos(beto)).as("especialidad que no coincide").isEmpty();
        assertThat(avisos(ceci)).as("alertas de nuevas ofertas desactivadas").isEmpty();
        assertThat(avisos(dani)).as("cuenta deshabilitada").isEmpty();
        assertThat(notificacionRepository.findByDestinatarioIdOrderByFechaCreacionDesc(empleador.getId()))
                .as("el autor no recibe aviso").isEmpty();
    }

    @Test
    void editarCerrarYReactivar_noDuplicaElAviso() throws Exception {
        Long ofertaId = publicar(plomeria.getId());

        for (boolean activa : List.of(true, false, true)) {
            String cuerpo = cuerpo(plomeria.getId(), null).replace("\"activa\":true", "\"activa\":" + activa);
            mockMvc.perform(put("/oportunidades/" + ofertaId)
                            .with(comoEmpleador())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(cuerpo))
                    .andExpect(status().isOk());
        }

        assertThat(avisos(ana)).hasSize(1);
        assertThat(avisos(eva)).hasSize(1);
    }

    @Test
    void altaFallida_noAvisaANadieNiPersiste() throws Exception {
        mockMvc.perform(post("/oportunidades")
                        .with(comoEmpleador())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo(plomeria.getId(), 987654321L)))
                .andExpect(status().isNotFound());

        assertThat(avisos(ana)).isEmpty();
        assertThat(avisos(eva)).isEmpty();
        assertThat(oportunidadRepository.findAll().stream()
                .filter(o -> o.getAutor() != null && empleador.getId().equals(o.getAutor().getId())))
                .isEmpty();
    }

    @Test
    void altaRevertidaTrasGuardar_noAvisaANadie() {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                empleador, null, empleador.getAuthorities()));
        OportunidadLaboralDTO dto = new OportunidadLaboralDTO();
        dto.setTitulo("Arreglo de cañería");
        dto.setContenido("Pérdida en la cocina");
        UsuarioResumenDTO autor = new UsuarioResumenDTO();
        autor.setId(empleador.getId());
        dto.setAutor(autor);
        EtiquetaDTO etiqueta = new EtiquetaDTO();
        etiqueta.setId(plomeria.getId());
        dto.setEtiquetas(new java.util.HashSet<>(List.of(etiqueta)));

        List<Long> creadas = new ArrayList<>();
        tx.executeWithoutResult(s -> {
            creadas.add(oportunidadService.guardar(dto).getId());
            s.setRollbackOnly();
        });

        assertThat(creadas).hasSize(1).doesNotContainNull();
        assertThat(oportunidadRepository.findById(creadas.get(0))).isEmpty();
        assertThat(avisos(ana)).isEmpty();
        assertThat(avisos(eva)).isEmpty();
    }
}

package com.al_lado.al_lado_project.service.trabajo;

/**
 * RF-12, HU-09 CA-01 (#72/#52): aviso dentro de la app a los trabajadores cuyas
 * especialidades coinciden con una oferta recién publicada.
 */
public interface AvisoNuevaOportunidadService {

    /**
     * Crea una notificación {@code NUEVA_OPORTUNIDAD} (referencia = id de la oferta)
     * para cada trabajador habilitado con alguna especialidad de la oferta y las
     * alertas de nuevas ofertas activas. No avisa al autor ni si la oferta ya no
     * existe, está cerrada o no tiene etiquetas.
     *
     * @param oportunidadId oferta ya confirmada en la base
     * @return cantidad de avisos creados
     */
    int avisarTrabajadoresCompatibles(Long oportunidadId);
}

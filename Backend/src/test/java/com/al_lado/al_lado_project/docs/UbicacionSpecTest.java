package com.al_lado.al_lado_project.docs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * R3-003: el spec se ubica en {@code Backend/docs/openapi.yaml} se corra desde
 * Maven (basedir), desde {@code Backend/} o desde la raíz del repo (IDE), y
 * nunca en un {@code docs/} suelto.
 */
class UbicacionSpecTest {

    @TempDir
    Path repo;

    private Path backend() throws Exception {
        Path backend = Files.createDirectories(repo.resolve("Backend"));
        Files.writeString(backend.resolve("pom.xml"), "<project/>");
        return backend;
    }

    @Test
    void usaElBasedirDeMaven() throws Exception {
        Path backend = backend();
        assertEquals(backend.resolve("docs/openapi.yaml"),
                OpenApiContractTest.ubicarSpec(backend.toString(), repo));
    }

    @Test
    void sinBasedirDesdeBackend() throws Exception {
        Path backend = backend();
        assertEquals(backend.resolve("docs/openapi.yaml"), OpenApiContractTest.ubicarSpec(null, backend));
    }

    @Test
    void sinBasedirDesdeLaRaizDelRepo() throws Exception {
        Path backend = backend();
        assertEquals(backend.resolve("docs/openapi.yaml"), OpenApiContractTest.ubicarSpec(null, repo));
    }

    @Test
    void sinProyectoReconocibleFallaEnVezDeEscribirEnCualquierLado() {
        assertThrows(IllegalStateException.class, () -> OpenApiContractTest.ubicarSpec(null, repo));
    }
}

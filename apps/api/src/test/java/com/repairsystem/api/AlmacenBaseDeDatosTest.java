package com.repairsystem.api;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.repairsystem.api.service.AlmacenBaseDeDatos;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

/** Prueba con la base de datos real (la de Docker): comprueba que la tabla y las consultas funcionan. */
@SpringBootTest
class AlmacenBaseDeDatosTest {

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void guardaYLeeLosMismosBytes() {
        AlmacenBaseDeDatos almacen = new AlmacenBaseDeDatos(jdbc);
        String ruta = "pruebas/" + UUID.randomUUID() + ".bin";
        byte[] datos = new byte[2048];
        for (int i = 0; i < datos.length; i++) {
            datos[i] = (byte) i;
        }
        try {
            almacen.guardar(ruta, datos);

            assertArrayEquals(datos, almacen.leer(ruta).orElseThrow());
        } finally {
            jdbc.update("DELETE FROM archivo_almacenado WHERE ruta = ?", ruta);
        }
    }

    @Test
    void unaRutaQueNoExisteDaVacio() {
        assertTrue(new AlmacenBaseDeDatos(jdbc).leer("pruebas/no-existe-" + UUID.randomUUID()).isEmpty());
    }
}

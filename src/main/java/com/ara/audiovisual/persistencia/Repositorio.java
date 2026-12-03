package com.ara.audiovisual.persistencia;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.ObjectInputFilter;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.function.Function;

/**
 * Guarda y carga {@link Datos} en un archivo local. Todas las operaciones están
 * sincronizadas y cada escritura se guarda de forma atómica (archivo temporal + renombrado).
 */
public class Repositorio {
    private static final String FILTRO =
            "com.ara.audiovisual.**;java.util.*;java.time.*;java.lang.*;!*";

    private final Path archivo;
    private Datos datos;

    public Repositorio(Path archivo) {
        this.archivo = archivo;
        this.datos = cargar();
    }

    public boolean estabaVacio() {
        return datos.usuarios.isEmpty();
    }

    public synchronized <T> T leer(Function<Datos, T> consulta) {
        return consulta.apply(datos);
    }

    /** Ejecuta un cambio y lo guarda. Si el cambio lanza una excepción, no se guarda nada. */
    public synchronized <T> T escribir(Function<Datos, T> cambio) {
        T resultado = cambio.apply(datos);
        guardar();
        return resultado;
    }

    public synchronized byte[] serializar() {
        try (ByteArrayOutputStream bytes = new ByteArrayOutputStream();
             ObjectOutputStream out = new ObjectOutputStream(bytes)) {
            out.writeObject(datos);
            out.flush();
            return bytes.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo serializar los datos", e);
        }
    }

    private Datos cargar() {
        if (!Files.exists(archivo)) {
            return new Datos();
        }
        try (InputStream in = Files.newInputStream(archivo);
             ObjectInputStream ois = new ObjectInputStream(in)) {
            ois.setObjectInputFilter(ObjectInputFilter.Config.createFilter(FILTRO));
            return (Datos) ois.readObject();
        } catch (IOException | ClassNotFoundException e) {
            throw new IllegalStateException("No se pudo leer el archivo de datos: " + archivo, e);
        }
    }

    private void guardar() {
        try {
            Files.createDirectories(archivo.toAbsolutePath().getParent());
            Path temporal = archivo.resolveSibling(archivo.getFileName() + ".tmp");
            Files.write(temporal, serializar());
            Files.move(temporal, archivo, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo guardar el archivo de datos", e);
        }
    }
}

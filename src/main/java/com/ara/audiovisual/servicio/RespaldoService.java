package com.ara.audiovisual.servicio;

import com.ara.audiovisual.modelo.TipoAccion;
import com.ara.audiovisual.modelo.Usuario;
import com.ara.audiovisual.persistencia.Repositorio;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** Respaldo manual: el administrador genera un .zip con todos los datos cuando lo decide. */
public class RespaldoService {
    private static final DateTimeFormatter SELLO = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");
    private final Repositorio repo;

    RespaldoService(Repositorio repo) {
        this.repo = repo;
    }

    public Path respaldar(Usuario actor, Path carpeta) {
        Permisos.exigirAdmin(actor);
        if (carpeta == null || !Files.isDirectory(carpeta)) {
            throw new ReglaNegocioException("Seleccione una carpeta de destino válida.");
        }
        byte[] datos = repo.serializar();
        Path zip = carpeta.resolve("respaldo_" + LocalDateTime.now().format(SELLO) + ".zip");
        try (OutputStream out = Files.newOutputStream(zip);
             ZipOutputStream z = new ZipOutputStream(out)) {
            z.putNextEntry(new ZipEntry("datos.bin"));
            z.write(datos);
            z.closeEntry();
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo crear el respaldo", e);
        }
        repo.escribir(d -> {
            AuditoriaService.anotar(d, actor.getUsername(), TipoAccion.RESPALDO,
                    "Generó respaldo manual: " + zip.getFileName());
            return null;
        });
        return zip;
    }
}

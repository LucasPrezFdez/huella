package io.github.lucasprezfdez.huella;

import io.github.lucasprezfdez.huella.comun.Nif;
import io.github.lucasprezfdez.huella.comun.NifNoValido;
import io.github.lucasprezfdez.huella.empresas.Empresa;
import io.github.lucasprezfdez.huella.empresas.Empresas;
import io.github.lucasprezfdez.huella.empresas.Pertenencia;
import io.github.lucasprezfdez.huella.empresas.Pertenencias;
import io.github.lucasprezfdez.huella.empresas.Rol;
import io.github.lucasprezfdez.huella.empresas.Usuario;
import io.github.lucasprezfdez.huella.empresas.Usuarios;
import io.github.lucasprezfdez.huella.empresas.sesion.UsuarioEnSesion;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Crea empresas y usuarios nuevos para cada test. Los NIF se generan en memoria y no se escriben en ningún sitio. */
@TestComponent
public class Datos {

    public static final String CLAVE = "una-clave-de-prueba";
    private static final AtomicInteger SIGUIENTE = new AtomicInteger();

    private final Empresas empresas;
    private final Usuarios usuarios;
    private final Pertenencias pertenencias;
    private final PasswordEncoder cifrador;

    Datos(Empresas empresas, Usuarios usuarios, Pertenencias pertenencias, PasswordEncoder cifrador) {
        this.empresas = empresas;
        this.usuarios = usuarios;
        this.pertenencias = pertenencias;
        this.cifrador = cifrador;
    }

    public Empresa empresa() {
        return empresas.save(new Empresa(nifNuevo(), "Empresa de prueba", "Calle Mayor, 1", "15001", "A Coruña", false));
    }

    public UsuarioEnSesion usuario() {
        var u = usuarios.save(new Usuario(UUID.randomUUID() + "@ejemplo.test", "Persona de prueba", cifrador.encode(CLAVE)));
        return new UsuarioEnSesion(u.getId(), u.getCorreo(), u.getNombre(), u.getClave());
    }

    public UsuarioEnSesion usuario(Empresa empresa, Rol rol) {
        var sesion = usuario();
        dar(sesion, empresa, rol);
        return sesion;
    }

    public void dar(UsuarioEnSesion usuario, Empresa empresa, Rol rol) {
        pertenencias.save(new Pertenencia(usuarios.findById(usuario.id()).orElseThrow(), empresa, rol));
    }

    public static Nif nifNuevo() {
        String numero = "%08d".formatted(SIGUIENTE.incrementAndGet());
        for (char letra = 'A'; letra <= 'Z'; letra++) {
            try {
                return new Nif(numero + letra);
            } catch (NifNoValido e) {
                // no es su letra: probar la siguiente
            }
        }
        throw new AssertionError("Todo número tiene su letra");
    }
}

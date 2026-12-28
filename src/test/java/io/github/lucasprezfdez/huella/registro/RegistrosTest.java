package io.github.lucasprezfdez.huella.registro;

import static io.github.lucasprezfdez.huella.Escenario.linea;
import static io.github.lucasprezfdez.huella.registro.XmlDeRegistro.texto;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.lucasprezfdez.huella.Api;
import io.github.lucasprezfdez.huella.BaseCompartida;
import io.github.lucasprezfdez.huella.Datos;
import io.github.lucasprezfdez.huella.Escenario;
import io.github.lucasprezfdez.huella.PostgresDePrueba;
import io.github.lucasprezfdez.huella.RelojDePrueba;
import io.github.lucasprezfdez.huella.TestDeAplicacion;
import io.github.lucasprezfdez.huella.comun.bd.EmpresaActiva;
import io.github.lucasprezfdez.huella.empresas.Empresas;
import java.sql.Connection;
import java.sql.DriverManager;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.info.BuildProperties;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

@TestDeAplicacion
class RegistrosTest {

    @Autowired Api api;
    @Autowired Datos datos;
    @Autowired RelojDePrueba reloj;
    @Autowired Cadena cadena;
    @Autowired Verificador verificador;
    @Autowired EsquemaAeat esquema;
    @Autowired Empresas empresas;
    @Autowired BuildProperties build;
    @Autowired JdbcClient jdbc;
    @Autowired TransactionTemplate tx;

    private Escenario e;

    @BeforeEach
    void preparar() {
        reloj.fijar("2026-12-28T12:00:00");
        e = new Escenario(api, datos);
    }

    @AfterEach
    void soltarElReloj() {
        reloj.soltar();
    }

    /** Una de cada: F1 con tres tipos de IVA y retención, F2, R1 y anulación. */
    private void llenarLaCadena() {
        var original = e.emitida(e.completa("15", linea("3", "0.335", "21"), linea("7", "1.115", "10"), linea("1", "2.225", "4")));
        var simple = e.emitida(e.simplificada(linea("1", "10", "21")));
        var abono = api.crear(e.administrador, e.ruta + "/facturas/" + original + "/rectificar", e.rectificativa("R1", e.rectificativa));
        assertThat(e.emitir(abono).estado()).isEqualTo(200);
        assertThat(anular(simple).estado()).isEqualTo(200);
    }

    @Test
    void unaCadenaPorEmpresaConTodasSusSeriesYAnulaciones() {
        llenarLaCadena();
        var registros = registros();
        assertThat(registros).extracting(Registro::posicion).containsExactly(1, 2, 3, 4);
        assertThat(registros).extracting(Registro::numSerie).containsExactly("F-2026-000001", "S-2026-000001", "R-2026-000001", "S-2026-000001");
        assertThat(registros.getLast().tipo()).isEqualTo(Registro.Tipo.ANULACION);
        assertThat(verificar()).isEqualTo(new Verificador.Resultado(true, 4, List.of()));

        var otra = new Escenario(api, datos);
        otra.emitida(otra.completa("0", linea("1", "10", "21")));
        assertThat(EmpresaActiva.en(otra.empresa, () -> verificador.verificar()).registros()).isEqualTo(1);
    }

    @Test
    void elXmlLlevaLosDatosDeLaFacturaYDelSistema() {
        llenarLaCadena();
        var alta = XmlDeRegistro.leer(registros().getFirst().xml());
        assertThat(texto(alta, "CuotaTotal")).isEqualTo("1.08"); // 0,21 de 1,01; 0,78 de 7,81, y 0,09 de 2,23
        assertThat(texto(alta, "Destinatarios/IDDestinatario/NIF")).isEqualTo("89890002E");
        assertThat(texto(alta, "Encadenamiento/PrimerRegistro")).isEqualTo("S");
        assertThat(texto(alta, "FechaHoraHusoGenRegistro")).isEqualTo("2026-12-28T12:00:00+01:00");
        assertThat(texto(alta, "SistemaInformatico/NIF")).isEqualTo("89890001K");
        assertThat(texto(alta, "SistemaInformatico/Version")).isEqualTo(build.getVersion());
        assertThat(texto(alta, "SistemaInformatico/NumeroInstalacion")).isEqualTo(empresas.findById(e.empresa).orElseThrow().getNumeroInstalacion());
        assertThat(texto(alta, "SistemaInformatico/IndicadorMultiplesOT")).isEqualTo("S"); // hay más empresas en la base de pruebas

        assertThat(texto(XmlDeRegistro.leer(registros().get(1).xml()), "Destinatarios")).as("una F2 va sin destinatario").isEmpty();
        var rectificativa = XmlDeRegistro.leer(registros().get(2).xml());
        assertThat(texto(rectificativa, "TipoRectificativa")).isEqualTo("I");
        assertThat(texto(rectificativa, "FacturasRectificadas/IDFacturaRectificada/NumSerieFactura")).isEqualTo("F-2026-000001");
    }

    @Test
    void elXmlDescargadoCumpleElEsquemaYLlevaElRegistroTalCual() {
        llenarLaCadena();
        List<String> ids = api.get(e.administrador, e.ruta + "/registros").leer("$.elementos[*].id");
        assertThat(ids).hasSize(4);
        for (String id : ids) {
            var xml = api.get(e.administrador, e.ruta + "/registros/" + id + "/xml");
            assertThat(xml.estado()).isEqualTo(200);
            esquema.validar(xml.cuerpo());
            assertThat(xml.cuerpo()).contains(tx(() -> cadena.porId(UUID.fromString(id)).orElseThrow()).xml());
        }
        // Control: el esquema sí rechaza un XML que no cumple.
        assertThatThrownBy(() -> esquema.validar(registros().getFirst().xml().replace("<sf:TipoFactura>F1", "<sf:TipoFactura>F9")))
                .hasMessage("El registro no cumple el esquema de la AEAT");
    }

    @Test
    void losTextosRarosNoRompenElRegistro() {
        String rara = "{\"descripcion\":\"" + "<b>&\\u0001 Ñ €😀".repeat(20) + "\",\"cantidad\":\"1\",\"precio\":\"10\",\"descuento\":\"0\",\"tipoIva\":\"21\"}";
        String otra = rara.replace("<b>", "\\\"'");
        e.emitida(e.completa("0", rara, otra, rara.replace("Ñ", "Ü")));
        assertThat(verificar().correcta()).isTrue();
        assertThat(texto(XmlDeRegistro.leer(registros().getFirst().xml()), "DescripcionOperacion")).hasSizeLessThanOrEqualTo(500).endsWith("…");
    }

    @Test
    void anularConservaElNumeroYSoloSePuedeUnaVez() {
        var primera = e.emitida(e.completa("0", linea("1", "10", "21")));
        assertThat(api.aLaVez(4, e.administrador, e.ruta + "/facturas/" + primera + "/anular", null)).containsExactly(200, 409, 409, 409);
        assertThat(e.ver(primera).<String>leer("$.estado")).isEqualTo("ANULADA");
        assertThat(e.ver(primera).<String>leer("$.numero")).isEqualTo("F-2026-000001");
        var segunda = e.emitida(e.completa("0", linea("1", "10", "21")));
        assertThat(e.ver(segunda).<String>leer("$.numero")).isEqualTo("F-2026-000002");
        assertThat(anular(e.borrador(e.completa("0", linea("1", "10", "21")))).estado()).isEqualTo(409);

        var abono = api.crear(e.administrador, e.ruta + "/facturas/" + segunda + "/rectificar", e.rectificativa("R1", e.rectificativa));
        assertThat(anular(segunda).estado()).as("tiene una rectificativa").isEqualTo(409);
        assertThat(e.emitir(abono).estado()).isEqualTo(200);
        assertThat(anular(abono).estado()).isEqualTo(200);
        assertThat(anular(segunda).estado()).isEqualTo(200);
        assertThat(verificar()).isEqualTo(new Verificador.Resultado(true, 6, List.of()));
    }

    @Test
    void siElRelojSeAtrasaSeEmiteYQuedaAnotado() {
        e.emitida(e.completa("0", linea("1", "10", "21")));
        reloj.fijar("2026-12-28T11:30:00");
        e.emitida(e.completa("0", linea("1", "10", "21")));
        assertThat(api.get(e.administrador, e.ruta + "/auditoria").<List<String>>leer("$.elementos[*].accion")).contains("Reloj atrasado");
        assertThat(verificar().correcta()).isTrue();
    }

    @Test
    void niLaAplicacionNiElDuenoPuedenTocarUnRegistro() throws Exception {
        e.emitida(e.completa("0", linea("1", "10", "21")));
        for (String sql : List.of("UPDATE registro SET huella = huella", "DELETE FROM registro", "TRUNCATE registro")) {
            assertThatThrownBy(() -> tx(() -> jdbc.sql(sql).update())).as(sql).hasStackTraceContaining("permission denied");
            try (var dueno = DriverManager.getConnection(BaseCompartida.POSTGRES.getJdbcUrl(), "huella_owner", PostgresDePrueba.CLAVE)) {
                assertThatThrownBy(() -> dueno.createStatement().execute(sql.replace("registro", "huella.registro")))
                        .as(sql).hasMessageContaining("no se puede modificar ni borrar");
            }
        }
    }

    /** Criterio de cierre: cada carácter del XML y cada columna, uno a uno, en un alta y en una anulación. */
    @Test
    void cualquierCambioEnCualquierCampoSeDetecta() {
        llenarLaCadena();
        var todos = registros();
        for (int i : new int[] {0, 2, 3}) {
            var r = todos.get(i);
            var anterior = i == 0 ? null : todos.get(i - 1);
            assertThat(Comprobacion.problemas(r, anterior)).isEmpty();
            var alterados = new ArrayList<Registro>();
            for (int c = 0; c < r.xml().length(); c++) {
                char otro = r.xml().charAt(c) == '0' ? '1' : '0';
                alterados.add(conXml(r, r.xml().substring(0, c) + otro + r.xml().substring(c + 1)));
            }
            alterados.add(new Registro(UUID.randomUUID(), r.empresaId(), r.posicion(), r.tipo(), r.facturaId(), r.numSerie(), r.fechaExpedicion(), r.generado(), r.huella(), r.xml(), r.sello()));
            alterados.add(new Registro(r.id(), UUID.randomUUID(), r.posicion(), r.tipo(), r.facturaId(), r.numSerie(), r.fechaExpedicion(), r.generado(), r.huella(), r.xml(), r.sello()));
            alterados.add(new Registro(r.id(), r.empresaId(), r.posicion() + 1, r.tipo(), r.facturaId(), r.numSerie(), r.fechaExpedicion(), r.generado(), r.huella(), r.xml(), r.sello()));
            alterados.add(new Registro(r.id(), r.empresaId(), r.posicion(), Registro.Tipo.values()[1 - r.tipo().ordinal()], r.facturaId(), r.numSerie(), r.fechaExpedicion(), r.generado(), r.huella(), r.xml(), r.sello()));
            alterados.add(new Registro(r.id(), r.empresaId(), r.posicion(), r.tipo(), UUID.randomUUID(), r.numSerie(), r.fechaExpedicion(), r.generado(), r.huella(), r.xml(), r.sello()));
            alterados.add(new Registro(r.id(), r.empresaId(), r.posicion(), r.tipo(), r.facturaId(), r.numSerie() + "0", r.fechaExpedicion(), r.generado(), r.huella(), r.xml(), r.sello()));
            alterados.add(new Registro(r.id(), r.empresaId(), r.posicion(), r.tipo(), r.facturaId(), r.numSerie(), r.fechaExpedicion().plusDays(1), r.generado(), r.huella(), r.xml(), r.sello()));
            alterados.add(new Registro(r.id(), r.empresaId(), r.posicion(), r.tipo(), r.facturaId(), r.numSerie(), r.fechaExpedicion(), "2026-12-28T12:00:01+01:00", r.huella(), r.xml(), r.sello()));
            alterados.add(new Registro(r.id(), r.empresaId(), r.posicion(), r.tipo(), r.facturaId(), r.numSerie(), r.fechaExpedicion(), r.generado(), "A".repeat(64), r.xml(), r.sello()));
            alterados.add(new Registro(r.id(), r.empresaId(), r.posicion(), r.tipo(), r.facturaId(), r.numSerie(), r.fechaExpedicion(), r.generado(), r.huella(), r.xml(), "A".repeat(64)));
            assertThat(alterados).allSatisfy(a -> assertThat(Comprobacion.problemas(a, anterior)).isNotEmpty());
        }
    }

    /** Lo mismo de punta a punta: un superusuario se salta el trigger y cambia o borra filas en la base de datos. */
    @Test
    void elVerificadorDetectaLoQueCambieUnSuperusuario() throws Exception {
        for (String sql : List.of(
                "UPDATE huella.registro SET xml = replace(xml, 'Cliente de prueba', 'Otro cliente') WHERE empresa_id = ? AND posicion = 1",
                "UPDATE huella.registro SET factura_id = gen_random_uuid() WHERE empresa_id = ? AND posicion = 2",
                "DELETE FROM huella.registro WHERE empresa_id = ? AND posicion = 2",
                "DELETE FROM huella.registro WHERE empresa_id = ? AND posicion = 4",
                "DELETE FROM huella.registro WHERE empresa_id = ?")) {
            e = new Escenario(api, datos);
            llenarLaCadena();
            assertThat(verificar().correcta()).isTrue();
            comoSuperusuario(sql);
            assertThat(verificar().correcta()).as(sql).isFalse();
        }
        var ultima = e.borrador(e.completa("0", linea("1", "10", "21")));
        assertThat(e.emitir(ultima).estado()).as("no se encadena sobre un registro que no cuadra").isEqualTo(409);
        assertThat(e.ver(ultima).<String>leer("$.estado")).isEqualTo("BORRADOR");
    }

    private void comoSuperusuario(String sql) throws Exception {
        var postgres = BaseCompartida.POSTGRES;
        try (Connection c = DriverManager.getConnection(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword())) {
            c.createStatement().execute("SET session_replication_role = replica"); // desactiva los triggers en esta conexión
            var orden = c.prepareStatement(sql);
            orden.setObject(1, e.empresa);
            assertThat(orden.executeUpdate()).isPositive();
        }
    }

    private static Registro conXml(Registro r, String xml) {
        return new Registro(r.id(), r.empresaId(), r.posicion(), r.tipo(), r.facturaId(), r.numSerie(), r.fechaExpedicion(), r.generado(), r.huella(), xml, r.sello());
    }

    private Api.Respuesta anular(UUID factura) {
        return api.post(e.administrador, e.ruta + "/facturas/" + factura + "/anular", null);
    }

    private Verificador.Resultado verificar() {
        return EmpresaActiva.en(e.empresa, () -> verificador.verificar());
    }

    private List<Registro> registros() {
        return tx(() -> cadena.desde(1, 100));
    }

    private <T> T tx(java.util.function.Supplier<T> trabajo) {
        return EmpresaActiva.en(e.empresa, () -> tx.execute(t -> trabajo.get()));
    }
}

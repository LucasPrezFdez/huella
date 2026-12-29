# huella

[Leer en castellano](README.md)

Invoicing for small businesses and freelancers in Spain, with several companies in one installation. Every invoice leaves a record chained to the previous one, as described in the Spanish anti-fraud regulation (Royal Decree 1007/2023), and the application checks that nobody has tampered with any of them. *Huella* means both "fingerprint" and "hash".

> **This is a demo, not a product for real invoicing.** This version neither sends the records to the Spanish tax agency (AEAT) nor signs them, so it does not comply with the regulation in any of its modes, and it has no statement of compliance.

![An issued invoice with the fingerprint of its record](docs/capturas/factura.png)

## Try it

All you need is Docker:

```sh
git clone https://github.com/LucasPrezFdez/huella.git
cd huella
docker compose up --build
```

The first build takes a few minutes. Then open <http://localhost:8080> and pick one of the three sample users. The interface is in Spanish.

| User | Can |
|---|---|
| `admin@ejemplo.test` | Do everything in both companies |
| `facturacion@ejemplo.test` | Issue invoices in one company and read the other |
| `consulta@ejemplo.test` | Read both and change nothing |

The password is `prueba-huella`. Only the AEAT's own sample tax IDs are accepted, so do not enter a real one. `docker compose down -v` deletes the data.

**What to look at in five minutes:** issue the draft that is already there (*Emitir*), download its PDF, find its record under *Registros* and press *Comprobar la cadena* to verify the chain. Then sign in as the read-only user and see what disappears.

## What it does

- Full, simplified and corrective invoices, with 21, 10 and 4% VAT and income tax withholding.
- PDF with the tax QR code.
- One record for each invoice issued or cancelled, with its hash and its XML.
- Ledger of issued invoices, with CSV export.
- A home page with what is paid, pending and overdue, and payments recorded per invoice, including partial ones.
- Customers, products, invoice series, three roles per company and an audit log.

## What it guarantees, and how that is checked

Every claim has a test that runs on each change against a real PostgreSQL.

| Guarantee | How it is checked |
|---|---|
| Numbering has no gaps or duplicates | 50 threads issue 1,000 invoices at once, then again with one in ten failing ([`EmisionTest`](src/test/java/io/github/lucasprezfdez/huella/facturacion/EmisionTest.java)) |
| A company never sees another company's data | Every endpoint is called with foreign identifiers. Adding one without its case breaks the test ([`AislamientoTest`](src/test/java/io/github/lucasprezfdez/huella/AislamientoTest.java)) |
| Nobody changes a record unnoticed | The database rejects the change. If a superuser bypasses it, the verifier finds any altered field ([`RegistrosTest`](src/test/java/io/github/lucasprezfdez/huella/registro/RegistrosTest.java)) |
| The hash is the one the AEAT defines | It matches the official examples, and the XML validates against the AEAT schemas ([`HuellaTest`](src/test/java/io/github/lucasprezfdez/huella/registro/HuellaTest.java)) |
| Totals add up to the cent | Property-based tests with generated amounts ([`TotalesTest`](src/test/java/io/github/lucasprezfdez/huella/facturacion/calculo/TotalesTest.java)) |
| The interface is accessible | Playwright walks through every screen on desktop, dark mode and mobile, and axe reports no violations ([`web/e2e`](web/e2e)) |

None of this proves that the AEAT would accept the records: that cannot be tested without a certificate ([ADR-002](docs/adr/002-entorno-de-pruebas-y-simulador.md), in Spanish).

![The chain of records](docs/capturas/registros.png)

## How it is built

Java 25, Spring Boot 4, PostgreSQL 19 and Angular 22. A single application, split into modules whose boundaries are enforced by Spring Modulith.

```mermaid
flowchart TB
    person(["<b>User</b><br/>administrator, invoicing or read-only"])
    subgraph installation ["huella"]
        web["<b>Web interface</b><br/>[Angular]<br/>Does no maths: it asks the API"]
        subgraph app ["Application [Java, Spring Boot]"]
            facturacion["<b>facturacion</b><br/>drafts, numbering, PDF and ledger"]
            registro["<b>registro</b><br/>hash, chain, XML and verifier"]
            catalogo["<b>catalogo</b><br/>customers, products and VAT"]
            empresas["<b>empresas</b><br/>session, roles and active company"]
            auditoria["<b>auditoria</b><br/>who did what"]
        end
        db[("<b>PostgreSQL</b><br/>row-level security and<br/>records that cannot be changed")]
    end
    person -->|HTTPS| web
    web -->|JSON| app
    facturacion --> registro
    facturacion --> catalogo
    app -->|SQL| db
```

The hard decisions and the options that were rejected are in the [architecture decision records](docs/adr/) (in Spanish). Start with [gapless numbering under concurrency](docs/adr/005-numeracion-sin-huecos.md), [tenant isolation](docs/adr/004-aislamiento-entre-empresas.md) and [tamper-evident records](docs/adr/007-inmutabilidad-de-los-registros.md). With the application running, sign in and try the API at `/api-docs`; its contract is in [`docs/openapi.json`](docs/openapi.json).

## Development

```sh
./mvnw verify                        # needs JDK 25 and Docker
cd web && npm ci && npm test         # needs Node 24
npm start                            # interface on :4200, against the API on :8080
```

## What is missing

- Sending the records to a simulator of the AEAT service, planned for 1.1.0.
- Recovering a forgotten password: an administrator creates the users and each one changes their own, but huella sends no email.
- Everything the [proposal](docs/propuesta.md#fuera-de-alcance) leaves out on purpose.

[lacre](https://github.com/manuel-umu/lacre) is an existing Java component for VERI\*FACTU records. huella is a complete application, with its users and invoices.

## Use of AI

This project was built with the help of Claude Code. Each pull request states what the AI did and how it was reviewed.

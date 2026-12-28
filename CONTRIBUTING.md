# Cómo se trabaja en huella

huella lo hace una persona, con ayuda de IA. No hay equipo ni segundo revisor. Los issues y los pull requests están para trabajar en pasos pequeños y dejar escrito el porqué de cada uno.

## De la tarea a `main`

1. **Issue.** Cada tarea tiene el suyo, con criterios de aceptación que se pueden comprobar, dentro del milestone de su hito.
2. **Rama** desde `main`: `tipo/numero-descripcion`, por ejemplo `feat/12-emitir-factura`.
3. **Pull request** con la plantilla completa y `Closes #12`. Si no se puede revisar de una sentada, se parte en dos.
4. **Revisión.** Leo el diff entero en GitHub antes de fusionar. Lo que encuentro se corrige en la misma rama.
5. **Fusión** con *squash* y la CI en verde. Cada PR deja un commit en `main`.

## Commits

El título del PR sigue [Conventional Commits](https://www.conventionalcommits.org/es/v1.0.0/), porque acaba siendo el commit de `main`: `feat(facturacion): numerar al emitir`.

Tipos: `feat`, `fix`, `docs`, `test`, `refactor`, `perf`, `build`, `ci`, `chore` y `revert`.

## Decisiones

Las decisiones de arquitectura van en [`docs/adr/`](docs/adr/README.md). Un ADR aceptado no se edita: se sustituye por otro.

## Uso de IA

Cada PR dice qué hizo la IA y cómo lo revisé. No se fusiona nada que yo no sepa explicar. Los commits en los que participa llevan su `Co-Authored-By`.

## Datos

- Ningún dato personal, tampoco en los issues, los commits o las capturas. Los únicos NIF admitidos están en [`scripts/nif-permitidos.txt`](scripts/nif-permitidos.txt).
- Ni certificados, ni claves, ni ficheros `.env`.
- Los commits usan el correo `noreply` de GitHub.

## Antes de abrir el PR

Con Node 24:

```sh
node --test scripts/comprobar-repositorio.test.mjs
node scripts/comprobar-repositorio.mjs
node m0/huellas.mjs
```

La CI repite estas comprobaciones, pero lo hace después del *push*, cuando la rama ya es pública. Ejecútalas antes.

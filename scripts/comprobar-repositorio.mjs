// Comprobaciones del repositorio, sin dependencias (ADR-002 y ADR-012).
//
//   node scripts/comprobar-repositorio.mjs                      ficheros
//   node scripts/comprobar-repositorio.mjs --titulo "feat: x"   título del PR
//   node scripts/comprobar-repositorio.mjs --commits a..b       commits del PR
//
// El log de la CI es público: nunca se imprime el NIF ni el correo encontrados, solo dónde están.

import { execFileSync } from 'node:child_process';
import { existsSync, readFileSync, readdirSync } from 'node:fs';
import { dirname, join, posix, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const RAIZ = resolve(dirname(fileURLToPath(import.meta.url)), '..');
const SEP = '[ .-]?';

// Todo lo que tenga forma de NIF, sin mirar el carácter de control: un DNI con la letra mal sigue siendo de alguien.
const FORMA_NIF = new RegExp(
  `(?<![\\p{L}\\d])(?:ES${SEP})?(?:` +
    [
      `\\d{2}${SEP}\\d{3}${SEP}\\d{3}${SEP}[A-Z]`, // DNI
      `[XYZKLM]${SEP}\\d{7}${SEP}[A-Z]`, // NIE y NIF K, L y M
      `[A-HJNP-SUVW]${SEP}\\d{2}${SEP}\\d{3}${SEP}\\d{2}${SEP}[\\dA-J]`, // sociedades y entidades
    ].join('|') +
    ')(?![\\p{L}\\d])',
  'giu',
);

const normalizar = (nif) => nif.toUpperCase().replace(/[ .-]/g, '').replace(/^ES(?=.{9}$)/, '');

export function leerPermitidos(texto) {
  return new Set(
    texto.split(/\r?\n/).filter((l) => l && !l.startsWith('#')).map((l) => l.split(/\s+/)[0]),
  );
}

/** Líneas (desde 1) con algo que tiene forma de NIF y no está en la lista. */
export function lineasConNif(texto, permitidos) {
  return texto.split('\n').flatMap((linea, i) =>
    [...linea.matchAll(FORMA_NIF)].some(([nif]) => !permitidos.has(normalizar(nif))) ? [i + 1] : [],
  );
}

export const esCertificado = (ruta) => /\.(p12|pfx|jks|pem|key)$/i.test(ruta);

// La documentación y las copias de la AEAT sí pueden citar las URL de envío. El resto, no.
export const citaUrlDeEnvio = (ruta, texto) =>
  !/^(docs|m0)\//.test(ruta) && /\/wlpl\/TIKE-CONT\/ws\//i.test(texto);

export const esTituloValido = (titulo) =>
  /^(feat|fix|docs|test|refactor|perf|build|ci|chore|revert)(\([a-z0-9-]+\))?!?: \S/.test(titulo);

export const esCorreoNoreply = (correo) =>
  correo === 'noreply@github.com' || correo.endsWith('@users.noreply.github.com');

const sinCodigo = (md) => md.replace(/^```[\s\S]*?^```/gm, (b) => b.replace(/[^\n]/g, '')).replace(/`[^`\n]*`/g, '');

/** Anclas de un Markdown, con la regla de GitHub: minúsculas, sin signos y con guiones. */
export function anclas(md) {
  const vistas = new Map();
  const titulos = md.replace(/^```[\s\S]*?^```/gm, '').matchAll(/^#{1,6} +(.+?)\s*$/gm);
  return new Set(
    [...titulos].map(([, titulo]) => {
      const base = titulo
        .replace(/\[([^\]]*)\]\([^)]*\)/g, '$1')
        .toLowerCase()
        .replace(/[^\p{L}\p{N}\p{M} _-]/gu, '')
        .replaceAll(' ', '-');
      const n = vistas.get(base) ?? 0;
      vistas.set(base, n + 1);
      return n ? `${base}-${n}` : base;
    }),
  );
}

/** Enlaces relativos que no llevan a ningún sitio. `leer` devuelve el texto, '' si es una carpeta o null si no existe. */
export function enlacesRotos(ruta, md, leer) {
  return [...sinCodigo(md).matchAll(/\]\(([^)\s]+)\)/g)].map((m) => m[1]).filter((enlace) => {
    if (/^[a-z][a-z0-9+.-]*:/i.test(enlace)) return false;
    const [camino, ancla] = enlace.split('#').map(decodeURIComponent);
    const destino = camino ? posix.join(posix.dirname(ruta), camino) : ruta;
    const texto = camino ? leer(destino) : md;
    if (texto === null) return true;
    return Boolean(ancla) && destino.endsWith('.md') && !anclas(texto).has(ancla);
  });
}

const git = (...args) => execFileSync('git', args, { cwd: RAIZ, encoding: 'utf8', stdio: ['ignore', 'pipe', 'pipe'] });

function listarFicheros() {
  if (existsSync(join(RAIZ, '.git'))) {
    return git('ls-files', '-z', '--cached', '--others', '--exclude-standard')
      .split('\0')
      .filter((f) => f && existsSync(join(RAIZ, f)));
  }
  return readdirSync(RAIZ, { recursive: true, withFileTypes: true })
    .filter((e) => e.isFile())
    .map((e) => join(e.parentPath, e.name).slice(RAIZ.length + 1).replaceAll('\\', '/'))
    .filter((f) => !/(^|\/)(node_modules|target)\//.test(f));
}

function comprobarFicheros(permitidos) {
  const errores = [];
  const leer = (ruta) => {
    const completa = join(RAIZ, ruta);
    if (!existsSync(completa)) return null;
    try {
      return readFileSync(completa, 'utf8');
    } catch (e) {
      if (e.code === 'EISDIR') return '';
      throw e;
    }
  };
  const ficheros = listarFicheros();
  for (const ruta of ficheros) {
    if (lineasConNif(ruta, permitidos).length) errores.push('un nombre de fichero tiene forma de NIF');
    if (esCertificado(ruta)) errores.push(`${ruta}: certificado o clave`);
    const texto = leer(ruta);
    if (texto.includes('\0')) continue; // binario
    for (const n of lineasConNif(texto, permitidos)) errores.push(`${ruta}:${n}: forma de NIF fuera de la lista permitida`);
    if (citaUrlDeEnvio(ruta, texto)) errores.push(`${ruta}: URL de envío de la AEAT`);
    if (ruta.endsWith('.md')) {
      for (const enlace of enlacesRotos(ruta, texto, leer)) errores.push(`${ruta}: enlace roto a ${enlace}`);
    }
  }
  console.log(`${ficheros.length} ficheros revisados.`);
  return errores;
}

function comprobarCommits(rango, permitidos) {
  const errores = [];
  const commits = git('log', '-z', '--format=%h%n%ae%n%ce%n%B', rango).split('\0').filter(Boolean);
  for (const commit of commits) {
    const [id, autor, confirma, ...mensaje] = commit.split('\n');
    if (![autor, confirma].every(esCorreoNoreply)) errores.push(`${id}: el correo del commit no es el noreply de GitHub`);
    if (lineasConNif(mensaje.join('\n'), permitidos).length) errores.push(`${id}: el mensaje tiene algo con forma de NIF`);
  }
  console.log(`${commits.length} commits revisados.`);
  return errores;
}

function principal(args) {
  const valor = (opcion) => (args.includes(opcion) ? args[args.indexOf(opcion) + 1] : undefined);
  const permitidos = leerPermitidos(readFileSync(join(RAIZ, 'scripts/nif-permitidos.txt'), 'utf8'));
  const titulo = valor('--titulo');
  const commits = valor('--commits');
  const errores = [];

  if (titulo !== undefined) {
    if (!esTituloValido(titulo)) errores.push('el título del PR no sigue Conventional Commits');
    if (lineasConNif(titulo, permitidos).length) errores.push('el título del PR tiene algo con forma de NIF');
  }
  if (commits !== undefined) errores.push(...comprobarCommits(commits, permitidos));
  if (!args.length) errores.push(...comprobarFicheros(permitidos));

  for (const error of errores) console.error(`ERROR  ${error}`);
  if (!errores.length) console.log('Todo correcto.');
  process.exitCode = errores.length ? 1 : 0;
}

if (process.argv[1] && resolve(process.argv[1]) === fileURLToPath(import.meta.url)) principal(process.argv.slice(2));

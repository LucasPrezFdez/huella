import { Routes } from '@angular/router';
import { alInicio, conEmpresa } from './comun/sesion';

const titulo = (texto: string) => `${texto} · huella`;

export const rutas: Routes = [
  { path: '', pathMatch: 'full', canActivate: [alInicio], children: [] },
  { path: 'entrar', title: titulo('Entrar'), loadComponent: () => import('./pantallas/entrar').then((m) => m.Entrar) },
  { path: 'acerca', title: titulo('Acerca de huella'), loadComponent: () => import('./pantallas/acerca').then((m) => m.PantallaAcerca) },
  { path: 'sin-empresas', title: titulo('Sin empresas'), loadComponent: () => import('./pantallas/no-encontrada').then((m) => m.SinEmpresas) },
  {
    path: 'e/:empresaId',
    canActivate: [conEmpresa],
    loadComponent: () => import('./pantallas/marco').then((m) => m.Marco),
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'inicio' },
      { path: 'inicio', title: titulo('Inicio'), loadComponent: () => import('./pantallas/inicio').then((m) => m.PantallaInicio) },
      { path: 'cuenta', title: titulo('Mi cuenta'), loadComponent: () => import('./pantallas/cuenta').then((m) => m.Cuenta) },
      { path: 'facturas', title: titulo('Facturas'), loadComponent: () => import('./pantallas/facturas').then((m) => m.Facturas) },
      {
        path: 'facturas/nueva', title: titulo('Nueva factura'),
        loadComponent: () => import('./pantallas/editor-factura').then((m) => m.EditorFactura),
      },
      { path: 'facturas/:facturaId', title: titulo('Factura'), loadComponent: () => import('./pantallas/factura').then((m) => m.VerFactura) },
      {
        path: 'facturas/:facturaId/editar', title: titulo('Cambiar el borrador'),
        loadComponent: () => import('./pantallas/editor-factura').then((m) => m.EditorFactura),
      },
      { path: 'clientes', title: titulo('Clientes'), loadComponent: () => import('./pantallas/clientes').then((m) => m.Clientes) },
      { path: 'clientes/:clienteId', title: titulo('Cliente'), loadComponent: () => import('./pantallas/ficha-cliente').then((m) => m.FichaCliente) },
      { path: 'productos', title: titulo('Productos'), loadComponent: () => import('./pantallas/productos').then((m) => m.Productos) },
      { path: 'libro', title: titulo('Libro de facturas'), loadComponent: () => import('./pantallas/libro').then((m) => m.PantallaLibro) },
      { path: 'registros', title: titulo('Registros'), loadComponent: () => import('./pantallas/registros').then((m) => m.Registros) },
      { path: 'auditoria', title: titulo('Auditoría'), loadComponent: () => import('./pantallas/auditoria').then((m) => m.Auditoria) },
      { path: 'ajustes', title: titulo('Ajustes'), loadComponent: () => import('./pantallas/ajustes').then((m) => m.Ajustes) },
    ],
  },
  { path: '**', title: titulo('No encontrada'), loadComponent: () => import('./pantallas/no-encontrada').then((m) => m.NoEncontrada) },
];

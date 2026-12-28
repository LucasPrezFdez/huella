import { Component } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { ListaDeAvisos } from './comun/avisos';

@Component({ selector: 'h-raiz', imports: [RouterOutlet, ListaDeAvisos], template: `<router-outlet /><h-avisos />` })
export class Raiz {}

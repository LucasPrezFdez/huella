import { CanDeactivateFn } from '@angular/router';

/** Pregunta antes de salir de un formulario con cambios sin guardar. */
export const sinPerderCambios: CanDeactivateFn<{ hayCambios(): boolean }> = (editor) =>
  !editor.hayCambios() || confirm('Has hecho cambios que no están guardados. ¿Salir y perderlos?');

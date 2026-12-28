package io.github.lucasprezfdez.huella.comun.web;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** El endpoint es solo para el Administrador de la empresa. Sin ella, escribir exige el rol Facturación o superior. */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface SoloAdministrador {
}

package io.github.mekkiamiri.choixoutil.junit;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import org.junit.jupiter.api.extension.ExtendWith;

import io.github.mekkiamiri.choixoutil.modele.FabriqueAnthropic;
import io.github.mekkiamiri.choixoutil.modele.FabriqueModele;

@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@ExtendWith(ExtensionChoixOutil.class)
public @interface ChoixOutil {

    String serveur() default "";

    String systeme() default "";

    Class<? extends FabriqueModele> moteur() default FabriqueAnthropic.class;
}

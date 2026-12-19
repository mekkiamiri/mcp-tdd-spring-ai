package io.github.mekkiamiri.choixoutil.junit;

import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolver;
import org.junit.platform.commons.support.AnnotationSupport;

public final class ExtensionChoixOutil implements ParameterResolver {

    private static final ExtensionContext.Namespace ESPACE = ExtensionContext.Namespace.create(ExtensionChoixOutil.class);

    @Override
    public boolean supportsParameter(ParameterContext parametre, ExtensionContext contexte) {
        return parametre.getParameter().getType() == Agent.class;
    }

    @Override
    public Object resolveParameter(ParameterContext parametre, ExtensionContext contexte) {
        Class<?> classe = contexte.getRequiredTestClass();
        ChoixOutil annotation = AnnotationSupport.findAnnotation(classe, ChoixOutil.class)
                .orElseThrow(() -> new IllegalStateException("@ChoixOutil absent de " + classe.getName()));
        Agent agent = new Agent(Configuration.depuis(contexte, annotation), classe.getSimpleName());
        contexte.getStore(ESPACE).put(contexte.getUniqueId(), agent);
        return agent;
    }
}

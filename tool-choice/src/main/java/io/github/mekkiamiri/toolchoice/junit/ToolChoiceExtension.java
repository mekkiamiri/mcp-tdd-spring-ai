package io.github.mekkiamiri.toolchoice.junit;

import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolver;
import org.junit.platform.commons.support.AnnotationSupport;

public final class ToolChoiceExtension implements ParameterResolver {

    private static final ExtensionContext.Namespace NAMESPACE = ExtensionContext.Namespace.create(ToolChoiceExtension.class);

    @Override
    public boolean supportsParameter(ParameterContext parameter, ExtensionContext context) {
        return parameter.getParameter().getType() == Agent.class;
    }

    @Override
    public Object resolveParameter(ParameterContext parameter, ExtensionContext context) {
        Class<?> testClass = context.getRequiredTestClass();
        ToolChoice annotation = AnnotationSupport.findAnnotation(testClass, ToolChoice.class)
                .orElseThrow(() -> new IllegalStateException("@ToolChoice missing on " + testClass.getName()));
        Agent agent = new Agent(Configuration.from(context, annotation), testClass.getSimpleName());
        context.getStore(NAMESPACE).put(context.getUniqueId(), agent);
        return agent;
    }
}

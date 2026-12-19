package io.github.mekkiamiri.toolchoice.junit;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import org.junit.jupiter.api.extension.ExtendWith;

import io.github.mekkiamiri.toolchoice.model.AnthropicFactory;
import io.github.mekkiamiri.toolchoice.model.ModelFactory;

@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@ExtendWith(ToolChoiceExtension.class)
public @interface ToolChoice {

    String server() default "";

    String system() default "";

    Class<? extends ModelFactory> engine() default AnthropicFactory.class;
}

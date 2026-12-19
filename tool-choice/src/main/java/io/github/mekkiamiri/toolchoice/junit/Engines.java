package io.github.mekkiamiri.toolchoice.junit;

import java.lang.reflect.InvocationTargetException;

import io.github.mekkiamiri.toolchoice.model.ModelFactory;

final class Engines {

    private Engines() {
    }

    static ModelFactory factory(Class<? extends ModelFactory> engine) {
        try {
            var constructor = engine.getDeclaredConstructor();
            constructor.setAccessible(true);
            return constructor.newInstance();
        } catch (InstantiationException | IllegalAccessException | NoSuchMethodException e) {
            throw new IllegalStateException("cannot create engine: " + engine.getName(), e);
        } catch (InvocationTargetException e) {
            throw new IllegalStateException("cannot create engine: " + engine.getName(), e.getCause());
        }
    }
}

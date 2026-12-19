package tests.r8;

import io.github.mekkiamiri.toolchoice.model.Model;
import io.github.mekkiamiri.toolchoice.model.ModelContext;
import io.github.mekkiamiri.toolchoice.model.ModelFactory;

public final class ForbiddenEngine implements ModelFactory {

    @Override
    public Model create(ModelContext context) {
        throw new IllegalStateException("the replay tried to call the model");
    }
}

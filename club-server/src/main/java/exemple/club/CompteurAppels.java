package exemple.club;

import java.util.concurrent.atomic.AtomicInteger;

public class CompteurAppels {

    private final AtomicInteger appels = new AtomicInteger();

    public void compter() {
        appels.incrementAndGet();
    }

    public int appelsOutil() {
        return appels.get();
    }

    public void remettreAZero() {
        appels.set(0);
    }
}

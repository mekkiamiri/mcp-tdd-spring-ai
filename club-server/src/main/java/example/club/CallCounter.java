package example.club;

import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.stereotype.Component;

@Component
public class CallCounter {

    private final AtomicInteger calls = new AtomicInteger();

    public void count() {
        calls.incrementAndGet();
    }

    public int toolCalls() {
        return calls.get();
    }

    public void reset() {
        calls.set(0);
    }
}

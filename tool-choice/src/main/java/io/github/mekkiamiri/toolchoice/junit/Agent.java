package io.github.mekkiamiri.toolchoice.junit;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import io.github.mekkiamiri.toolchoice.domain.CatalogFingerprint;
import io.github.mekkiamiri.toolchoice.domain.Choice;
import io.github.mekkiamiri.toolchoice.domain.Mode;
import io.github.mekkiamiri.toolchoice.domain.Outcome;
import io.github.mekkiamiri.toolchoice.domain.Recording;
import io.github.mekkiamiri.toolchoice.mcp.CatalogReader;
import io.github.mekkiamiri.toolchoice.mcp.WitnessServer;
import io.github.mekkiamiri.toolchoice.model.Model;
import io.github.mekkiamiri.toolchoice.model.ModelContext;
import io.github.mekkiamiri.toolchoice.storage.CassetteStore;
import io.github.mekkiamiri.toolchoice.storage.RunLog;
import tools.jackson.databind.JsonNode;

public final class Agent implements AutoCloseable {

    private final Configuration configuration;
    private final String cassetteName;
    private final CassetteStore store;
    private JsonNode toolsList;
    private CatalogFingerprint fingerprint;
    private WitnessServer witness;
    private Model model;

    Agent(Configuration configuration, String cassetteName) {
        this.configuration = configuration;
        this.cassetteName = cassetteName;
        this.store = new CassetteStore(configuration.cassettes());
    }

    public Request request(String text) {
        return new Request(text, attempts -> play(text, attempts), this::context, this::record);
    }

    private List<Choice> play(String text, int attempts) {
        readCatalog();
        if (!configuration.mode().callsTheModel()) {
            return store.read(cassetteName).choicesFor(text, fingerprint, attempts);
        }
        Model active = model();
        List<Choice> choices = new ArrayList<>();
        for (int i = 0; i < attempts; i++) {
            choices.add(active.choose(text));
        }
        if (configuration.mode() == Mode.RECORD) {
            store.write(cassetteName, store.read(cassetteName).with(text,
                    new Recording(fingerprint, active.name(), LocalDate.now(), choices)));
        }
        return choices;
    }

    private void record(Outcome outcome) {
        if (!configuration.mode().callsTheModel()) {
            return;
        }
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("mode", configuration.mode().toString());
        fields.put("class", cassetteName);
        fields.put("request", outcome.request());
        fields.put("fingerprint", fingerprint.value());
        fields.put("model", model.name());
        fields.put("expected", outcome.expectation().toString());
        fields.put("threshold", outcome.threshold().toString());
        fields.put("compliant", outcome.compliant());
        fields.put("witness_tools_call", witness.toolCalls());
        fields.put("cumulative_spend_usd", model.spent());
        fields.put("choices", outcome.choices());
        configuration.runLog().ifPresent(path -> new RunLog(path).append(fields));
    }

    private void readCatalog() {
        if (toolsList == null) {
            CatalogReader reader = new CatalogReader(configuration.server());
            toolsList = reader.toolsList();
            fingerprint = CatalogFingerprint.of(reader.tools());
        }
    }

    private Model model() {
        if (model == null) {
            witness = WitnessServer.start(toolsList);
            model = Engines.factory(configuration.engine()).create(new ModelContext(witness.url(),
                    configuration.system(), configuration.modelName(), configuration.budget()));
        }
        return model;
    }

    private String context() {
        if (!configuration.mode().callsTheModel()) {
            return "replay mode, cassette " + store.file(cassetteName) + ", catalog " + fingerprint;
        }
        return "mode " + configuration.mode() + ", model " + model.name() + ", catalog " + fingerprint
                + ", tools/call received by the witness: " + witness.toolCalls();
    }

    @Override
    public void close() {
        if (witness != null) {
            witness.close();
        }
    }
}

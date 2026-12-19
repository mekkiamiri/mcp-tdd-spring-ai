package club.agent;

import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

import exemple.club.CompteurAppels;
import exemple.club.ServeurMcpApplication;

final class ServeurClub implements AutoCloseable {

    private final ConfigurableApplicationContext contexte;

    private ServeurClub(ConfigurableApplicationContext contexte) {
        this.contexte = contexte;
    }

    static ServeurClub demarrer(String catalogue, String... billets) {
        return new ServeurClub(new SpringApplicationBuilder(ServeurMcpApplication.class).run("--server.port=0",
                "--catalogue.version=" + catalogue, "--billetterie.achetes=" + String.join(",", billets),
                "--spring.main.banner-mode=off"));
    }

    String url() {
        return "http://localhost:" + contexte.getEnvironment().getProperty("local.server.port") + "/mcp";
    }

    int appelsOutil() {
        return contexte.getBean(CompteurAppels.class).appelsOutil();
    }

    @Override
    public void close() {
        contexte.close();
    }
}

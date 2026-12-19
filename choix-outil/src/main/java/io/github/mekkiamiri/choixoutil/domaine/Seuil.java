package io.github.mekkiamiri.choixoutil.domaine;

public record Seuil(int attendus, int rejeux) {

    public Seuil {
        if (rejeux < 1 || attendus < 1 || attendus > rejeux) {
            throw new IllegalArgumentException("seuil impossible : " + attendus + " sur " + rejeux);
        }
    }

    public boolean tenu(long conformes) {
        return conformes >= attendus;
    }

    @Override
    public String toString() {
        return "au moins " + attendus + " sur " + rejeux;
    }
}

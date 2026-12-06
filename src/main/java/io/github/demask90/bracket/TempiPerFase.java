package io.github.demask90.bracket;

import java.util.Map;

/**
 * I tempi delle finali: riprese, durata e pausa per fase, parametro del regolamento con il valore del modello.
 * Le eliminatorie sono obbligatorie; una fase senza tempi propri usa quelli della fase prima (valore
 * provvisorio).
 */
public record TempiPerFase(Map<Fase, Tempi> tempi) {

    public TempiPerFase {
        if (tempi.get(Fase.ELIMINATORIA) == null) {
            throw new TabelloneNonValidoException("Mancano i tempi delle eliminatorie.");
        }
        tempi = Map.copyOf(tempi);
    }

    public Tempi di(Fase fase) {
        for (int f = fase.ordinal(); f >= 0; f--) {
            Tempi t = tempi.get(Fase.values()[f]);
            if (t != null) return t;
        }
        throw new IllegalStateException("le eliminatorie ci sono sempre");
    }

    public Tempi di(IncontroPrevisto incontro) {
        return di(incontro.fase());
    }

    /** Riprese, durata di una ripresa e pausa tra le riprese, in secondi. */
    public record Tempi(int riprese, int durataRipresa, int pausa) {

        public Tempi {
            if (riprese < 1 || durataRipresa < 1 || pausa < 0) {
                throw new TabelloneNonValidoException(
                        "Riprese e durata devono essere positive, la pausa non negativa.");
            }
        }

        /** La durata dell'incontro senza il tempo di cambio: riprese e pause tra le riprese. */
        public int durataSecondi() {
            return riprese * durataRipresa + (riprese - 1) * pausa;
        }
    }
}

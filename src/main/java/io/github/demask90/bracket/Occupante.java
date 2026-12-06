package io.github.demask90.bracket;

import java.util.Objects;
import java.util.UUID;

/**
 * Chi occupa un lato di un incontro con i risultati di oggi: un atleta noto, nessuno ancora (l'incontro da
 * cui arriva non ha un risultato), oppure nessuno per sempre, perché l'incontro da cui arriva è finito senza vincitore
 * (doppio KO, doppia squalifica). Con un lato «nessuno» l'altro atleta vince per walkover, e il tavolo lo conferma.
 */
public sealed interface Occupante {

    record Noto(UUID iscrizione) implements Occupante {

        public Noto {
            Objects.requireNonNull(iscrizione, "iscrizione");
        }
    }

    record DaDecidere() implements Occupante {}

    record Nessuno() implements Occupante {}

    /** L'iscrizione se il lato ha un atleta, altrimenti null. */
    default UUID iscrizione() {
        return this instanceof Noto n ? n.iscrizione() : null;
    }
}

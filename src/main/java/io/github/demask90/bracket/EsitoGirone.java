package io.github.demask90.bracket;

import java.util.List;
import java.util.UUID;

/** A che punto è il girone: in corso, in attesa di uno spareggio, oppure pronto per la finale con la classifica. */
public sealed interface EsitoGirone {

    /** Mancano risultati del girone. */
    record InCorso() implements EsitoGirone {}

    /** Serve un incontro di spareggio: l'app lo propone (sorteggiato con il seme), il presidente di giuria conferma. */
    record Spareggio(IncontroPrevisto incontro) implements EsitoGirone {}

    /** La classifica del girone, dal primo al terzo, e la finale tra primo e secondo; il terzo è bronzo. */
    record Finale(IncontroPrevisto incontro, List<UUID> classifica) implements EsitoGirone {

        public Finale {
            classifica = List.copyOf(classifica);
        }
    }
}

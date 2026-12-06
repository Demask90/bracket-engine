package io.github.demask90.bracket;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Come si svolge una categoria secondo la tabella "iscritti → formula e medaglie": senza incontri, con un
 * girone o con un tabellone (finale secca, tabellone da tre, eliminazione diretta).
 */
public sealed interface Svolgimento permits SenzaIncontri, Girone, Tabellone {

    /** Il seme del sorteggio, registrato per poterlo ripetere e verificare. */
    long seme();

    Podio podio(Risultati risultati);

    /**
     * Il podio come lo legge la gara: senza {@code senzaMedaglia} (chi non è ammesso in gara non ha medaglie) e, con
     * {@code saleDallaSemifinale}, al posto di chi perde la medaglia sale chi ha perso in semifinale con lui (parametro
     * del regolamento «Posto di chi perde la medaglia»). Dove non ci sono semifinali il posto resta vuoto.
     */
    default Podio podio(Risultati risultati, Set<UUID> senzaMedaglia, boolean saleDallaSemifinale) {
        return podio(risultati).senza(senzaMedaglia);
    }

    /**
     * Il risultato dichiarato dal tavolo per l'incontro {@code numero}, con la fase e i due atleti che oggi lo occupano;
     * {@code vincitore} null: concluso senza vincitore, solo dove è ammesso. Rifiuta un incontro che non ha ancora i due
     * atleti o un vincitore che non è uno dei due.
     */
    Risultati registra(Risultati risultati, int numero, UUID vincitore);

    /** Vero se l'incontro {@code altro} dipende dal risultato dell'incontro {@code numero}. */
    boolean dipendeDa(int numero, int altro);

    /**
     * Gli incontri che la categoria ha adesso, con i risultati di oggi: nel tabellone tutti, dal sorteggio; nel girone i
     * tre, poi gli spareggi e la finale quando il girone li chiede (diventano righe da combattere).
     */
    List<IncontroPrevisto> previsti(Risultati risultati);

    /** Chi occupa un lato con i risultati di oggi: un atleta, nessuno ancora, nessuno per sempre. */
    Occupante occupa(Provenienza lato, Risultati risultati);
}

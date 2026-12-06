package io.github.demask90.bracket;

/**
 * Un incontro come esce dal sorteggio: il numero mostrato ("#3", solo gli incontri veri, mai i passaggi senza
 * avversario), il turno, l'ordine nel turno, da dove arrivano i due lati e la fase, che decide i tempi.
 * {@code finalina}: l'incontro per il terzo posto tra i perdenti delle semifinali, solo con {@link TerzoPosto#FINALINA}.
 */
public record IncontroPrevisto(
        int numero, int turno, int ordine, Provenienza latoA, Provenienza latoB, boolean finalina, Fase fase) {

    /** Vero se almeno un lato arriva dal risultato dell'incontro {@code altro}. */
    boolean dipendeDirettamenteDa(int altro) {
        return latoA.da() == altro || latoB.da() == altro;
    }
}

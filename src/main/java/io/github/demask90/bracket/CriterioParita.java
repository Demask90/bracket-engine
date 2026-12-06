package io.github.demask90.bracket;

/**
 * I criteri di parità del girone, in ordine: parametro della disciplina con l'ordine del modello. Lo spareggio
 * chiude sempre l'elenco, anche se il regolamento non lo scrive: l'app non fa mai scegliere una persona.
 */
public enum CriterioParita {
    /** Gli incontri vinti nel girone. */
    VITTORIE,
    /** Gli incontri vinti tra i soli atleti a pari. */
    SCONTRO_DIRETTO,
    /** I punti fatti nel girone, solo quando il tavolo registra il punteggio; altrimenti si salta. */
    PUNTI_FATTI,
    /** Incontri di spareggio: con tre a pari l'app sorteggia i due che si affrontano, il presidente conferma. */
    SPAREGGIO
}

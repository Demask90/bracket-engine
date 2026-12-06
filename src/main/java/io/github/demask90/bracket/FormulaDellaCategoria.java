package io.github.demask90.bracket;

import java.util.Objects;

/**
 * Come si svolgerà una categoria con questi iscritti, prima del sorteggio: la riga della tabella
 * "iscritti → formula e medaglie" e, per l'eliminazione, le caselle del tabellone e i passaggi senza avversario.
 */
public record FormulaDellaCategoria(Tipo tipo, int caselle, int passaggi) {

    public FormulaDellaCategoria {
        Objects.requireNonNull(tipo, "tipo");
    }

    /**
     * Quanti incontri avrà la categoria, prima del sorteggio (gruppo B, scelta 14 punto 1): girone e finale quattro,
     * tabellone da tre tre, l'eliminazione uno in meno degli iscritti più la finalina se il regolamento la vuole. La
     * stessa regola di {@link Sorteggio#prepara}, per la durata stimata.
     */
    public int incontri(TerzoPosto terzoPosto) {
        return switch (tipo) {
            case SALE_DI_CATEGORIA, ORO_SENZA_COMBATTERE, NESSUNA_MEDAGLIA -> 0;
            case FINALE -> 1;
            case GIRONE_E_FINALE -> 4;
            case TABELLONE_DA_TRE -> 3;
            case ELIMINAZIONE -> caselle - passaggi - 1 + (terzoPosto == TerzoPosto.FINALINA ? 1 : 0);
        };
    }

    /**
     * Fino a quanti incontri può fare un atleta della categoria: nessuno da solo, la finale con due, due nel girone (o
     * nel tabellone da tre) più la finale con tre; nell'eliminazione un turno per ogni raddoppio delle caselle (la
     * finalina è al posto della finale, non in più). Per le proposte del fuori peso al banco.
     */
    public int incontriDiUnAtleta() {
        return switch (tipo) {
            case SALE_DI_CATEGORIA, ORO_SENZA_COMBATTERE, NESSUNA_MEDAGLIA -> 0;
            case FINALE -> 1;
            case GIRONE_E_FINALE, TABELLONE_DA_TRE -> 3;
            case ELIMINAZIONE -> Integer.numberOfTrailingZeros(caselle);
        };
    }

    public enum Tipo {
        SALE_DI_CATEGORIA,
        ORO_SENZA_COMBATTERE,
        NESSUNA_MEDAGLIA,
        FINALE,
        GIRONE_E_FINALE,
        TABELLONE_DA_TRE,
        ELIMINAZIONE
    }
}

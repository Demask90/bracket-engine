package io.github.demask90.bracket;

import java.util.List;
import java.util.Objects;


/**
 * La tabella "iscritti → formula e medaglie": parametro del regolamento, con i valori del modello del tipo di
 * gara, congelato all'apertura delle iscrizioni. Una riga per 1 e 2 iscritti e una scelta per «Da 3 in su»:
 * eliminazione diretta oppure girone fino a {@code girMax} atleti, poi eliminazione; oltre, eliminazione diretta
 * con il terzo posto. {@code paritaNelGirone}: i criteri di parità del girone, in ordine.
 *
 * @param girMax «Girone fino a»: conta solo con {@link DaTre#GIRONE}, nei limiti di {@link DaTreInSu} (il motore fa
 *     solo il girone da {@value DaTreInSu#GIRONE_FINO_A_OGGI}, {@link Girone}); con {@link DaTre#ELIMINAZIONE} non
 *     conta e si porta a {@value DaTreInSu#GIRONE_MINIMO}, qualunque valore arrivi (anche nessuno): mai una regola da
 *     definire per un campo che l'eliminazione non usa
 */
public record FormulaPerIscritti(
        UnIscritto uno,
        DueIscritti due,
        DaTre da3,
        int girMax,
        TerzoPosto terzoPosto,
        List<CriterioParita> paritaNelGirone) {

    public FormulaPerIscritti {
        Objects.requireNonNull(uno, "uno");
        Objects.requireNonNull(due, "due");
        Objects.requireNonNull(da3, "da3");
        Objects.requireNonNull(terzoPosto, "terzoPosto");
        if (da3 == DaTre.ELIMINAZIONE) {
            girMax = DaTreInSu.GIRONE_MINIMO;
        } else if (!DaTreInSu.siFaOggi(girMax)) {
            throw new IllegalArgumentException("«Girone fino a» " + girMax + ": " + DaTreInSu.soloFinoAOggi() + ".");
        }
        paritaNelGirone = List.copyOf(paritaNelGirone);
    }

    /** Con questi iscritti la categoria fa il girone: la scelta è il girone e sono da 3 fino a «Girone fino a». */
    public boolean girone(int iscritti) {
        return da3 == DaTre.GIRONE && iscritti >= DaTreInSu.GIRONE_MINIMO && iscritti <= girMax;
    }

    public enum UnIscritto {
        /** L'atleta sale di una categoria: l'app propone l'accorpamento, una persona conferma. */
        SALE_DI_CATEGORIA,
        ORO_SENZA_COMBATTERE,
        /**
         * Oro senza combattere nella sua categoria e, se una persona lo decide, combatte anche nella categoria sopra:
         * per il motore è "oro senza combattere", la salita è una partecipazione in più fuori dal motore.
         */
        ORO_E_SALE,
        /** Nessuna medaglia a chi non ha fatto un incontro. */
        NESSUNA_MEDAGLIA
    }

    public enum DueIscritti {
        ORO_E_ARGENTO,
        SOLO_ORO
    }

    /** «Da 3 in su»: come si gareggia con 3 iscritti o più. */
    public enum DaTre {
        /**
         * Eliminazione diretta: chi perde è fuori. In 3 il tabellone da tre: il vincente del primo incontro va in finale,
         * il perdente incontra il terzo e chi vince va in finale; il perdente di quell'incontro è bronzo.
         */
        ELIMINAZIONE,
        /**
         * Girone fino a {@code girMax} atleti, poi eliminazione. Il girone da 3: tutti contro tutti, poi finale tra primo
         * e secondo; il terzo del girone è bronzo.
         */
        GIRONE
    }
}

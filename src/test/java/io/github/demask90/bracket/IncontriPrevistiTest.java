package io.github.demask90.bracket;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Quanti incontri avrà una categoria prima del sorteggio (gruppo B, scelta 14 punto 1): la stessa formula del
 * sorteggio, non una regola a parte. Girone e finale fanno quattro incontri, la finalina uno in più.
 */
class IncontriPrevistiTest {

    private static FormulaPerIscritti formula(FormulaPerIscritti.DaTre da3, TerzoPosto terzo) {
        return new FormulaPerIscritti(
                FormulaPerIscritti.UnIscritto.SALE_DI_CATEGORIA,
                FormulaPerIscritti.DueIscritti.ORO_E_ARGENTO,
                da3,
                3,
                terzo,
                List.of());
    }

    private static int incontri(int iscritti, FormulaPerIscritti f) {
        return Sorteggio.formula(iscritti, f).incontri(f.terzoPosto());
    }

    @Test
    @DisplayName("Uno solo nessun incontro, due una finale; tre: girone e finale quattro, tabellone da tre tre")
    void pochiIscritti() {
        FormulaPerIscritti girone = formula(FormulaPerIscritti.DaTre.GIRONE, TerzoPosto.DUE_BRONZI);
        FormulaPerIscritti daTre = formula(FormulaPerIscritti.DaTre.ELIMINAZIONE, TerzoPosto.DUE_BRONZI);
        assertThat(incontri(1, girone)).isZero();
        assertThat(incontri(2, girone)).isEqualTo(1);
        assertThat(incontri(3, girone)).isEqualTo(4);
        assertThat(incontri(3, daTre)).isEqualTo(3);
    }

    @Test
    @DisplayName("Eliminazione: un incontro in meno degli iscritti, più la finalina se il regolamento la vuole")
    void eliminazione() {
        FormulaPerIscritti bronzi = formula(FormulaPerIscritti.DaTre.GIRONE, TerzoPosto.DUE_BRONZI);
        FormulaPerIscritti finalina = formula(FormulaPerIscritti.DaTre.GIRONE, TerzoPosto.FINALINA);
        assertThat(incontri(4, bronzi)).isEqualTo(3);
        assertThat(incontri(7, bronzi)).isEqualTo(6);
        assertThat(incontri(4, finalina)).isEqualTo(4);
        assertThat(incontri(9, finalina)).isEqualTo(9);
    }
}

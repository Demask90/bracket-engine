package io.github.demask90.bracket;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.UUID;

import io.github.demask90.bracket.FormulaPerIscritti.DaTre;
import io.github.demask90.bracket.FormulaPerIscritti.DueIscritti;
import io.github.demask90.bracket.FormulaPerIscritti.UnIscritto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * «Da 3 in su»: una scelta sola al posto della regola dei 3 iscritti. Eliminazione diretta (in 3 uno
 * passa in finale: il tabellone da tre) oppure girone, poi eliminazione, con «Girone fino a» N atleti. Con N = 3 ogni
 * numero di iscritti ha la formula di prima; il girone da 4 e da 5 non c'è ancora e il motore lo rifiuta. La categoria
 * unita segue le stesse scelte con il numero dei suoi iscritti.
 */
class FormulaPochiIscrittiTest {

    private static final List<CriterioParita> CRITERI = List.of(CriterioParita.VITTORIE, CriterioParita.SPAREGGIO);

    private static FormulaPerIscritti formula(DaTre da3, int girMax) {
        return new FormulaPerIscritti(
                UnIscritto.ORO_SENZA_COMBATTERE,
                DueIscritti.ORO_E_ARGENTO,
                da3,
                girMax,
                TerzoPosto.DUE_BRONZI,
                CRITERI);
    }

    /** La formula della regola di prima, per {@code iscritti}: in 3 quella scelta, da 4 sempre eliminazione. */
    private static FormulaDellaCategoria.Tipo diPrima(int iscritti, FormulaDellaCategoria.Tipo inTre) {
        return switch (iscritti) {
            case 1 -> FormulaDellaCategoria.Tipo.ORO_SENZA_COMBATTERE;
            case 2 -> FormulaDellaCategoria.Tipo.FINALE;
            case 3 -> inTre;
            default -> FormulaDellaCategoria.Tipo.ELIMINAZIONE;
        };
    }

    @Test
    @DisplayName("Girone fino a 3: da 1 a 40 iscritti la stessa formula di «girone e finale», con le stesse caselle")
    void gironeFinoATreComePrima() {
        FormulaPerIscritti f = formula(DaTre.GIRONE, 3);
        for (int n = 1; n <= 40; n++) {
            FormulaDellaCategoria adesso = Sorteggio.formula(n, f);
            assertThat(adesso.tipo())
                    .as(n + " iscritti")
                    .isEqualTo(diPrima(n, FormulaDellaCategoria.Tipo.GIRONE_E_FINALE));
            if (n >= 4) {
                assertThat(adesso.caselle()).isEqualTo(Integer.highestOneBit(n - 1) << 1);
            }
        }
    }

    @Test
    @DisplayName("Eliminazione diretta: da 1 a 40 iscritti la stessa formula del «tabellone da tre» di prima")
    void eliminazioneComePrima() {
        FormulaPerIscritti f = formula(DaTre.ELIMINAZIONE, 3);
        for (int n = 1; n <= 40; n++) {
            assertThat(Sorteggio.formula(n, f).tipo())
                    .as(n + " iscritti")
                    .isEqualTo(diPrima(n, FormulaDellaCategoria.Tipo.TABELLONE_DA_TRE));
        }
    }

    @Test
    @DisplayName(
            "In 3 il sorteggio dà il girone con la parità del regolamento, oppure il tabellone da tre con il bronzo"
                    + " al perdente del secondo incontro")
    void inTreIlSorteggio() {
        Svolgimento girone = Sorteggio.prepara(atleti(3), 7L, formula(DaTre.GIRONE, 3), Separazione.nessuna());
        assertThat(girone).isInstanceOf(Girone.class);
        assertThat(((Girone) girone).criteri()).isEqualTo(CRITERI);
        Svolgimento daTre = Sorteggio.prepara(atleti(3), 7L, formula(DaTre.ELIMINAZIONE, 3), Separazione.nessuna());
        assertThat(daTre).isInstanceOf(Tabellone.class);
        assertThat(((Tabellone) daTre).incontri()).hasSize(3);
        assertThat(((Tabellone) daTre).bronzi()).containsExactly(Provenienza.perdente(2));
    }

    @Test
    @DisplayName("La categoria unita (due iscritti e uno salito da sotto) segue le stesse scelte con i suoi 3 iscritti")
    void categoriaUnita() {
        List<Partecipante> unita = List.of(
                new Partecipante(new UUID(0, 1), new UUID(1, 1), null, null),
                new Partecipante(new UUID(0, 2), new UUID(1, 2), null, null),
                new Partecipante(new UUID(0, 9), new UUID(1, 9), null, null));
        assertThat(Sorteggio.prepara(unita, 3L, formula(DaTre.GIRONE, 3), Separazione.nessuna()))
                .isInstanceOf(Girone.class);
        assertThat(Sorteggio.formula(unita.size(), formula(DaTre.ELIMINAZIONE, 3))
                        .tipo())
                .isEqualTo(FormulaDellaCategoria.Tipo.TABELLONE_DA_TRE);
    }

    @ParameterizedTest(name = "girone fino a {0}")
    @ValueSource(ints = {4, 5})
    @DisplayName("Girone fino a 4 o 5: il motore lo rifiuta con il perché, finché il girone si fa solo tra 3 atleti")
    void gironeDaQuattroOCinqueNonAncora(int girMax) {
        assertThatThrownBy(() -> formula(DaTre.GIRONE, girMax))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("3 atleti");
    }

    @ParameterizedTest(name = "girone fino a {0}")
    @ValueSource(ints = {-1, 0, 2, 3, 4, 5, 6})
    @DisplayName("Con l'eliminazione diretta «Girone fino a» non conta: si porta a 3 e la formula è quella di sempre")
    void conLEliminazioneNonConta(int girMax) {
        FormulaPerIscritti f = formula(DaTre.ELIMINAZIONE, girMax);
        assertThat(f.girMax()).isEqualTo(3);
        assertThat(f).isEqualTo(formula(DaTre.ELIMINAZIONE, 3));
        assertThat(Sorteggio.formula(3, f).tipo()).isEqualTo(FormulaDellaCategoria.Tipo.TABELLONE_DA_TRE);
    }

    @ParameterizedTest(name = "girone fino a {0}")
    @ValueSource(ints = {-1, 0, 2, 6})
    @DisplayName("«Girone fino a» fuori misura: rifiutato")
    void fuoriMisura(int girMax) {
        assertThatThrownBy(() -> formula(DaTre.GIRONE, girMax)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Senza la scelta «Da 3 in su» la tabella non si costruisce")
    void sceltaObbligatoria() {
        assertThatThrownBy(() -> formula(null, 3)).isInstanceOf(NullPointerException.class);
    }

    private static List<Partecipante> atleti(int n) {
        return FormulaPerIscrittiTest.atleti(n);
    }
}

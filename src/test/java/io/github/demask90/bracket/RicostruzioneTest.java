package io.github.demask90.bracket;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;

import io.github.demask90.bracket.FormulaPerIscritti.DaTre;
import io.github.demask90.bracket.FormulaPerIscritti.DueIscritti;
import io.github.demask90.bracket.FormulaPerIscritti.UnIscritto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pezzo 5: il tabellone rifatto dalle righe salvate al sorteggio è lo stesso che il sorteggio ha deciso, per ogni numero
 * di iscritti, ogni riga della tabella «iscritti → formula» e più semi. Le righe sono quelle che scrive il servizio:
 * caselle dall'alto con i vuoti, incontri con l'atleta o l'incontro da cui arriva il lato.
 */
class RicostruzioneTest {

    @Test
    @DisplayName("Sorteggio, righe salvate, ricostruzione: stesso tabellone da 1 a 16 iscritti, ogni formula, 20 semi")
    void stessoTabellone() {
        int prove = 0;
        for (UnIscritto uno : UnIscritto.values()) {
            for (DueIscritti due : DueIscritti.values()) {
                for (DaTre da3 : DaTre.values()) {
                    for (TerzoPosto terzo : TerzoPosto.values()) {
                        FormulaPerIscritti formula = new FormulaPerIscritti(
                                uno, due, da3, 3, terzo, List.of(CriterioParita.VITTORIE, CriterioParita.SPAREGGIO));
                        for (int n = 1; n <= 16; n++) {
                            for (long seme = 1; seme <= 20; seme++) {
                                Svolgimento s = Sorteggio.prepara(
                                        FormulaPerIscrittiTest.atleti(n), seme, formula, Separazione.nessuna());
                                Svolgimento rifatto = Ricostruzione.da(
                                        Sorteggio.formula(n, formula).tipo(), formula, seme, caselle(s), righe(s));
                                assertThat(rifatto)
                                        .as("%d iscritti, seme %d, %s", n, seme, formula)
                                        .isEqualTo(s);
                                prove++;
                            }
                        }
                    }
                }
            }
        }
        assertThat(prove).isGreaterThan(1000);
    }

    @Test
    @DisplayName("Senza i parametri copiati (tabellone nato prima dei parametri copiati): argento sì, nessun bronzo dichiarato")
    void senzaParametri() {
        FormulaPerIscritti formula = new FormulaPerIscritti(
                UnIscritto.SALE_DI_CATEGORIA,
                DueIscritti.ORO_E_ARGENTO,
                DaTre.GIRONE,
                3,
                TerzoPosto.DUE_BRONZI,
                List.of());
        Tabellone t =
                (Tabellone) Sorteggio.prepara(FormulaPerIscrittiTest.atleti(8), 3L, formula, Separazione.nessuna());
        Tabellone rifatto =
                (Tabellone) Ricostruzione.da(FormulaDellaCategoria.Tipo.ELIMINAZIONE, null, 3L, caselle(t), righe(t));
        assertThat(rifatto.incontri()).isEqualTo(t.incontri());
        assertThat(rifatto.argento()).isTrue();
        assertThat(rifatto.bronzi()).isEmpty();
    }

    private static List<Partecipante> caselle(Svolgimento s) {
        return switch (s) {
            case Tabellone t -> t.posizioni();
            case Girone g -> g.atleti();
            case SenzaIncontri u -> List.of(u.atleta());
        };
    }

    private static List<Ricostruzione.Riga> righe(Svolgimento s) {
        List<IncontroPrevisto> incontri =
                switch (s) {
                    case Tabellone t -> t.incontri();
                    case Girone g -> g.incontri();
                    case SenzaIncontri u -> List.of();
                };
        List<Ricostruzione.Riga> righe = new ArrayList<>();
        for (IncontroPrevisto i : incontri) {
            righe.add(new Ricostruzione.Riga(
                    i.numero(), i.turno(), i.ordine(), i.fase(), i.finalina(), lato(i.latoA()), lato(i.latoB())));
        }
        return righe;
    }

    private static Ricostruzione.Lato lato(Provenienza p) {
        if (p.partecipante() != null)
            return new Ricostruzione.Lato(p.partecipante().iscrizione(), null, false);
        if (p.vincitoreDi() != null) return new Ricostruzione.Lato(null, p.vincitoreDi(), false);
        return new Ricostruzione.Lato(null, p.perdenteDi(), true);
    }
}

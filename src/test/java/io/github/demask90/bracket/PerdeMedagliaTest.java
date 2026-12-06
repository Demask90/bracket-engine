package io.github.demask90.bracket;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;

import io.github.demask90.bracket.FormulaPerIscritti.DaTre;
import io.github.demask90.bracket.FormulaPerIscritti.DueIscritti;
import io.github.demask90.bracket.FormulaPerIscritti.UnIscritto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * chi perde un incontro con un verdetto che non mantiene il premio («perde la medaglia», per esempio una squalifica
 * comportamentale) non va sul podio; il posto resta vuoto e nessuno sale al suo posto.
 */
class PerdeMedagliaTest {

    private static Tabellone quattro() {
        return (Tabellone) Sorteggio.prepara(
                FormulaPerIscrittiTest.atleti(4),
                1L,
                new FormulaPerIscritti(
                        UnIscritto.SALE_DI_CATEGORIA,
                        DueIscritti.ORO_E_ARGENTO,
                        DaTre.GIRONE,
                        3,
                        TerzoPosto.DUE_BRONZI,
                        List.of(CriterioParita.VITTORIE, CriterioParita.SPAREGGIO)),
                Separazione.nessuna());
    }

    /** Il risultato registrato con «perde la medaglia» per chi perde. */
    private static Risultati perde(Tabellone t, Risultati r, IncontroPrevisto i, UUID vincitore) {
        Risultati.Esito e = t.registra(r, i.numero(), vincitore).esiti().get(i.numero());
        return r.con(i.numero(), new Risultati.Esito(e.fase(), e.lati(), e.vincitore(), true));
    }

    @Test
    @DisplayName("Squalificato in finale perdendo la medaglia: oro al vincitore, nessun argento")
    void inFinale() {
        Tabellone t = quattro();
        Risultati r = Risultati.soloEsito();
        for (IncontroPrevisto i : t.incontri()) {
            if (i.fase() == Fase.SEMIFINALE) r = t.registra(r, i.numero(), t.chi(i.latoA(), r));
        }
        UUID oro = t.chi(t.finale().latoA(), r);
        Podio podio = t.podio(perde(t, r, t.finale(), oro));
        assertThat(podio.oro()).isEqualTo(oro);
        assertThat(podio.argenti()).isEmpty();
        assertThat(podio.bronzi()).hasSize(2);
    }

    @Test
    @DisplayName("Squalificato in semifinale perdendo la medaglia: un bronzo solo")
    void inSemifinale() {
        Tabellone t = quattro();
        Risultati r = Risultati.soloEsito();
        IncontroPrevisto prima = null;
        for (IncontroPrevisto i : t.incontri()) {
            if (i.fase() != Fase.SEMIFINALE) continue;
            UUID vince = t.chi(i.latoA(), r);
            r = prima == null ? perde(t, r, i, vince) : t.registra(r, i.numero(), vince);
            if (prima == null) prima = i;
        }
        UUID squalificato = t.chi(prima.latoB(), r);
        r = t.registra(r, t.finale().numero(), t.chi(t.finale().latoA(), r));
        Podio podio = t.podio(r);
        assertThat(podio.bronzi()).hasSize(1).doesNotContain(squalificato);
    }

    @Test
    @DisplayName("Nel girone: il secondo che perde la finale perdendo la medaglia non è argento")
    void girone() {
        Girone g = Girone.di(
                FormulaPerIscrittiTest.atleti(3), 5L, List.of(CriterioParita.VITTORIE, CriterioParita.SPAREGGIO));
        UUID a = new UUID(0, 1);
        UUID b = new UUID(0, 2);
        UUID c = new UUID(0, 3);
        Risultati r = Risultati.soloEsito();
        for (IncontroPrevisto i : g.incontri()) {
            UUID x = i.latoA().partecipante().iscrizione();
            UUID y = i.latoB().partecipante().iscrizione();
            UUID vince = x.equals(a) || y.equals(a) ? a : (x.equals(b) || y.equals(b) ? b : c);
            r = g.registra(r, i.numero(), vince);
        }
        IncontroPrevisto finale = g.previsti(r).getLast();
        Risultati.Esito e = g.registra(r, finale.numero(), a).esiti().get(finale.numero());
        r = r.con(finale.numero(), new Risultati.Esito(e.fase(), e.lati(), a, true));
        Podio podio = g.podio(r);
        assertThat(podio.oro()).isEqualTo(a);
        assertThat(podio.argenti()).isEmpty();
        assertThat(podio.bronzi()).containsExactly(c);
    }
}

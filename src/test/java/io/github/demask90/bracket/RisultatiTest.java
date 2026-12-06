package io.github.demask90.bracket;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

import io.github.demask90.bracket.FormulaPerIscritti.DaTre;
import io.github.demask90.bracket.FormulaPerIscritti.DueIscritti;
import io.github.demask90.bracket.FormulaPerIscritti.UnIscritto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/**
 * Risultati e podio (revisione del 13/10/2026): un risultato vale solo con la fase e i due atleti che l'incontro ha
 * oggi, così una correzione di un incontro precedente non lascia sul podio un risultato vecchio; e la prova su tutti i
 * casi da 4 a 17 iscritti, con ogni terzo posto, molti semi e risultati a caso.
 */
class RisultatiTest {

    private static FormulaPerIscritti formula(TerzoPosto terzo) {
        return new FormulaPerIscritti(
                UnIscritto.SALE_DI_CATEGORIA,
                DueIscritti.ORO_E_ARGENTO,
                DaTre.GIRONE,
                3,
                terzo,
                List.of(CriterioParita.VITTORIE, CriterioParita.SPAREGGIO));
    }

    private static Tabellone tabellone(int n, long seme, TerzoPosto terzo) {
        return (Tabellone)
                Sorteggio.prepara(FormulaPerIscrittiTest.atleti(n), seme, formula(terzo), Separazione.nessuna());
    }

    @Test
    @DisplayName(
            "Correzione di una semifinale a finale già vinta: la finale torna da rifare e il podio non ripete nessuno")
    void correzioneDopoLaFinale() {
        Tabellone t = tabellone(4, 1L, TerzoPosto.DUE_BRONZI);
        Risultati r = FormulaPerIscrittiTest.vinceIlLatoA(t);
        IncontroPrevisto semifinale = t.incontri().get(0);
        UUID altro = t.chi(semifinale.latoB(), r);
        Risultati corretto = t.registra(r, semifinale.numero(), altro);

        Podio podio = t.podio(corretto);
        assertThat(t.vincitore(t.finale(), corretto)).isNull();
        assertThat(podio.oro()).isNull();
        assertThat(podio.argento()).isNull();
        assertThat(podio.bronzi()).doesNotHaveDuplicates().doesNotContain(altro);
        assertThat(Correzione.valuta(t, semifinale.numero(), Set.of(1, 2, 3)).incontriDaRifare())
                .containsExactly(t.finale().numero());
    }

    @Test
    @DisplayName("Un risultato si annulla: l'incontro torna da fare")
    void annulla() {
        Tabellone t = tabellone(4, 1L, TerzoPosto.DUE_BRONZI);
        Risultati r = FormulaPerIscrittiTest.vinceIlLatoA(t);
        assertThat(t.podio(r.annulla(t.finale().numero())).oro()).isNull();
    }

    @Test
    @DisplayName("Un incontro senza i due atleti non si registra; il vincitore è uno dei due")
    void eliminazioneConVincitore() {
        Tabellone t = tabellone(4, 1L, TerzoPosto.DUE_BRONZI);
        UUID qualcuno = t.chi(t.incontri().get(0).latoA(), Risultati.soloEsito());
        assertThatThrownBy(() -> t.registra(Risultati.soloEsito(), t.finale().numero(), qualcuno))
                .isInstanceOf(TabelloneNonValidoException.class);
        assertThatThrownBy(() -> t.registra(Risultati.soloEsito(), 1, new UUID(5, 5)))
                .isInstanceOf(TabelloneNonValidoException.class);
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(TerzoPosto.class)
    @DisplayName(
            "Da 4 a 17 iscritti, molti semi, risultati a caso: podio di persone diverse, bronzi perdenti di incontri veri")
    void tuttiICasi(TerzoPosto terzo) {
        for (int n = 4; n <= 17; n++) {
            for (long seme = 1; seme <= 15; seme++) {
                Tabellone t = tabellone(n, seme, terzo);
                Random caso = new Random(seme * 100 + n);
                Risultati r = Risultati.soloEsito();
                for (IncontroPrevisto i : t.incontri()) {
                    UUID a = t.chi(i.latoA(), r);
                    UUID b = t.chi(i.latoB(), r);
                    assertThat(a)
                            .as("%d iscritti, seme %d, incontro %d", n, seme, i.numero())
                            .isNotNull();
                    assertThat(b).isNotNull().isNotEqualTo(a);
                    r = t.registra(r, i.numero(), caso.nextBoolean() ? a : b);
                }
                Podio podio = t.podio(r);
                List<UUID> tutti = new ArrayList<>(podio.bronzi());
                tutti.add(podio.oro());
                tutti.add(podio.argento());
                assertThat(tutti).doesNotContainNull().doesNotHaveDuplicates();
                int bronzi =
                        switch (terzo) {
                            case DUE_BRONZI -> 2;
                            case FINALINA -> 1;
                            case NESSUNO -> 0;
                        };
                assertThat(podio.bronzi()).hasSize(bronzi);
                Set<UUID> sconfitti = new HashSet<>();
                for (IncontroPrevisto i : t.incontri()) {
                    if (!i.finalina()) sconfitti.add(t.chi(Provenienza.perdente(i.numero()), r));
                }
                assertThat(sconfitti).containsAll(podio.bronzi());
            }
        }
    }
}

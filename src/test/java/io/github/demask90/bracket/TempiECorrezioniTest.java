package io.github.demask90.bracket;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Map;
import java.util.Set;

import io.github.demask90.bracket.FormulaPerIscritti.DaTre;
import io.github.demask90.bracket.FormulaPerIscritti.DueIscritti;
import io.github.demask90.bracket.FormulaPerIscritti.UnIscritto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Tempi per turno (meno riprese nelle eliminatorie, di più in finale) e fino a quando si corregge un risultato
 * dichiarato ("prima del seguente"): il presidente di giuria finché l'incontro che ne dipende non è partito, poi
 * solo l'organizzatore, e l'app indica gli incontri da rifare senza annullarli da sola.
 */
class TempiECorrezioniTest {

    private static final FormulaPerIscritti FORMULA = new FormulaPerIscritti(
            UnIscritto.SALE_DI_CATEGORIA,
            DueIscritti.ORO_E_ARGENTO,
            DaTre.GIRONE,
            3,
            TerzoPosto.FINALINA,
            List.of(CriterioParita.VITTORIE, CriterioParita.SPAREGGIO));

    private static Tabellone otto() {
        return (Tabellone) Sorteggio.prepara(FormulaPerIscrittiTest.atleti(8), 3L, FORMULA, Separazione.nessuna());
    }

    private static IncontroPrevisto primaSemifinale(Tabellone t) {
        return t.incontri().stream()
                .filter(i -> i.fase() == Fase.SEMIFINALE && !i.finalina())
                .findFirst()
                .orElseThrow();
    }

    @Test
    @DisplayName("La fase di ogni incontro: eliminatorie, semifinali, finale; la finalina con i tempi delle semifinali")
    void fasi() {
        Tabellone t = otto();
        assertThat(t.incontri().stream().filter(i -> i.turno() == 1)).allMatch(i -> i.fase() == Fase.ELIMINATORIA);
        assertThat(t.incontri().stream().filter(i -> i.turno() == 2)).allMatch(i -> i.fase() == Fase.SEMIFINALE);
        assertThat(t.finale().fase()).isEqualTo(Fase.FINALE);
        assertThat(t.incontri().stream().filter(IncontroPrevisto::finalina)).allMatch(i -> i.fase() == Fase.SEMIFINALE);
        Tabellone quattro =
                (Tabellone) Sorteggio.prepara(FormulaPerIscrittiTest.atleti(4), 3L, FORMULA, Separazione.nessuna());
        assertThat(quattro.incontri().stream().filter(i -> i.turno() == 1)).allMatch(i -> i.fase() == Fase.SEMIFINALE);
    }

    @Test
    @DisplayName(
            "Tempi delle finali: la finale usa le sue riprese, una fase senza tempi propri usa quelli della fase prima")
    void tempiPerFase() {
        TempiPerFase tempi = new TempiPerFase(Map.of(
                Fase.ELIMINATORIA, new TempiPerFase.Tempi(2, 90, 60),
                Fase.FINALE, new TempiPerFase.Tempi(3, 120, 60)));
        Tabellone t = otto();
        assertThat(tempi.di(t.finale()).riprese()).isEqualTo(3);
        assertThat(tempi.di(primaSemifinale(t)).riprese()).isEqualTo(2);
        assertThat(tempi.di(t.incontri().get(0)).durataSecondi()).isEqualTo(2 * 90 + 60);
        assertThat(tempi.di(t.finale()).durataSecondi()).isEqualTo(3 * 120 + 2 * 60);
    }

    @Test
    @DisplayName("I tempi delle eliminatorie sono obbligatori; riprese e durata sono positive")
    void tempiValidi() {
        assertThatThrownBy(() -> new TempiPerFase(Map.of(Fase.FINALE, new TempiPerFase.Tempi(3, 120, 60))))
                .isInstanceOf(TabelloneNonValidoException.class);
        assertThatThrownBy(() -> new TempiPerFase.Tempi(0, 120, 60)).isInstanceOf(TabelloneNonValidoException.class);
    }

    @Test
    @DisplayName(
            "Errore in semifinale scoperto a finale iniziata: il presidente non corregge più, l'organizzatore sì e l'app indica la finale e la finalina da rifare")
    void correzioneDopoLaFinale() {
        Tabellone t = otto();
        IncontroPrevisto semifinale = primaSemifinale(t);
        IncontroPrevisto finalina = t.incontri().stream()
                .filter(IncontroPrevisto::finalina)
                .findFirst()
                .orElseThrow();
        Correzione c = Correzione.valuta(
                t,
                semifinale.numero(),
                Set.of(
                        1,
                        2,
                        3,
                        4,
                        semifinale.numero(),
                        finalina.numero(),
                        t.finale().numero()));
        assertThat(c.bastaIlPresidente()).isFalse();
        assertThat(c.incontriDaRifare())
                .containsExactly(finalina.numero(), t.finale().numero());
    }

    @Test
    @DisplayName(
            "Correzione prima che parta l'incontro seguente: basta il presidente, e il tabellone segue il nuovo vincitore")
    void correzionePrimaDelSeguente() {
        Tabellone t = otto();
        IncontroPrevisto primo = t.incontri().get(0);
        Correzione c = Correzione.valuta(t, primo.numero(), Set.of(1, 2));
        assertThat(c.bastaIlPresidente()).isTrue();
        assertThat(c.incontriDaRifare()).isEmpty();

        IncontroPrevisto seguente = t.incontri().stream()
                .filter(i -> Integer.valueOf(primo.numero()).equals(i.latoA().vincitoreDi()))
                .findFirst()
                .orElseThrow();
        Risultati r = t.registra(Risultati.soloEsito(), 1, t.chi(primo.latoA(), Risultati.soloEsito()));
        Risultati corretto = t.registra(r, 1, t.chi(primo.latoB(), r));
        assertThat(t.chi(seguente.latoA(), corretto))
                .isEqualTo(primo.latoB().partecipante().iscrizione());
    }

    @Test
    @DisplayName("Correzione dopo la premiazione: il podio si ricalcola dai risultati corretti")
    void correzioneDopoLaPremiazione() {
        Tabellone t = otto();
        Risultati r = FormulaPerIscrittiTest.vinceIlLatoA(t);
        int finale = t.finale().numero();
        Podio prima = t.podio(r);
        Podio dopo = t.podio(t.registra(r, finale, prima.argento()));
        assertThat(dopo.oro()).isEqualTo(prima.argento());
        assertThat(dopo.argento()).isEqualTo(prima.oro());
        assertThat(Correzione.valuta(t, finale, Set.of(finale)).bastaIlPresidente())
                .isTrue();
    }

    @Test
    @DisplayName("Nel girone una correzione tocca spareggi e finale, non gli altri incontri del girone")
    void correzioneNelGirone() {
        Girone g = Girone.di(FormulaPerIscrittiTest.atleti(3), 1L, FORMULA.paritaNelGirone());
        assertThat(Correzione.valuta(g, 1, Set.of(1, 2, 3)).bastaIlPresidente()).isTrue();
        assertThat(Correzione.valuta(g, 1, Set.of(1, 2, 3, 4)).incontriDaRifare())
                .containsExactly(4);
        assertThat(Correzione.valuta(g, 4, Set.of(1, 2, 3, 4)).bastaIlPresidente())
                .isTrue();
    }
}

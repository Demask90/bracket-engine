package io.github.demask90.bracket;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.IntStream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Le regole del tabellone già decise, scritte prima del codice: sorteggio
 * ripetibile con il seme, teste di serie 0, 2 o 4 con i passaggi senza avversario prima a loro, il bye che non è un
 * incontro, il terzo posto del regolamento. Categorie piccole e separazione: {@link FormulaPerIscrittiTest}, {@link SeparazioneTest}.
 */
class SorteggioTest {

    private static List<Partecipante> atleti(int n, int teste) {
        List<Partecipante> elenco = new ArrayList<>();
        for (int i = 1; i <= n; i++) {
            elenco.add(
                    new Partecipante(new UUID(0, i), new UUID(1, i % 3), null, i <= teste ? Integer.valueOf(i) : null));
        }
        return elenco;
    }

    private static int posizioneDi(Tabellone t, int testa) {
        return IntStream.range(0, t.posizioni().size())
                .filter(i -> t.posizioni().get(i) != null
                        && Objects.equals(t.posizioni().get(i).testaDiSerie(), testa))
                .findFirst()
                .orElseThrow();
    }

    @ParameterizedTest(name = "{0} atleti")
    @ValueSource(ints = {4, 5, 8, 9, 16, 17})
    @DisplayName("Ogni atleta è in una casella sola; gli incontri sono gli atleti meno uno, senza contare i passaggi")
    void tuttiDentroUnaVolta(int n) {
        Tabellone t = Sorteggio.eliminazione(atleti(n, 0), 42L, TerzoPosto.DUE_BRONZI, Separazione.nessuna());
        List<Partecipante> presenti =
                t.posizioni().stream().filter(Objects::nonNull).toList();
        assertThat(presenti).containsExactlyInAnyOrderElementsOf(atleti(n, 0));
        assertThat(t.posizioni()).hasSize(Integer.highestOneBit(n - 1) << 1);
        assertThat(t.incontri()).hasSize(n - 1);
        assertThat(t.incontri())
                .extracting(IncontroPrevisto::numero)
                .containsExactlyElementsOf(
                        IntStream.rangeClosed(1, n - 1).boxed().toList());
        assertThat(t.passaggi()).hasSize(t.posizioni().size() - n);
    }

    @Test
    @DisplayName(
            "Lo stesso seme con gli stessi iscritti dà lo stesso tabellone, anche se l'elenco arriva in un altro ordine")
    void semeRipetibile() {
        List<Partecipante> elenco = atleti(9, 0);
        List<Partecipante> rovesciato = new ArrayList<>(elenco);
        java.util.Collections.reverse(rovesciato);
        Tabellone uno = Sorteggio.eliminazione(elenco, 20261013L, TerzoPosto.DUE_BRONZI, Separazione.nessuna());
        Tabellone due = Sorteggio.eliminazione(rovesciato, 20261013L, TerzoPosto.DUE_BRONZI, Separazione.nessuna());
        assertThat(due.posizioni()).isEqualTo(uno.posizioni());
        assertThat(due.seme()).isEqualTo(20261013L);
        assertThat(Sorteggio.eliminazione(elenco, 7L, TerzoPosto.DUE_BRONZI, Separazione.nessuna())
                        .posizioni())
                .isNotEqualTo(uno.posizioni());
    }

    @Test
    @DisplayName("Con due teste di serie la 1 sta in cima e la 2 nell'altra metà: si incontrano solo in finale")
    void dueTesteInMetaOpposte() {
        Tabellone t = Sorteggio.eliminazione(atleti(8, 2), 1L, TerzoPosto.DUE_BRONZI, Separazione.nessuna());
        assertThat(posizioneDi(t, 1)).isZero();
        assertThat(posizioneDi(t, 2) / 4).isEqualTo(1);
    }

    @Test
    @DisplayName(
            "Con quattro teste di serie ognuna sta in un quarto diverso: 1 e 2 in finale, 3 e 4 non prima delle semifinali")
    void quattroTesteInQuartiDiversi() {
        Tabellone t = Sorteggio.eliminazione(atleti(16, 4), 1L, TerzoPosto.DUE_BRONZI, Separazione.nessuna());
        List<Integer> quarti = IntStream.rangeClosed(1, 4)
                .map(s -> posizioneDi(t, s) / 4)
                .boxed()
                .toList();
        assertThat(quarti).doesNotHaveDuplicates();
        assertThat(posizioneDi(t, 1) / 8).isNotEqualTo(posizioneDi(t, 2) / 8);
    }

    @ParameterizedTest(name = "{0} teste di serie")
    @ValueSource(ints = {2, 4})
    @DisplayName("I passaggi senza avversario vanno prima alle teste di serie")
    void byeAlleTesteDiSerie(int teste) {
        // 5 atleti in 8 caselle: 3 passaggi, quindi ogni testa di serie passa il primo turno senza combattere
        Tabellone t = Sorteggio.eliminazione(atleti(5, teste), 3L, TerzoPosto.DUE_BRONZI, Separazione.nessuna());
        assertThat(t.passaggi())
                .extracting(Partecipante::testaDiSerie)
                .containsAll(
                        IntStream.rangeClosed(1, Math.min(teste, 3)).boxed().toList());
    }

    @ParameterizedTest(name = "{0} atleti")
    @ValueSource(ints = {5, 6, 7})
    @DisplayName("Con quattro teste di serie i passaggi vanno alle teste nell'ordine: prima la 1, poi la 2 e così via")
    void byeAlleTesteInOrdine(int n) {
        Tabellone t = Sorteggio.eliminazione(atleti(n, 4), 3L, TerzoPosto.DUE_BRONZI, Separazione.nessuna());
        assertThat(t.passaggi())
                .extracting(Partecipante::testaDiSerie)
                .containsExactlyInAnyOrderElementsOf(
                        IntStream.rangeClosed(1, 8 - n).boxed().toList());
    }

    @Test
    @DisplayName(
            "Il passaggio senza avversario non è un incontro: chi passa entra nel turno dopo senza un incontro vinto")
    void byeNonEIncontro() {
        Tabellone t = Sorteggio.eliminazione(atleti(5, 2), 3L, TerzoPosto.DUE_BRONZI, Separazione.nessuna());
        List<Partecipante> nelPrimoTurno = t.incontri().stream()
                .filter(i -> i.turno() == 1)
                .flatMap(i -> List.of(i.latoA().partecipante(), i.latoB().partecipante()).stream())
                .toList();
        assertThat(nelPrimoTurno).doesNotContainAnyElementsOf(t.passaggi());
        // Chi è passato compare nel secondo turno come partecipante già noto, non come vincitore di un incontro
        List<Partecipante> arrivatiDiretti = t.incontri().stream()
                .filter(i -> i.turno() == 2)
                .flatMap(i -> List.of(i.latoA(), i.latoB()).stream())
                .map(Provenienza::partecipante)
                .filter(Objects::nonNull)
                .toList();
        assertThat(arrivatiDiretti).containsExactlyInAnyOrderElementsOf(t.passaggi());
    }

    @Test
    @DisplayName("Terzo posto \"Finalina\": un incontro in più tra i perdenti delle due semifinali, prima della finale")
    void finalina() {
        Tabellone t = Sorteggio.eliminazione(atleti(8, 0), 1L, TerzoPosto.FINALINA, Separazione.nessuna());
        assertThat(t.incontri()).hasSize(8);
        IncontroPrevisto finalina = t.incontri().stream()
                .filter(IncontroPrevisto::finalina)
                .findFirst()
                .orElseThrow();
        List<Integer> semifinali = t.incontri().stream()
                .filter(i -> i.turno() == t.turni() - 1)
                .map(IncontroPrevisto::numero)
                .toList();
        assertThat(List.of(finalina.latoA().perdenteDi(), finalina.latoB().perdenteDi()))
                .containsExactlyElementsOf(semifinali);
        assertThat(finalina.numero()).isLessThan(t.finale().numero());
    }

    @Test
    @DisplayName("Terzo posto \"Finalina\" con 4 atleti: le semifinali sono il primo turno")
    void finalinaConQuattro() {
        Tabellone t = Sorteggio.eliminazione(atleti(4, 0), 1L, TerzoPosto.FINALINA, Separazione.nessuna());
        assertThat(t.incontri()).hasSize(4);
        assertThat(t.incontri().stream().filter(IncontroPrevisto::finalina)).hasSize(1);
    }

    @ParameterizedTest(name = "{0}")
    @org.junit.jupiter.params.provider.EnumSource(
            value = TerzoPosto.class,
            names = {"DUE_BRONZI", "NESSUNO"})
    @DisplayName("Terzo posto \"Due bronzi\" o \"Nessuno\": nessun incontro in più")
    void senzaFinalina(TerzoPosto terzo) {
        Tabellone t = Sorteggio.eliminazione(atleti(8, 0), 1L, terzo, Separazione.nessuna());
        assertThat(t.incontri()).hasSize(7).noneMatch(IncontroPrevisto::finalina);
        assertThat(t.bronzi()).hasSize(terzo == TerzoPosto.DUE_BRONZI ? 2 : 0);
    }

    @Test
    @DisplayName("Teste di serie diverse da 0, 2 o 4, o con un salto nei numeri, sono rifiutate con il motivo")
    void testeDiSerieNonValide() {
        List<Partecipante> tre = atleti(8, 3);
        assertThatThrownBy(() -> Sorteggio.eliminazione(tre, 1L, TerzoPosto.DUE_BRONZI, Separazione.nessuna()))
                .isInstanceOf(TabelloneNonValidoException.class)
                .hasMessageContaining("0, 2 o 4");
        List<Partecipante> conSalto = new ArrayList<>(atleti(8, 0));
        conSalto.set(0, new Partecipante(new UUID(0, 1), null, null, 1));
        conSalto.set(1, new Partecipante(new UUID(0, 2), null, null, 3));
        assertThatThrownBy(() -> Sorteggio.eliminazione(conSalto, 1L, TerzoPosto.DUE_BRONZI, Separazione.nessuna()))
                .isInstanceOf(TabelloneNonValidoException.class);
    }

    @Test
    @DisplayName("L'eliminazione diretta parte da 4 atleti: sotto decide la tabella per iscritti")
    void eliminazioneDaQuattro() {
        assertThatThrownBy(() -> Sorteggio.eliminazione(atleti(3, 0), 1L, TerzoPosto.DUE_BRONZI, Separazione.nessuna()))
                .isInstanceOf(TabelloneNonValidoException.class)
                .hasMessageContaining("parte da 4");
    }

    @Test
    @DisplayName("Le posizioni classiche: in ogni incontro del primo turno la somma dei numeri è la dimensione più uno")
    void ordineDelleTeste() {
        assertThat(Sorteggio.ordineDelleTeste(8)).containsExactly(1, 8, 4, 5, 2, 7, 3, 6);
    }
}

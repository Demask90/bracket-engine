package io.github.demask90.bracket;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.IntStream;

import io.github.demask90.bracket.Separazione.Criterio;
import io.github.demask90.bracket.Separazione.Profondita;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Separazione nel sorteggio: criterio (squadra o società) e profondità (metà opposte o solo primo turno). Le
 * teste di serie hanno la precedenza; quando la separazione non si può rispettare per intero, il sorteggio la rispetta
 * il più possibile e non si blocca. Ogni caso si prova con molti semi.
 */
class SeparazioneTest {

    private static final UUID SQUADRA_X = new UUID(9, 9);
    private static final Separazione SQUADRA_META = new Separazione(Criterio.SQUADRA, Profondita.META_OPPOSTE);

    /** n atleti; i primi "compagni" nella squadra X, gli altri ognuno nella sua squadra. */
    private static List<Partecipante> conCompagni(int n, int compagni, int teste) {
        List<Partecipante> elenco = new ArrayList<>();
        for (int i = 1; i <= n; i++) {
            UUID squadra = i <= compagni ? SQUADRA_X : new UUID(1, i);
            elenco.add(new Partecipante(new UUID(0, i), squadra, null, i <= teste ? Integer.valueOf(i) : null));
        }
        return elenco;
    }

    private static List<Integer> caselleDellaSquadra(Tabellone t) {
        return IntStream.range(0, t.posizioni().size())
                .filter(i -> t.posizioni().get(i) != null
                        && SQUADRA_X.equals(t.posizioni().get(i).squadra()))
                .boxed()
                .toList();
    }

    private static long incontriTraCompagniAlPrimoTurno(Tabellone t) {
        return t.incontri().stream()
                .filter(i -> i.turno() == 1
                        && i.latoA().partecipante() != null
                        && i.latoB().partecipante() != null)
                .filter(i -> SQUADRA_X.equals(i.latoA().partecipante().squadra())
                        && SQUADRA_X.equals(i.latoB().partecipante().squadra()))
                .count();
    }

    private static Tabellone sorteggia(List<Partecipante> atleti, long seme, Separazione s) {
        return Sorteggio.eliminazione(atleti, seme, TerzoPosto.DUE_BRONZI, s);
    }

    @ParameterizedTest(name = "{0} atleti")
    @ValueSource(ints = {4, 5, 8, 9, 16})
    @DisplayName("Due compagni di squadra stanno sempre in metà opposte: si incontrano solo in finale")
    void dueCompagniInMetaOpposte(int n) {
        for (long seme = 1; seme <= 40; seme++) {
            Tabellone t = sorteggia(conCompagni(n, 2, 0), seme, SQUADRA_META);
            List<Integer> caselle = caselleDellaSquadra(t);
            int meta = t.posizioni().size() / 2;
            assertThat(caselle.get(0) / meta).as("seme %d", seme).isNotEqualTo(caselle.get(1) / meta);
        }
    }

    @ParameterizedTest(name = "{0} compagni su 8")
    @ValueSource(ints = {3, 4})
    @DisplayName(
            "Tre o quattro della stessa squadra: mai tra loro al primo turno, e ripartiti tra le due metà del tabellone")
    void treOQuattroCompagni(int compagni) {
        for (long seme = 1; seme <= 40; seme++) {
            Tabellone t = sorteggia(conCompagni(8, compagni, 0), seme, SQUADRA_META);
            assertThat(incontriTraCompagniAlPrimoTurno(t)).as("seme %d", seme).isZero();
            List<Integer> coppie =
                    caselleDellaSquadra(t).stream().map(c -> c / 2).toList();
            assertThat(coppie).as("seme %d", seme).doesNotHaveDuplicates();
            List<Integer> meta = caselleDellaSquadra(t).stream().map(c -> c / 4).toList();
            assertThat(Collections.frequency(meta, 0)).isBetween(compagni / 2, (compagni + 1) / 2);
        }
    }

    @ParameterizedTest(name = "seme {0}")
    @ValueSource(longs = {1, 2, 3, 4, 5, 6, 7, 8})
    @DisplayName("Le teste di serie hanno la precedenza: restano al loro posto, il compagno va nell'altra metà")
    void testeDiSerieConCompagni(long seme) {
        // La testa di serie 1 è della squadra X, insieme a un atleta senza testa di serie
        List<Partecipante> atleti = conCompagni(8, 2, 0);
        atleti.set(0, new Partecipante(new UUID(0, 1), SQUADRA_X, null, 1));
        atleti.set(2, new Partecipante(new UUID(0, 3), new UUID(1, 3), null, 2));
        Tabellone t = sorteggia(atleti, seme, SQUADRA_META);
        assertThat(t.posizioni().get(0).testaDiSerie()).isEqualTo(1);
        assertThat(caselleDellaSquadra(t)).hasSize(2).last().satisfies(c -> assertThat(c / 4)
                .isEqualTo(1));
    }

    @ParameterizedTest(name = "seme {0}")
    @ValueSource(longs = {1, 2, 3, 4, 5, 6, 7, 8, 9, 10})
    @DisplayName(
            "Separazione impossibile (cinque su sei della stessa squadra): il sorteggio la rispetta il più possibile")
    void separazioneImpossibile(long seme) {
        Tabellone t = sorteggia(conCompagni(6, 5, 0), seme, SQUADRA_META);
        assertThat(t.posizioni().stream().filter(Objects::nonNull)).hasSize(6);
        // Due incontri veri al primo turno: l'unico atleta di un'altra squadra ne occupa uno
        assertThat(incontriTraCompagniAlPrimoTurno(t)).isEqualTo(1);
    }

    @ParameterizedTest(name = "{0} atleti")
    @ValueSource(ints = {4, 8})
    @DisplayName("Profondità \"solo primo turno\": due compagni non si incontrano al primo turno")
    void soloPrimoTurno(int n) {
        Separazione primoTurno = new Separazione(Criterio.SQUADRA, Profondita.PRIMO_TURNO);
        for (long seme = 1; seme <= 40; seme++) {
            assertThat(incontriTraCompagniAlPrimoTurno(sorteggia(conCompagni(n, 2, 0), seme, primoTurno)))
                    .isZero();
        }
    }

    @ParameterizedTest(name = "{0} atleti")
    @ValueSource(ints = {5, 6})
    @DisplayName(
            "\"Solo primo turno\" con i passaggi: due compagni che passano il primo turno non si affrontano al secondo")
    void soloPrimoTurnoConPassaggi(int n) {
        Separazione primoTurno = new Separazione(Criterio.SQUADRA, Profondita.PRIMO_TURNO);
        for (long seme = 1; seme <= 40; seme++) {
            Tabellone t = sorteggia(conCompagni(n, 2, 0), seme, primoTurno);
            List<Integer> caselle = caselleDellaSquadra(t);
            int a = caselle.get(0);
            int b = caselle.get(1);
            boolean passaA = t.posizioni().get(a ^ 1) == null;
            boolean passaB = t.posizioni().get(b ^ 1) == null;
            int turno = 32 - Integer.numberOfLeadingZeros(a ^ b);
            boolean primoIncontroDiTuttiEDue = turno == 1 || (turno == 2 && passaA && passaB);
            assertThat(primoIncontroDiTuttiEDue).as("seme %d", seme).isFalse();
        }
    }

    @org.junit.jupiter.api.Test
    @DisplayName("Nessuna preferenza per una metà: il primo compagno sta in alto circa una volta su due")
    void equitaTraLeMeta() {
        int inAlto = 0;
        int prove = 400;
        for (long seme = 1; seme <= prove; seme++) {
            Tabellone t = sorteggia(conCompagni(8, 2, 0), seme, SQUADRA_META);
            int primo = IntStream.range(0, 8)
                    .filter(i -> t.posizioni().get(i).iscrizione().equals(new UUID(0, 1)))
                    .findFirst()
                    .orElseThrow();
            if (primo < 4) inAlto++;
        }
        assertThat(inAlto).isBetween(prove * 35 / 100, prove * 65 / 100);
    }

    @ParameterizedTest(name = "seme {0}")
    @ValueSource(longs = {1, 2, 3, 4, 5})
    @DisplayName("Criterio \"società\": due atleti di squadre diverse della stessa società stanno in metà opposte")
    void perSocieta(long seme) {
        UUID societa = new UUID(7, 7);
        List<Partecipante> atleti = new ArrayList<>(conCompagni(8, 0, 0));
        atleti.set(0, new Partecipante(new UUID(0, 1), new UUID(1, 1), societa, null));
        atleti.set(1, new Partecipante(new UUID(0, 2), new UUID(1, 2), societa, null));
        Tabellone t = sorteggia(atleti, seme, new Separazione(Criterio.SOCIETA, Profondita.META_OPPOSTE));
        List<Integer> caselle = IntStream.range(0, 8)
                .filter(i -> societa.equals(t.posizioni().get(i).societa()))
                .boxed()
                .toList();
        assertThat(caselle.get(0) / 4).isNotEqualTo(caselle.get(1) / 4);
    }

    @ParameterizedTest(name = "{0} atleti")
    @ValueSource(ints = {5, 9})
    @DisplayName("Con la separazione il seme resta ripetibile, in qualsiasi ordine arrivi l'elenco")
    void semeRipetibile(int n) {
        List<Partecipante> elenco = conCompagni(n, 3, 2);
        List<Partecipante> rovesciato = new ArrayList<>(elenco);
        Collections.reverse(rovesciato);
        assertThat(sorteggia(rovesciato, 99L, SQUADRA_META).posizioni())
                .isEqualTo(sorteggia(elenco, 99L, SQUADRA_META).posizioni());
    }
}

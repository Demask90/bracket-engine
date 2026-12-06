package io.github.demask90.bracket;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import io.github.demask90.bracket.FormulaPerIscritti.DaTre;
import io.github.demask90.bracket.FormulaPerIscritti.DueIscritti;
import io.github.demask90.bracket.FormulaPerIscritti.UnIscritto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Il posto di chi perde la medaglia, parametro del regolamento della disciplina: «resta vuoto» (come prima) oppure
 * «sale chi ha perso in semifinale con lui»; se quell'atleta non c'è (bye, senza medaglia anche lui, non ammesso) il
 * posto resta vuoto. Il calcolo è uno solo, nel podio del tabellone.
 */
class PostoDellaMedagliaPersaTest {

    private static Tabellone tabellone(int iscritti, DaTre da3) {
        return (Tabellone) Sorteggio.prepara(
                FormulaPerIscrittiTest.atleti(iscritti),
                1L,
                new FormulaPerIscritti(
                        UnIscritto.SALE_DI_CATEGORIA,
                        DueIscritti.ORO_E_ARGENTO,
                        da3,
                        3,
                        TerzoPosto.DUE_BRONZI,
                        List.of(CriterioParita.VITTORIE, CriterioParita.SPAREGGIO)),
                Separazione.nessuna());
    }

    private static Tabellone quattro() {
        return tabellone(4, DaTre.GIRONE);
    }

    /** Il risultato registrato con «perde la medaglia» per chi perde. */
    private static Risultati perde(Tabellone t, Risultati r, IncontroPrevisto i, UUID vincitore) {
        Risultati.Esito e = t.registra(r, i.numero(), vincitore).esiti().get(i.numero());
        return r.con(i.numero(), new Risultati.Esito(e.fase(), e.lati(), e.vincitore(), true));
    }

    private static List<IncontroPrevisto> semifinali(Tabellone t) {
        return t.incontri().stream().filter(i -> i.fase() == Fase.SEMIFINALE).toList();
    }

    /** Le due semifinali vinte dal lato A; la finale vinta da {@code oro} con «perde la medaglia» per l'altro. */
    private static Risultati finaleConMedagliaPersa(Tabellone t, boolean primaPerdeLaMedaglia) {
        Risultati r = Risultati.soloEsito();
        boolean prima = true;
        for (IncontroPrevisto i : semifinali(t)) {
            UUID vince = t.chi(i.latoA(), r);
            r = prima && primaPerdeLaMedaglia ? perde(t, r, i, vince) : t.registra(r, i.numero(), vince);
            prima = false;
        }
        return perde(t, r, t.finale(), t.chi(t.finale().latoA(), r));
    }

    /** Chi ha perso la semifinale contro il finalista che arriva dal lato B della finale. */
    private static UUID battutoDalFinalistaB(Tabellone t, Risultati r) {
        UUID finalista = t.chi(t.finale().latoB(), r);
        for (IncontroPrevisto i : semifinali(t)) {
            Risultati.Esito e = t.esito(i, r);
            if (e != null && finalista.equals(e.vincitore())) {
                return e.lati().stream()
                        .filter(u -> !u.equals(finalista))
                        .findFirst()
                        .orElseThrow();
            }
        }
        throw new AssertionError("Nessuna semifinale vinta dal finalista");
    }

    @Test
    @DisplayName("«Resta vuoto»: il podio è quello di prima, oro e due bronzi senza argento")
    void restaVuoto() {
        Tabellone t = quattro();
        Risultati r = finaleConMedagliaPersa(t, false);
        Podio podio = t.podio(r, Set.of(), false);
        List<UUID> battuti = semifinali(t).stream()
                .map(i -> t.chi(i.latoB(), Risultati.soloEsito()))
                .sorted()
                .toList();
        assertThat(podio.oro()).isEqualTo(t.chi(t.finale().latoA(), r));
        assertThat(podio.argenti()).isEmpty();
        assertThat(podio.bronzi().stream().sorted().toList()).isEqualTo(battuti);
    }

    @Test
    @DisplayName(
            "«Resta vuoto», tabellone da tre: chi perde la medaglia nel primo incontro e poi vince tutto resta oro,"
                    + " come prima")
    void oroDopoUnaMedagliaPersa() {
        Tabellone t = tabellone(3, DaTre.ELIMINAZIONE);
        Risultati r = Risultati.soloEsito();
        IncontroPrevisto primo = t.incontro(1);
        r = perde(t, r, primo, t.chi(primo.latoA(), r));
        UUID persoPrimo = t.chi(t.incontro(2).latoA(), r);
        r = t.registra(r, 2, persoPrimo);
        r = t.registra(r, t.finale().numero(), persoPrimo);
        assertThat(t.podio(r, Set.of(), false).oro()).isEqualTo(persoPrimo);
        assertThat(t.podio(r, Set.of(), true).oro()).isEqualTo(persoPrimo);
    }

    @Test
    @DisplayName("«Sale»: l'argento va a chi ha perso in semifinale contro chi perde la medaglia, che lascia il bronzo")
    void saleChiHaPersoInSemifinale() {
        Tabellone t = quattro();
        Risultati r = finaleConMedagliaPersa(t, false);
        UUID sale = battutoDalFinalistaB(t, r);
        Podio podio = t.podio(r, Set.of(), true);
        assertThat(podio.oro()).isEqualTo(t.chi(t.finale().latoA(), r));
        assertThat(podio.argenti()).containsExactly(sale);
        assertThat(podio.bronzi()).hasSize(1).doesNotContain(sale);
    }

    @Test
    @DisplayName("«Sale», ma chi ha perso in semifinale contro di lui ha perso la medaglia anche lui: posto vuoto")
    void senzaMedagliaAncheLui() {
        Tabellone t = quattro();
        Risultati r = Risultati.soloEsito();
        List<IncontroPrevisto> semi = semifinali(t);
        // La semifinale del finalista del lato B finisce con «perde la medaglia» per chi perde
        IncontroPrevisto daB = semi.stream()
                .filter(i -> i.numero() == t.finale().latoB().vincitoreDi())
                .findFirst()
                .orElseThrow();
        for (IncontroPrevisto i : semi) {
            UUID vince = t.chi(i.latoA(), r);
            r = i == daB ? perde(t, r, i, vince) : t.registra(r, i.numero(), vince);
        }
        r = perde(t, r, t.finale(), t.chi(t.finale().latoA(), r));
        Podio podio = t.podio(r, Set.of(), true);
        assertThat(podio.argenti()).isEmpty();
        assertThat(podio.bronzi()).hasSize(1);
    }

    @Test
    @DisplayName("«Sale», ma chi dovrebbe salire non è ammesso in gara: posto vuoto, e nemmeno il suo bronzo")
    void nonAmmesso() {
        Tabellone t = quattro();
        Risultati r = finaleConMedagliaPersa(t, false);
        UUID sale = battutoDalFinalistaB(t, r);
        Podio podio = t.podio(r, Set.of(sale), true);
        assertThat(podio.argenti()).isEmpty();
        assertThat(podio.bronzi()).hasSize(1).doesNotContain(sale);
    }

    @Test
    @DisplayName("«Sale», ma il finalista è arrivato in finale senza avversario in semifinale (bye): posto vuoto")
    void senzaAvversarioInSemifinale() {
        Tabellone t = tabellone(8, DaTre.GIRONE);
        Risultati r = Risultati.soloEsito();
        // Il quarto che porta alla semifinale del lato B finisce senza vincitore: in semifinale c'è un lato vuoto
        IncontroPrevisto semiB = t.incontro(t.finale().latoB().vincitoreDi());
        int quartoVuoto = semiB.latoB().vincitoreDi();
        for (IncontroPrevisto i : t.incontri()) {
            if (i.fase() != Fase.ELIMINATORIA) continue;
            r = t.registra(r, i.numero(), i.numero() == quartoVuoto ? null : t.chi(i.latoA(), r));
        }
        for (IncontroPrevisto i : semifinali(t)) {
            UUID a = t.chi(i.latoA(), r);
            r = t.registra(r, i.numero(), a != null ? a : t.chi(i.latoB(), r));
        }
        r = perde(t, r, t.finale(), t.chi(t.finale().latoA(), r));
        Podio podio = t.podio(r, Set.of(), true);
        assertThat(podio.argenti()).isEmpty();
        assertThat(podio).isEqualTo(t.podio(r, Set.of(), false));
    }

    @Test
    @DisplayName("Finale secca: nessuna semifinale, il posto resta vuoto anche con «sale»")
    void finaleSecca() {
        Tabellone t = tabellone(2, DaTre.GIRONE);
        Risultati r =
                perde(t, Risultati.soloEsito(), t.finale(), t.chi(t.finale().latoA(), Risultati.soloEsito()));
        Podio podio = t.podio(r, Set.of(), true);
        assertThat(podio.argenti()).isEmpty();
        assertThat(podio.oro()).isNotNull();
    }

    @Test
    @DisplayName("Tabellone da tre: chi ha perso in semifinale contro di lui è già oro, non sale due volte")
    void tabelloneDaTreGiaSulPodio() {
        Tabellone t = tabellone(3, DaTre.ELIMINAZIONE);
        Risultati r = Risultati.soloEsito();
        IncontroPrevisto primo = t.incontro(1);
        UUID vincePrimo = t.chi(primo.latoA(), r);
        r = t.registra(r, 1, vincePrimo);
        IncontroPrevisto secondo = t.incontro(2);
        // Chi ha perso il primo vince il secondo e poi la finale, contro chi l'aveva battuto, che perde la medaglia
        UUID persoPrimo = t.chi(secondo.latoA(), r);
        r = t.registra(r, 2, persoPrimo);
        r = perde(t, r, t.finale(), persoPrimo);
        Podio podio = t.podio(r, Set.of(), true);
        assertThat(podio.oro()).isEqualTo(persoPrimo);
        assertThat(podio.argenti()).isEmpty();
        assertThat(podio.bronzi()).doesNotContain(persoPrimo, vincePrimo);
    }
}

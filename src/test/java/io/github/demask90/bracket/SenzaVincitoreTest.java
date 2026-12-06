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

/**
 * Esito senza vincitore nell'eliminazione (doppio KO o doppia squalifica):
 * nessuno avanza, chi doveva incontrare il vincitore passa per walkover (il tavolo lo conferma), in finale oro non
 * assegnato ed entrambi argento. Provvisori: una semifinale o una finalina senza vincitore non danno bronzo, un
 * incontro con i due lati vuoti non si combatte.
 */
class SenzaVincitoreTest {

    private static FormulaPerIscritti formula(TerzoPosto terzo, DaTre da3) {
        return new FormulaPerIscritti(
                UnIscritto.SALE_DI_CATEGORIA,
                DueIscritti.ORO_E_ARGENTO,
                da3,
                3,
                terzo,
                List.of(CriterioParita.VITTORIE, CriterioParita.SPAREGGIO));
    }

    private static Tabellone tabellone(int n, TerzoPosto terzo) {
        return (Tabellone) Sorteggio.prepara(
                FormulaPerIscrittiTest.atleti(n), 1L, formula(terzo, DaTre.ELIMINAZIONE), Separazione.nessuna());
    }

    private static List<IncontroPrevisto> semifinali(Tabellone t) {
        return t.incontri().stream()
                .filter(i -> i.fase() == Fase.SEMIFINALE && !i.finalina())
                .toList();
    }

    /** Il lato della finale che arriva dall'incontro {@code numero}. */
    private static Provenienza latoDa(IncontroPrevisto finale, int numero) {
        return Integer.valueOf(numero).equals(finale.latoA().vincitoreDi()) ? finale.latoA() : finale.latoB();
    }

    @Test
    @DisplayName(
            "Semifinale senza vincitore: nessuno avanza, in finale l'altro vince per walkover; niente argento né il bronzo di quella semifinale")
    void semifinaleSenzaVincitore() {
        Tabellone t = tabellone(4, TerzoPosto.DUE_BRONZI);
        IncontroPrevisto s1 = semifinali(t).get(0);
        IncontroPrevisto s2 = semifinali(t).get(1);
        IncontroPrevisto finale = t.finale();

        Risultati r = t.registra(Risultati.soloEsito(), s1.numero(), null);
        assertThat(t.occupa(latoDa(finale, s1.numero()), r)).isEqualTo(new Occupante.Nessuno());
        assertThat(t.occupa(latoDa(finale, s2.numero()), r)).isEqualTo(new Occupante.DaDecidere());

        UUID vince = t.chi(s2.latoA(), r);
        UUID perde = t.chi(s2.latoB(), r);
        Risultati dopo = t.registra(r, s2.numero(), vince);
        assertThat(t.occupa(latoDa(finale, s2.numero()), dopo)).isEqualTo(new Occupante.Noto(vince));
        // Con un lato vuoto si registra solo il walkover a chi c'è
        assertThatThrownBy(() -> t.registra(dopo, finale.numero(), null))
                .isInstanceOf(TabelloneNonValidoException.class);
        assertThatThrownBy(() -> t.registra(dopo, finale.numero(), perde))
                .isInstanceOf(TabelloneNonValidoException.class);

        Podio podio = t.podio(t.registra(dopo, finale.numero(), vince));
        assertThat(podio.oro()).isEqualTo(vince);
        assertThat(podio.argenti()).isEmpty();
        assertThat(podio.bronzi()).containsExactly(perde);
    }

    @Test
    @DisplayName("Finale senza vincitore: oro non assegnato, i due finalisti argento, i bronzi restano")
    void finaleSenzaVincitore() {
        Tabellone t = tabellone(4, TerzoPosto.DUE_BRONZI);
        Risultati r = Risultati.soloEsito();
        for (IncontroPrevisto s : semifinali(t)) r = t.registra(r, s.numero(), t.chi(s.latoA(), r));
        UUID a = t.chi(t.finale().latoA(), r);
        UUID b = t.chi(t.finale().latoB(), r);

        Podio podio = t.podio(t.registra(r, t.finale().numero(), null));
        assertThat(podio.oro()).isNull();
        assertThat(podio.argenti()).containsExactlyInAnyOrder(a, b);
        assertThat(podio.argento()).isNull();
        assertThat(podio.bronzi()).hasSize(2).doesNotContain(a, b);
    }

    @Test
    @DisplayName("Due semifinali senza vincitore: la finale non si combatte e nessuno prende medaglie")
    void dueSemifinaliSenzaVincitore() {
        Tabellone t = tabellone(4, TerzoPosto.DUE_BRONZI);
        Risultati r = Risultati.soloEsito();
        for (IncontroPrevisto s : semifinali(t)) r = t.registra(r, s.numero(), null);
        Risultati fine = r;

        assertThat(t.occupa(t.finale().latoA(), fine)).isEqualTo(new Occupante.Nessuno());
        assertThat(t.occupa(t.finale().latoB(), fine)).isEqualTo(new Occupante.Nessuno());
        assertThatThrownBy(() -> t.registra(fine, t.finale().numero(), null))
                .isInstanceOf(TabelloneNonValidoException.class);
        assertThat(t.podio(fine).vuoto()).isTrue();
    }

    @Test
    @DisplayName(
            "Tabellone da tre: primo incontro senza vincitore, il terzo vince i suoi due incontri per walkover e prende l'oro")
    void tabelloneDaTre() {
        Tabellone t = tabellone(3, TerzoPosto.DUE_BRONZI);
        IncontroPrevisto primo = t.incontro(1);
        IncontroPrevisto secondo = t.incontro(2);
        Risultati r = t.registra(Risultati.soloEsito(), 1, null);
        UUID terzo = t.chi(secondo.latoB(), r);
        assertThat(primo.latoA().partecipante().iscrizione()).isNotEqualTo(terzo);
        assertThat(t.occupa(secondo.latoA(), r)).isEqualTo(new Occupante.Nessuno());

        r = t.registra(r, 2, terzo);
        r = t.registra(r, t.finale().numero(), terzo);
        Podio podio = t.podio(r);
        assertThat(podio.oro()).isEqualTo(terzo);
        assertThat(podio.argenti()).isEmpty();
        assertThat(podio.bronzi()).isEmpty();
    }

    @Test
    @DisplayName("Finalina senza vincitore: nessun bronzo dalla finalina, oro e argento dalla finale")
    void finalinaSenzaVincitore() {
        Tabellone t = tabellone(4, TerzoPosto.FINALINA);
        Risultati r = Risultati.soloEsito();
        for (IncontroPrevisto s : semifinali(t)) r = t.registra(r, s.numero(), t.chi(s.latoA(), r));
        IncontroPrevisto finalina = t.incontri().stream()
                .filter(IncontroPrevisto::finalina)
                .findFirst()
                .orElseThrow();
        r = t.registra(r, finalina.numero(), null);
        UUID oro = t.chi(t.finale().latoA(), r);
        r = t.registra(r, t.finale().numero(), oro);

        Podio podio = t.podio(r);
        assertThat(podio.oro()).isEqualTo(oro);
        assertThat(podio.argento()).isEqualTo(t.chi(t.finale().latoB(), r));
        assertThat(podio.bronzi()).isEmpty();
    }

    @Test
    @DisplayName("Un lato da decidere resta da decidere finché l'incontro da cui arriva non ha un risultato")
    void daDecidere() {
        Tabellone t = tabellone(8, TerzoPosto.DUE_BRONZI);
        assertThat(t.occupa(t.finale().latoA(), Risultati.soloEsito())).isEqualTo(new Occupante.DaDecidere());
        assertThat(t.occupa(t.incontro(1).latoA(), Risultati.soloEsito()))
                .isEqualTo(
                        new Occupante.Noto(t.incontro(1).latoA().partecipante().iscrizione()));
    }
}

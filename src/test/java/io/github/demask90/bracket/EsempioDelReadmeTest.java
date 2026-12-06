package io.github.demask90.bracket;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** L'esempio del README, così resta vero. */
class EsempioDelReadmeTest {

    @Test
    @DisplayName("L'esempio del README sorteggia, fa avanzare il tabellone e dà il podio")
    void esempio() {
        UUID teamA = UUID.randomUUID(), teamB = UUID.randomUUID(), teamC = UUID.randomUUID(), teamD = UUID.randomUUID();
        List<Partecipante> entrants = List.of(
                new Partecipante(UUID.randomUUID(), teamA, null, null),
                new Partecipante(UUID.randomUUID(), teamA, null, null),
                new Partecipante(UUID.randomUUID(), teamB, null, 1),
                new Partecipante(UUID.randomUUID(), teamC, null, 2),
                new Partecipante(UUID.randomUUID(), teamD, null, null));

        FormulaPerIscritti formula = new FormulaPerIscritti(
                FormulaPerIscritti.UnIscritto.SALE_DI_CATEGORIA,
                FormulaPerIscritti.DueIscritti.ORO_E_ARGENTO,
                FormulaPerIscritti.DaTre.ELIMINAZIONE,
                3,
                TerzoPosto.DUE_BRONZI,
                List.of(CriterioParita.VITTORIE, CriterioParita.SCONTRO_DIRETTO));

        Separazione separation = new Separazione(Separazione.Criterio.SQUADRA, Separazione.Profondita.META_OPPOSTE);

        Tabellone bracket = (Tabellone) Sorteggio.prepara(entrants, 42L, formula, separation);

        Risultati results = Risultati.soloEsito();
        for (IncontroPrevisto match : bracket.incontri()) {
            UUID winner = bracket.chi(match.latoA(), results);
            results = bracket.registra(results, match.numero(), winner);
        }
        Podio podium = bracket.podio(results);

        assertThat(podium.oro()).isNotNull();
        assertThat(podium.argento()).isNotNull();
        assertThat(podium.bronzi()).hasSize(2);
    }
}

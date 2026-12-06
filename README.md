# bracket-engine

[![test](https://github.com/Demask90/bracket-engine/actions/workflows/test.yml/badge.svg)](https://github.com/Demask90/bracket-engine/actions/workflows/test.yml)

A small, dependency-free Java 21 library that draws and runs tournament brackets for individual competitions
(combat sports, but nothing in it is tied to one sport or federation).

*Una piccola libreria Java 21, senza dipendenze, che sorteggia e fa avanzare i tabelloni delle gare individuali.
Il README italiano è più sotto.*

## What it does

- **Draw** a category from its entrants and a seed: the same seed always gives the same bracket.
- **Single elimination** with byes; a bye never counts as a match won.
- **Seeds** (teste di serie: 0, 2 or 4, numbered from 1) placed first.
- **Separation**: athletes from the same team or club meet as late as possible (opposite halves) or only avoid
  each other in the first round. When it cannot be fully respected, the draw respects it as much as it can.
- **Few entrants**: a configurable table says what happens with 1, 2 and 3+ entrants (moves up a category, gold
  without fighting, final only, bracket of three or round robin of three with a final).
- **Third place**: two bronze medals, a bronze match, or none.
- **Round robin of three** with ordered tie-break criteria (wins, head-to-head, points scored, play-off).
- **Results and corrections**: register outcomes match by match, correct a past result and see which later
  matches must be fought again; a verdict that forfeits the medal (e.g. a disqualification) is handled.
- **Podium** computed from results, including a final with no winner.
- **Rebuild** a bracket from saved rows.

Every rule is a parameter passed in by the caller: the library contains no federation rules.

## Example

```java
List<Partecipante> entrants = List.of(
        new Partecipante(UUID.randomUUID(), teamA, null, null),
        new Partecipante(UUID.randomUUID(), teamA, null, null),
        new Partecipante(UUID.randomUUID(), teamB, null, 1),   // seed 1
        new Partecipante(UUID.randomUUID(), teamC, null, 2),   // seed 2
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
    UUID winner = bracket.chi(match.latoA(), results);   // pick the winner however you like
    results = bracket.registra(results, match.numero(), winner);
}
Podio podium = bracket.podio(results);
```

## Names in Italian

The code comes from an Italian project and keeps Italian names. A short glossary:
`Sorteggio` draw · `Tabellone` bracket · `Girone` round robin · `Partecipante` entrant · `squadra` team ·
`societa` club · `testaDiSerie` seed · `seme` random seed · `incontro` match · `lato` side · `vincitore` winner ·
`perdente` loser · `passaggi` byes · `finalina` bronze match · `Podio` podium · `oro/argento/bronzo`
gold/silver/bronze · `Risultati` results · `Correzione` correction.

## Build

```
mvn test
```

Requires Java 21 and Maven. The test suite covers draws, separation, byes, small categories, round robin,
corrections and podiums.

## Origin and status

Extracted from MatchDay, a private app for running combat-sports competitions in Italy. This is an early release:
the API may change. Issues and pull requests are welcome.

## License

Apache License 2.0, see `LICENSE`.

---

## In italiano

Sorteggio di una categoria con seme riproducibile, eliminazione diretta con passaggi senza avversario, teste di
serie, separazione per squadra o società, tabella dei pochi iscritti, terzo posto (due bronzi, finalina o nessuno),
girone da tre con criteri di parità, registrazione e correzione dei risultati, podio. Ogni regola arriva come
parametro: nella libreria non c'è il regolamento di nessun ente.

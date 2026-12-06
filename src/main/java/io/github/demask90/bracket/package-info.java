/**
 * Bracket engine for individual tournaments.
 *
 * <p>Entry point: {@link io.github.demask90.bracket.Sorteggio#prepara} draws a category from its entrants
 * ({@link io.github.demask90.bracket.Partecipante}), a random seed, the few-entrants table
 * ({@link io.github.demask90.bracket.FormulaPerIscritti}) and the separation rule
 * ({@link io.github.demask90.bracket.Separazione}). The result is a
 * {@link io.github.demask90.bracket.Svolgimento}: no matches, a round robin of three
 * ({@link io.github.demask90.bracket.Girone}) or a single-elimination bracket
 * ({@link io.github.demask90.bracket.Tabellone}). Results are immutable values
 * ({@link io.github.demask90.bracket.Risultati}); the podium is always computed from them.
 *
 * <p>Identifiers and detailed comments are in Italian (the project of origin is Italian); see the glossary in the
 * README. Every competition rule is a parameter: no federation rules are built in.
 */
package io.github.demask90.bracket;

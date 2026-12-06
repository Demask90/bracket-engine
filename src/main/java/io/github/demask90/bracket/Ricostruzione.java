package io.github.demask90.bracket;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Il tabellone di una categoria rifatto dalle righe salvate al sorteggio: le caselle dall'alto, gli incontri
 * con da dove arriva ogni lato, la formula e i parametri copiati allora (terzo posto, criteri di parità). Non rifà il
 * sorteggio: il motore può cambiare versione, le righe no. Serve a calcolare avanzamento e podio dai risultati.
 */
public final class Ricostruzione {

    private Ricostruzione() {}

    /** Un lato come è salvato: l'atleta, se il sorteggio lo ha messo lì, oppure l'incontro da cui arriva. */
    public record Lato(UUID iscrizione, Integer da, boolean perdente) {

        Provenienza provenienza(Map<UUID, Partecipante> caselle) {
            if (da != null) return perdente ? Provenienza.perdente(da) : Provenienza.vincitore(da);
            if (iscrizione == null)
                throw new TabelloneNonValidoException("Un lato salvato senza atleta né provenienza.");
            Partecipante p = caselle.get(iscrizione);
            return Provenienza.di(p != null ? p : new Partecipante(iscrizione, null, null, null));
        }
    }

    /** Un incontro come è salvato. */
    public record Riga(int numero, int turno, int ordine, Fase fase, boolean finalina, Lato latoA, Lato latoB) {}

    /**
     * {@code formula} null (tabellone nato prima dei parametri copiati, senza parametri copiati): argento sì, nessun bronzo
     * dichiarato, criteri di parità quelli di base del motore. {@code caselle}: dall'alto, con null dove c'è un
     * passaggio senza avversario.
     */
    public static Svolgimento da(
            FormulaDellaCategoria.Tipo tipo,
            FormulaPerIscritti formula,
            long seme,
            List<Partecipante> caselle,
            List<Riga> righe) {
        Map<UUID, Partecipante> perIscrizione = new HashMap<>();
        caselle.stream().filter(Objects::nonNull).forEach(p -> perIscrizione.put(p.iscrizione(), p));
        List<IncontroPrevisto> incontri = righe.stream()
                .sorted(Comparator.comparingInt(Riga::numero))
                .map(r -> new IncontroPrevisto(
                        r.numero(),
                        r.turno(),
                        r.ordine(),
                        r.latoA().provenienza(perIscrizione),
                        r.latoB().provenienza(perIscrizione),
                        r.finalina(),
                        r.fase()))
                .toList();
        return switch (tipo) {
            case SALE_DI_CATEGORIA, ORO_SENZA_COMBATTERE, NESSUNA_MEDAGLIA ->
                new SenzaIncontri(caselle.getFirst(), FormulaPerIscritti.UnIscritto.valueOf(tipo.name()), seme);
            case GIRONE_E_FINALE ->
                new Girone(
                        caselle,
                        seme,
                        incontri.stream()
                                .filter(i -> Girone.delGiro(i.numero()))
                                .toList(),
                        formula == null ? List.of() : formula.paritaNelGirone());
            case FINALE ->
                new Tabellone(
                        caselle,
                        seme,
                        incontri,
                        List.of(),
                        formula == null || formula.due() == FormulaPerIscritti.DueIscritti.ORO_E_ARGENTO,
                        List.of());
            case TABELLONE_DA_TRE ->
                new Tabellone(caselle, seme, incontri, List.of(), true, List.of(Provenienza.perdente(2)));
            case ELIMINAZIONE ->
                new Tabellone(caselle, seme, incontri, passaggi(caselle), true, bronzi(formula, incontri));
        };
    }

    /** Chi ha la casella accanto vuota passa il primo turno senza combattere. */
    private static List<Partecipante> passaggi(List<Partecipante> caselle) {
        List<Partecipante> passano = new ArrayList<>();
        for (int i = 0; i + 1 < caselle.size(); i += 2) {
            Partecipante sopra = caselle.get(i);
            Partecipante sotto = caselle.get(i + 1);
            if (sopra == null ^ sotto == null) passano.add(sopra != null ? sopra : sotto);
        }
        return passano;
    }

    /** Due bronzi: i perdenti degli incontri che portano alla finale; finalina: il suo vincitore; nessuno: nessuno. */
    private static List<Provenienza> bronzi(FormulaPerIscritti formula, List<IncontroPrevisto> incontri) {
        if (formula == null) return List.of();
        return switch (formula.terzoPosto()) {
            case DUE_BRONZI -> {
                IncontroPrevisto finale = incontri.stream()
                        .filter(i -> i.fase() == Fase.FINALE)
                        .findFirst()
                        .orElseThrow();
                yield java.util.stream.Stream.of(finale.latoA(), finale.latoB())
                        .filter(l -> l.vincitoreDi() != null)
                        .map(l -> Provenienza.perdente(l.vincitoreDi()))
                        .toList();
            }
            case FINALINA ->
                incontri.stream()
                        .filter(IncontroPrevisto::finalina)
                        .map(i -> Provenienza.vincitore(i.numero()))
                        .toList();
            case NESSUNO -> List.of();
        };
    }
}

package io.github.demask90.bracket;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * Sorteggio di una categoria: la formula viene dalla tabella "iscritti →
 * formula e medaglie"; da 4 iscritti eliminazione diretta con teste di serie 0, 2 o 4 nelle posizioni classiche, i
 * passaggi senza avversario prima alle teste di serie, la separazione del regolamento e il terzo posto. Il seme rende
 * ogni sorteggio ripetibile.
 */
public final class Sorteggio {

    /**
     * La versione delle regole di collocazione: si registra con il seme, perché una correzione futura dell'algoritmo
     * cambierebbe il tabellone di un seme già registrato.
     */
    public static final int VERSIONE = 1;

    private Sorteggio() {}

    /**
     * Come si svolge la categoria con questi iscritti. Lo stesso seme con gli stessi iscritti dà sempre lo stesso
     * risultato, in qualsiasi ordine arrivi l'elenco, così il sorteggio si può ripetere e verificare.
     */
    public static Svolgimento prepara(
            List<Partecipante> iscritti, long seme, FormulaPerIscritti formula, Separazione separazione) {
        controllaDoppioni(iscritti);
        if (iscritti.size() > 1) controllaTesteDiSerie(iscritti);
        return switch (iscritti.size()) {
            case 0 -> throw new TabelloneNonValidoException("Una categoria senza iscritti non si sorteggia.");
            // «Oro e sale di categoria»: per il motore è oro senza combattere, la salita sta fuori dal motore;
            // così il tabellone ricostruito dai parametri salvati è lo stesso
            case 1 ->
                new SenzaIncontri(
                        iscritti.get(0),
                        formula.uno() == FormulaPerIscritti.UnIscritto.ORO_E_SALE
                                ? FormulaPerIscritti.UnIscritto.ORO_SENZA_COMBATTERE
                                : formula.uno(),
                        seme);
            case 2 -> finaleSecca(mescola(iscritti, seme), seme, formula.due());
            // «Da 3 in su»: il girone fino a «Girone fino a» (oggi solo da 3), altrimenti in 3 il tabellone da tre
            case 3 ->
                formula.girone(3)
                        ? Girone.di(iscritti, seme, formula.paritaNelGirone())
                        : tabelloneDaTre(primoIncontroSeparato(mescola(iscritti, seme), separazione), seme);
            default -> eliminazione(iscritti, seme, formula.terzoPosto(), separazione);
        };
    }

    /**
     * La formula di una categoria con questi iscritti, prima del sorteggio: la riga della tabella e, da 4 iscritti, le
     * caselle del tabellone e i passaggi senza avversario. È la stessa regola di {@link #prepara}.
     */
    public static FormulaDellaCategoria formula(int iscritti, FormulaPerIscritti formula) {
        return switch (iscritti) {
            case 0 -> throw new TabelloneNonValidoException("Una categoria senza iscritti non ha formula.");
            case 1 ->
                new FormulaDellaCategoria(
                        switch (formula.uno()) {
                            case SALE_DI_CATEGORIA -> FormulaDellaCategoria.Tipo.SALE_DI_CATEGORIA;
                            case ORO_SENZA_COMBATTERE, ORO_E_SALE -> FormulaDellaCategoria.Tipo.ORO_SENZA_COMBATTERE;
                            case NESSUNA_MEDAGLIA -> FormulaDellaCategoria.Tipo.NESSUNA_MEDAGLIA;
                        },
                        1,
                        0);
            case 2 -> new FormulaDellaCategoria(FormulaDellaCategoria.Tipo.FINALE, 2, 0);
            case 3 ->
                new FormulaDellaCategoria(
                        formula.girone(3)
                                ? FormulaDellaCategoria.Tipo.GIRONE_E_FINALE
                                : FormulaDellaCategoria.Tipo.TABELLONE_DA_TRE,
                        3,
                        0);
            default -> {
                int caselle = Integer.highestOneBit(iscritti - 1) << 1;
                yield new FormulaDellaCategoria(FormulaDellaCategoria.Tipo.ELIMINAZIONE, caselle, caselle - iscritti);
            }
        };
    }

    /** Gli iscritti in un ordine che dipende solo dal seme: prima per iscrizione, poi mescolati. */
    static List<Partecipante> mescola(Collection<Partecipante> iscritti, long seme) {
        List<Partecipante> ordine = new ArrayList<>(iscritti);
        ordine.sort(Comparator.comparing(Partecipante::iscrizione));
        Collections.shuffle(ordine, new Random(seme));
        return ordine;
    }

    private static Tabellone finaleSecca(List<Partecipante> due, long seme, FormulaPerIscritti.DueIscritti medaglie) {
        IncontroPrevisto finale = new IncontroPrevisto(
                1, 1, 1, Provenienza.di(due.get(0)), Provenienza.di(due.get(1)), false, Fase.FINALE);
        return new Tabellone(
                due,
                seme,
                List.of(finale),
                List.of(),
                medaglie == FormulaPerIscritti.DueIscritti.ORO_E_ARGENTO,
                List.of());
    }

    /**
     * Nel tabellone da tre i due del primo incontro, quando si può, non sono dello stesso gruppo né tutte e due teste di
     * serie: così due compagni si incontrano il più tardi possibile. Si prova l'ordine sorteggiato, poi le sue rotazioni.
     */
    private static List<Partecipante> primoIncontroSeparato(List<Partecipante> tre, Separazione separazione) {
        for (int r = 0; r < tre.size(); r++) {
            List<Partecipante> ruotati = new ArrayList<>(tre);
            Collections.rotate(ruotati, -r);
            Partecipante a = ruotati.get(0);
            Partecipante b = ruotati.get(1);
            UUID gruppo = a.gruppo(separazione.criterio());
            boolean compagni = gruppo != null && gruppo.equals(b.gruppo(separazione.criterio()));
            if (!compagni && !(a.eTestaDiSerie() && b.eTestaDiSerie())) return ruotati;
        }
        return tre;
    }

    /** Il vincente del primo incontro va in finale; il perdente incontra il terzo, e chi vince va in finale. */
    private static Tabellone tabelloneDaTre(List<Partecipante> tre, long seme) {
        List<IncontroPrevisto> incontri = List.of(
                new IncontroPrevisto(
                        1, 1, 1, Provenienza.di(tre.get(0)), Provenienza.di(tre.get(1)), false, Fase.SEMIFINALE),
                new IncontroPrevisto(
                        2, 2, 1, Provenienza.perdente(1), Provenienza.di(tre.get(2)), false, Fase.SEMIFINALE),
                new IncontroPrevisto(3, 3, 1, Provenienza.vincitore(1), Provenienza.vincitore(2), false, Fase.FINALE));
        return new Tabellone(tre, seme, incontri, List.of(), true, List.of(Provenienza.perdente(2)));
    }

    /** Il tabellone a eliminazione diretta, da 4 iscritti in su. */
    static Tabellone eliminazione(
            List<Partecipante> iscritti, long seme, TerzoPosto terzoPosto, Separazione separazione) {
        int n = iscritti.size();
        if (n < 4)
            throw new TabelloneNonValidoException("L'eliminazione diretta parte da 4 atleti: oggi sono " + n + ".");
        controllaDoppioni(iscritti);
        controllaTesteDiSerie(iscritti);
        int dimensione = Integer.highestOneBit(n - 1) << 1;
        int[] ordine = ordineDelleTeste(dimensione);

        // Teste di serie al loro numero; i numeri oltre gli iscritti restano vuoti (passaggi senza avversario), e nelle
        // posizioni classiche cadono accanto alle prime teste di serie
        List<Partecipante> posizioni = new ArrayList<>(Collections.nCopies(dimensione, (Partecipante) null));
        List<Integer> libere = new ArrayList<>();
        for (int p = 0; p < dimensione; p++) {
            Partecipante testa = testaDiSerie(iscritti, ordine[p]);
            if (testa != null) posizioni.set(p, testa);
            else if (ordine[p] <= n) libere.add(p);
        }
        Random caso = new Random(seme);
        List<Partecipante> altri = new ArrayList<>(
                iscritti.stream().filter(p -> !p.eTestaDiSerie()).toList());
        altri.sort(Comparator.comparing(Partecipante::iscrizione));
        Collections.shuffle(altri, caso);
        Collections.shuffle(libere, caso);
        Collocazione.colloca(posizioni, libere, altri, iscritti, separazione);
        return costruisci(posizioni, seme, terzoPosto);
    }

    private static void controllaDoppioni(List<Partecipante> iscritti) {
        Set<UUID> visti = new HashSet<>();
        for (Partecipante p : iscritti) {
            if (!visti.add(p.iscrizione())) {
                throw new TabelloneNonValidoException("La stessa iscrizione compare due volte nel sorteggio.");
            }
        }
    }

    private static void controllaTesteDiSerie(List<Partecipante> iscritti) {
        List<Integer> teste = iscritti.stream()
                .filter(Partecipante::eTestaDiSerie)
                .map(Partecipante::testaDiSerie)
                .sorted()
                .toList();
        if (!(teste.isEmpty() || teste.equals(List.of(1, 2)) || teste.equals(List.of(1, 2, 3, 4)))) {
            throw new TabelloneNonValidoException(
                    "Le teste di serie sono 0, 2 o 4, numerate da 1 senza salti: oggi sono " + teste + ".");
        }
    }

    private static Partecipante testaDiSerie(List<Partecipante> iscritti, int numero) {
        return iscritti.stream()
                .filter(p -> p.eTestaDiSerie() && p.testaDiSerie() == numero)
                .findFirst()
                .orElse(null);
    }

    /**
     * Il numero di testa di serie di ogni casella nelle posizioni classiche: 1 in alto, 2 in basso, 3 e 4 nelle metà
     * opposte, e così via; in ogni incontro del primo turno la somma dei due numeri è la dimensione più uno.
     */
    static int[] ordineDelleTeste(int dimensione) {
        int[] ordine = {1};
        while (ordine.length < dimensione) {
            int doppio = ordine.length * 2;
            int[] nuovo = new int[doppio];
            for (int i = 0; i < ordine.length; i++) {
                nuovo[2 * i] = ordine[i];
                nuovo[2 * i + 1] = doppio + 1 - ordine[i];
            }
            ordine = nuovo;
        }
        return ordine;
    }

    /**
     * Gli incontri turno per turno: un passaggio senza avversario non è un incontro e non prende un numero. La
     * finalina si numera prima della finale e ha i tempi delle semifinali.
     */
    private static Tabellone costruisci(List<Partecipante> posizioni, long seme, TerzoPosto terzoPosto) {
        int turni = Integer.numberOfTrailingZeros(posizioni.size());
        List<IncontroPrevisto> incontri = new ArrayList<>();
        List<Partecipante> passaggi = new ArrayList<>();
        List<Provenienza> turno = new ArrayList<>();
        List<Integer> diQuestoTurno = new ArrayList<>();
        int numero = 0;
        for (int i = 0; i < posizioni.size(); i += 2) {
            Partecipante a = posizioni.get(i);
            Partecipante b = posizioni.get(i + 1);
            if (a != null && b != null) {
                incontri.add(new IncontroPrevisto(
                        ++numero, 1, i / 2 + 1, Provenienza.di(a), Provenienza.di(b), false, fase(1, turni)));
                turno.add(Provenienza.vincitore(numero));
                diQuestoTurno.add(numero);
            } else {
                Partecipante passa = a != null ? a : b;
                passaggi.add(passa);
                turno.add(Provenienza.di(passa));
            }
        }
        List<Integer> semifinali = diQuestoTurno;
        int numeroTurno = 1;
        while (turno.size() > 1) {
            numeroTurno++;
            List<Provenienza> prossimo = new ArrayList<>();
            diQuestoTurno = new ArrayList<>();
            if (turno.size() == 2 && terzoPosto == TerzoPosto.FINALINA) {
                incontri.add(new IncontroPrevisto(
                        ++numero,
                        numeroTurno,
                        0,
                        Provenienza.perdente(semifinali.get(0)),
                        Provenienza.perdente(semifinali.get(1)),
                        true,
                        Fase.SEMIFINALE));
            }
            for (int i = 0; i < turno.size(); i += 2) {
                incontri.add(new IncontroPrevisto(
                        ++numero,
                        numeroTurno,
                        i / 2 + 1,
                        turno.get(i),
                        turno.get(i + 1),
                        false,
                        fase(numeroTurno, turni)));
                diQuestoTurno.add(numero);
                prossimo.add(Provenienza.vincitore(numero));
            }
            if (prossimo.size() == 2) semifinali = diQuestoTurno;
            turno = prossimo;
        }
        return new Tabellone(posizioni, seme, incontri, passaggi, true, bronzi(terzoPosto, semifinali, incontri));
    }

    private static Fase fase(int turno, int turni) {
        if (turno == turni) return Fase.FINALE;
        return turno == turni - 1 ? Fase.SEMIFINALE : Fase.ELIMINATORIA;
    }

    private static List<Provenienza> bronzi(
            TerzoPosto terzoPosto, List<Integer> semifinali, List<IncontroPrevisto> incontri) {
        return switch (terzoPosto) {
            case DUE_BRONZI -> semifinali.stream().map(Provenienza::perdente).toList();
            case FINALINA ->
                incontri.stream()
                        .filter(IncontroPrevisto::finalina)
                        .map(i -> Provenienza.vincitore(i.numero()))
                        .toList();
            case NESSUNO -> List.of();
        };
    }

    /**
     * Dove va ogni atleta senza testa di serie. I gruppi più numerosi si collocano per primi; ogni atleta prende
     * la casella libera più lontana dai compagni già collocati, teste di serie comprese (si incontrano il più tardi
     * possibile); a parità decide l'ordine sorteggiato delle caselle. Senza separazione ogni casella è pari, quindi
     * conta solo il seme.
     */
    private static final class Collocazione {

        static void colloca(
                List<Partecipante> posizioni,
                List<Integer> libere,
                List<Partecipante> altri,
                List<Partecipante> iscritti,
                Separazione separazione) {
            Map<UUID, Long> numerosita = new HashMap<>();
            for (Partecipante p : iscritti) {
                UUID g = p.gruppo(separazione.criterio());
                if (g != null) numerosita.merge(g, 1L, Long::sum);
            }
            // Le caselle che restano vuote: chi sta accanto passa il primo turno e combatte la prima volta al secondo
            boolean[] vuote = new boolean[posizioni.size()];
            for (int c = 0; c < vuote.length; c++) vuote[c] = posizioni.get(c) == null && !libere.contains(c);
            List<Partecipante> daCollocare = new ArrayList<>(altri);
            daCollocare.sort(
                    Comparator.comparingLong(p -> -numerosita.getOrDefault(p.gruppo(separazione.criterio()), 0L)));
            for (Partecipante p : daCollocare) {
                int migliore = -1;
                long[] punteggioMigliore = null;
                for (int casella : libere) {
                    long[] punteggio = punteggio(posizioni, vuote, casella, p, separazione);
                    if (punteggioMigliore == null || meglio(punteggio, punteggioMigliore)) {
                        migliore = casella;
                        punteggioMigliore = punteggio;
                    }
                }
                posizioni.set(migliore, p);
                libere.remove(Integer.valueOf(migliore));
            }
        }

        /**
         * Il turno del primo incontro possibile con il compagno più vicino (più alto è meglio) e quanti compagni sono a
         * quella distanza (meno è meglio). Con "solo primo turno" conta soltanto il compagno che sarebbe il primo
         * avversario: al primo turno, o al secondo quando tutti e due passano il primo senza avversario.
         */
        private static long[] punteggio(
                List<Partecipante> posizioni, boolean[] vuote, int casella, Partecipante p, Separazione s) {
            UUID gruppo = p.gruppo(s.criterio());
            long minimo = Long.MAX_VALUE;
            long quanti = 0;
            if (gruppo == null) return new long[] {minimo, 0};
            for (int altra = 0; altra < posizioni.size(); altra++) {
                Partecipante q = posizioni.get(altra);
                if (q == null || !Objects.equals(gruppo, q.gruppo(s.criterio()))) continue;
                long turno = 32 - Integer.numberOfLeadingZeros(casella ^ altra);
                if (s.profondita() == Separazione.Profondita.PRIMO_TURNO
                        && !(turno == primoTurno(vuote, casella) && turno == primoTurno(vuote, altra))) continue;
                if (turno < minimo) {
                    minimo = turno;
                    quanti = 1;
                } else if (turno == minimo) {
                    quanti++;
                }
            }
            return new long[] {minimo, -quanti};
        }

        /** Il turno del primo incontro di chi sta nella casella: il secondo se accanto c'è un passaggio. */
        private static long primoTurno(boolean[] vuote, int casella) {
            return vuote[casella ^ 1] ? 2 : 1;
        }

        private static boolean meglio(long[] a, long[] b) {
            return a[0] != b[0] ? a[0] > b[0] : a[1] > b[1];
        }
    }
}

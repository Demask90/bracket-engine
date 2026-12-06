package io.github.demask90.bracket;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Un tabellone come esce dal sorteggio: eliminazione diretta, finale secca (2 iscritti) o tabellone da tre.
 * {@code posizioni}: le caselle del primo turno, dall'alto, con null dove c'è un passaggio senza avversario (bye).
 * {@code passaggi}: chi passa il primo turno senza combattere; non è un incontro e quindi non conta mai come incontro
 * vinto ("Il bye non conta come incontro vinto"). {@code argento} e {@code bronzi} dicono chi sale sul podio: il
 * perdente della finale, e per ogni bronzo da dove arriva (perdente di una semifinale, vincitore della finalina).
 */
public record Tabellone(
        List<Partecipante> posizioni,
        long seme,
        List<IncontroPrevisto> incontri,
        List<Partecipante> passaggi,
        boolean argento,
        List<Provenienza> bronzi)
        implements Svolgimento {

    public Tabellone {
        posizioni = Collections.unmodifiableList(new ArrayList<>(posizioni));
        incontri = List.copyOf(incontri);
        passaggi = List.copyOf(passaggi);
        bronzi = List.copyOf(bronzi);
    }

    /** I turni del tabellone: 1 è il primo turno, l'ultimo è la finale. */
    public int turni() {
        return incontri.stream().mapToInt(IncontroPrevisto::turno).max().orElse(0);
    }

    /** La finale: l'unico incontro della fase finale. */
    public IncontroPrevisto finale() {
        return incontri.stream()
                .filter(i -> i.fase() == Fase.FINALE)
                .findFirst()
                .orElseThrow();
    }

    public IncontroPrevisto incontro(int numero) {
        return incontri.stream()
                .filter(i -> i.numero() == numero)
                .findFirst()
                .orElseThrow(() -> new TabelloneNonValidoException("Nel tabellone non c'è l'incontro " + numero + "."));
    }

    /** Chi occupa un lato con i risultati di oggi; null finché l'incontro da cui arriva non ha un risultato valido. */
    public UUID chi(Provenienza lato, Risultati risultati) {
        return occupa(lato, risultati).iscrizione();
    }

    /**
     * Chi occupa un lato: un atleta noto, nessuno ancora, oppure nessuno per sempre quando l'incontro da cui arriva è
     * finito senza vincitore (nessuno avanza) o non si combatte. Il perdente di un incontro senza vincitore è nessuno:
     * non va in finalina né sul podio (provvisorio).
     */
    @Override
    public Occupante occupa(Provenienza lato, Risultati risultati) {
        if (lato.partecipante() != null)
            return new Occupante.Noto(lato.partecipante().iscrizione());
        IncontroPrevisto da = incontro(lato.da());
        Risultati.Esito e = esito(da, risultati);
        if (e == null) return nonSiCombatte(da, risultati) ? new Occupante.Nessuno() : new Occupante.DaDecidere();
        if (e.vincitore() == null) return new Occupante.Nessuno();
        if (lato.vincitoreDi() != null) return new Occupante.Noto(e.vincitore());
        return e.lati().stream()
                .filter(u -> !u.equals(e.vincitore()))
                .findFirst()
                .<Occupante>map(Occupante.Noto::new)
                .orElse(new Occupante.Nessuno());
    }

    /** Un incontro con i due lati vuoti per sempre non si combatte: nessuno avanza. */
    private boolean nonSiCombatte(IncontroPrevisto incontro, Risultati risultati) {
        return occupa(incontro.latoA(), risultati) instanceof Occupante.Nessuno
                && occupa(incontro.latoB(), risultati) instanceof Occupante.Nessuno;
    }

    /** Gli atleti che l'incontro ha oggi; null se un lato è ancora da decidere. */
    private Set<UUID> atleti(IncontroPrevisto incontro, Risultati risultati) {
        Occupante a = occupa(incontro.latoA(), risultati);
        Occupante b = occupa(incontro.latoB(), risultati);
        if (a instanceof Occupante.DaDecidere || b instanceof Occupante.DaDecidere) return null;
        Set<UUID> lati = new HashSet<>();
        if (a.iscrizione() != null) lati.add(a.iscrizione());
        if (b.iscrizione() != null) lati.add(b.iscrizione());
        return lati;
    }

    /**
     * Il risultato dell'incontro, se vale ancora: dichiarato con la fase e gli atleti che l'incontro ha oggi. Dopo la
     * correzione di un incontro precedente il risultato vecchio non conta più e l'incontro va rifatto.
     */
    public Risultati.Esito esito(IncontroPrevisto incontro, Risultati risultati) {
        Set<UUID> lati = atleti(incontro, risultati);
        return lati == null ? null : risultati.valido(incontro.numero(), incontro.fase(), lati);
    }

    /** Il vincitore dell'incontro, se il risultato vale ancora; null anche per un incontro finito senza vincitore. */
    public UUID vincitore(IncontroPrevisto incontro, Risultati risultati) {
        Risultati.Esito e = esito(incontro, risultati);
        return e == null ? null : e.vincitore();
    }

    /**
     * Con i due atleti l'incontro può finire senza vincitore (solo con un esito ammesso dal regolamento, lo controlla il
     * servizio); con un lato vuoto vince per walkover chi c'è; con due lati vuoti non si combatte.
     */
    @Override
    public Risultati registra(Risultati risultati, int numero, UUID vincitore) {
        IncontroPrevisto incontro = incontro(numero);
        Set<UUID> lati = atleti(incontro, risultati);
        if (lati == null) {
            throw new TabelloneNonValidoException("L'incontro " + numero + " non ha ancora i due atleti.");
        }
        if (lati.isEmpty()) {
            throw new TabelloneNonValidoException(
                    "L'incontro " + numero + " non si combatte: nessuno dei due lati ha un atleta.");
        }
        if (lati.size() == 1 && !lati.contains(vincitore)) {
            throw new TabelloneNonValidoException("Con un lato vuoto chi c'è ha la vittoria per assenza.");
        }
        return risultati.con(numero, new Risultati.Esito(incontro.fase(), lati, vincitore));
    }

    @Override
    public List<IncontroPrevisto> previsti(Risultati risultati) {
        return incontri;
    }

    /** Finale senza vincitore: oro non assegnato ed entrambi argento (provvisorio). */
    @Override
    public Podio podio(Risultati risultati) {
        return podio(risultati, Set.of(), false);
    }

    /**
     * Chi ha perso un incontro con un verdetto che toglie la medaglia non è argento né bronzo; chi è in
     * {@code senzaMedaglia} (non ammesso in gara) non ha nessuna medaglia, nemmeno l'oro. Il posto resta vuoto; con {@code saleDallaSemifinale} un argento perso va a chi ha
     * perso in semifinale con lui, che lascia il suo bronzo, purché abbia una medaglia da lasciare: non se è senza
     * medaglia anche lui, se non c'è (lato vuoto, finale secca) o se è già sul podio (tabellone da tre).
     */
    @Override
    public Podio podio(Risultati risultati, Set<UUID> senzaMedaglia, boolean saleDallaSemifinale) {
        // Un tabellone salvato senza finale (righe incomplete) non ha podio
        if (incontri.stream().noneMatch(i -> i.fase() == Fase.FINALE)) return Podio.nessuno();
        Risultati.Esito finale = esito(finale(), risultati);
        UUID vincitore = finale == null ? null : finale.vincitore();
        Set<UUID> esclusi = new HashSet<>(senzaMedaglia);
        for (IncontroPrevisto i : incontri) {
            Risultati.Esito e = esito(i, risultati);
            if (e != null) esclusi.addAll(e.senzaMedaglia());
        }
        // L'oro lo toglie solo la mancata ammissione: chi ha perso un incontro e poi vince la finale resta oro
        UUID oro = vincitore != null && senzaMedaglia.contains(vincitore) ? null : vincitore;
        List<UUID> finalisti = !argento || finale == null
                ? List.of()
                : finale.lati().stream()
                        .filter(u -> !u.equals(vincitore))
                        .sorted()
                        .toList();
        List<UUID> terzi = bronzi.stream()
                .map(b -> chi(b, risultati))
                .filter(u -> u != null && !esclusi.contains(u))
                .toList();
        List<UUID> argenti = new ArrayList<>();
        Set<UUID> saliti = new HashSet<>();
        for (UUID u : finalisti) {
            if (!esclusi.contains(u)) {
                argenti.add(u);
                continue;
            }
            UUID sale = saleDallaSemifinale ? battutoInSemifinale(u, risultati) : null;
            if (sale != null && terzi.contains(sale)) {
                argenti.add(sale);
                saliti.add(sale);
            }
        }
        return new Podio(
                oro, argenti, terzi.stream().filter(u -> !saliti.contains(u)).toList());
    }

    /** Chi ha perso contro {@code finalista} la semifinale che l'ha portato in finale; null se non c'è. */
    private UUID battutoInSemifinale(UUID finalista, Risultati risultati) {
        for (Provenienza lato : List.of(finale().latoA(), finale().latoB())) {
            if (lato.vincitoreDi() == null) continue;
            IncontroPrevisto semifinale = incontro(lato.vincitoreDi());
            if (semifinale.fase() != Fase.SEMIFINALE) continue;
            Risultati.Esito e = esito(semifinale, risultati);
            if (e == null || !finalista.equals(e.vincitore())) continue;
            return e.lati().stream()
                    .filter(u -> !u.equals(finalista))
                    .findFirst()
                    .orElse(null);
        }
        return null;
    }

    @Override
    public boolean dipendeDa(int numero, int altro) {
        IncontroPrevisto incontro = incontro(altro);
        if (incontro.dipendeDirettamenteDa(numero)) return true;
        for (Provenienza lato : List.of(incontro.latoA(), incontro.latoB())) {
            if (lato.da() != 0 && dipendeDa(numero, lato.da())) return true;
        }
        return false;
    }
}

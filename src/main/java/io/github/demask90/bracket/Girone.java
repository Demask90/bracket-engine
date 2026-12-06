package io.github.demask90.bracket;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;

/**
 * Il girone da 3 con la finale tra primo e secondo: tre incontri, ognuno contro ognuno, nell'ordine del
 * sorteggio; poi la classifica con i criteri di parità della disciplina e la finale. Il terzo del girone è
 * bronzo. Gli spareggi e la finale prendono i numeri dopo il girone, nell'ordine in cui servono.
 */
public record Girone(
        List<Partecipante> atleti, long seme, List<IncontroPrevisto> incontri, List<CriterioParita> criteri)
        implements Svolgimento {

    private static final int ATLETI = 3;

    public Girone {
        atleti = List.copyOf(atleti);
        incontri = List.copyOf(incontri);
        criteri = List.copyOf(criteri);
    }

    /** Il girone dei tre iscritti: A contro B, B contro C, C contro A, con A, B e C nell'ordine del seme. */
    public static Girone di(List<Partecipante> iscritti, long seme, List<CriterioParita> criteri) {
        if (iscritti.size() != ATLETI) {
            throw new TabelloneNonValidoException(
                    "Il girone è per " + ATLETI + " atleti: oggi sono " + iscritti.size() + ".");
        }
        List<Partecipante> ordine = Sorteggio.mescola(iscritti, seme);
        List<IncontroPrevisto> incontri = new ArrayList<>();
        for (int i = 0; i < ATLETI; i++) {
            incontri.add(new IncontroPrevisto(
                    i + 1,
                    1,
                    i + 1,
                    Provenienza.di(ordine.get(i)),
                    Provenienza.di(ordine.get((i + 1) % ATLETI)),
                    false,
                    Fase.ELIMINATORIA));
        }
        return new Girone(ordine, seme, incontri, criteri);
    }

    public EsitoGirone esito(Risultati risultati) {
        for (IncontroPrevisto i : incontri) {
            if (esito(i, risultati) == null) return new EsitoGirone.InCorso();
        }
        Classifica c = new Classifica(risultati);
        List<Partecipante> ordine = c.ordina(atleti, 0, 0);
        if (c.spareggio != null) return new EsitoGirone.Spareggio(c.spareggio);
        return new EsitoGirone.Finale(
                c.finale(ordine), ordine.stream().map(Partecipante::iscrizione).toList());
    }

    /** I tre incontri, poi gli spareggi già decisi e quello che serve adesso (uno spareggio o la finale). */
    @Override
    public List<IncontroPrevisto> previsti(Risultati risultati) {
        List<IncontroPrevisto> tutti = new ArrayList<>(incontri);
        for (IncontroPrevisto i : incontri) {
            if (esito(i, risultati) == null) return tutti;
        }
        Classifica c = new Classifica(risultati);
        List<Partecipante> ordine = c.ordina(atleti, 0, 0);
        tutti.addAll(c.disputati);
        tutti.add(c.spareggio != null ? c.spareggio : c.finale(ordine));
        return tutti;
    }

    /** Nel girone ogni lato è un atleta del sorteggio o della classifica. */
    @Override
    public Occupante occupa(Provenienza lato, Risultati risultati) {
        return new Occupante.Noto(lato.partecipante().iscrizione());
    }

    @Override
    public Podio podio(Risultati risultati) {
        if (!(esito(risultati) instanceof EsitoGirone.Finale f)) return Podio.nessuno();
        Risultati.Esito finale = esito(f.incontro(), risultati);
        UUID oro = finale == null ? null : finale.vincitore();
        // chi ha perso un incontro con un verdetto che toglie la medaglia non va sul podio
        Set<UUID> esclusi = new java.util.HashSet<>();
        for (IncontroPrevisto i : previsti(risultati)) {
            Risultati.Esito e = esito(i, risultati);
            if (e != null) esclusi.addAll(e.senzaMedaglia());
        }
        // Finale senza vincitore: oro non assegnato, primo e secondo argento (come nell'eliminazione)
        List<UUID> argenti = finale == null
                ? List.of()
                : f.classifica().subList(0, 2).stream()
                        .filter(u -> !u.equals(oro) && !esclusi.contains(u))
                        .toList();
        UUID terzo = f.classifica().get(2);
        // Anche l'oro: chi ha perso un incontro del girone con un verdetto che toglie la medaglia non la prende
        UUID oroAssegnato = oro != null && esclusi.contains(oro) ? null : oro;
        return new Podio(oroAssegnato, argenti, esclusi.contains(terzo) ? List.of() : List.of(terzo));
    }

    /** Uno dei tre incontri del giro, non quelli che nascono dopo: la regola unica del numero. */
    static boolean delGiro(int numero) {
        return numero <= incontriDelGiro();
    }

    /** Quanti incontri ha il giro, ognuno contro ognuno (con tre atleti, tre): gli spareggi e la finale non contano. */
    public static int incontriDelGiro() {
        return ATLETI;
    }

    /** È uno spareggio l'incontro dopo quelli del giro che non è la finale. */
    public static boolean eSpareggio(int numero, boolean finale) {
        return !delGiro(numero) && !finale;
    }

    /**
     * Gli incontri del girone e la finale ammettono "senza vincitore" (in finale: due argenti); lo spareggio no
     * (provvisorio). Uno spareggio o la finale si registrano solo quando sono previsti adesso, con i loro due atleti.
     */
    @Override
    public Risultati registra(Risultati risultati, int numero, UUID vincitore) {
        // Anche uno spareggio già combattuto si registra di nuovo (correzione), finché la coppia è la stessa
        IncontroPrevisto incontro = previsti(risultati).stream()
                .filter(i -> i.numero() == numero)
                .findFirst()
                .orElseThrow(() -> new TabelloneNonValidoException("L'incontro " + numero + " non è previsto adesso."));
        if (eSpareggio(numero, incontro.fase() == Fase.FINALE) && vincitore == null) {
            throw new TabelloneNonValidoException("Lo spareggio ha sempre un vincitore.");
        }
        return risultati.con(
                numero,
                new Risultati.Esito(
                        incontro.fase(),
                        Set.of(
                                incontro.latoA().partecipante().iscrizione(),
                                incontro.latoB().partecipante().iscrizione()),
                        vincitore));
    }

    /** Il risultato dell'incontro, se vale ancora con la sua fase e i suoi due atleti. */
    private static Risultati.Esito esito(IncontroPrevisto i, Risultati risultati) {
        return risultati.valido(
                i.numero(),
                i.fase(),
                i.latoA().partecipante().iscrizione(),
                i.latoB().partecipante().iscrizione());
    }

    /** Un risultato del girone o di uno spareggio decide gli spareggi seguenti e la finale, non gli altri del girone. */
    @Override
    public boolean dipendeDa(int numero, int altro) {
        return altro > Math.max(numero, incontri.size());
    }

    /** La classifica con i risultati di oggi; si ferma al primo spareggio che manca. */
    private final class Classifica {

        private final Risultati risultati;
        private int prossimo = incontri.size() + 1;
        private IncontroPrevisto spareggio;
        private final List<IncontroPrevisto> disputati = new ArrayList<>();

        Classifica(Risultati risultati) {
            this.risultati = risultati;
        }

        /**
         * Ordina un gruppo a pari con i criteri dal numero {@code criterio} in poi; {@code inizio} è il posto in
         * classifica del primo del gruppo. Un gruppo che si divide riparte dal primo criterio, come nei regolamenti.
         */
        List<Partecipante> ordina(List<Partecipante> gruppo, int criterio, int inizio) {
            if (gruppo.size() < 2 || spareggio != null) return gruppo;
            CriterioParita c = criterio < criteri.size() ? criteri.get(criterio) : CriterioParita.SPAREGGIO;
            if (c == CriterioParita.SPAREGGIO) return spareggia(gruppo, inizio);
            if (c == CriterioParita.PUNTI_FATTI && risultati.puntiFatti() == null) {
                return ordina(gruppo, criterio + 1, inizio);
            }
            Map<Integer, List<Partecipante>> perValore = new TreeMap<>(Comparator.reverseOrder());
            for (Partecipante p : gruppo) {
                perValore
                        .computeIfAbsent(valore(c, p, gruppo), k -> new ArrayList<>())
                        .add(p);
            }
            if (perValore.size() == 1) return ordina(gruppo, criterio + 1, inizio);
            List<Partecipante> ordinati = new ArrayList<>();
            for (List<Partecipante> pari : perValore.values()) {
                ordinati.addAll(ordina(pari, 0, inizio + ordinati.size()));
            }
            return ordinati;
        }

        private int valore(CriterioParita c, Partecipante p, List<Partecipante> gruppo) {
            return switch (c) {
                case VITTORIE -> vittorie(p, atleti);
                case SCONTRO_DIRETTO -> vittorie(p, gruppo);
                case PUNTI_FATTI -> risultati.puntiFatti().getOrDefault(p.iscrizione(), 0);
                case SPAREGGIO -> throw new IllegalStateException("lo spareggio non è un valore");
            };
        }

        /** Gli incontri del girone vinti da p contro atleti del gruppo. */
        private int vittorie(Partecipante p, List<Partecipante> gruppo) {
            int vinti = 0;
            for (IncontroPrevisto i : incontri) {
                Risultati.Esito e = esito(i, risultati);
                if (e != null
                        && p.iscrizione().equals(e.vincitore())
                        && gruppo.contains(i.latoA().partecipante())
                        && gruppo.contains(i.latoB().partecipante())) {
                    vinti++;
                }
            }
            return vinti;
        }

        /**
         * Lo spareggio serve solo se la parità tocca il taglio tra secondo e terzo (chi va in finale e chi è bronzo);
         * altrimenti il gruppo resta nell'ordine del sorteggio. Due a pari: si affrontano. Tre a pari: l'app sorteggia
         * i due che si affrontano con il seme del girone più uno; chi perde è terzo, chi vince va in finale con l'altro.
         */
        private List<Partecipante> spareggia(List<Partecipante> gruppo, int inizio) {
            boolean sulTaglio = inizio < 2 && inizio + gruppo.size() > 2;
            if (!sulTaglio) return gruppo;
            if (gruppo.size() == 2) {
                UUID vince = disputa(gruppo.get(0), gruppo.get(1));
                if (vince == null || vince.equals(gruppo.get(0).iscrizione())) return gruppo;
                return List.of(gruppo.get(1), gruppo.get(0));
            }
            List<Partecipante> sorte = Sorteggio.mescola(gruppo, seme + 1);
            Partecipante x = sorte.get(0);
            Partecipante y = sorte.get(1);
            UUID vince = disputa(x, y);
            if (vince == null) return gruppo;
            Partecipante vincitore = vince.equals(x.iscrizione()) ? x : y;
            List<Partecipante> ordinati = new ArrayList<>(ordina(List.of(vincitore, sorte.get(2)), 0, inizio));
            ordinati.add(vincitore == x ? y : x);
            return ordinati;
        }

        /**
         * Il vincitore dello spareggio tra a e b; null (e lo spareggio da proporre) finché non ha un risultato valido.
         * Un risultato registrato con quel numero ma per un altro incontro (un'altra coppia, o la finale prima di una
         * correzione) non vale: lo spareggio torna da fare.
         */
        private UUID disputa(Partecipante a, Partecipante b) {
            int numero = prossimo;
            IncontroPrevisto incontro = new IncontroPrevisto(
                    numero, 1, numero, Provenienza.di(a), Provenienza.di(b), false, Fase.ELIMINATORIA);
            Risultati.Esito e = esito(incontro, risultati);
            if (e == null || e.vincitore() == null) {
                spareggio = incontro;
                return null;
            }
            prossimo++;
            disputati.add(incontro);
            return e.vincitore();
        }

        /** La finale tra primo e secondo, con il numero dopo gli spareggi. */
        IncontroPrevisto finale(List<Partecipante> ordine) {
            return new IncontroPrevisto(
                    prossimo, 2, 1, Provenienza.di(ordine.get(0)), Provenienza.di(ordine.get(1)), false, Fase.FINALE);
        }
    }
}

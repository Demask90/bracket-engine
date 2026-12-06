package io.github.demask90.bracket;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import io.github.demask90.bracket.FormulaPerIscritti.DaTre;
import io.github.demask90.bracket.FormulaPerIscritti.DueIscritti;
import io.github.demask90.bracket.FormulaPerIscritti.UnIscritto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * La tabella "iscritti → formula e medaglie": una riga per ogni numero di iscritti e per ogni valore
 * del parametro. I valori qui sono quelli del test, non di un modello: il modello li porta come dati.
 */
class FormulaPerIscrittiTest {

    private static final List<CriterioParita> CRITERI =
            List.of(CriterioParita.VITTORIE, CriterioParita.SCONTRO_DIRETTO, CriterioParita.SPAREGGIO);

    /** «Da 3 in su» con il girone fino a 3: la regola dei tre iscritti di prima, per ogni numero di iscritti. */
    private static FormulaPerIscritti formula(UnIscritto uno, DueIscritti due, DaTre da3, TerzoPosto terzo) {
        return new FormulaPerIscritti(uno, due, da3, 3, terzo, CRITERI);
    }

    private static FormulaPerIscritti base() {
        return formula(UnIscritto.SALE_DI_CATEGORIA, DueIscritti.ORO_E_ARGENTO, DaTre.GIRONE, TerzoPosto.DUE_BRONZI);
    }

    @Test
    @DisplayName("Le scelte di «Da 3 in su» del motore sono quelle del tipo comune, usate anche dalla configurazione")
    void scelteDelTipoComune() {
        assertThat(java.util.Arrays.stream(DaTre.values()).map(Enum::name)).containsExactlyElementsOf(DaTreInSu.SCELTE);
    }

    static List<Partecipante> atleti(int n) {
        List<Partecipante> elenco = new ArrayList<>();
        for (int i = 1; i <= n; i++) elenco.add(new Partecipante(new UUID(0, i), new UUID(1, i), null, null));
        return elenco;
    }

    private static Svolgimento prepara(int n, FormulaPerIscritti f) {
        return Sorteggio.prepara(atleti(n), 11L, f, Separazione.nessuna());
    }

    /** Fa vincere sempre il lato A, incontro per incontro, e restituisce i risultati. */
    static Risultati vinceIlLatoA(Tabellone t) {
        Risultati r = Risultati.soloEsito();
        for (IncontroPrevisto i : t.incontri()) r = t.registra(r, i.numero(), t.chi(i.latoA(), r));
        return r;
    }

    @Test
    @DisplayName(
            "1 iscritto, \"sale di categoria\": nessun incontro, l'app propone l'accorpamento e il podio resta vuoto")
    void unoSaleDiCategoria() {
        Svolgimento s = prepara(1, base());
        assertThat(s).isInstanceOf(SenzaIncontri.class);
        assertThat(((SenzaIncontri) s).daAccorpare()).isTrue();
        assertThat(s.podio(Risultati.soloEsito()).vuoto()).isTrue();
    }

    @Test
    @DisplayName("1 iscritto, \"oro senza combattere\": l'unico atleta è oro, senza incontri")
    void unoOroSenzaCombattere() {
        Svolgimento s = prepara(
                1,
                formula(
                        UnIscritto.ORO_SENZA_COMBATTERE,
                        DueIscritti.ORO_E_ARGENTO,
                        DaTre.GIRONE,
                        TerzoPosto.DUE_BRONZI));
        assertThat(((SenzaIncontri) s).daAccorpare()).isFalse();
        assertThat(s.podio(Risultati.soloEsito()).oro()).isEqualTo(new UUID(0, 1));
    }

    @Test
    @DisplayName(
            "1 iscritto, \"oro e sale di categoria\": oro senza combattere, nessun accorpamento; la salita la"
                    + " decide una persona fuori dal motore")
    void unoOroESale() {
        FormulaPerIscritti f =
                formula(UnIscritto.ORO_E_SALE, DueIscritti.ORO_E_ARGENTO, DaTre.GIRONE, TerzoPosto.DUE_BRONZI);
        Svolgimento s = prepara(1, f);
        assertThat(((SenzaIncontri) s).daAccorpare()).isFalse();
        assertThat(s.previsti(Risultati.soloEsito())).isEmpty();
        assertThat(s.podio(Risultati.soloEsito()).oro()).isEqualTo(new UUID(0, 1));
        assertThat(Sorteggio.formula(1, f).tipo()).isEqualTo(FormulaDellaCategoria.Tipo.ORO_SENZA_COMBATTERE);
    }

    @Test
    @DisplayName("1 iscritto, \"nessuna medaglia\": chi non ha fatto un incontro non finisce sul podio")
    void unoNessunaMedaglia() {
        Svolgimento s = prepara(
                1,
                formula(UnIscritto.NESSUNA_MEDAGLIA, DueIscritti.ORO_E_ARGENTO, DaTre.GIRONE, TerzoPosto.DUE_BRONZI));
        Podio podio = s.podio(Risultati.soloEsito());
        assertThat(podio.vuoto()).isTrue();
        assertThat(podio.contiene(new UUID(0, 1))).isFalse();
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(DueIscritti.class)
    @DisplayName("2 iscritti: un incontro solo, la finale; argento solo se il regolamento lo prevede")
    void dueFinale(DueIscritti due) {
        Svolgimento s = prepara(2, formula(UnIscritto.SALE_DI_CATEGORIA, due, DaTre.GIRONE, TerzoPosto.FINALINA));
        Tabellone t = (Tabellone) s;
        assertThat(t.incontri()).singleElement().satisfies(i -> assertThat(i.fase())
                .isEqualTo(Fase.FINALE));
        Podio podio = t.podio(vinceIlLatoA(t));
        assertThat(podio.oro()).isEqualTo(t.finale().latoA().partecipante().iscrizione());
        if (due == DueIscritti.ORO_E_ARGENTO) {
            assertThat(podio.argento())
                    .isEqualTo(t.finale().latoB().partecipante().iscrizione());
        } else {
            assertThat(podio.argento()).isNull();
        }
        assertThat(podio.bronzi()).isEmpty();
    }

    @Test
    @DisplayName("3 iscritti, \"girone e finale\": un girone tra i tre, poi la finale tra primo e secondo")
    void treGirone() {
        assertThat(prepara(3, base())).isInstanceOf(Girone.class);
    }

    @Test
    @DisplayName(
            "3 iscritti, \"tabellone da tre\": chi vince il primo incontro va in finale, chi perde incontra il terzo, il perdente di quell'incontro è bronzo")
    void treTabelloneDaTre() {
        Tabellone t = (Tabellone) prepara(
                3,
                formula(
                        UnIscritto.SALE_DI_CATEGORIA,
                        DueIscritti.ORO_E_ARGENTO,
                        DaTre.ELIMINAZIONE,
                        TerzoPosto.DUE_BRONZI));
        assertThat(t.incontri()).hasSize(3);
        IncontroPrevisto primo = t.incontri().get(0);
        IncontroPrevisto recupero = t.incontri().get(1);
        assertThat(recupero.latoA().perdenteDi()).isEqualTo(primo.numero());
        assertThat(recupero.latoB().partecipante()).isNotNull();
        assertThat(t.finale().latoA().vincitoreDi()).isEqualTo(primo.numero());
        assertThat(t.finale().latoB().vincitoreDi()).isEqualTo(recupero.numero());
        assertThat(t.passaggi()).isEmpty();

        Risultati r = vinceIlLatoA(t);
        Podio podio = t.podio(r);
        UUID terzo = recupero.latoB().partecipante().iscrizione();
        assertThat(podio.oro()).isEqualTo(primo.latoA().partecipante().iscrizione());
        // Il perdente del primo vince il recupero, quindi il terzo atleta perde e prende il bronzo
        assertThat(podio.bronzi()).containsExactly(terzo);
        assertThat(podio.argento()).isEqualTo(primo.latoB().partecipante().iscrizione());
    }

    @ParameterizedTest(name = "{0} iscritti")
    @ValueSource(ints = {4, 5, 8})
    @DisplayName(
            "Da 4 iscritti: eliminazione diretta; con \"Due bronzi\" salgono sul podio i perdenti delle semifinali")
    void daQuattroDueBronzi(int n) {
        Tabellone t = (Tabellone) prepara(n, base());
        Risultati r = vinceIlLatoA(t);
        Podio podio = t.podio(r);
        List<UUID> perdentiSemifinali = t.incontri().stream()
                .filter(i -> i.fase() == Fase.SEMIFINALE)
                .map(i -> t.chi(Provenienza.perdente(i.numero()), r))
                .toList();
        assertThat(perdentiSemifinali).hasSize(2);
        assertThat(podio.bronzi()).containsExactlyInAnyOrderElementsOf(perdentiSemifinali);
        assertThat(podio.oro()).isNotNull().isNotEqualTo(podio.argento());
    }

    @Test
    @DisplayName("Da 4 iscritti con \"Finalina\": un bronzo solo, chi vince la finalina")
    void daQuattroFinalina() {
        Tabellone t = (Tabellone) prepara(
                8, formula(UnIscritto.SALE_DI_CATEGORIA, DueIscritti.ORO_E_ARGENTO, DaTre.GIRONE, TerzoPosto.FINALINA));
        Risultati r = vinceIlLatoA(t);
        IncontroPrevisto finalina = t.incontri().stream()
                .filter(IncontroPrevisto::finalina)
                .findFirst()
                .orElseThrow();
        assertThat(t.podio(r).bronzi()).containsExactly(t.vincitore(finalina, r));
    }

    @Test
    @DisplayName("Da 4 iscritti con \"Nessuno\": nessun bronzo")
    void daQuattroNessunTerzo() {
        Tabellone t = (Tabellone) prepara(
                4, formula(UnIscritto.SALE_DI_CATEGORIA, DueIscritti.ORO_E_ARGENTO, DaTre.GIRONE, TerzoPosto.NESSUNO));
        assertThat(t.podio(vinceIlLatoA(t)).bronzi()).isEmpty();
    }

    @Test
    @DisplayName("Prima della finale il podio non ha ancora l'oro")
    void podioIncompleto() {
        Tabellone t = (Tabellone) prepara(4, base());
        assertThat(t.podio(Risultati.soloEsito()).oro()).isNull();
    }

    private static FormulaPerIscritti daTre() {
        return formula(
                UnIscritto.SALE_DI_CATEGORIA, DueIscritti.ORO_E_ARGENTO, DaTre.ELIMINAZIONE, TerzoPosto.DUE_BRONZI);
    }

    @Test
    @DisplayName("Tabellone da tre: due compagni di squadra o due teste di serie non stanno insieme nel primo incontro")
    void daTreSeparato() {
        UUID x = new UUID(9, 9);
        List<Partecipante> compagni = List.of(
                new Partecipante(new UUID(0, 1), x, null, null),
                new Partecipante(new UUID(0, 2), x, null, null),
                new Partecipante(new UUID(0, 3), new UUID(1, 3), null, null));
        List<Partecipante> teste = List.of(
                new Partecipante(new UUID(0, 1), null, null, 1),
                new Partecipante(new UUID(0, 2), null, null, 2),
                new Partecipante(new UUID(0, 3), null, null, null));
        Separazione squadra = new Separazione(Separazione.Criterio.SQUADRA, Separazione.Profondita.META_OPPOSTE);
        for (long seme = 1; seme <= 20; seme++) {
            IncontroPrevisto primo = ((Tabellone) Sorteggio.prepara(compagni, seme, daTre(), squadra))
                    .incontri()
                    .get(0);
            assertThat(primo.latoA().partecipante().squadra())
                    .isNotEqualTo(primo.latoB().partecipante().squadra());
            IncontroPrevisto conTeste = ((Tabellone) Sorteggio.prepara(teste, seme, daTre(), squadra))
                    .incontri()
                    .get(0);
            assertThat(conTeste.latoA().partecipante().eTestaDiSerie()
                            && conTeste.latoB().partecipante().eTestaDiSerie())
                    .isFalse();
        }
    }

    @Test
    @DisplayName("Tabellone da tre: il recupero dipende dal primo incontro, la finale da tutti e due")
    void daTreDipendenze() {
        Tabellone t = (Tabellone) prepara(3, daTre());
        assertThat(t.dipendeDa(1, 2)).isTrue();
        assertThat(t.dipendeDa(1, 3)).isTrue();
        assertThat(t.dipendeDa(2, 3)).isTrue();
        assertThat(t.dipendeDa(2, 1)).isFalse();
    }

    @Test
    @DisplayName("Teste di serie non valide sono rifiutate anche con 2 o 3 iscritti")
    void testeNonValideConPochi() {
        List<Partecipante> tre = List.of(
                new Partecipante(new UUID(0, 1), null, null, 1),
                new Partecipante(new UUID(0, 2), null, null, 3),
                new Partecipante(new UUID(0, 3), null, null, null));
        assertThatThrownBy(() -> Sorteggio.prepara(tre, 1L, daTre(), Separazione.nessuna()))
                .isInstanceOf(TabelloneNonValidoException.class);
    }

    @ParameterizedTest(name = "{0} iscritti")
    @ValueSource(ints = {2, 3})
    @DisplayName("Con 2 e 3 iscritti lo stesso seme dà lo stesso risultato, in qualsiasi ordine arrivi l'elenco")
    void semeRipetibileConPochi(int n) {
        List<Partecipante> rovesciato = new ArrayList<>(atleti(n));
        java.util.Collections.reverse(rovesciato);
        for (FormulaPerIscritti f : List.of(base(), daTre())) {
            assertThat(Sorteggio.prepara(rovesciato, 4L, f, Separazione.nessuna()))
                    .isEqualTo(Sorteggio.prepara(atleti(n), 4L, f, Separazione.nessuna()));
        }
    }

    @Test
    @DisplayName("Una categoria senza iscritti non si sorteggia")
    void nessunIscritto() {
        assertThatThrownBy(() -> prepara(0, base())).isInstanceOf(TabelloneNonValidoException.class);
    }

    @Test
    @DisplayName("La tabella vuole tutte le righe: un valore mancante è rifiutato")
    void tabellaCompleta() {
        assertThatThrownBy(
                        () -> new FormulaPerIscritti(null, DueIscritti.SOLO_ORO, null, 3, TerzoPosto.NESSUNO, CRITERI))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    @DisplayName("La formula di una categoria prima del sorteggio: la riga della tabella per 1, 2 e 3 iscritti")
    void formulaDellaCategoriaPochi() {
        assertThat(Sorteggio.formula(1, base()).tipo()).isEqualTo(FormulaDellaCategoria.Tipo.SALE_DI_CATEGORIA);
        assertThat(Sorteggio.formula(
                                1,
                                formula(
                                        UnIscritto.ORO_SENZA_COMBATTERE,
                                        DueIscritti.ORO_E_ARGENTO,
                                        DaTre.GIRONE,
                                        TerzoPosto.DUE_BRONZI))
                        .tipo())
                .isEqualTo(FormulaDellaCategoria.Tipo.ORO_SENZA_COMBATTERE);
        assertThat(Sorteggio.formula(
                                1,
                                formula(
                                        UnIscritto.NESSUNA_MEDAGLIA,
                                        DueIscritti.ORO_E_ARGENTO,
                                        DaTre.GIRONE,
                                        TerzoPosto.DUE_BRONZI))
                        .tipo())
                .isEqualTo(FormulaDellaCategoria.Tipo.NESSUNA_MEDAGLIA);
        assertThat(Sorteggio.formula(2, base()).tipo()).isEqualTo(FormulaDellaCategoria.Tipo.FINALE);
        assertThat(Sorteggio.formula(3, base()).tipo()).isEqualTo(FormulaDellaCategoria.Tipo.GIRONE_E_FINALE);
        assertThat(Sorteggio.formula(3, daTre()).tipo()).isEqualTo(FormulaDellaCategoria.Tipo.TABELLONE_DA_TRE);
        assertThat(Sorteggio.formula(3, base()).passaggi()).isZero();
    }

    @ParameterizedTest(name = "{0} iscritti")
    @ValueSource(ints = {4, 5, 6, 8, 9, 16, 17})
    @DisplayName("Da 4 iscritti: eliminazione con le caselle del tabellone e i passaggi senza avversario")
    void formulaDellaCategoriaEliminazione(int n) {
        FormulaDellaCategoria f = Sorteggio.formula(n, base());
        assertThat(f.tipo()).isEqualTo(FormulaDellaCategoria.Tipo.ELIMINAZIONE);
        Tabellone t = (Tabellone) prepara(n, base());
        assertThat(f.caselle()).isEqualTo(t.posizioni().size());
        assertThat(f.passaggi()).isEqualTo(t.passaggi().size());
    }

    @Test
    @DisplayName("Una categoria senza iscritti non ha formula")
    void formulaSenzaIscritti() {
        assertThatThrownBy(() -> Sorteggio.formula(0, base())).isInstanceOf(TabelloneNonValidoException.class);
    }

    @Test
    @DisplayName("Fino a quanti incontri per un atleta: 0 da solo, 1 in due, 3 con girone o tabellone da tre, i turni"
            + " dell'eliminazione (la finalina non ne aggiunge)")
    void incontriDiUnAtleta() {
        FormulaPerIscritti f = formula(
                UnIscritto.ORO_SENZA_COMBATTERE, DueIscritti.ORO_E_ARGENTO, DaTre.ELIMINAZIONE, TerzoPosto.FINALINA);
        assertThat(Sorteggio.formula(1, f).incontriDiUnAtleta()).isZero();
        assertThat(Sorteggio.formula(2, f).incontriDiUnAtleta()).isEqualTo(1);
        assertThat(Sorteggio.formula(3, f).incontriDiUnAtleta()).isEqualTo(3);
        assertThat(Sorteggio.formula(3, base()).incontriDiUnAtleta()).isEqualTo(3);
        assertThat(Sorteggio.formula(4, f).incontriDiUnAtleta()).isEqualTo(2);
        assertThat(Sorteggio.formula(5, f).incontriDiUnAtleta()).isEqualTo(3);
        assertThat(Sorteggio.formula(16, f).incontriDiUnAtleta()).isEqualTo(4);
    }
}

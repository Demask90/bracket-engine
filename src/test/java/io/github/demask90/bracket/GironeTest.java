package io.github.demask90.bracket;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Il girone da 3 con la finale tra primo e secondo e la parità con i criteri del regolamento: vittorie,
 * scontro diretto, punti fatti solo quando il tavolo li registra, poi gli incontri di spareggio sorteggiati. L'app non fa
 * mai scegliere una persona.
 */
class GironeTest {

    private static final List<CriterioParita> DEL_MODELLO = List.of(
            CriterioParita.VITTORIE,
            CriterioParita.SCONTRO_DIRETTO,
            CriterioParita.PUNTI_FATTI,
            CriterioParita.SPAREGGIO);

    private static Girone girone(long seme, List<CriterioParita> criteri) {
        return Girone.di(FormulaPerIscrittiTest.atleti(3), seme, criteri);
    }

    private static Girone girone() {
        return girone(5L, DEL_MODELLO);
    }

    /** L'iscrizione di chi sta sul lato A o B dell'incontro numero n del girone. */
    private static UUID lato(Girone g, int n, boolean a) {
        IncontroPrevisto i = g.incontri().get(n - 1);
        return (a ? i.latoA() : i.latoB()).partecipante().iscrizione();
    }

    /** Il risultato in cui "chi" batte "contro", qualunque sia l'incontro del girone tra i due. */
    private static Risultati batte(Girone g, Risultati r, UUID chi, UUID contro) {
        for (IncontroPrevisto i : g.incontri()) {
            Set<UUID> lati = Set.of(
                    i.latoA().partecipante().iscrizione(),
                    i.latoB().partecipante().iscrizione());
            if (lati.equals(Set.of(chi, contro))) return g.registra(r, i.numero(), chi);
        }
        throw new AssertionError("nessun incontro tra i due");
    }

    private static Risultati senza(Girone g, Risultati r, UUID uno, UUID due) {
        for (IncontroPrevisto i : g.incontri()) {
            Set<UUID> lati = Set.of(
                    i.latoA().partecipante().iscrizione(),
                    i.latoB().partecipante().iscrizione());
            if (lati.equals(Set.of(uno, due))) return g.registra(r, i.numero(), null);
        }
        throw new AssertionError("nessun incontro tra i due");
    }

    private static final UUID A = new UUID(0, 1);
    private static final UUID B = new UUID(0, 2);
    private static final UUID C = new UUID(0, 3);

    @Test
    @DisplayName("Tre incontri, ognuno contro ognuno: ogni atleta combatte due volte, una per lato")
    void incontri() {
        Girone g = girone();
        assertThat(g.incontri()).hasSize(3).allSatisfy(i -> assertThat(i.fase()).isEqualTo(Fase.ELIMINATORIA));
        assertThat(g.incontri()).extracting(IncontroPrevisto::numero).containsExactly(1, 2, 3);
        Set<Set<UUID>> coppie = new HashSet<>();
        for (IncontroPrevisto i : g.incontri()) {
            coppie.add(Set.of(
                    i.latoA().partecipante().iscrizione(),
                    i.latoB().partecipante().iscrizione()));
        }
        assertThat(coppie).hasSize(3);
        assertThat(g.incontri().stream().map(i -> i.latoA().partecipante().iscrizione()))
                .containsExactlyInAnyOrder(A, B, C);
        assertThat(girone(5L, DEL_MODELLO).incontri()).isEqualTo(g.incontri());
    }

    @Test
    @DisplayName("Finché il girone non è finito non c'è classifica")
    void inCorso() {
        Girone g = girone();
        assertThat(g.esito(batte(g, Risultati.soloEsito(), A, B))).isInstanceOf(EsitoGirone.InCorso.class);
    }

    @Test
    @DisplayName("Classifica netta: finale tra primo e secondo, il terzo del girone è bronzo")
    void classificaNetta() {
        Girone g = girone();
        Risultati r = batte(g, batte(g, batte(g, Risultati.soloEsito(), A, B), A, C), B, C);
        EsitoGirone.Finale esito = (EsitoGirone.Finale) g.esito(r);
        assertThat(esito.classifica()).containsExactly(A, B, C);
        IncontroPrevisto finale = esito.incontro();
        assertThat(finale.numero()).isEqualTo(4);
        assertThat(finale.fase()).isEqualTo(Fase.FINALE);
        assertThat(List.of(
                        finale.latoA().partecipante().iscrizione(),
                        finale.latoB().partecipante().iscrizione()))
                .containsExactly(A, B);

        Podio podio = g.podio(g.registra(r, 4, B));
        assertThat(podio.oro()).isEqualTo(B);
        assertThat(podio.argento()).isEqualTo(A);
        assertThat(podio.bronzi()).containsExactly(C);
    }

    @Test
    @DisplayName(
            "Tre in cerchio, solo l'esito registrato: i punti fatti si saltano, l'app sorteggia lo spareggio; il vincitore va in finale contro il terzo, il perdente è bronzo")
    void treInCerchio() {
        Girone g = girone();
        Risultati r = batte(g, batte(g, batte(g, Risultati.soloEsito(), A, B), B, C), C, A);
        EsitoGirone.Spareggio spareggio = (EsitoGirone.Spareggio) g.esito(r);
        IncontroPrevisto s = spareggio.incontro();
        assertThat(s.numero()).isEqualTo(4);
        UUID x = s.latoA().partecipante().iscrizione();
        UUID y = s.latoB().partecipante().iscrizione();
        UUID z = Stream.of(A, B, C)
                .filter(u -> !u.equals(x) && !u.equals(y))
                .findFirst()
                .orElseThrow();
        // Lo stesso seme propone lo stesso spareggio: il presidente di giuria lo conferma, non lo sceglie
        assertThat(((EsitoGirone.Spareggio) girone().esito(r)).incontro()).isEqualTo(s);

        Risultati dopo = g.registra(r, 4, y);
        EsitoGirone.Finale esito = (EsitoGirone.Finale) g.esito(dopo);
        assertThat(esito.incontro().numero()).isEqualTo(5);
        assertThat(esito.classifica().subList(0, 2)).containsExactlyInAnyOrder(y, z);
        assertThat(esito.classifica().get(2)).isEqualTo(x);
        assertThat(g.podio(g.registra(dopo, 5, z)).bronzi()).containsExactly(x);
    }

    @Test
    @DisplayName("Tre in cerchio con i punti registrati: decidono i punti fatti, senza spareggio")
    void treInCerchioConPunti() {
        Girone g = girone();
        Risultati r = batte(g, batte(g, batte(g, Risultati.soloEsito(), A, B), B, C), C, A)
                .conPunti(Map.of(A, 12, B, 9, C, 15));
        EsitoGirone.Finale esito = (EsitoGirone.Finale) g.esito(r);
        assertThat(esito.classifica()).containsExactly(C, A, B);
        assertThat(esito.incontro().numero()).isEqualTo(4);
    }

    @Test
    @DisplayName("Punti pari tra i primi due: conta solo chi è terzo, quindi niente spareggio")
    void puntiPariSoloInCima() {
        Girone g = girone();
        Risultati r = batte(g, batte(g, batte(g, Risultati.soloEsito(), A, B), B, C), C, A)
                .conPunti(Map.of(A, 10, B, 10, C, 5));
        EsitoGirone.Finale esito = (EsitoGirone.Finale) g.esito(r);
        assertThat(esito.classifica().get(2)).isEqualTo(C);
    }

    @Test
    @DisplayName("Due a pari di vittorie: decide lo scontro diretto")
    void dueAPariScontroDiretto() {
        Girone g = girone();
        // B batte C, C batte A, A e B senza vincitore: B e C a una vittoria, B ha vinto lo scontro diretto
        Risultati r = senza(g, batte(g, batte(g, Risultati.soloEsito(), B, C), C, A), A, B);
        EsitoGirone.Finale esito = (EsitoGirone.Finale) g.esito(r);
        assertThat(esito.classifica()).containsExactly(B, C, A);
        assertThat(esito.incontro().latoA().partecipante().iscrizione()).isEqualTo(B);
    }

    @Test
    @DisplayName("Due a pari per il secondo posto senza scontro diretto: spareggio tra i due, senza sorteggio")
    void dueAPariSenzaScontroDiretto() {
        Girone g = girone();
        Risultati r = senza(g, batte(g, batte(g, Risultati.soloEsito(), A, B), A, C), B, C);
        IncontroPrevisto s = ((EsitoGirone.Spareggio) g.esito(r)).incontro();
        assertThat(Set.of(
                        s.latoA().partecipante().iscrizione(),
                        s.latoB().partecipante().iscrizione()))
                .containsExactlyInAnyOrder(B, C);
        EsitoGirone.Finale esito = (EsitoGirone.Finale) g.esito(g.registra(r, 4, C));
        assertThat(esito.classifica()).containsExactly(A, C, B);
        assertThat(esito.incontro().numero()).isEqualTo(5);
    }

    @Test
    @DisplayName("Lo spareggio chiude sempre l'elenco, anche se il regolamento non lo scrive")
    void spareggioSempreInFondo() {
        Girone g = girone(5L, List.of(CriterioParita.VITTORIE));
        Risultati r = batte(g, batte(g, batte(g, Risultati.soloEsito(), A, B), B, C), C, A);
        assertThat(g.esito(r)).isInstanceOf(EsitoGirone.Spareggio.class);
    }

    @Test
    @DisplayName("Lo spareggio ha sempre un vincitore, e il vincitore è uno dei due")
    void spareggioValido() {
        Girone g = girone();
        Risultati r = batte(g, batte(g, batte(g, Risultati.soloEsito(), A, B), B, C), C, A);
        IncontroPrevisto s = ((EsitoGirone.Spareggio) g.esito(r)).incontro();
        UUID estraneo = Stream.of(A, B, C)
                .filter(u -> !u.equals(s.latoA().partecipante().iscrizione())
                        && !u.equals(s.latoB().partecipante().iscrizione()))
                .findFirst()
                .orElseThrow();
        assertThatThrownBy(() -> g.registra(r, 4, estraneo)).isInstanceOf(TabelloneNonValidoException.class);
        assertThatThrownBy(() -> g.registra(r, 4, null)).isInstanceOf(TabelloneNonValidoException.class);
    }

    @Test
    @DisplayName("Il girone è solo per tre atleti")
    void soloTre() {
        assertThatThrownBy(() -> Girone.di(FormulaPerIscrittiTest.atleti(4), 1L, DEL_MODELLO))
                .isInstanceOf(TabelloneNonValidoException.class);
    }

    @Test
    @DisplayName("Seme diverso, ordine diverso: il girone si sorteggia come il tabellone")
    void semeConta() {
        Set<List<IncontroPrevisto>> visti = new HashSet<>();
        for (long seme = 1; seme <= 20; seme++)
            visti.add(girone(seme, DEL_MODELLO).incontri());
        assertThat(visti).hasSizeGreaterThan(1);
        assertThat(lato(girone(), 1, true)).isNotNull();
    }

    @Test
    @DisplayName(
            "Una correzione che crea il cerchio dopo la finale: la finale vecchia non vale come spareggio, l'app propone lo spareggio")
    void correzioneCheCreaLoSpareggio() {
        for (long seme = 1; seme <= 10; seme++) {
            Girone g = girone(seme, DEL_MODELLO);
            Risultati r = batte(g, batte(g, batte(g, Risultati.soloEsito(), A, B), A, C), B, C);
            r = g.registra(r, 4, B);
            Risultati corretto = batte(g, r, C, A);
            assertThat(g.esito(corretto)).as("seme %d", seme).isInstanceOf(EsitoGirone.Spareggio.class);
            assertThat(g.podio(corretto).vuoto()).isTrue();
        }
    }

    @Test
    @DisplayName(
            "Una correzione che toglie lo spareggio: lo spareggio vecchio non vale come finale, la finale è da fare")
    void correzioneCheTogliLoSpareggio() {
        Girone g = girone();
        Risultati r = batte(g, batte(g, batte(g, Risultati.soloEsito(), A, B), B, C), C, A);
        IncontroPrevisto s = ((EsitoGirone.Spareggio) g.esito(r)).incontro();
        UUID x = s.latoA().partecipante().iscrizione();
        r = g.registra(r, 4, x);
        // Ora A batte anche C: classifica netta, la finale prende il numero 4
        Risultati corretto = batte(g, r, A, C);
        EsitoGirone.Finale esito = (EsitoGirone.Finale) g.esito(corretto);
        assertThat(esito.incontro().numero()).isEqualTo(4);
        Podio podio = g.podio(corretto);
        assertThat(podio.oro()).isNull();
        assertThat(podio.bronzi()).doesNotContainNull().hasSize(1);
    }

    @Test
    @DisplayName("Tre incontri senza vincitore: uno spareggio sorteggiato tra due, poi la finale")
    void tuttiSenzaVincitore() {
        Girone g = girone();
        Risultati r = senza(g, senza(g, senza(g, Risultati.soloEsito(), A, B), B, C), C, A);
        IncontroPrevisto s = ((EsitoGirone.Spareggio) g.esito(r)).incontro();
        EsitoGirone.Finale esito = (EsitoGirone.Finale)
                g.esito(g.registra(r, 4, s.latoB().partecipante().iscrizione()));
        assertThat(esito.incontro().numero()).isEqualTo(5);
        assertThat(esito.classifica().get(2)).isEqualTo(s.latoA().partecipante().iscrizione());
    }

    @Test
    @DisplayName("Due incontri senza vincitore: chi ha vinto l'unico incontro è primo, gli altri due si spareggiano")
    void dueSenzaVincitore() {
        Girone g = girone();
        Risultati r = senza(g, senza(g, batte(g, Risultati.soloEsito(), A, B), B, C), C, A);
        IncontroPrevisto s = ((EsitoGirone.Spareggio) g.esito(r)).incontro();
        assertThat(Set.of(
                        s.latoA().partecipante().iscrizione(),
                        s.latoB().partecipante().iscrizione()))
                .containsExactlyInAnyOrder(B, C);
    }

    @Test
    @DisplayName("Uno spareggio o una finale non previsti adesso non si registrano")
    void nonPrevisto() {
        Girone g = girone();
        assertThatThrownBy(() -> g.registra(Risultati.soloEsito(), 4, A))
                .isInstanceOf(TabelloneNonValidoException.class);
    }

    @Test
    @DisplayName("Finale del girone senza vincitore: oro non assegnato, primo e secondo argento, il terzo bronzo")
    void finaleSenzaVincitore() {
        Girone g = girone();
        Risultati r = batte(g, batte(g, batte(g, Risultati.soloEsito(), A, B), A, C), B, C);
        Podio podio = g.podio(g.registra(r, 4, null));
        assertThat(podio.oro()).isNull();
        assertThat(podio.argenti()).containsExactlyInAnyOrder(A, B);
        assertThat(podio.bronzi()).containsExactly(C);
    }

    @Test
    @DisplayName(
            "Incontri previsti del girone: i tre, poi la finale; con tre in cerchio lo spareggio, poi spareggio e finale")
    void previsti() {
        Girone g = girone();
        assertThat(g.previsti(Risultati.soloEsito()))
                .extracting(IncontroPrevisto::numero)
                .containsExactly(1, 2, 3);
        Risultati chiaro = batte(g, batte(g, batte(g, Risultati.soloEsito(), A, B), A, C), B, C);
        assertThat(g.previsti(chiaro)).extracting(IncontroPrevisto::numero).containsExactly(1, 2, 3, 4);
        assertThat(g.previsti(chiaro).get(3).fase()).isEqualTo(Fase.FINALE);

        Risultati cerchio = batte(g, batte(g, batte(g, Risultati.soloEsito(), A, B), B, C), C, A);
        IncontroPrevisto s = g.previsti(cerchio).get(3);
        assertThat(s.fase()).isEqualTo(Fase.ELIMINATORIA);
        Risultati dopo = g.registra(cerchio, 4, s.latoA().partecipante().iscrizione());
        assertThat(g.previsti(dopo)).extracting(IncontroPrevisto::numero).containsExactly(1, 2, 3, 4, 5);
        assertThat(g.previsti(dopo).get(3)).isEqualTo(s);
        assertThat(g.previsti(dopo).get(4).fase()).isEqualTo(Fase.FINALE);
    }
}

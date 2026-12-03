package com.salagiochi;

import java.util.ArrayList;

/** Text of the Rules window, and which parts of the table it points out. No Android imports. */
final class Rules {
    static final class Part {
        final Game.Pile pile;
        final String label;

        Part(Game.Pile pile, String label) {
            this.pile = pile;
            this.label = label;
        }
    }

    private static String t(String en, String it) { return Game.t(en, it); }

    private static String cardControls() {
        return t("Tap a card to send it to the best place.\nDrag a card to choose the place yourself.\nUndo takes back your last moves.",
                "Tocca una carta per mandarla nel posto migliore.\nTrascina una carta per scegliere tu dove metterla.\nAnnulla toglie le ultime mosse.");
    }

    private static String meldControls() {
        return t("Tap the stock to draw.\nTap cards in your hand to select them, then press Meld.\nTo add to a meld, select the cards and tap that meld.\nTo discard, select one card and tap the discard pile.",
                "Tocca il mazzo per pescare.\nTocca le carte in mano per selezionarle, poi premi Cala.\nPer aggiungere a una combinazione, seleziona le carte e tocca la combinazione.\nPer scartare, seleziona una carta e tocca gli scarti.");
    }

    /** Goal, rules and controls for a menu tile. Lines are separated by newlines. */
    static String[] text(String tile) {
        switch (tile) {
            case "klondike": return new String[]{
                    t("Move every card to the four foundations, each suit from Ace to King.", "Porta tutte le carte sulle quattro basi, ogni seme dall'Asso al Re."),
                    t("Columns go down in alternating colors.\nOnly a King can go in an empty column.\nA face-up run can move together.\nThe stock can be turned over as the chosen difficulty allows.",
                            "Sulle colonne si scende alternando rosso e nero.\nSolo un Re può andare in una colonna vuota.\nUna sequenza scoperta si può spostare intera.\nIl mazzo si può rigirare secondo la difficoltà scelta."),
                    t("Tap the stock to turn up cards.\n", "Tocca il mazzo per scoprire le carte.\n") + cardControls()};
            case "freecell": return new String[]{
                    t("Move every card to the four foundations, each suit from Ace to King.", "Porta tutte le carte sulle quattro basi, ogni seme dall'Asso al Re."),
                    t("Columns go down in alternating colors.\nEach free cell holds one card.\nAny card can go in an empty column.\nHow many cards move at once depends on the free cells and empty columns.",
                            "Sulle colonne si scende alternando rosso e nero.\nOgni cella tiene una carta.\nUna colonna vuota accetta qualsiasi carta.\nQuante carte puoi spostare insieme dipende da celle e colonne libere."),
                    cardControls()};
            case "spider": return new String[]{
                    t("Build eight full runs from King to Ace in one suit. Each finished run leaves the table.", "Componi otto scale complete dal Re all'Asso dello stesso seme. Ogni scala finita lascia il tavolo."),
                    t("A card can go on any card one rank higher, in any suit.\nOnly cards of one suit in order move together.\nAny card can go in an empty column.\nThe stock deals one card to each column, and no column may be empty.",
                            "Una carta va su una di valore subito superiore, di qualsiasi seme.\nSi spostano insieme solo carte in ordine dello stesso seme.\nUna colonna vuota accetta qualsiasi carta.\nIl mazzo dà una carta a ogni colonna, e nessuna colonna può essere vuota."),
                    t("Tap the stock to deal.\n", "Tocca il mazzo per distribuire.\n") + cardControls()};
            case "pyramid": return new String[]{
                    t("Remove every card of the pyramid.", "Togli tutte le carte della piramide."),
                    t("Remove two uncovered cards that add up to 13.\nJack is 11, Queen is 12, Ace is 1.\nA King is 13 and leaves alone.\nThe top card of the waste can be used too.\nThe stock can be reused as the chosen difficulty allows.",
                            "Togli due carte scoperte che sommano 13.\nIl Fante vale 11, la Donna 12, l'Asso 1.\nIl Re vale 13 e si toglie da solo.\nSi può usare anche la prima carta degli scarti.\nIl mazzo si può riusare secondo la difficoltà scelta."),
                    t("Tap a card to select it, then tap its partner.\nTap a King to remove it.\nTap the stock for a new card.\nUndo takes back your last moves.",
                            "Tocca una carta per selezionarla, poi tocca la compagna.\nTocca un Re per toglierlo.\nTocca il mazzo per una nuova carta.\nAnnulla toglie le ultime mosse.")};
            case "tripeaks": return new String[]{
                    t("Clear all three peaks.", "Togli tutte e tre le cime."),
                    t("Take an uncovered card that is one higher or one lower than the top card of the waste.\nSuits do not matter.\nAce and King count as neighbors.\nThe stock can be reused as the chosen difficulty allows.",
                            "Prendi una carta scoperta di un valore sopra o sotto la prima carta degli scarti.\nIl seme non conta.\nAsso e Re sono vicini.\nIl mazzo si può riusare secondo la difficoltà scelta."),
                    t("Tap a card to take it.\nTap the stock for a new card.\nUndo takes back your last moves.", "Tocca una carta per prenderla.\nTocca il mazzo per una nuova carta.\nAnnulla toglie le ultime mosse.")};
            case "castle": return new String[]{
                    t("Move every card to the four foundations, each suit up to the King.", "Porta tutte le carte sulle quattro basi, ogni seme fino al Re."),
                    t("The Aces start on the foundations.\nColumns go down one rank at a time, in any suit.\nOnly the last card of a column moves.\nAny card can go in an empty column.\nFree cells, if your difficulty has them, hold one card each.",
                            "Gli Assi partono già sulle basi.\nSulle colonne si scende di un valore, con qualsiasi seme.\nSi sposta solo l'ultima carta di una colonna.\nUna colonna vuota accetta qualsiasi carta.\nLe celle, se la difficoltà le prevede, tengono una carta ciascuna."),
                    cardControls()};
            case "briscola": return new String[]{
                    t("Score more than 60 of the 120 points.", "Fai più di 60 dei 120 punti."),
                    t("Each player holds three cards. The card turned face up sets the trump suit.\nYou may play any card, and need not follow suit.\nThe highest trump wins the trick. With no trump, the highest card of the suit led wins.\nThe winner draws first and leads next.\nAce 11, Three 10, Re 4, Cavallo 3, Fante 2. Other cards score nothing and rank 7, 6, 5, 4, 2 below them.",
                            "Ogni giocatore tiene tre carte. La carta scoperta indica la briscola.\nPuoi giocare qualsiasi carta, senza rispondere al seme.\nVince la briscola più alta. Senza briscole, vince la carta più alta del seme giocato per primo.\nChi vince pesca per primo e gioca per primo.\nAsso 11, Tre 10, Re 4, Cavallo 3, Fante 2. Le altre carte non valgono punti e contano 7, 6, 5, 4, 2 in quest'ordine."),
                    t("Tap a card in your hand to play it.", "Tocca una carta della tua mano per giocarla.")};
            case "hearts": return new String[]{
                    t("Have the fewest points when someone reaches 100.", "Avere meno punti quando qualcuno arriva a 100."),
                    t("Before most hands, pass three cards. Every fourth hand has no pass.\nThe Two of clubs leads the first trick.\nFollow the suit led if you can. The highest card of that suit takes the trick.\nEach heart is 1 point. The Queen of spades is 13.\nNo penalty cards on the first trick, unless you hold nothing else.\nHearts cannot lead until one has been played, unless you hold only hearts.\nTake all 26 points and everyone else gets them instead.",
                            "Prima di quasi ogni mano passi tre carte. Ogni quarta mano non si passa.\nIl Due di fiori apre la prima presa.\nRispondi al seme se puoi. La carta più alta di quel seme prende.\nOgni cuori vale 1 punto. La Donna di picche vale 13.\nNiente carte di penalità alla prima presa, salvo non avere altro.\nNon si apre a cuori finché non ne è uscito uno, salvo avere solo cuori.\nChi prende tutti i 26 punti li fa prendere agli altri."),
                    t("Tap three cards to pass them.\nThen tap a card to play it.\nSort puts your hand in order by suit or by value: press it again for the other.", "Tocca tre carte per passarle.\nPoi tocca una carta per giocarla.\nOrdina mette le carte in mano per seme o per valore: premilo ancora per cambiare.")};
            case "scala40": return new String[]{
                    t("Avoid reaching 101 points. Close the round by getting rid of all your cards.", "Evita di arrivare a 101 punti. Chiudi la mano restando senza carte."),
                    t("Two decks and four jokers, 13 cards each.\nDraw one card from the stock or the discard pile, then finish by discarding.\nA meld is three or more cards: same rank in different suits, or a run in one suit. Ace goes low or high.\nEach meld may hold one joker.\nYour first melds must total at least 40 points.\nA card taken from the discard pile cannot be discarded that turn. Before opening, it must be used to open.\nWhen a round closes, the other player pays for the cards left in hand, or 100 without having opened.",
                            "Due mazzi e quattro jolly, 13 carte a testa.\nPesca una carta dal mazzo o dagli scarti, poi chiudi il turno scartando.\nUna combinazione ha tre o più carte: stesso valore con semi diversi, o scala dello stesso seme. L'Asso può stare in basso o in alto.\nOgni combinazione può avere un jolly.\nLe prime combinazioni devono fare almeno 40 punti.\nLa carta presa dagli scarti non si può scartare nello stesso turno. Prima di aprire va usata per aprire.\nA fine mano l'altro giocatore paga le carte rimaste, o 100 se non ha aperto."),
                    meldControls() + t("\nTap the discard pile to take its top card.\nBefore opening, tap one of your melds to take it back.\nTo swap a joker on the table, select the real card and tap that meld.\nSort puts your hand in order by suit or by value: press it again for the other.",
                            "\nTocca gli scarti per prendere la prima carta.\nPrima di aprire, tocca una tua combinazione per riprenderla.\nPer sostituire un jolly sul tavolo, seleziona la carta vera e tocca la combinazione.\nOrdina mette le carte in mano per seme o per valore: premilo ancora per cambiare.")};
            case "canasta": return new String[]{
                    t("Be first to 5000 points.", "Arriva per primo a 5000 punti."),
                    t("15 cards each, from two decks and four jokers. Twos and jokers are wild.\nDraw two cards, or take the whole discard pile, then discard one.\nA meld has three or more cards of one rank, at least two natural and at most three wild.\nA first meld needs 50 points, or 15, 90 or 120 depending on your score.\nTo take the pile you need natural cards matching its top card: two if the pile holds a wild card or you have not opened.\nA black Three on top blocks the pile. Red Threes are laid down and replaced at once.\nSeven cards make a canasta: 500 clean, 300 mixed.\nGoing out needs two canastas and scores 100, or 200 if you had no melds before that turn.\nWhen the stock is empty, play goes on while players take the pile. You must take it if its top card fits one of your melds. Otherwise tap the stock to end the round.",
                            "15 carte a testa, da due mazzi e quattro jolly. I Due e i jolly sono matte.\nPesca due carte, o prendi tutto il pozzo, poi scarta una carta.\nUna combinazione ha tre o più carte dello stesso valore, almeno due naturali e al massimo tre matte.\nLa prima calata richiede 50 punti, oppure 15, 90 o 120 secondo il punteggio.\nPer prendere il pozzo servono carte naturali uguali a quella in cima: due se il pozzo contiene una matta o se non hai aperto.\nUn Tre nero in cima blocca il pozzo. I Tre rossi si calano e si sostituiscono subito.\nSette carte fanno una canasta: 500 pulita, 300 sporca.\nPer chiudere servono due canaste e si guadagnano 100 punti, o 200 se prima di quel turno non avevi calato nulla.\nA mazzo finito si continua finché si prende il pozzo. Devi prenderlo se la carta in cima va su una tua combinazione. Altrimenti tocca il mazzo per chiudere la mano."),
                    meldControls() + t("\nTo take the pile, select the matching cards and tap the discard pile.\nBefore opening, tap one of your melds to take it back.\nSort puts your hand in order by suit or by value: press it again for the other.",
                            "\nPer prendere il pozzo, seleziona le carte uguali e tocca il pozzo.\nPrima di aprire, tocca una tua combinazione per riprenderla.\nOrdina mette le carte in mano per seme o per valore: premilo ancora per cambiare.")};
            case "burraco": return new String[]{
                    t("Be first to 2005 points. With 4 players, you and your partner score together.", "Arriva per primo a 2005 punti. In 4, tu e il tuo socio giocate insieme."),
                    t("11 cards each, from two decks and four jokers.\nDraw one card, or take the whole discard pile, then discard one.\nA meld is three or more cards: same rank, or a run in one suit.\nA meld holds at most one wild card, a joker or a Two.\nWhen your hand empties you take the pozzetto, 11 extra cards.\nSeven cards make a burraco: 200 clean, 100 dirty, or 150 semi-clean with seven natural cards plus a wild card at one end.\nTo close you need the pozzetto and a burraco. Closing scores 100.\nA team that never took its pozzetto loses 100.\nThe round also ends when the stock runs out.",
                            "11 carte a testa, da due mazzi e quattro jolly.\nPesca una carta, o prendi tutti gli scarti, poi scarta una carta.\nUna combinazione ha tre o più carte: stesso valore, o scala dello stesso seme.\nOgni combinazione può avere una sola matta, un jolly o un Due.\nQuando finisci le carte prendi il pozzetto, altre 11 carte.\nSette carte fanno un burraco: 200 pulito, 100 sporco, 150 semipulito con sette carte naturali più una matta in testa o in coda.\nPer chiudere servono il pozzetto e un burraco. Chiudere vale 100 punti.\nChi non ha preso il pozzetto perde 100 punti.\nLa mano finisce anche quando il mazzo termina."),
                    meldControls() + t("\nTap the discard pile to take all of it.\nWhen the stock is empty, tap it to end the round.\nSort puts your hand in order by suit or by value: press it again for the other.", "\nTocca gli scarti per prenderli tutti.\nQuando il mazzo è finito, toccalo per chiudere la mano.\nOrdina mette le carte in mano per seme o per valore: premilo ancora per cambiare.")};
            case "sudoku": return new String[]{
                    t("Fill every square so each row, column and 3 by 3 box holds the digits 1 to 9 once.", "Riempi tutte le caselle: ogni riga, colonna e riquadro 3 per 3 deve avere una volta i numeri da 1 a 9."),
                    t("Black digits are part of the puzzle and cannot change.\nYour digits are blue.\nA digit that repeats in a row, column or box turns red.\nEvery puzzle has one solution.",
                            "I numeri neri fanno parte del gioco e non si cambiano.\nI tuoi numeri sono blu.\nUn numero ripetuto in una riga, colonna o riquadro diventa rosso.\nOgni gioco ha una sola soluzione."),
                    t("Tap a square, then tap a digit.\nX erases the square.\nPress Notes to write small reminder digits in an empty square, and press it again to go back.\nUndo takes back your last digits.", "Tocca una casella, poi tocca un numero.\nX cancella la casella.\nPremi Note per scrivere piccoli promemoria in una casella vuota, e premilo di nuovo per tornare.\nAnnulla toglie gli ultimi numeri.")};
            case "fila": return new String[]{
                    t("Finish all ten stages.", "Completa tutti e dieci i livelli."),
                    t("Swap two neighbouring tiles to line up three or more alike.\nLines leave the table and new tiles fall in.\nEach stage asks for a number of certain tiles, shown under the board.\nThere is no timer, but moves are limited.\nRun out of moves and the stage simply starts again.\nA line of four leaves an arrow tile. When it goes, it clears its whole row or column.\nA line of five leaves a crown. Swap it with any tile to clear every tile of that kind.",
                            "Scambia due tessere vicine per mettere in fila tre o più uguali.\nLe file lasciano il tavolo e cadono nuove tessere.\nOgni livello chiede un numero di certe tessere, indicate sotto il tavolo.\nNon c'è tempo limite, ma le mosse sono contate.\nSe finisci le mosse, il livello ricomincia e basta.\nUna fila di quattro lascia una tessera con le frecce. Quando se ne va, porta via tutta la riga o la colonna.\nUna fila di cinque lascia una corona. Scambiala con una tessera qualsiasi per togliere tutte quelle uguali."),
                    t("Swipe a tile toward its neighbour.\nOr tap a tile, then tap its neighbour.", "Trascina una tessera verso quella vicina.\nOppure tocca una tessera e poi quella vicina.")};
            case "fiori": return new String[]{
                    t("Sort the flowers so every vase holds one colour.", "Ordina i fiori: ogni vaso deve avere un solo colore."),
                    t("A vase holds four flowers.\nOnly the top flowers of a vase move. Flowers alike on top move together.\nThey go into an empty vase, or onto a flower of the same colour.\nA finished vase turns green.\nEvery deal can be won.",
                            "Un vaso tiene quattro fiori.\nSi muovono solo i fiori in cima a un vaso. Quelli uguali in cima si muovono insieme.\nVanno in un vaso vuoto, o sopra un fiore dello stesso colore.\nUn vaso finito diventa verde.\nOgni partita si può vincere."),
                    t("Tap a vase, then tap the vase to move its top flowers to.\nTap the same vase again to let go.\nUndo takes back your last moves.", "Tocca un vaso, poi tocca il vaso dove spostare i fiori in cima.\nTocca di nuovo lo stesso vaso per lasciarlo.\nAnnulla toglie le ultime mosse.")};
            case "jigsaw": return new String[]{
                    t("Put every piece of the picture back in its place.", "Rimetti ogni pezzo della figura al suo posto."),
                    t("The picture is cut into pieces and mixed up.\nSwap two pieces to move them.\nA piece in its right place loses its dark edge and stays there.\nThere is no timer and no way to lose.",
                            "La figura è tagliata in pezzi e mescolata.\nScambia due pezzi per spostarli.\nUn pezzo al posto giusto perde il bordo scuro e resta lì.\nNon c'è tempo limite e non si può perdere."),
                    t("Drag a piece onto another to swap them.\nOr tap a piece, then tap another.\nHint shows where one piece goes.\nPicture shows the whole picture.\nUndo takes back your last swaps.", "Trascina un pezzo su un altro per scambiarli.\nOppure tocca un pezzo e poi un altro.\nAiuto mostra dove va un pezzo.\nFigura mostra la figura intera.\nAnnulla toglie gli ultimi scambi.")};
            case "colori": return new String[]{
                    t("Colour every numbered square to uncover the picture.", "Colora tutti i quadretti numerati per scoprire la figura."),
                    t("Each square shows the number of its colour.\nA square takes only its own colour.\nSquares for the colour in your hand look darker.\nA finished colour loses its number.\nEasy is a small drawing. Normal and Hard are a painting, or one of your photos, in many small squares.\nThere is no timer and no way to lose.",
                            "Ogni quadretto mostra il numero del suo colore.\nUn quadretto prende solo il suo colore.\nI quadretti del colore che hai in mano sono più scuri.\nUn colore finito perde il numero.\nFacile è un disegno piccolo. Normale e Difficile sono un quadro, o una tua foto, in tanti quadretti piccoli.\nNon c'è tempo limite e non si può perdere."),
                    t("Tap a colour under the picture to take it.\nTap a square to colour it, or slide your finger across many.\nOn a painting, press Zoom to bring the squares close and read their numbers. Press it again to see the whole picture.\nWhen it is close, slide from a darker square to colour. Slide from anywhere else to move the picture.\nTwo fingers also zoom and move it.\nOn a painting, Picture shows it finished.\nHint shows a square for your colour.", "Tocca un colore sotto la figura per prenderlo.\nTocca un quadretto per colorarlo, o fai scorrere il dito su tanti.\nIn un quadro, premi Zoom per avvicinare i quadretti e leggere i numeri. Premilo di nuovo per vedere tutta la figura.\nQuando è vicino, scorri partendo da un quadretto più scuro per colorare. Scorri da un altro punto per spostare la figura.\nAnche due dita avvicinano e spostano.\nIn un quadro, Figura lo mostra finito.\nAiuto mostra un quadretto per il tuo colore.")};
            case "dipingi": return new String[]{
                    t("Colour every numbered area to finish the picture.", "Colora tutte le zone numerate per finire la figura."),
                    t("The picture is a drawing, a painting or one of your photos, cut into areas.\nEach area shows the number of its colour.\nAn area takes only its own colour.\nAreas for the colour in your hand look darker.\nSmall areas show their number only when the picture is close.\nA finished colour loses its number.\nThere is no timer and no way to lose.",
                            "La figura è un disegno, un quadro o una tua foto, divisa in zone.\nOgni zona mostra il numero del suo colore.\nUna zona prende solo il suo colore.\nLe zone del colore che hai in mano sono più scure.\nLe zone piccole mostrano il numero solo quando la figura è vicina.\nUn colore finito perde il numero.\nNon c'è tempo limite e non si può perdere."),
                    t("Tap a colour under the picture to take it.\nTap an area to colour it.\nPress Zoom to bring the picture close. Press it again to see all of it.\nWhen it is close, slide your finger to move the picture.\nTwo fingers also zoom and move it.\nPicture shows the finished picture.\nHint shows an area for your colour.", "Tocca un colore sotto la figura per prenderlo.\nTocca una zona per colorarla.\nPremi Zoom per avvicinare la figura. Premilo di nuovo per vederla tutta.\nQuando è vicina, scorri il dito per spostare la figura.\nAnche due dita avvicinano e spostano.\nFigura mostra la figura finita.\nAiuto mostra una zona per il tuo colore.")};
            case "tris": return new String[]{
                    t("Clear every tile from the table.", "Togli tutte le tessere dal tavolo."),
                    t("Only tiles with nothing on top can be tapped. Covered tiles look darker.\nA tapped tile goes to the tray.\nThree alike leave the tray.\nIf the tray fills with seven tiles and no three match, you lose.\nEvery deal can be won.",
                            "Si possono toccare solo le tessere senza nulla sopra. Quelle coperte sono più scure.\nLa tessera toccata va nel vassoio.\nTre uguali lasciano il vassoio.\nSe il vassoio si riempie con sette tessere e nessun tris, hai perso.\nOgni partita si può vincere."),
                    t("Tap a tile to send it to the tray.\nOn Easy and Normal, Undo takes back your last moves.", "Tocca una tessera per mandarla nel vassoio.\nA Facile e Normale, Annulla toglie le ultime mosse.")};
            case "scopa": return new String[]{
                    t("Be first to 11 points.",
                            "Arriva per primo a 11 punti."),
                    t("Three cards each and four on the table. When the hands are empty, three more are dealt.\nPlay one card. It takes a table card of the same value, or several that add up to it.\nIf a card of the same value is there, you must take that one and not a sum.\nA card that takes nothing stays on the table.\nFante counts 8, Cavallo 9, Re 10.\nClearing the table is a scopa, worth 1 point. The last card of the round cannot make one.\nAt the end, cards left on the table go to whoever took last.\nOne point each for: most cards, most coins, the Seven of coins, and the best primiera.\nPrimiera: your best card in each suit. Seven counts 21, Six 18, Ace 16, Five 15, Four 14, Three 13, Two 12, the others 10.",
                            "Tre carte a testa e quattro in tavola. Finite le carte in mano, se ne danno altre tre.\nGioca una carta. Prende una carta in tavola dello stesso valore, o più carte che sommate danno quel valore.\nSe c'è una carta dello stesso valore, devi prendere quella e non una somma.\nUna carta che non prende nulla resta in tavola.\nIl Fante vale 8, il Cavallo 9, il Re 10.\nChi pulisce il tavolo fa scopa, 1 punto. L'ultima carta della mano non può fare scopa.\nAlla fine, le carte rimaste in tavola vanno a chi ha preso per ultimo.\nUn punto ciascuno per: più carte, più denari, il Sette di denari e la primiera migliore.\nPrimiera: la tua carta migliore di ogni seme. Il Sette vale 21, il Sei 18, l'Asso 16, il Cinque 15, il Quattro 14, il Tre 13, il Due 12, le altre 10."),
                    t("Tap a card in your hand to play it. It takes the best cards by itself.\nTo choose what to take, tap the table cards first, then your card.",
                            "Tocca una carta della tua mano per giocarla. Prende da sola le carte migliori.\nPer scegliere tu cosa prendere, tocca prima le carte in tavola, poi la tua carta.")};
            case "machiavelli": return new String[]{
                    t("Be first to get rid of all your cards.",
                            "Resta per primo senza carte."),
                    t("Two decks without jokers, 13 cards each.\nA group is three or more cards: same rank in different suits, or a run in one suit. Ace goes low or high.\nOn your turn, lay groups from your hand and add cards to any group on the table.\nYour first group must come from your hand alone. After that you may take groups apart and rebuild them.\nWhen your turn ends, every group on the table must be valid and no card may be left over.\nIf you played no card from your hand, you draw one.\nA group marked with ? is not valid yet.",
                            "Due mazzi senza jolly, 13 carte a testa.\nUna combinazione ha tre o più carte: stesso valore con semi diversi, o scala dello stesso seme. L'Asso può stare in basso o in alto.\nNel tuo turno cali combinazioni dalla mano e attacchi carte a qualsiasi combinazione in tavola.\nLa prima combinazione deve venire solo dalla tua mano. Dopo puoi smontare le combinazioni e rifarle.\nA fine turno ogni combinazione in tavola deve essere valida e non deve avanzare nessuna carta.\nSe non hai giocato carte dalla mano, ne peschi una.\nUna combinazione segnata con ? non è ancora valida."),
                    t("Tap cards in your hand to select them, then press Meld to lay them as a new group.\nTo add cards to a group, select them and tap the group.\nTap a card on the table to lift it. It waits in the row above your hand, where you can select it too.\nTap the stock to end your turn. With no card played, that draws a card.\nIf the table is not valid when you tap the stock, it goes back to how it was when your turn began.\nSort puts your hand in order by suit or by value: press it again for the other.",
                            "Tocca le carte in mano per selezionarle, poi premi Cala per metterle giù come nuova combinazione.\nPer attaccare carte a una combinazione, selezionale e tocca la combinazione.\nTocca una carta in tavola per sollevarla. Aspetta nella fila sopra la tua mano, dove puoi selezionarla.\nTocca il mazzo per finire il turno. Se non hai giocato carte, così ne peschi una.\nSe il tavolo non è valido quando tocchi il mazzo, torna com'era a inizio turno.\nOrdina mette le carte in mano per seme o per valore: premilo ancora per cambiare.")};
            case "pinnacola": return new String[]{
                    t("Be first to 1000 points.",
                            "Arriva per primo a 1000 punti."),
                    t("Two decks and four jokers, 13 cards each.\nDraw one card from the stock, or take a discard, then finish by discarding.\nThe discards lie in a row. You may take any of them with all the cards thrown after it, but that card must go on the table at once.\nA meld is three or more cards: same rank in different suits, or a run in one suit. Each meld may hold one joker.\nA pinnacola is a run of seven or more with no joker: its cards score double.\nA poker is four of a kind with no joker: 40 extra points for Twos to Fives, 80 for Sixes to Kings, 120 for Aces.\nTo go out you need a pinnacola and a poker on the table, and you must discard your last card. Going out scores 100.\nCards score for you on the table and against you in your hand: joker 25, Ace 15, Six to King 10, Two to Five 5.\nThe round also ends when the stock runs out.",
                            "Due mazzi e quattro jolly, 13 carte a testa.\nPesca una carta dal mazzo, o prendi uno scarto, poi chiudi il turno scartando.\nGli scarti stanno in fila. Puoi prenderne uno qualsiasi con tutte le carte scartate dopo, ma quella carta va calata subito.\nUna combinazione ha tre o più carte: stesso valore con semi diversi, o scala dello stesso seme. Ogni combinazione può avere un jolly.\nLa pinnacola è una scala di sette o più carte senza jolly: le sue carte valgono doppio.\nIl poker sono quattro carte uguali senza jolly: 40 punti in più dal Due al Cinque, 80 dal Sei al Re, 120 per gli Assi.\nPer chiudere servono una pinnacola e un poker in tavola, e devi scartare l'ultima carta. Chiudere vale 100 punti.\nLe carte valgono a favore in tavola e contro in mano: jolly 25, Asso 15, dal Sei al Re 10, dal Due al Cinque 5.\nLa mano finisce anche quando il mazzo termina."),
                    t("Tap the stock to draw.\nTap cards in your hand to select them, then press Meld.\nTo add to one of your melds, select the cards and tap that meld.\nTo discard, select one card and tap the discards.\nTap a discard to take it with the cards after it. The game lays it down for you.\nTo swap a joker in one of your melds, select the real card and tap that meld.\nWhen the stock is empty, tap it to end the round.\nSort puts your hand in order by suit or by value: press it again for the other.",
                            "Tocca il mazzo per pescare.\nTocca le carte in mano per selezionarle, poi premi Cala.\nPer attaccare a una tua combinazione, seleziona le carte e tocca la combinazione.\nPer scartare, seleziona una carta e tocca gli scarti.\nTocca uno scarto per prenderlo con le carte dopo. Il gioco lo cala per te.\nPer sostituire un jolly in una tua combinazione, seleziona la carta vera e tocca la combinazione.\nQuando il mazzo è finito, toccalo per chiudere la mano.\nOrdina mette le carte in mano per seme o per valore: premilo ancora per cambiare.")};
            case "dama": return new String[]{
                    t("Take all the computer's pieces, or leave it with no move.",
                            "Mangia tutte le pedine del computer, o lascialo senza mosse."),
                    t("You play the white pieces and move first.\nA man moves one square diagonally forward.\nA man that reaches the far row becomes a king, shown as a crown. A king moves one square diagonally, forward or back.\nYou take a piece by jumping over it to the empty square behind. Several jumps can follow in one move.\nTaking is compulsory. You must make the move that takes the most pieces.\nA man takes only forward, and cannot take a king.\nWith the same number of pieces, a king must take before a man.\nForty moves with only kings moving and nothing taken is a draw.",
                            "Hai le pedine bianche e muovi per prima.\nLa pedina muove di una casella in diagonale, in avanti.\nLa pedina che arriva all'ultima riga diventa dama, disegnata come una corona. La dama muove di una casella in diagonale, avanti o indietro.\nSi mangia saltando un pezzo per finire nella casella vuota dietro. In una mossa possono seguire più salti.\nMangiare è obbligatorio. Devi fare la mossa che mangia più pezzi.\nLa pedina mangia solo in avanti, e non può mangiare la dama.\nA parità di pezzi, la dama deve mangiare prima della pedina.\nQuaranta mosse di sole dame senza prese sono pareggio."),
                    t("Tap one of your pieces, then tap a ringed square to move there.\nFor several jumps, tap the square where the piece ends.",
                            "Tocca una tua pedina, poi tocca una casella cerchiata per andarci.\nPer più salti, tocca la casella dove la pedina finisce.")};
            case "quattro": return new String[]{
                    t("Line up four of your pieces before the computer does.",
                            "Metti in fila quattro delle tue pedine prima del computer."),
                    t("You are red and move first.\nA piece falls to the lowest empty square of its column.\nA line can run across, down or diagonally.\nThe board has seven columns and six rows.\nIf the board fills with no line, the game is a draw.",
                            "Sei il rosso e cominci tu.\nUna pedina cade nella casella libera più bassa della colonna.\nLa fila può essere orizzontale, verticale o diagonale.\nIl tavolo ha sette colonne e sei righe.\nSe il tavolo si riempie senza file, è pareggio."),
                    t("Tap a column to drop a piece in it.",
                            "Tocca una colonna per farci cadere una pedina.")};
            case "cinque": return new String[]{
                    t("Line up five of your pieces before the computer does.",
                            "Metti in fila cinque delle tue pedine prima del computer."),
                    t("You are red and move first.\nA piece falls to the lowest empty square of its column.\nA line can run across, down or diagonally.\nThe board has nine columns and seven rows.\nIf the board fills with no line, the game is a draw.",
                            "Sei il rosso e cominci tu.\nUna pedina cade nella casella libera più bassa della colonna.\nLa fila può essere orizzontale, verticale o diagonale.\nIl tavolo ha nove colonne e sette righe.\nSe il tavolo si riempie senza file, è pareggio."),
                    t("Tap a column to drop a piece in it.",
                            "Tocca una colonna per farci cadere una pedina.")};
            case "mahjong": return new String[]{
                    t("Clear every tile from the table.",
                            "Togli tutte le tessere dal tavolo."),
                    t("The 144 tiles lie in layers, in the classic turtle shape.\nA tile is free when nothing lies on it and it can slide out along the turtle: to the left or right with the phone on its side, up or down with the phone upright. Blocked tiles look darker.\nTake away two free tiles that show the same picture in the same colour.\nEvery deal can be finished, but a wrong pair can block it.\nIf no pair is left, Shuffle mixes the tiles that remain.",
                            "Le 144 tessere sono a strati, nella classica forma a tartaruga.\nUna tessera è libera se non ha nulla sopra e può scivolare via lungo la tartaruga: a sinistra o a destra con il telefono di lato, in su o in giù con il telefono dritto. Quelle bloccate sono più scure.\nTogli due tessere libere con la stessa figura dello stesso colore.\nOgni partita si può finire, ma una coppia sbagliata può bloccarla.\nSe non restano coppie, Mescola rimescola le tessere rimaste."),
                    t("Tap a free tile, then tap its twin.\nTap the chosen tile again to let it go.\nUndo takes back your last pairs.",
                            "Tocca una tessera libera, poi tocca la sua gemella.\nTocca di nuovo la tessera scelta per lasciarla.\nAnnulla toglie le ultime coppie.")};
            case "memory": return new String[]{
                    t("Find all the pairs.",
                            "Trova tutte le coppie."),
                    t("All tiles start face down.\nTurn two tiles. If they are alike they stay face up.\nIf they differ they turn back, so remember where they were.\nOn Hard some shapes come in two colours: a pair must match in both.\nThere is no timer and no way to lose.",
                            "Tutte le tessere partono coperte.\nGira due tessere. Se sono uguali restano scoperte.\nSe sono diverse si rigirano: ricorda dov'erano.\nA Difficile alcune figure hanno due colori: la coppia deve avere anche lo stesso colore.\nNon c'è tempo limite e non si può perdere."),
                    t("Tap a tile to turn it.",
                            "Tocca una tessera per girarla.")};
            case "doppio": return new String[]{
                    t("Make a tile with the number of your difficulty: 512, 1024 or 2048.",
                            "Crea una tessera con il numero della tua difficoltà: 512, 1024 o 2048."),
                    t("Every move slides all tiles as far as they go in one direction.\nTwo tiles with the same number that meet become one tile with their sum.\nAfter each move a new 2 or 4 appears.\nThe game is lost when the board is full and nothing can join.",
                            "Ogni mossa fa scorrere tutte le tessere fino in fondo in una direzione.\nDue tessere con lo stesso numero che si incontrano diventano una sola con la somma.\nDopo ogni mossa compare un nuovo 2 o 4.\nHai perso quando il tavolo è pieno e niente si può unire."),
                    t("Swipe on the board, or tap an arrow under it.\nUndo takes back your last moves.",
                            "Scorri il dito sul tavolo, o tocca una freccia sotto.\nAnnulla toglie le ultime mosse.")};
            case "parola": return new String[]{
                    t("Find the hidden five-letter word.",
                            "Trova la parola nascosta di cinque lettere."),
                    t("Write a five-letter word and press OK. Only real words are accepted.\nA green letter is in the right place.\nA gold letter is in the word, but in another place.\nA grey letter is not in the word.\nA letter that is twice in your word is coloured twice only if the hidden word has it twice.\nThe keyboard keeps the colours of the letters you have tried.",
                            "Scrivi una parola di cinque lettere e premi OK. Valgono solo parole vere.\nUna lettera verde è al posto giusto.\nUna lettera dorata c'è nella parola, ma in un altro posto.\nUna lettera grigia non c'è nella parola.\nUna lettera che scrivi due volte si colora due volte solo se la parola nascosta la contiene due volte.\nLa tastiera tiene i colori delle lettere già provate."),
                    t("Tap letters to write.\nThe arrow erases the last letter.\nOK enters the row.\nHint shows the next letter of the word.",
                            "Tocca le lettere per scrivere.\nLa freccia cancella l'ultima lettera.\nOK conferma la riga.\nAiuto mostra la prossima lettera della parola.")};
            case "cruciverba": return new String[]{
                    t("Fill every white square with the right letters.",
                            "Riempi tutte le caselle bianche con le lettere giuste."),
                    t("Each word has a numbered clue. The clue of the chosen word shows above the board.\nWords read across or down, and share letters where they cross.\nThe number after a clue is the length of the word.\nWrong letters turn red: at once on Easy, when the word is full on Normal, when the grid is full on Hard.\nAccents are left out.\nThe English clues are definitions from Wiktionary, under the CC BY-SA 4.0 licence.",
                            "Ogni parola ha una definizione numerata. Quella della parola scelta appare sopra il tavolo.\nLe parole si leggono in orizzontale o in verticale, e condividono le lettere dove si incrociano.\nIl numero dopo la definizione è la lunghezza della parola.\nLe lettere sbagliate diventano rosse: subito a Facile, a parola finita a Normale, a schema pieno a Difficile.\nGli accenti non si scrivono.\nLe definizioni italiane vengono dalla raccolta mii-llm/cruciverba, pubblicata su Hugging Face."),
                    t("Tap a square to choose its word and read the clue.\nTap the same square again to switch between across and down.\nTap letters to write. The arrow erases.\nClues lists every clue by its number.\nHint shows the letter for the chosen square.",
                            "Tocca una casella per scegliere la parola e leggere la definizione.\nTocca di nuovo la stessa casella per passare da orizzontale a verticale.\nTocca le lettere per scrivere. La freccia cancella.\nDefinizioni elenca tutte le definizioni con il loro numero.\nAiuto mostra la lettera della casella scelta.")};
            default: return new String[]{
                    t("Open every square that has no mine.", "Apri tutte le caselle senza mine."),
                    t("Your first square is always safe.\nA number shows how many mines touch that square, counting diagonals.\nA blank square opens its neighbors by itself.\nOpen a mine and the game is lost.",
                            "La prima casella è sempre sicura.\nUn numero dice quante mine toccano la casella, contando le diagonali.\nUna casella vuota apre da sola quelle vicine.\nSe apri una mina hai perso."),
                    t("Tap a square to open it.\nPress Flag to switch to flagging, then tap squares to mark mines.\nPress Flag again to go back to opening.\nA flagged square does not open.\nTap an opened number with all its flags placed to open the squares around it. A wrong flag can lose the game.",
                            "Tocca una casella per aprirla.\nPremi Bandiera per passare alle bandiere, poi tocca le caselle per segnare le mine.\nPremi di nuovo Bandiera per tornare ad aprire.\nUna casella con la bandiera non si apre.\nTocca un numero aperto con tutte le sue bandiere per aprire le caselle intorno. Una bandiera sbagliata può farti perdere.")};
        }
    }

    private static void add(ArrayList<Part> out, Game.Pile p, String label) { if (p.x >= 0) out.add(new Part(p, label)); }

    /** Parts of the table to number on the picture. */
    static ArrayList<Part> parts(Game g) {
        ArrayList<Part> out = new ArrayList<>();
        String stock = t("Stock", "Mazzo"), waste = t("Waste", "Scarti"), foundations = t("Foundations", "Basi"), columns = t("Columns", "Colonne"), cells = t("Free cells", "Celle");
        String hand = t("Your hand", "La tua mano"), yours = t("Your melds", "Le tue combinazioni"), theirs = t("Computer's melds", "Combinazioni del computer"), computer = t("Computer's hand", "Mano del computer"), discard = t("Discard pile", "Scarti");
        if (g instanceof Klondike) {
            Klondike k = (Klondike) g;
            add(out, k.stock, stock);
            add(out, k.waste, waste);
            add(out, k.found[0], foundations);
            add(out, k.tab[3], columns);
        } else if (g instanceof FreeCell) {
            FreeCell f = (FreeCell) g;
            add(out, f.cells[0], cells);
            add(out, f.found[0], foundations);
            add(out, f.tab[3], columns);
        } else if (g instanceof Spider) {
            Spider s = (Spider) g;
            add(out, s.found[0], t("Finished runs", "Scale finite"));
            add(out, s.stock, stock);
            add(out, s.tab[4], columns);
        } else if (g instanceof Pyramid) {
            Pyramid p = (Pyramid) g;
            add(out, p.cells[0], t("Pyramid", "Piramide"));
            add(out, p.stock, stock);
            add(out, p.waste, waste);
            add(out, p.discard, t("Removed cards", "Carte tolte"));
        } else if (g instanceof TriPeaks) {
            TriPeaks p = (TriPeaks) g;
            add(out, p.cells[1], t("Peaks", "Cime"));
            add(out, p.stock, stock);
            add(out, p.waste, waste);
        } else if (g instanceof Castle) {
            Castle c = (Castle) g;
            add(out, c.cells[0], cells);
            add(out, c.found[0], foundations);
            add(out, c.tab[3], columns);
        } else if (g instanceof Briscola) {
            Briscola b = (Briscola) g;
            add(out, b.aiHand, computer);
            add(out, b.stock, stock);
            add(out, b.trump, t("Trump card", "Briscola"));
            add(out, b.aiPlay, t("Computer's card", "Carta del computer"));
            add(out, b.myPlay, t("Your card", "La tua carta"));
            add(out, b.hand, hand);
        } else if (g instanceof Hearts) {
            Hearts h = (Hearts) g;
            add(out, h.h[0], hand);
            add(out, h.tr[0], t("Your card in the trick", "La tua carta nella presa"));
            add(out, h.tr[2], t("Cards played by the others", "Carte degli altri"));
        } else if (g instanceof Scala) {
            Scala s = (Scala) g;
            add(out, s.aiHand, computer);
            add(out, s.stock, stock);
            add(out, s.discard, discard);
            add(out, s.aiMelds[0], theirs);
            add(out, s.myMelds[0], yours);
            add(out, s.hand, hand);
        } else if (g instanceof Canasta) {
            Canasta c = (Canasta) g;
            add(out, c.aiHand, computer);
            add(out, c.stock, stock);
            add(out, c.discard, t("Discard pile (pozzo)", "Pozzo"));
            add(out, c.melds[1][0], theirs);
            add(out, c.melds[0][0], yours);
            add(out, c.hand, hand);
        } else if (g instanceof Burraco) {
            Burraco b = (Burraco) g;
            add(out, b.stock, stock);
            add(out, b.discard, discard);
            add(out, b.melds[1][0], t("Opponents' melds", "Combinazioni avversarie"));
            add(out, b.melds[0][0], yours);
            add(out, b.hand, hand);
        } else if (g instanceof Sudoku) {
            Sudoku s = (Sudoku) g;
            add(out, s.cell[40], t("Puzzle squares", "Caselle del gioco"));
            add(out, s.key[0], t("Digits", "Numeri"));
            add(out, s.key[9], t("Erase", "Cancella"));
        } else if (g instanceof Fila) {
            Fila f = (Fila) g;
            add(out, f.cell[24], t("Tiles", "Tessere"));
            add(out, f.goal[0], t("Tiles still to collect", "Tessere ancora da prendere"));
        } else if (g instanceof Tris) {
            Tris s = (Tris) g;
            add(out, s.board[s.board.length - 1], t("Tiles", "Tessere"));
            add(out, s.tray[3], t("Tray", "Vassoio"));
        } else if (g instanceof Fiori) {
            Fiori f = (Fiori) g;
            add(out, f.cell[0], t("Vases with flowers", "Vasi con i fiori"));
            add(out, f.cell[f.cell.length - 1], t("Empty vases", "Vasi vuoti"));
        } else if (g instanceof Jigsaw) {
            add(out, ((Jigsaw) g).cell[0], t("Pieces", "Pezzi"));
        } else if (g instanceof Colori) {
            Colori c = (Colori) g;
            if (!c.areas) add(out, c.cell[c.across() / 2], t("Squares to colour", "Quadretti da colorare"));
            add(out, c.crayon[2], t("Colours", "Colori"));
        } else if (g instanceof Scopa) {
            Scopa s = (Scopa) g;
            add(out, s.aiHand, computer);
            add(out, s.stock, stock);
            add(out, s.table, t("Cards on the table", "Carte in tavola"));
            add(out, s.hand, hand);
        } else if (g instanceof Machiavelli) {
            Machiavelli m = (Machiavelli) g;
            add(out, m.aiHand, computer);
            add(out, m.stock, t("Stock: tap to end your turn", "Mazzo: tocca per finire il turno"));
            add(out, m.melds[0], t("Groups on the table", "Combinazioni in tavola"));
            add(out, m.bench, t("Cards lifted from the table", "Carte sollevate dal tavolo"));
            add(out, m.hand, hand);
        } else if (g instanceof Pinnacola) {
            Pinnacola p = (Pinnacola) g;
            add(out, p.stock, stock);
            add(out, p.discard, discard);
            add(out, p.melds[1][0], theirs);
            add(out, p.melds[0][0], yours);
            add(out, p.hand, hand);
        } else if (g instanceof Dama) {
            Dama d = (Dama) g;
            add(out, d.cell[0], t("Computer's pieces", "Pedine del computer"));
            add(out, d.cell[41], t("Your pieces", "Le tue pedine"));
        } else if (g instanceof InFila) {
            InFila f = (InFila) g;
            add(out, f.cell[f.across / 2], t("Columns: tap to drop a piece", "Colonne: tocca per mettere una pedina"));
        } else if (g instanceof Mahjong) {
            Mahjong m = (Mahjong) g;
            add(out, m.cell[m.cell.length - 1], t("Tiles", "Tessere"));
        } else if (g instanceof Memory) {
            add(out, ((Memory) g).cell[0], t("Tiles: tap to turn", "Tessere: tocca per girare"));
        } else if (g instanceof Doppio) {
            Doppio d = (Doppio) g;
            add(out, d.cell[5], t("Numbers", "Numeri"));
            add(out, d.key[0], t("Arrows", "Frecce"));
        } else if (g instanceof Parola) {
            Parola p = (Parola) g;
            add(out, p.cell[2], t("Your tries", "I tuoi tentativi"));
            add(out, p.keys.get(0), t("Letters", "Lettere"));
        } else if (g instanceof Cruciverba) {
            Cruciverba c = (Cruciverba) g;
            for (Game.Pile p : c.cell)
                if (p.c[0] != 0) {
                    add(out, p, t("Squares to fill", "Caselle da riempire"));
                    break;
                }
            add(out, c.keys.get(0), t("Letters", "Lettere"));
        } else if (g instanceof Minesweeper) {
            Minesweeper m = (Minesweeper) g;
            add(out, m.cell[m.across / 2], t("Squares: tap to open", "Caselle: tocca per aprire"));
        }
        return out;
    }
}

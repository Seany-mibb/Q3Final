import java.util.*;

public class CardGame {

    private ArrayList<Card> deck;
    private ArrayList<Card>[] players;

    private int currentPlayer;
    private int roundRank;
    private String lastAction;
    private ArrayList<Card> pile;
    private ArrayList<Card> lastPlayedCards;
    private int lastPlayer;
    private int lastPlayedRank;
    private boolean bsCallable;
    private int pendingWinner = -1;

    private static final int AI_PLAYER = 2; // player 3 is the AI
    private Random random = new Random();

    public CardGame() {
        pile = new ArrayList<>();
        lastPlayedCards = new ArrayList<>();
        lastPlayer = -1;

        deck = new ArrayList<>();
        players = new ArrayList[3];

        for (int i = 0; i < 3; i++)
            players[i] = new ArrayList<>();

        buildDeck();
        shuffle();
        deal();

        currentPlayer = 0;
        roundRank = 1;
        lastAction = "None";
        bsCallable = false;
        pendingWinner = -1;
    }

    private void buildDeck() {
        String[] suits = {"H","D","C","S"};
        for (String s : suits)
            for (int r = 1; r <= 13; r++)
                deck.add(new Card(r, s));
    }

    public void shuffle() {
        Collections.shuffle(deck);
    }

    private void deal() {
        for (int i = 0; i < deck.size(); i++)
            players[i % 3].add(deck.get(i));
        for (ArrayList<Card> hand : players)
            Collections.sort(hand);
    }

    public ArrayList<Card> getCurrentHand() {
        return players[currentPlayer];
    }

    public int getCurrentPlayer() {
        return currentPlayer;
    }

    public boolean isAITurn() {
        return currentPlayer == AI_PLAYER;
    }

    public String getRoundString() {
        switch (roundRank) {
            case 1: return "Aces";
            case 11: return "Jacks";
            case 12: return "Queens";
            case 13: return "Kings";
            default: return roundRank + "s";
        }
    }

    public String getLastAction() { return lastAction; }

    public String checkWinner() {
        if (pendingWinner != -1 && players[pendingWinner].isEmpty())
            return "Player " + (pendingWinner + 1) + " wins!";
        return null;
    }

    public String confirmNoBSAndCheckWinner() {
        if (pendingWinner != -1 && players[pendingWinner].isEmpty()) {
            return "Player " + (pendingWinner + 1) + " wins!";
        }
        pendingWinner = -1;
        return null;
    }

    public String cheatCheckWinner() {
        int min = Integer.MAX_VALUE;
        for (int i = 0; i < 3; i++)
            if (players[i].size() < min)
                min = players[i].size();

        ArrayList<Integer> winners = new ArrayList<>();
        for (int i = 0; i < 3; i++)
            if (players[i].size() == min)
                winners.add(i + 1);

        if (winners.size() == 1)
            return "Player " + winners.get(0) + " wins!";

        StringBuilder sb = new StringBuilder("Players ");
        for (int i = 0; i < winners.size(); i++) {
            sb.append(winners.get(i));
            if (i < winners.size() - 1) sb.append(" and ");
        }
        sb.append(" tied for 1st!");
        return sb.toString();
    }

    public int getPlayerCardCount(int player) {
        return players[player].size();
    }

    public String aiDecideBS() {
        if (!bsCallable) return null;
        int cardsOfRank = 0;
        for (Card c : players[AI_PLAYER])
            if (c.getRank() == lastPlayedRank)
                cardsOfRank++;

        // The more cards of that rank AI holds, the less likely opponent had them
        // Also more likely to call BS if pile is big (reward is high)
        double bsChance = 0.05 + (cardsOfRank * 0.08) + (pile.size() * 0.01);
        bsChance = Math.min(bsChance, 0.40);

        if (random.nextDouble() < bsChance) {
            return callBS();
        }
        return null;
    }

    // AI takes its turn: plays cards and returns action description
    public String aiPlay() {
        ArrayList<Card> hand = players[AI_PLAYER];

        // Find cards matching the round rank
        ArrayList<Card> matching = new ArrayList<>();
        for (Card c : hand)
            if (c.getRank() == roundRank)
                matching.add(c);

        ArrayList<Card> toPlay = new ArrayList<>();

        if (!matching.isEmpty()) {
            // Play 1–all matching cards (honest play)
            int count = 1 + random.nextInt(matching.size());
            for (int i = 0; i < count; i++)
                toPlay.add(matching.get(i));
        } else {
            // Bluff: pick 1–4 random cards
            Collections.shuffle(hand);
            int count = Math.min(1 + random.nextInt(4), hand.size());
            for (int i = 0; i < count; i++)
                toPlay.add(hand.get(i));
        }

        int claimedAmount = toPlay.size();

        lastPlayedCards.clear();
        lastPlayedCards.addAll(toPlay);

        for (Card c : toPlay) c.clearSelection();

        pile.addAll(toPlay);
        hand.removeAll(toPlay);

        lastPlayer = AI_PLAYER;
        lastPlayedRank = roundRank;
        bsCallable = true;

        if (hand.isEmpty())
            pendingWinner = AI_PLAYER;

        lastAction = "Player 3 played " + claimedAmount + " " + getRoundString();

        advanceTurn();
        return lastAction;
    }

    public void playSelectedCards(int claimedAmount) {
        ArrayList<Card> hand = players[currentPlayer];
        ArrayList<Card> selected = new ArrayList<>();

        for (Card c : hand)
            if (c.isSelected())
                selected.add(c);

        if (selected.size() != claimedAmount) return;

        lastPlayedCards.clear();
        lastPlayedCards.addAll(selected);

        for (Card c : selected) c.clearSelection();

        pile.addAll(selected);
        hand.removeAll(selected);

        for (Card c : hand) c.clearSelection();

        lastPlayer = currentPlayer;
        lastPlayedRank = roundRank;
        bsCallable = true;

        // Flag as pending winner if hand is now empty — win isn't confirmed until BS window passes
        if (hand.isEmpty())
            pendingWinner = currentPlayer;

        lastAction = "Player " + (currentPlayer + 1)
                + " played " + claimedAmount + " " + getRoundString();

        advanceTurn();
    }

    private void advanceTurn() {
        currentPlayer = (currentPlayer + 1) % 3;
        roundRank++;
        if (roundRank > 13) roundRank = 1;
    }

    public ArrayList<Card> getPile() { return pile; }
    public boolean isBsCallable() { return bsCallable; }

    public String callBS() {
        if (!bsCallable || lastPlayedCards.isEmpty())
            return "No play to challenge.";

        boolean lie = false;
        for (Card c : lastPlayedCards)
            if (c.getRank() != lastPlayedRank) { lie = true; break; }

        String result;
        if (lie) {
            players[lastPlayer].addAll(pile);
            result = "BS correct! Player " + (lastPlayer+1) + " takes pile.";
            pendingWinner = -1;
        } else {
            players[currentPlayer].addAll(pile);
            result = "Wrong BS! Player " + (currentPlayer+1) + " takes pile.";
        }

        lastAction = result;

        pile.clear();
        lastPlayedCards.clear();
        bsCallable = false;
        sortAllHands();
        advanceTurn();
        return result;
    }

    private void sortAllHands() {
        for (ArrayList<Card> h : players)
            java.util.Collections.sort(h);
    }
}
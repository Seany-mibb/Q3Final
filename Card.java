public class Card implements Comparable<Card> {

    private int rank;
    private String suit;
    private boolean selected;

    public Card(int rank, String suit) {
        this.rank = rank;
        this.suit = suit;
        selected = false;
    }

    public int getRank() { return rank; }
    public String getSuit() { return suit; }

    public boolean isSelected() {
        return selected;
    }

    public void toggleSelected() {
        selected = !selected;
    }

    public void clearSelection() {
        selected = false;
    }

    public String getRankString() {
        switch(rank) {
            case 1: return "A";
            case 11: return "J";
            case 12: return "Q";
            case 13: return "K";
            default: return "" + rank;
        }
    }

    @Override
    public int compareTo(Card o) {
        return this.rank - o.rank;
    }
}
import javax.swing.*;

public class Runner {

    public static void main(String[] args) {

        JFrame frame = new JFrame("Card Game");
        frame.setSize(1024, 768);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        Table table = new Table();
        frame.add(table);

        frame.setVisible(true);
    }
}
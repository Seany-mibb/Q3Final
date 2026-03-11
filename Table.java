import javax.swing.*;
import javax.sound.sampled.*;
import java.awt.*;
import java.awt.event.*;
import java.io.File;
import java.util.ArrayList;

public class Table extends JPanel implements ActionListener, KeyListener, MouseListener {

    private CardGame game;

    private enum Screen {
        START,
        TRANSITION,
        PLAYER,
        END,
        BOT_TURN
    }

    private Screen screen;
    private Image startBg;
    private Image playButtonImg;
    private Image bgImg;
    private Image dealerImg;
    private Image[] playerImgs;
    private Image tableGreenImg;
    private Image passingImg;
    private Image botScreenImg;
    private Image bigTextboxBgImg;
    private String winMessage = "";

    private Clip cardSound;
    private Clip winSound;

    private JButton playButton;
    private JButton confirmButton;
    private JButton continueButton;
    private JButton bsButton;
    private JButton instructionsButton;
    private boolean showInstructions = false;

    public Table() {
        addMouseListener(this);
        setLayout(null);
        setFocusable(true);
        addKeyListener(this);

        screen = Screen.START;
        startBg = new ImageIcon("images/Start.PNG").getImage();
        playButtonImg = new ImageIcon("images/playbutton.PNG").getImage();
        bgImg = new ImageIcon("images/BgNew.png").getImage();

        dealerImg = new ImageIcon("images/Baldguy3.png").getImage();
        playerImgs = new Image[3];
        playerImgs[0] = new ImageIcon("images/p1.png").getImage();
        playerImgs[1] = new ImageIcon("images/AngelaNew.png").getImage();
        playerImgs[2] = new ImageIcon("images/SeanNew.png").getImage();
        tableGreenImg = new ImageIcon("images/TableGreen.png").getImage();
        passingImg = new ImageIcon("images/Passing.png").getImage();
        botScreenImg = new ImageIcon("images/BotScreen.png").getImage();
        bigTextboxBgImg = new ImageIcon("images/BigTextboxBG.png").getImage();

        // Load sounds
        cardSound = loadSound("images/card.wav");
        winSound  = loadSound("images/win.wav");

        playButton = new JButton("Play");
        playButton.setBounds(350, 300, 120, 40);
        playButton.addActionListener(this);
        add(playButton);

        confirmButton = new JButton("Confirm Play");
        confirmButton.setBounds(300, 250, 140, 40);
        confirmButton.addActionListener(this);
        confirmButton.setVisible(false);
        add(confirmButton);

        bsButton = new JButton("CALL BS!");
        bsButton.setBounds(600, 250, 150, 40);
        bsButton.addActionListener(this);
        bsButton.setVisible(false);
        add(bsButton);

        continueButton = new JButton("I'm Ready!");
        continueButton.setBounds(330, 150, 160, 40);
        continueButton.addActionListener(this);
        continueButton.setVisible(false);
        add(continueButton);

        instructionsButton = new JButton("How to Play");
        instructionsButton.setBounds(30, 30, 140, 35);
        instructionsButton.addActionListener(this);
        instructionsButton.setVisible(true);
        add(instructionsButton);
    }

    // ── Sound helpers ────────────────────────────────────────────────────────

    private Clip loadSound(String path) {
        try {
            AudioInputStream ais = AudioSystem.getAudioInputStream(new File(path));
            Clip clip = AudioSystem.getClip();
            clip.open(ais);
            return clip;
        } catch (Exception ex) {
            System.out.println("Could not load sound: " + path);
            return null;
        }
    }

    private void playSound(Clip clip) {
        if (clip == null) return;
        clip.setFramePosition(0);
        clip.start();
    }

    // ── Game flow ────────────────────────────────────────────────────────────

    private void startGame() {
        game = new CardGame();
        playButton.setVisible(false);
        instructionsButton.setVisible(false);
        showInstructions = false;
        showPlayerScreen();
    }

    private void showEndScreen(String message) {
        winMessage = message;
        screen = Screen.END;
        confirmButton.setVisible(false);
        bsButton.setVisible(false);
        continueButton.setVisible(false);
        instructionsButton.setVisible(false);
        playSound(winSound);
        repaint();
    }

    private void showPlayerScreen() {
        if (game.isAITurn()) {
            screen = Screen.BOT_TURN;
            continueButton.setVisible(false);
            confirmButton.setVisible(false);
            bsButton.setVisible(false);
            repaint();

            Timer botTimer = new Timer(3000, ev -> {
                if (game.isBsCallable()) {
                    String bsResult = game.aiDecideBS();
                    if (bsResult != null) {
                        JOptionPane.showMessageDialog(this, "Player 3 calls BS!\n" + bsResult);
                        String winner = game.checkWinner();
                        if (winner != null) { showEndScreen(winner); return; }
                        goToTransition();
                        return;
                    }
                }
                String action = game.aiPlay();
                JOptionPane.showMessageDialog(this, "Bot's move:\n" + action);
                String winner = game.confirmNoBSAndCheckWinner();
                if (winner != null) { showEndScreen(winner); return; }
                goToTransition();
            });
            botTimer.setRepeats(false);
            botTimer.start();
            return;
        }

        screen = Screen.PLAYER;
        continueButton.setVisible(false);
        confirmButton.setVisible(true);
        bsButton.setVisible(true);
        bsButton.setEnabled(game.isBsCallable());
        repaint();
    }

    private void goToTransition() {
        screen = Screen.TRANSITION;
        confirmButton.setVisible(false);
        continueButton.setVisible(true);
        bsButton.setVisible(false);
        // Update button label so the next player knows it's for them
        continueButton.setText("Player " + (game.getCurrentPlayer() + 1) + " – I'm Ready!");
        repaint();
    }

    // ── Painting ─────────────────────────────────────────────────────────────

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        if (screen == Screen.START) {
            g.drawImage(startBg, 0, 0, getWidth(), getHeight(), this);

            int imgW = playButtonImg.getWidth(this) / 3;
            int imgH = playButtonImg.getHeight(this) / 3;
            int bx = getWidth() - imgW - 175;
            int by = (int)(getHeight() * 0.21) - imgH;
            g.drawImage(playButtonImg, bx, by, imgW, imgH, this);

            playButton.setBounds(bx, by, imgW, imgH);
            playButton.setOpaque(false);
            playButton.setContentAreaFilled(false);
            playButton.setBorderPainted(false);
            playButton.setText("");

            // ── Instructions panel (only when toggled) ──────────────────────
            if (showInstructions) {
                int panelX = 30;
                int panelY = 80;
                int panelW = 420;
                int panelH = 310;

                g.setColor(new Color(0, 0, 0, 200));
                g.fillRoundRect(panelX, panelY, panelW, panelH, 16, 16);

                g.setColor(new Color(235, 199, 146));
                g.setFont(new Font("Arial", Font.BOLD, 18));
                g.drawString("How to Play – BS (Bluff)", panelX + 14, panelY + 30);

                g.setColor(Color.WHITE);
                g.setFont(new Font("Arial", Font.PLAIN, 13));
                String[] lines = {
                    "Goal: Be the first player to get rid of all your cards.",
                    "",
                    "Each turn you must play 1 or more cards face-down",
                    "and claim they are the current round's rank.",
                    "(Rounds go: Ace, 2, 3 ... King, then repeat.)",
                    "",
                    "Any other player can shout BS! If the cards played",
                    "were NOT the claimed rank, the liar takes the pile.",
                    "If the call was wrong, the caller takes the pile.",
                    "",
                    "Controls:",
                    "  \u2022 Click a card to select / deselect it.",
                    "  \u2022 Press 'Confirm Play' to play selected cards.",
                    "  \u2022 Press 'Call BS!' to challenge the last play.",
                    "  \u2022 Press P to skip to end  |  R to restart."
                };
                int lineY = panelY + 55;
                for (String line : lines) {
                    g.drawString(line, panelX + 14, lineY);
                    lineY += 17;
                }
            }
        }

        else if (screen == Screen.TRANSITION) {
            g.drawImage(passingImg, 0, 0, getWidth(), getHeight(), this);

            // Show whose turn is coming up, centered near the top
            g.setColor(new Color(0, 0, 0, 160));
            g.fillRoundRect(getWidth() / 2 - 200, 20, 400, 50, 12, 12);
            g.setColor(Color.WHITE);
            g.setFont(new Font("Arial", Font.BOLD, 20));
            String msg = "Pass to Player " + (game.getCurrentPlayer() + 1);
            FontMetrics fm = g.getFontMetrics();
            g.drawString(msg, (getWidth() - fm.stringWidth(msg)) / 2, 53);
        }

        else if (screen == Screen.BOT_TURN) {
            g.drawImage(botScreenImg, 0, 0, getWidth(), getHeight(), this);
        }

        else if (screen == Screen.END) {
            g.drawImage(bigTextboxBgImg, 0, 0, getWidth(), getHeight(), this);
            g.setColor(new Color(235, 199, 146));
            g.setFont(new Font("Arial", Font.BOLD, 48));
            FontMetrics fm = g.getFontMetrics();
            int msgX = (getWidth() - fm.stringWidth(winMessage)) / 2 + 60;
            g.drawString(winMessage, msgX, getHeight() / 2 - 20);
            g.setFont(new Font("Arial", Font.PLAIN, 20));
            String sub = "Press R to play again";
            int subX = (getWidth() - g.getFontMetrics().stringWidth(sub)) / 2 + 60;
            g.drawString(sub, subX, getHeight() / 2 + 40);
        }

        else if (screen == Screen.PLAYER) {
            g.drawImage(bgImg, 0, 0, getWidth(), getHeight(), this);

            int dealerH = (int)(getHeight() * 0.55);
            int dealerW = (int)(dealerImg.getWidth(this) * ((double)dealerH / dealerImg.getHeight(this)));
            g.drawImage(dealerImg, 350, getHeight() - dealerH - 300, dealerW, dealerH, this);

            int current = game.getCurrentPlayer();
            int opp1 = (current + 1) % 3;
            int opp2 = (current + 2) % 3;

            int charH = (int)(getHeight() * 0.50);
            Image img1 = playerImgs[opp1];
            Image img2 = playerImgs[opp2];

            int w1 = (int)(img1.getWidth(this) * ((double)charH / img1.getHeight(this)));
            int w2 = (int)(img2.getWidth(this) * ((double)charH / img2.getHeight(this)));

            int opp1X = (int)(getWidth() * 0.25) - w1 / 2;
            int opp2X = (int)(getWidth() * 0.70) - w2 / 2;
            int oppY  = (int)(getHeight() * 0.05);

            g.drawImage(img1, opp1X, oppY, w1, charH, this);
            g.drawImage(img2, opp2X, oppY, w2, charH, this);

            int tgH = (int)(getHeight() * 1.2);
            int tgW = (int)(tableGreenImg.getWidth(this) * ((double)tgH / tableGreenImg.getHeight(this)));
            g.drawImage(tableGreenImg, (getWidth() - tgW) / 2, getHeight() - tgH, tgW, tgH, this);

            g.setFont(new Font("Arial", Font.BOLD, 16));
            int count1 = game.getPlayerCardCount(opp1);
            int count2 = game.getPlayerCardCount(opp2);

            g.setColor(count1 <= 5 ? Color.RED : Color.WHITE);
            String label1 = count1 + " card(s)";
            FontMetrics fm1 = g.getFontMetrics();
            g.drawString(label1, opp1X + (w1 - fm1.stringWidth(label1)) / 2, oppY + charH + 50);

            g.setColor(count2 <= 5 ? Color.RED : Color.WHITE);
            String label2 = count2 + " card(s)";
            FontMetrics fm2 = g.getFontMetrics();
            g.drawString(label2, opp2X + (w2 - fm2.stringWidth(label2)) / 2, oppY + charH + 50);

            // ── HUD ────────────────────────────────────────────────────────
            g.setColor(new Color(0, 0, 0, 140));
            g.fillRoundRect(30, 20, 500, 95, 12, 12);

            g.setColor(Color.WHITE);
            g.setFont(new Font("Arial", Font.BOLD, 18));
            g.drawString("Player " + (current + 1) + "'s Turn", 45, 45);
            g.drawString("Play rank: " + game.getRoundString(), 45, 70);
            g.setFont(new Font("Arial", Font.PLAIN, 14));
            g.drawString("Last Action: " + game.getLastAction(), 45, 105);

            int pileCount = game.getPile().size();
            g.setColor(new Color(0, 0, 0, 140));
            g.fillRoundRect(getWidth() - 170, 15, 150, 35, 10, 10);
            g.setColor(Color.WHITE);
            g.setFont(new Font("Arial", Font.BOLD, 14));
            g.drawString("Pile: " + pileCount + " card(s)", getWidth() - 155, 38);

            // Hint below the HUD
            g.setColor(new Color(255, 255, 180));
            g.setFont(new Font("Arial", Font.ITALIC, 13));
            g.drawString("Click cards to select, then press Confirm Play", 45, 130);

            drawCards(g, game.getCurrentHand());
        }
    }

    private void drawCards(Graphics g, ArrayList<Card> hand) {

        int cardW = 50;
        int cardH = 70;
        int cardSpacing = 60;
        int cardsPerRow = 12;
        int panelWidth = getWidth();
        int bottomY = getHeight() - 20;

        int total = hand.size();
        int rows = (int) Math.ceil((double) total / cardsPerRow);

        for (int row = 0; row < rows; row++) {
            int startIdx = row * cardsPerRow;
            int endIdx   = Math.min(startIdx + cardsPerRow, total);
            int rowCount  = endIdx - startIdx;

            int rowWidth = rowCount * cardSpacing - (cardSpacing - cardW);
            int x = (panelWidth - rowWidth) / 2;
            int y = bottomY - (rows - row) * (cardH + 10);

            for (int i = startIdx; i < endIdx; i++) {
                Card c = hand.get(i);

                if (c.isSelected()) {
                    g.setColor(Color.GREEN);
                    g.drawRect(x - 2, y - 2, 54, 74);
                }

                g.setColor(Color.WHITE);
                g.fillRoundRect(x, y, cardW, cardH, 8, 8);

                String suit = c.getSuit();
                String suitSymbol;
                switch (suit) {
                    case "H": suitSymbol = "♥"; break;
                    case "D": suitSymbol = "♦"; break;
                    case "C": suitSymbol = "♣"; break;
                    default:  suitSymbol = "♠"; break;
                }
                if (suit.equals("H") || suit.equals("D"))
                    g.setColor(Color.RED);
                else
                    g.setColor(Color.BLACK);

                g.setFont(new Font("Arial", Font.BOLD, 14));
                g.drawString(c.getRankString(), x + 4, y + 16);
                g.drawString(suitSymbol, x + 4, y + 30);

                g.setFont(new Font("Arial", Font.BOLD, 16));
                g.drawString(c.getRankString(), x + 16, y + 45);

                if (c.isSelected()) {
                    g.setColor(Color.GREEN);
                    g.setFont(new Font("Arial", Font.BOLD, 14));
                    g.drawString("✓", x + 33, y + 16);
                }

                x += cardSpacing;
            }
        }
    }

    // ── ActionPerformed ───────────────────────────────────────────────────────

    @Override
    public void actionPerformed(ActionEvent e) {

        if (e.getSource() == playButton) {
            startGame();
        }

        else if (e.getSource() == instructionsButton) {
            showInstructions = !showInstructions;
            instructionsButton.setText(showInstructions ? "Hide Instructions" : "How to Play");
            repaint();
        }

        else if (e.getSource() == continueButton) {
            showPlayerScreen();
        }

        else if (e.getSource() == bsButton) {
            String result = game.callBS();
            JOptionPane.showMessageDialog(this, result);
            String winner = game.checkWinner();
            if (winner != null) { showEndScreen(winner); return; }
            goToTransition();
        }

        else if (e.getSource() == confirmButton) {
            int count = 0;
            for (Card c : game.getCurrentHand())
                if (c.isSelected()) count++;
            if (count > 0) {
                String winner = game.confirmNoBSAndCheckWinner();
                if (winner != null) { showEndScreen(winner); return; }
                game.playSelectedCards(count);
                goToTransition();
            }
        }

        // Required by rubric: keep key focus after any button press
        requestFocus();
        setFocusable(true);
    }

    // ── Key handling ──────────────────────────────────────────────────────────

    @Override
    public void keyPressed(KeyEvent e) {
        char key = e.getKeyChar();

        // Cheat key 'p': cycles Start → Player → End
        if (key == 'p') {
            if (screen == Screen.START) {
                startGame();
            } else if (game != null && screen != Screen.END) {
                showEndScreen(game.cheatCheckWinner());
            }
        }

        if (key == 'r' && screen == Screen.END) {
            screen = Screen.START;
            playButton.setVisible(true);
            instructionsButton.setVisible(true);
            showInstructions = false;
            instructionsButton.setText("How to Play");
            repaint();
        }
    }

    // ── Card click handling ───────────────────────────────────────────────────

    private void handleCardClick(int mx, int my) {

        if (screen != Screen.PLAYER) return;

        ArrayList<Card> hand = game.getCurrentHand();

        int cardW = 50;
        int cardH = 70;
        int cardSpacing = 60;
        int cardsPerRow = 12;
        int panelWidth = getWidth();
        int bottomY = getHeight() - 20;

        int total = hand.size();
        int rows = (int) Math.ceil((double) total / cardsPerRow);

        for (int row = 0; row < rows; row++) {
            int startIdx = row * cardsPerRow;
            int endIdx   = Math.min(startIdx + cardsPerRow, total);
            int rowCount  = endIdx - startIdx;

            int rowWidth = rowCount * cardSpacing - (cardSpacing - cardW);
            int x = (panelWidth - rowWidth) / 2;
            int y = bottomY - (rows - row) * (cardH + 10);

            for (int i = startIdx; i < endIdx; i++) {
                Rectangle r = new Rectangle(x, y, cardW, cardH);
                if (r.contains(mx, my)) {
                    hand.get(i).toggleSelected();
                    playSound(cardSound);   // ← play card sound on every click
                    repaint();
                    return;
                }
                x += cardSpacing;
            }
        }
    }

    @Override
    public void mousePressed(MouseEvent e) {
        handleCardClick(e.getX(), e.getY());
    }

    public void mouseClicked(MouseEvent e)  {}
    public void mouseReleased(MouseEvent e) {}
    public void mouseEntered(MouseEvent e)  {}
    public void mouseExited(MouseEvent e)   {}
    public void keyReleased(KeyEvent e)     {}
    public void keyTyped(KeyEvent e)        {}
}
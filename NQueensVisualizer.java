import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.util.*;
import java.util.List;

public class NQueensVisualizer extends JFrame {

    private static final Color BG          = new Color(18,  18,  28);
    private static final Color PANEL_BG    = new Color(28,  28,  42);
    private static final Color LIGHT_SQ    = new Color(237, 214, 176);
    private static final Color DARK_SQ     = new Color(180, 134,  99);
    private static final Color ATTACK_CLR  = new Color(220,  60,  60, 90);
    private static final Color SAFE_CLR    = new Color( 60, 200, 100, 60);
    private static final Color ACCENT      = new Color(100, 160, 255);
    private static final Color GOLD        = new Color(255, 210,  50);

    private int n = 8;
    private int[] board;
    private List<int[]> solutions = new ArrayList<>();
    private int solutionIdx = 0;

    private List<int[]> frames = new ArrayList<>();
    private int frameIdx = 0;
    private Timer animTimer;
    private boolean animating = false;

    private BoardPanel boardPanel;
    private JLabel statusLbl, solLbl;
    private JSpinner nSpinner;
    private JButton solveBtn, animBtn, prevBtn, nextBtn, resetBtn;
    private JSlider speedSlider;

    private float pulse = 0f;
    private final Timer pulseTimer = new Timer(50, e -> { pulse += 0.12f; boardPanel.repaint(); });

    public NQueensVisualizer() {
        super("♛  N-Queens Visualizer");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        getContentPane().setBackground(BG);
        setLayout(new BorderLayout(8, 8));

        board = new int[n];
        Arrays.fill(board, -1);

        boardPanel = new BoardPanel();
        add(header(), BorderLayout.NORTH);
        add(boardPanel, BorderLayout.CENTER);
        add(controls(), BorderLayout.SOUTH);

        setSize(860, 760);
        setLocationRelativeTo(null);
        pulseTimer.start();
        setVisible(true);
    }

    private JPanel header() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.CENTER));
        p.setBackground(BG);
        p.setBorder(new EmptyBorder(14, 0, 4, 0));
        JLabel lbl = new JLabel("♛  N-Queens Visualizer  ♛");
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 26));
        lbl.setForeground(GOLD);
        p.add(lbl);
        return p;
    }

    private JPanel controls() {
        JPanel outer = new JPanel();
        outer.setLayout(new BoxLayout(outer, BoxLayout.Y_AXIS));
        outer.setBackground(PANEL_BG);
        outer.setBorder(new CompoundBorder(
            new MatteBorder(1, 0, 0, 0, new Color(60, 60, 80)),
            new EmptyBorder(12, 16, 14, 16)));

        JPanel r1 = row(PANEL_BG);
        JLabel nLbl = styledLabel("Board size (N):");
        nSpinner = new JSpinner(new SpinnerNumberModel(8, 4, 15, 1));
        styleSpinner(nSpinner);
        statusLbl = styledLabel("Press  Find Solutions  to begin.");
        statusLbl.setForeground(new Color(180, 180, 200));
        solLbl = styledLabel("");
        solLbl.setForeground(ACCENT);
        r1.add(nLbl); r1.add(nSpinner);
        r1.add(Box.createHorizontalStrut(24));
        r1.add(statusLbl);
        r1.add(Box.createHorizontalStrut(16));
        r1.add(solLbl);

        JPanel r2 = row(PANEL_BG);
        solveBtn  = btn("🔍 Find Solutions", new Color(40, 130, 70));
        animBtn   = btn("▶ Animate",          new Color(60, 90, 180));
        prevBtn   = btn("◀ Prev",             new Color(70, 70, 100));
        nextBtn   = btn("▶ Next",             new Color(70, 70, 100));
        resetBtn  = btn("↺ Reset",            new Color(120, 50, 50));
        prevBtn.setEnabled(false); nextBtn.setEnabled(false); animBtn.setEnabled(false);

        JLabel spLbl = styledLabel("Speed:");
        speedSlider = new JSlider(1, 20, 8);
        speedSlider.setBackground(PANEL_BG);
        speedSlider.setPreferredSize(new Dimension(110, 24));

        r2.add(solveBtn); r2.add(animBtn); r2.add(prevBtn); r2.add(nextBtn);
        r2.add(resetBtn);
        r2.add(Box.createHorizontalStrut(14)); r2.add(spLbl); r2.add(speedSlider);

        outer.add(r1); outer.add(r2);

        solveBtn.addActionListener(e -> findSolutions());
        animBtn .addActionListener(e -> toggleAnim());
        prevBtn .addActionListener(e -> { solutionIdx = (solutionIdx - 1 + solutions.size()) % solutions.size(); showSolution(solutionIdx); });
        nextBtn .addActionListener(e -> { solutionIdx = (solutionIdx + 1) % solutions.size(); showSolution(solutionIdx); });
        resetBtn.addActionListener(e -> reset());

        return outer;
    }

    private JPanel row(Color bg) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.CENTER, 14, 4));
        p.setBackground(bg); return p;
    }

    private void reset() {
        stopAnim();
        n = (int) nSpinner.getValue();
        board = new int[n]; Arrays.fill(board, -1);
        solutions.clear(); frames.clear(); solutionIdx = 0;
        statusLbl.setText("Press  Find Solutions  to begin.");
        solLbl.setText("");
        prevBtn.setEnabled(false); nextBtn.setEnabled(false); animBtn.setEnabled(false);
        boardPanel.repaint();
    }

    private void findSolutions() {
        stopAnim();
        n = (int) nSpinner.getValue();
        board = new int[n]; Arrays.fill(board, -1);
        solutions.clear(); frames.clear(); solutionIdx = 0;

        int[] tmp = new int[n]; Arrays.fill(tmp, -1);
        solveRecursive(tmp, 0);

        if (solutions.isEmpty()) {
            statusLbl.setText("No solutions for N=" + n + ".");
            solLbl.setText("");
        } else {
            statusLbl.setText("Found " + solutions.size() + " solution(s) for N=" + n + ".");
            showSolution(0);
            boolean many = solutions.size() > 1;
            prevBtn.setEnabled(many); nextBtn.setEnabled(many); animBtn.setEnabled(true);
        }
    }

    private void solveRecursive(int[] b, int row) {
        frames.add(Arrays.copyOf(b, n));
        if (row == n) { solutions.add(Arrays.copyOf(b, n)); return; }
        for (int col = 0; col < n; col++) {
            if (safe(b, row, col)) {
                b[row] = col;
                frames.add(Arrays.copyOf(b, n));
                solveRecursive(b, row + 1);
                b[row] = -1;
                frames.add(Arrays.copyOf(b, n));
            }
        }
    }

    private boolean safe(int[] b, int row, int col) {
        for (int r = 0; r < row; r++) {
            if (b[r] == col || Math.abs(b[r] - col) == Math.abs(r - row)) return false;
        }
        return true;
    }

    private void showSolution(int idx) {
        board = Arrays.copyOf(solutions.get(idx), n);
        solLbl.setText("Solution " + (idx + 1) + " / " + solutions.size());
        boardPanel.repaint();
    }

    private void toggleAnim() {
        if (animating) stopAnim();
        else           startAnim();
    }

    private void startAnim() {
        if (frames.isEmpty()) return;
        animating = true;
        frameIdx  = 0;
        animBtn.setText("⏸ Pause");
        statusLbl.setText("Animating backtracking …");
        int delay = Math.max(20, 1050 - speedSlider.getValue() * 50);
        animTimer = new Timer(delay, e -> {
            if (frameIdx >= frames.size()) { stopAnim(); statusLbl.setText("Animation complete!"); return; }
            board = Arrays.copyOf(frames.get(frameIdx++), n);
            boardPanel.repaint();
        });
        animTimer.start();
    }

    private void stopAnim() {
        if (animTimer != null) { animTimer.stop(); animTimer = null; }
        animating = false;
        if (animBtn != null) animBtn.setText("▶ Animate");
    }

    class BoardPanel extends JPanel {
        BoardPanel() { setBackground(BG); }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int margin   = 36;
            int size     = Math.min(getWidth(), getHeight()) - 2 * margin;
            int cell     = size / n;
            size         = cell * n;
            int ox       = (getWidth()  - size) / 2;
            int oy       = (getHeight() - size) / 2;

            g2.setColor(new Color(0, 0, 0, 120));
            g2.fillRoundRect(ox - 6, oy - 6, size + 12, size + 12, 12, 12);

            for (int r = 0; r < n; r++) {
                for (int c = 0; c < n; c++) {
                    int x = ox + c * cell, y = oy + r * cell;
                    g2.setColor((r + c) % 2 == 0 ? LIGHT_SQ : DARK_SQ);
                    g2.fillRect(x, y, cell, cell);

                    if (board[r] != c) {
                        if (underAttack(r, c)) {
                            g2.setColor(ATTACK_CLR);
                            g2.fillRect(x, y, cell, cell);
                        }
                    }
                    if (board[r] == c) drawQueen(g2, x, y, cell);
                }
            }

            g2.setColor(new Color(120, 90, 50));
            g2.setStroke(new BasicStroke(3));
            g2.drawRect(ox, oy, size, size);

            g2.setColor(new Color(0, 0, 0, 45));
            g2.setStroke(new BasicStroke(1));
            for (int i = 1; i < n; i++) {
                g2.drawLine(ox + i * cell, oy, ox + i * cell, oy + size);
                g2.drawLine(ox, oy + i * cell, ox + size, oy + i * cell);
            }

            int fontSize = Math.max(9, cell / 4);
            g2.setFont(new Font("Segoe UI", Font.BOLD, fontSize));
            g2.setColor(new Color(200, 200, 220));
            for (int i = 0; i < n; i++) {
                g2.drawString(String.valueOf(n - i),
                    ox - fontSize * 2 - 2, oy + i * cell + cell / 2 + fontSize / 2);
                g2.drawString(String.valueOf((char)('a' + i)),
                    ox + i * cell + cell / 2 - fontSize / 2, oy + size + fontSize + 4);
            }
        }

        private boolean underAttack(int row, int col) {
            for (int r = 0; r < n; r++) {
                if (board[r] < 0) continue;
                int qc = board[r];
                if (qc == col || r == row || Math.abs(r - row) == Math.abs(qc - col)) return true;
            }
            return false;
        }

        private void drawQueen(Graphics2D g2, int x, int y, int cell) {
            int pad  = cell / 9;
            int qx   = x + pad, qy = y + pad, qs = cell - 2 * pad;
            float glow = 0.25f + 0.15f * (float) Math.sin(pulse);

            for (int i = 4; i >= 1; i--) {
                g2.setColor(new Color(255, 200, 30, (int)(30 * glow * (5 - i))));
                g2.fillOval(qx - i * 2, qy - i * 2, qs + i * 4, qs + i * 4);
            }

            GradientPaint gp = new GradientPaint(qx, qy, new Color(255, 235, 60),
                                                 qx + qs, qy + qs, new Color(190, 130, 0));
            g2.setPaint(gp);
            g2.fillOval(qx, qy, qs, qs);

            g2.setColor(new Color(255, 255, 220, 140));
            g2.fillOval(qx + qs / 5, qy + qs / 5, qs / 3, qs / 3);

            g2.setColor(new Color(70, 35, 0));
            int fs = Math.max(10, (int)(cell * 0.44));
            g2.setFont(new Font("Segoe UI Symbol", Font.BOLD, fs));
            FontMetrics fm = g2.getFontMetrics();
            String sym = "♛";
            g2.drawString(sym,
                x + (cell - fm.stringWidth(sym)) / 2,
                y + (cell + fm.getAscent() - fm.getDescent()) / 2);
        }
    }

    private JLabel styledLabel(String txt) {
        JLabel l = new JLabel(txt);
        l.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        l.setForeground(Color.WHITE);
        return l;
    }

    private JButton btn(String txt, Color bg) {
        JButton b = new JButton(txt);
        b.setFont(new Font("Segoe UI", Font.BOLD, 13));
        b.setForeground(Color.WHITE);
        b.setBackground(bg);
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setOpaque(true);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(new EmptyBorder(7, 16, 7, 16));
        Color bright = bg.brighter();
        b.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { b.setBackground(bright); }
            public void mouseExited (MouseEvent e) { b.setBackground(bg); }
        });
        return b;
    }

    private void styleSpinner(JSpinner s) {
        s.setFont(new Font("Segoe UI", Font.BOLD, 13));
        s.setPreferredSize(new Dimension(58, 28));
        JComponent ed = s.getEditor();
        if (ed instanceof JSpinner.DefaultEditor) {
            JTextField tf = ((JSpinner.DefaultEditor) ed).getTextField();
            tf.setBackground(new Color(50, 50, 70));
            tf.setForeground(Color.WHITE);
            tf.setCaretColor(Color.WHITE);
        }
    }

    public static void main(String[] args) {
        try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); } catch (Exception ignored) {}
        SwingUtilities.invokeLater(NQueensVisualizer::new);
    }
}

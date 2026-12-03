import java.io.*;   // file output history
import javax.swing.*;   // creates GUI windows, buttons, and panels
import java.awt.*;  // colors, fonts, graphics
import java.awt.event.*;    // handles button clicks
import java.awt.geom.RoundRectangle2D;  // creates rounded rectangles
import java.math.BigDecimal;    // number formatting
import java.math.RoundingMode;  // used to round
import java.util.ArrayList;     // stores user's history within the calculator
import java.util.List;

public class Calculator {

    private static final String HISTORY_FILE = "calculation_history.txt";
    void saveCalculationToFile(String expression, String result) {
        try (FileWriter writer = new FileWriter(HISTORY_FILE, true)) {
            writer.write(expression + " = " + result + System.lineSeparator());
        } catch (IOException e) {
            System.out.println("Error saving history: " + e.getMessage());
        }
    }

    boolean powerOn = false;
    String currentInput = "";
    final List<String> history = new ArrayList<>();
    // store the calculator's memory

    int historyIdx = 0;
    String historyView = null;
    String message = null;

    void turnOn() {
        powerOn = true;
        currentInput = "";
        historyView = null;
        message = null;
    }
    // used to start the power functions

    void turnOff() {
        powerOn = false;
    }

    // used to end or close off the application

    void enterDigit(String num) {
        currentInput = currentInput + num;
    }

    void enterDecimal() {   // used to prevent multiple decimal points from being used in the same number
        int lastOp = Math.max(Math.max(currentInput.lastIndexOf('+'), currentInput.lastIndexOf('-')),
                Math.max(Math.max(currentInput.lastIndexOf('*'), currentInput.lastIndexOf('/')),
                        Math.max(currentInput.lastIndexOf('^'),
                                Math.max(currentInput.lastIndexOf('('), currentInput.lastIndexOf(')')))));
        String currentNumber = currentInput.substring(lastOp + 1);
        if (!currentNumber.contains(".")) {
            currentInput = currentInput + ".";
        }
    }

    void setOperator(String operator) {
        currentInput = currentInput + operator;
    }

    // basic math methods
    double add(double a, double b)      { return a + b; }
    double subtract(double a, double b) { return a - b; }
    double multiply(double a, double b) { return a * b; }

    boolean divideByZero = false;

    // specifically made to display errors for numbers divided by 0
    double divide(double a, double b) {
        if (b == 0) {
            System.out.println("Error: Cannot divide by zero");
            divideByZero = true;
            return 0;
        } else {
            return a / b;
        }
    }

    void calculateResult() {    // calculating results given the user-provided expression
        String expression = currentInput;
        if (expression.isEmpty()) return;
        divideByZero = false;
        try {
            double result = new Parser(expression).parse();
            if (divideByZero) {
                message = "Error: Cannot divide by zero";
                currentInput = "";
                return;
            }
            if (Double.isNaN(result) || Double.isInfinite(result)) throw new ArithmeticException();
            currentInput = format(result);
            recordHistory(expression, format(result));
        } catch (RuntimeException ex) {
            message = "Error";
            currentInput = "";
        }
    }

    // parser is used to follow the correct order of operations ((), ^, * / , +-)

    private class Parser {
        private final String s;
        private int pos = 0;

        Parser(String s) { this.s = s; }

        double parse() {    // reads the expression
            double v = expression();
            if (pos != s.length()) throw new IllegalArgumentException("Unexpected: " + s.charAt(pos));
            return v;
        }

        private double expression() {   // handles + and -
            double v = term();
            while (pos < s.length() && (s.charAt(pos) == '+' || s.charAt(pos) == '-')) {
                char op = s.charAt(pos++);
                double r = term();
                v = (op == '+') ? add(v, r) : subtract(v, r);
            }
            return v;
        }

        private double term() {     // handles * and /
            double v = unary();
            while (pos < s.length() && (s.charAt(pos) == '*' || s.charAt(pos) == '/')) {
                char op = s.charAt(pos++);
                double r = unary();
                v = (op == '*') ? multiply(v, r) : divide(v, r);
            }
            return v;
        }

        private double unary() {    // handles signs (+/-)
            if (pos < s.length() && s.charAt(pos) == '-') { pos++; return -unary(); }
            if (pos < s.length() && s.charAt(pos) == '+') { pos++; return unary(); }
            return power();
        }

        private double power() {    // handles exponents
            double base = primary();
            if (pos < s.length() && s.charAt(pos) == '^') {
                pos++;
                return Math.pow(base, unary());
            }
            return base;
        }

        private double primary() {  // handles numbers and parentheses
            if (pos >= s.length()) throw new IllegalArgumentException("Unexpected end");
            char c = s.charAt(pos);
            if (c == '(') {
                pos++;
                double v = expression();
                if (pos >= s.length() || s.charAt(pos) != ')') throw new IllegalArgumentException("Missing )");
                pos++;
                return v;
            }
            int start = pos;
            while (pos < s.length() && (Character.isDigit(s.charAt(pos)) || s.charAt(pos) == '.')) pos++;
            if (start == pos) throw new IllegalArgumentException("Number expected");
            return Double.parseDouble(s.substring(start, pos));
        }
    }

    void clearAll() {   // AC button
        currentInput = "";
        message = null;
    }

    void deleteLastChar() {     // delete button
        if (!currentInput.equals("")) {
            currentInput = currentInput.substring(0, currentInput.length() - 1);    // used to remove last char
        }
    }

    void openParenthesis()  { currentInput = currentInput + "("; }
    void closeParenthesis() { currentInput = currentInput + ")"; }

    private double currentValue() {
        try {
            return Double.parseDouble(currentInput);
        } catch (NumberFormatException e) {
            return new Parser(currentInput).parse();
        }
    }

    void changeSign() {     // used to change sign
        try {
            double value = currentValue();
            value = value * (-1);
            currentInput = format(value);
        } catch (RuntimeException ex) {
            message = "Error";
        }
    }

    void percentage() {     // used to find the percentange of a value
        try {
            double value = currentValue();
            value = value / 100;
            currentInput = format(value);
        } catch (RuntimeException ex) {
            message = "Error";
        }
    }

    void squareRoot() {     // used to find the square root
        try {
            double value = currentValue();
            double result = Math.sqrt(value);
            if (Double.isNaN(result)) throw new ArithmeticException();
            currentInput = format(result);
            recordHistory("sqrt(" + format(value) + ")", format(result));
        } catch (RuntimeException ex) {
            message = "Error";
            currentInput = "";
        }
    }

    void exponent(double power) {       // exponents
        try {
            double value = currentValue();
            double result = Math.pow(value, power);
            currentInput = format(result);
            recordHistory(format(value) + "^" + format(power), format(result));
        } catch (RuntimeException ex) {
            message = "Error";
            currentInput = "";
        }
    }

    void logBase10() {  // log :(
        try {
            double value = currentValue();
            double result = Math.log10(value);
            if (Double.isNaN(result) || Double.isInfinite(result)) throw new ArithmeticException();
            currentInput = format(result);
            recordHistory("log(" + format(value) + ")", format(result));
        } catch (RuntimeException ex) {
            message = "Error";
            currentInput = "";
        }
    }

    void calculatePi() { currentInput = "3.14"; }   //simplified version
    void calculateE()  { currentInput = "2.718"; }  // simplified version

    void recordHistory(String expression, String result) {  // stores calculation results
        String entry = expression + " = " + result;
        history.add(entry);
        historyIdx = history.size();

        saveCalculationToFile(expression, result);
    }

    void loadHistoryFromFile() {
        try (BufferedReader reader =
                     new BufferedReader(new FileReader(HISTORY_FILE))) {

            String line;

            while ((line = reader.readLine()) != null) {
                history.add(line);
            }

            historyIdx = history.size();

        } catch (IOException e) {
            System.out.println("No previous history found.");
        }
    }

    void displayHistory() {
        for (int i = 0; i < history.size(); i++) {
            System.out.println(history.get(i));
        }
    }

    // used to browse user history
    void moveCursorHistoryLeft() {
        if (history.isEmpty()) return;
        if (historyIdx > history.size()) historyIdx = history.size();
        if (historyIdx > 0) {
            historyIdx = historyIdx - 1;
            historyView = history.get(historyIdx);
            System.out.println(historyView);
        }
    }
    void moveCursorHistoryRight() {
        if (history.isEmpty()) return;
        if (historyIdx < history.size() - 1) {
            historyIdx = historyIdx + 1;
            historyView = history.get(historyIdx);
            System.out.println(historyView);
        }
    }

    void processButton(String button) {     // button processing
        if (button.equals("ON/OFF")) {            // power button always works
            if (powerOn) turnOff(); else turnOn();
            return;
        }
        if (!powerOn) return;                      // calculator is off

        boolean browsingHistory = button.equals("<") || button.equals(">");
        if (!browsingHistory) { historyView = null; }
        if (!browsingHistory && !button.equals("AC")) { message = null; }

        if (button.length() == 1 && Character.isDigit(button.charAt(0))) {
            enterDigit(button);
        } else if (button.equals(".")) {
            enterDecimal();
        } else if (button.equals("+")) {
            setOperator("+");
        } else if (button.equals("-")) {
            setOperator("-");
        } else if (button.equals("x")) {
            setOperator("*");
        } else if (button.equals("\u00F7")) {      // ÷
            setOperator("/");
        } else if (button.equals("=")) {
            calculateResult();
        } else if (button.equals("AC")) {
            clearAll();
        } else if (button.equals("DEL")) {
            deleteLastChar();
        } else if (button.equals("+/-")) {
            changeSign();
        } else if (button.equals("(")) {
            openParenthesis();
        } else if (button.equals(")")) {
            closeParenthesis();
        } else if (button.equals("%")) {
            percentage();
        } else if (button.equals("xy")) {
            setOperator("^");
        } else if (button.equals("\u221A")) {      // square root
            squareRoot();
        } else if (button.equals("\u03C0")) {      // pi
            calculatePi();
        } else if (button.equals("e")) {
            calculateE();
        } else if (button.equals("log")) {
            logBase10();
        } else if (button.equals("<")) {
            moveCursorHistoryLeft();
        } else if (button.equals(">")) {
            moveCursorHistoryRight();
        }
    }

    static String format(double v) {    // makes results clean (BigDecimal import)
        if (v == Math.rint(v) && Math.abs(v) < 1e15) return String.valueOf((long) v);
        if (Math.abs(v) >= 1e15 || Math.abs(v) < 1e-10) return Double.toString(v);
        return new BigDecimal(v).setScale(10, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }

    String screenText() {   // shows what on the calculator screen
        if (!powerOn) return "";
        if (message != null) return message;
        if (historyView != null) return historyView;
        return currentInput.isEmpty() ? "0" : currentInput.replace("*", "\u00D7").replace("/", "\u00F7");
    }

    static final Color BODY = new Color(0x6B1515);

    static class CalcButton extends JButton {   // gui (better looking buttons :D)
        private final int arc;

        CalcButton(String text, int arc) {
            super(text);
            this.arc = arc;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setForeground(Color.WHITE);
            setFont(new Font("SansSerif", Font.BOLD, 22));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setColor(getModel().isArmed() ? new Color(0x444444) : Color.BLACK);
            g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), arc, arc));
            g2.setColor(Color.WHITE);

            String t = getText();
            int w = getWidth(), h = getHeight();
            if (t.equals("<") || t.equals(">")) {            // bold chevrons
                g2.setStroke(new BasicStroke(7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                int cx = w / 2, cy = h / 2, dx = 8, dy = 14;
                if (t.equals("<")) {
                    g2.drawLine(cx + dx, cy - dy, cx - dx, cy);
                    g2.drawLine(cx - dx, cy, cx + dx, cy + dy);
                } else {
                    g2.drawLine(cx - dx, cy - dy, cx + dx, cy);
                    g2.drawLine(cx + dx, cy, cx - dx, cy + dy);
                }
            } else {
                g2.setFont(getFont());
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(t, (w - fm.stringWidth(t)) / 2, (h - fm.getHeight()) / 2 + fm.getAscent());
            }
            g2.dispose();
        }
    }

    static class Screen extends JPanel {    // calculator display area GUI
        private final Calculator calc;

        Screen(Calculator calc) {
            this.calc = calc;
            setOpaque(false);
            setPreferredSize(new Dimension(380, 130));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setColor(Color.BLACK);
            g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 50, 50));

            String text = calc.screenText();
            if (!text.isEmpty()) {
                int size = 40;
                Font font = new Font("Monospaced", Font.BOLD, size);
                FontMetrics fm = g2.getFontMetrics(font);
                while (fm.stringWidth(text) > getWidth() - 40 && size > 12) {
                    font = new Font("Monospaced", Font.BOLD, --size);
                    fm = g2.getFontMetrics(font);
                }
                g2.setFont(font);
                g2.setColor(calc.message != null ? new Color(0xFF6B6B)
                        : calc.historyView != null ? new Color(0xFFD27F) : new Color(0xE8E8E8));
                g2.drawString(text, getWidth() - 20 - fm.stringWidth(text),
                        (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
            }
            g2.dispose();
        }
    }

    private final Screen screen = new Screen(this);

    private void refresh() {
        screen.repaint();
    }

    private JButton addButton(JPanel p, String label, String action, int x, int y, int w, int h,
                              int arc, Font font, double weightY) {
        CalcButton b = new CalcButton(label, arc);
        if (font != null) b.setFont(font);
        b.addActionListener(e -> {
            processButton(action);
            refresh();
        });
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = x; c.gridy = y; c.gridwidth = w; c.gridheight = h;
        c.fill = GridBagConstraints.BOTH;
        c.weightx = w; c.weighty = weightY * h;
        c.insets = new Insets(5, 5, 5, 5);
        p.add(b, c);
        return b;
    }

    private JPanel buildUI() {     // calculator layout
        JPanel body = new JPanel(new BorderLayout(0, 12)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(BODY);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 40, 40));
                g2.dispose();
            }
        };
        body.setOpaque(false);
        body.setBorder(BorderFactory.createEmptyBorder(24, 22, 24, 22));
        body.add(screen, BorderLayout.NORTH);

        JPanel keys = new JPanel(new GridBagLayout());
        keys.setOpaque(false);

        Font small = new Font("SansSerif", Font.BOLD, 18);
        Font italic = new Font("Serif", Font.BOLD | Font.ITALIC, 20);
        Font big = new Font("SansSerif", Font.BOLD, 26);
        int pill = 40, sq = 8;

        addButton(keys, "e", "e", 0, 0, 5, 1, pill, italic, 1.2);
        addButton(keys, "\u00B2\u221Ax", "\u221A", 5, 0, 5, 1, pill, small, 1.2);
        addButton(keys, "<", "<", 10, 0, 5, 1, 50, null, 1.2);
        addButton(keys, ">", ">", 15, 0, 5, 1, 50, null, 1.2);
        addButton(keys, "ON/OFF", "ON/OFF", 20, 0, 10, 1, sq, small, 1.2);

        // Row 1: ( ) pi x^y % log
        addButton(keys, "(", "(", 0, 1, 5, 1, pill, small, 1);
        addButton(keys, ")", ")", 5, 1, 5, 1, pill, small, 1);
        addButton(keys, "\u03C0", "\u03C0", 10, 1, 5, 1, pill, big, 1);
        addButton(keys, "x\u02B8", "xy", 15, 1, 5, 1, pill, small, 1);
        addButton(keys, "%", "%", 20, 1, 5, 1, pill, small, 1);
        addButton(keys, "log", "log", 25, 1, 5, 1, pill, small, 1);

        // Row 2: 7 8 9 DEL AC
        addButton(keys, "7", "7", 0, 2, 6, 1, pill, big, 1);
        addButton(keys, "8", "8", 6, 2, 6, 1, pill, big, 1);
        addButton(keys, "9", "9", 12, 2, 6, 1, pill, big, 1);
        addButton(keys, "DEL", "DEL", 18, 2, 6, 1, sq, small, 1);
        addButton(keys, "AC", "AC", 24, 2, 6, 1, sq, small, 1);

        // Row 3: 4 5 6 X ÷
        addButton(keys, "4", "4", 0, 3, 6, 1, pill, big, 1);
        addButton(keys, "5", "5", 6, 3, 6, 1, pill, big, 1);
        addButton(keys, "6", "6", 12, 3, 6, 1, pill, big, 1);
        addButton(keys, "X", "x", 18, 3, 6, 1, pill, big, 1);
        addButton(keys, "\u00F7", "\u00F7", 24, 3, 6, 1, pill, new Font("SansSerif", Font.BOLD, 34), 1);

        // Row 4: 1 2 3 -   and tall "="
        addButton(keys, "1", "1", 0, 4, 6, 1, pill, big, 1);
        addButton(keys, "2", "2", 6, 4, 6, 1, pill, big, 1);
        addButton(keys, "3", "3", 12, 4, 6, 1, pill, big, 1);
        addButton(keys, "-", "-", 18, 4, 6, 1, pill, big, 1);
        addButton(keys, "=", "=", 24, 4, 6, 2, pill, big, 1);

        // Row 5: 0 . -/+ +
        addButton(keys, "0", "0", 0, 5, 6, 1, pill, big, 1);
        addButton(keys, ".", ".", 6, 5, 6, 1, pill, big, 1);
        addButton(keys, "-/+", "+/-", 12, 5, 6, 1, pill, small, 1);
        addButton(keys, "+", "+", 18, 5, 6, 1, pill, big, 1);

        body.add(keys, BorderLayout.CENTER);
        return body;
    }

    public static void main(String[] args) {    // main method
        SwingUtilities.invokeLater(() -> {
            Calculator calculator = new Calculator();   //calc object
            JFrame frame = new JFrame("Calculator");    // application window
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            JPanel ui = calculator.buildUI();
            ui.setPreferredSize(new Dimension(420, 640));
            frame.setContentPane(ui);
            frame.getContentPane().setBackground(Color.WHITE);
            frame.pack();
            frame.setMinimumSize(new Dimension(360, 540));
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
            calculator.refresh();
        });
    }
}

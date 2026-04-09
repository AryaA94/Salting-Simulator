import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.Random;

public class SaltingSimulator extends JPanel implements ActionListener {

    // Grid Setup
    private static final int TILE_SIZE = 22;
    private static final int ROWS = 30;
    private static final int COLS = 40;

    // Environmental Boundaries: Realistic 8-tile wide sidewalk
    private static final int PATH_START_COL = 16;
    private static final int PATH_END_COL = 23;

    // Grid State Constants
    private final int GRASS = -1;
    private final int CURB = -2;
    private final int SNOW = 0;
    private final int SALTED = 1;
    private final int STATIC_OBSTACLE = 2;

    private int[][] grid = new int[ROWS][COLS];
    private int totalSnowTiles = 0;

    // Simulated Robot state
    private int robotRow = 0;
    private int robotCol = PATH_START_COL;
    private int targetCol = PATH_START_COL;
    private int sweepDirection = 1; // 1 for Down, -1 for Up

    // Simulated Pedestrian states
    private int ped1Row, ped1Col;
    private int ped2Row, ped2Col;

    // Hardware Telemetry Data
    private double batteryLevel = 100.0;
    private double hopperLevel = 100.0;
    private int tilesSalted = 0;
    private String systemState = "NOMINAL - AUTO SWEEP";
    private Color alertColor = new Color(0, 255, 0);

    // Aesthetics & Colors
    private final Color DARK_BG = new Color(30, 30, 35);
    private final Color WESTERN_PURPLE = new Color(79, 38, 131);
    private final Color SALT_COLOR = new Color(180, 240, 255, 150);
    private final Color NEON_GREEN = new Color(57, 255, 20);
    private final Color GRASS_COLOR = new Color(40, 90, 40);
    private final Color CURB_COLOR = new Color(80, 80, 80);
    private final Color SIDEWALK_BASE = new Color(180, 180, 180);
    private final Color SIDEWALK_SNOW = new Color(245, 245, 250);

    private Timer timer;
    private Random random = new Random();

    public SaltingSimulator() {
        setBackground(DARK_BG);

        // Initialize Grid with Sidewalk Proportions
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                if (c < PATH_START_COL - 1 || c > PATH_END_COL + 1) {
                    grid[r][c] = GRASS;
                } else if (c == PATH_START_COL - 1 || c == PATH_END_COL + 1) {
                    grid[r][c] = CURB;
                } else {
                    if (random.nextDouble() < 0.05) {
                        grid[r][c] = STATIC_OBSTACLE;
                    } else {
                        grid[r][c] = SNOW;
                        totalSnowTiles++;
                    }
                }
            }
        }

        // Spawn pedestrians safely on the sidewalk
        ped1Row = 5; ped1Col = PATH_START_COL + 2;
        ped2Row = 20; ped2Col = PATH_END_COL - 2;

        timer = new Timer(150, this);
        timer.start();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                int x = c * TILE_SIZE;
                int y = r * TILE_SIZE;

                switch (grid[r][c]) {
                    case GRASS:
                        g2.setColor(GRASS_COLOR);
                        g2.fillRect(x, y, TILE_SIZE, TILE_SIZE);
                        break;
                    case CURB:
                        g2.setColor(CURB_COLOR);
                        g2.fillRect(x, y, TILE_SIZE, TILE_SIZE);
                        break;
                    case SALTED:
                        g2.setColor(SIDEWALK_BASE);
                        g2.fillRect(x, y, TILE_SIZE, TILE_SIZE);
                        g2.setColor(SALT_COLOR);
                        g2.fillRect(x, y, TILE_SIZE, TILE_SIZE);
                        break;
                    case STATIC_OBSTACLE:
                        g2.setColor(new Color(139, 69, 19));
                        g2.fillRoundRect(x+2, y+2, TILE_SIZE-4, TILE_SIZE-4, 5, 5);
                        break;
                    default: // SNOW
                        g2.setColor(SIDEWALK_SNOW);
                        g2.fillRect(x, y, TILE_SIZE, TILE_SIZE);
                }

                // Draw Concrete Slab Joints
                if (grid[r][c] != GRASS && grid[r][c] != CURB && grid[r][c] != STATIC_OBSTACLE) {
                    if (r % 5 == 0) {
                        g2.setColor(new Color(150, 150, 150, 100));
                        g2.drawLine(x, y, x + TILE_SIZE, y);
                    }
                }
            }
        }

        // Draw Pedestrians
        g2.setColor(WESTERN_PURPLE);
        g2.fillOval((ped1Col * TILE_SIZE) + 2, (ped1Row * TILE_SIZE) + 2, TILE_SIZE - 4, TILE_SIZE - 4);
        g2.fillOval((ped2Col * TILE_SIZE) + 2, (ped2Row * TILE_SIZE) + 2, TILE_SIZE - 4, TILE_SIZE - 4);

        // Draw Robot
        int rx = robotCol * TILE_SIZE;
        int ry = robotRow * TILE_SIZE;
        g2.setColor(alertColor);
        g2.fillOval(rx + 6, ry + 6, TILE_SIZE - 12, TILE_SIZE - 12);
        g2.setColor(Color.BLACK);
        g2.drawRect(rx + 1, ry + 1, TILE_SIZE - 2, TILE_SIZE - 2);

        drawHUD(g2);
    }

    private void drawHUD(Graphics2D g2) {
        int hudX = COLS * TILE_SIZE + 15;
        int hudY = 20;

        g2.setColor(new Color(20, 20, 20, 220));
        g2.fillRoundRect(hudX - 10, 5, 290, ROWS * TILE_SIZE - 10, 15, 15);
        g2.setColor(Color.DARK_GRAY);
        g2.drawRoundRect(hudX - 10, 5, 290, ROWS * TILE_SIZE - 10, 15, 15);

        g2.setColor(WESTERN_PURPLE.brighter());
        g2.setFont(new Font("Consolas", Font.BOLD, 18));
        g2.drawString("ES1050 DIAGNOSTICS", hudX, hudY += 15);

        g2.setColor(Color.WHITE);
        g2.setFont(new Font("Consolas", Font.PLAIN, 14));
        g2.drawString("Client: Dr. Mohamed Zaki", hudX, hudY += 25);
        g2.drawString("Target: Campus Pathways", hudX, hudY += 20);
        g2.drawString("-------------------------", hudX, hudY += 20);

        g2.drawString(String.format("12V SLA Battery : %.1f%%", batteryLevel), hudX, hudY += 25);
        g2.drawString(String.format("10G HDPE Hopper : %.1f%%", hopperLevel), hudX, hudY += 20);
        g2.drawString("Path Coordinates: [" + robotCol + "," + robotRow + "]", hudX, hudY += 20);

        double efficiency = (double) tilesSalted / (double) totalSnowTiles * 100.0;
        g2.drawString(String.format("Surface Coverage: %.1f%%", Math.min(efficiency, 100.0)), hudX, hudY += 20);

        g2.drawString("-------------------------", hudX, hudY += 25);
        g2.setFont(new Font("Consolas", Font.BOLD, 14));
        g2.setColor(alertColor);
        g2.drawString("SYS: " + systemState, hudX, hudY += 25);
    }

    // STRICT COLLISION CHECKER
    private boolean isBlocked(int r, int c) {
        if (r < 0 || r >= ROWS || c < 0 || c >= COLS) return true;
        if (grid[r][c] == STATIC_OBSTACLE || grid[r][c] == GRASS || grid[r][c] == CURB) return true;
        if (r == ped1Row && c == ped1Col) return true;
        if (r == ped2Row && c == ped2Col) return true;
        return false;
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        // 1. Move Pedestrians Safely
        int newPed1Row = Math.max(0, Math.min(ROWS - 1, ped1Row + random.nextInt(3) - 1));
        int newPed1Col = Math.max(PATH_START_COL, Math.min(PATH_END_COL, ped1Col + random.nextInt(3) - 1));
        if (grid[newPed1Row][newPed1Col] != STATIC_OBSTACLE) {
            ped1Row = newPed1Row; ped1Col = newPed1Col;
        }

        int newPed2Row = Math.max(0, Math.min(ROWS - 1, ped2Row + random.nextInt(3) - 1));
        int newPed2Col = Math.max(PATH_START_COL, Math.min(PATH_END_COL, ped2Col + random.nextInt(3) - 1));
        if (grid[newPed2Row][newPed2Col] != STATIC_OBSTACLE) {
            ped2Row = newPed2Row; ped2Col = newPed2Col;
        }

        // 2. Resource Drain
        batteryLevel = Math.max(0, batteryLevel - 0.05);

        // 3. FIXED AI NAVIGATION LOGIC (With Reverse Gear)
        int nextRow = robotRow + sweepDirection;
        boolean forwardBlocked = isBlocked(nextRow, robotCol);
        boolean atEndOfPath = (nextRow >= ROWS || nextRow < 0);

        if (atEndOfPath) {
            if (targetCol >= PATH_END_COL) {
                robotCol = PATH_START_COL; targetCol = PATH_START_COL; robotRow = 0; sweepDirection = 1;
                batteryLevel = 100.0; hopperLevel = 100.0; tilesSalted = 0;
                for (int r = 0; r < ROWS; r++) {
                    for (int c = 0; c < COLS; c++) {
                        if (grid[r][c] == SALTED) grid[r][c] = SNOW;
                    }
                }
            } else {
                sweepDirection *= -1;
                targetCol++;
                while (isBlocked(robotRow, targetCol) && targetCol < PATH_END_COL) {
                    targetCol++;
                }
                if (!isBlocked(robotRow, targetCol)) {
                    robotCol = targetCol;
                }
            }
        } else {
            if (!forwardBlocked) {
                if (robotCol > targetCol && !isBlocked(robotRow, robotCol - 1) && !isBlocked(nextRow, robotCol - 1)) {
                    robotCol--;
                    systemState = "RETURNING TO PATH";
                    alertColor = Color.CYAN;
                } else if (robotCol < targetCol && !isBlocked(robotRow, robotCol + 1) && !isBlocked(nextRow, robotCol + 1)) {
                    robotCol++;
                    systemState = "RETURNING TO PATH";
                    alertColor = Color.CYAN;
                } else {
                    robotRow += sweepDirection;
                    systemState = "NOMINAL - AUTO SWEEP";
                    alertColor = NEON_GREEN;
                }
            } else {
                // FORWARD IS BLOCKED. We must sidestep or reverse!
                // Try Right
                if (!isBlocked(robotRow, robotCol + 1) && robotCol < PATH_END_COL) {
                    robotCol++;
                    systemState = "AVOIDING OBSTACLE (R)";
                    alertColor = Color.YELLOW;
                }
                // Try Left
                else if (!isBlocked(robotRow, robotCol - 1) && robotCol > PATH_START_COL) {
                    robotCol--;
                    systemState = "AVOIDING OBSTACLE (L)";
                    alertColor = Color.YELLOW;
                }
                // TRAPPED: Try Reverse!
                else if (!isBlocked(robotRow - sweepDirection, robotCol)) {
                    robotRow -= sweepDirection;
                    systemState = "REVERSING OUT OF TRAP";
                    alertColor = Color.ORANGE;
                }
                // Boxed in completely (surrounded by pedestrians)
                else {
                    systemState = "WAITING FOR CLEARANCE";
                    alertColor = Color.RED;
                }
            }
        }

        // 4. Dispense Salt
        if (grid[robotRow][robotCol] == SNOW && hopperLevel > 0) {
            grid[robotRow][robotCol] = SALTED;
            tilesSalted++;
            hopperLevel -= 0.1;
        }

        repaint();
    }
    public static void main(String[] args) {
        JFrame frame = new JFrame("Autonomous Salting Robot Simulation");
        SaltingSimulator sim = new SaltingSimulator();

        frame.add(sim);
        frame.setSize((COLS * TILE_SIZE) + 330, (ROWS * TILE_SIZE) + 40);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }
}
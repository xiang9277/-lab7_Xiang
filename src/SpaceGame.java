/** Project: Solo Lab 7 Assignment
 * Purpose Details: Solo Lab7 Assignment Space Game Mods
 * Course: IST242
 * Author: zizhou xiang
 * Date Developed: 4/30/2026
 * Last Date Changed: 5/3/2026
 * Rev: 1.0
 */
import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.util.ArrayList;
import java.util.Random;
import javax.sound.sampled.*;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;

public class SpaceGame extends JFrame implements KeyListener, ActionListener {

    private GamePanel gamePanel;
    private Timer timer;

    public SpaceGame() {
        setTitle("Lab7 Space Game");
        setSize(800, 600);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(false);

        gamePanel = new GamePanel();
        add(gamePanel);
        addKeyListener(this);
        timer = new Timer(16, this);
        timer.start();
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        gamePanel.updateGame();
        gamePanel.repaint();
    }

    @Override
    public void keyPressed(KeyEvent e) {
        gamePanel.keyPressed(e.getKeyCode());
    }

    @Override public void keyReleased(KeyEvent e) {}
    @Override public void keyTyped(KeyEvent e) {}

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            new SpaceGame().setVisible(true);
        });
    }
}

class GamePanel extends JPanel {
    private int shipX = 350;
    private int shipY = 450;
    private ArrayList<Star> stars;
    private Random rand;
    private int score = 0;
    private int health = 5;
    private boolean shieldOn = false;
    private int countdown = 60;
    private long lastTime;
    private int level = 1;
    private ArrayList<Obstacle> obstacles;
    private ArrayList<PowerUp> powerUps;
    private ArrayList<Bullet> bullets;

    private boolean gameOver = false;
    private boolean levelComplete = false;

    private Image shipImg;
    private Image rockImg;

    public GamePanel() {
        setBackground(Color.BLACK);
        rand = new Random();
        stars = new ArrayList<>();
        obstacles = new ArrayList<>();
        powerUps = new ArrayList<>();
        bullets = new ArrayList<>();
        lastTime = System.currentTimeMillis();
        createStars();


        try {
            URL shipUrl = getClass().getResource("ship.png");
            URL rockUrl = getClass().getResource("rock.png");

            if (shipUrl != null) shipImg = new ImageIcon(shipUrl).getImage();
            else shipImg = new ImageIcon("ship.png").getImage();

            if (rockUrl != null) rockImg = new ImageIcon(rockUrl).getImage();
            else rockImg = new ImageIcon("rock.png").getImage();

            System.out.println("✅ 图片加载成功！");
        } catch (Exception e) {
            System.out.println("❌ 图片加载失败，使用默认图形");
            shipImg = null;
            rockImg = null;
        }
    }


    private void playSound(String filename) {
        try {

            URL soundUrl = getClass().getResource(filename);
            if (soundUrl == null) {
                System.out.println("⚠️ 音效文件未找到（类路径）：" + filename);

                File soundFile = new File(filename);
                if (!soundFile.exists()) {
                    System.out.println("⚠️ 音效文件未找到（文件系统）：" + filename);
                    return;
                }
                soundUrl = soundFile.toURI().toURL();
            }

            AudioInputStream audio = AudioSystem.getAudioInputStream(soundUrl);
            Clip clip = AudioSystem.getClip();
            clip.open(audio);
            clip.setFramePosition(0); // 从头播放
            clip.start();


            clip.addLineListener(event -> {
                if (event.getType() == LineEvent.Type.STOP) {
                    clip.close();
                    try {
                        audio.close();
                    } catch (IOException ex) {
                        ex.printStackTrace();
                    }
                }
            });
            System.out.println("🔊 播放音效：" + filename);
        } catch (Exception e) {
            System.out.println("❌ 播放音效失败：" + filename);
            e.printStackTrace();
        }
    }

    private void createStars() {
        for (int i = 0; i < 150; i++) {
            stars.add(new Star(
                    rand.nextInt(800),
                    rand.nextInt(600),
                    new Color(rand.nextInt(256), rand.nextInt(256), rand.nextInt(256))
            ));
        }
    }

    public void updateGame() {
        if (gameOver || levelComplete) return;

        moveStars();
        spawnObstacles();
        spawnPowerUps();
        moveObstacles();
        movePowerUps();
        moveBullets();
        checkCollisions();
        updateTimer();
        updateLevel();
        checkGameState();
    }

    private void checkGameState() {
        if (health <= 0) {
            gameOver = true;
            playSound("gameover.wav");
        }
        if (countdown <= 0 && health > 0) {
            levelComplete = true;
        }
    }

    private void nextLevel() {
        level++;
        countdown = 60;
        obstacles.clear();
        powerUps.clear();
        bullets.clear();
        shipX = 350;
        shipY = 450;
        levelComplete = false;
    }

    private void restartGame() {
        shipX = 350;
        shipY = 450;
        score = 0;
        health = 5;
        shieldOn = false;
        countdown = 60;
        level = 1;
        obstacles.clear();
        powerUps.clear();
        bullets.clear();
        lastTime = System.currentTimeMillis();
        gameOver = false;
        levelComplete = false;
    }

    private void moveStars() {
        for (Star s : stars) {
            s.y++;
            if (s.y > 600) s.y = 0;
        }
    }

    private void spawnObstacles() {
        int spawnRate = Math.max(10, 60 - level * 5);
        if (rand.nextInt(spawnRate) == 0) {
            obstacles.add(new Obstacle(rand.nextInt(700), 0, rand.nextInt(4)));
        }
    }

    private void spawnPowerUps() {
        if (rand.nextInt(500) == 0) {
            powerUps.add(new PowerUp(rand.nextInt(700), 0));
        }
    }

    private void moveObstacles() {
        for (Obstacle o : obstacles) o.y += 3 + level;
    }

    private void movePowerUps() {
        for (PowerUp p : powerUps) p.y += 2;
    }

    private void moveBullets() {
        for (int i = bullets.size() - 1; i >= 0; i--) {
            Bullet b = bullets.get(i);
            b.y -= 5;
            if (b.y < 0) bullets.remove(i);
        }
    }

    private void checkCollisions() {
        Rectangle ship = new Rectangle(shipX, shipY, 50, 50);

        for (int i = obstacles.size() - 1; i >= 0; i--) {
            Obstacle o = obstacles.get(i);
            Rectangle oRect = new Rectangle(o.x, o.y, 40, 40);
            if (ship.intersects(oRect) && !shieldOn) {
                health--;
                playSound("hit.wav");
                obstacles.remove(i);
            }

            for (int j = bullets.size() - 1; j >= 0; j--) {
                Bullet b = bullets.get(j);
                Rectangle bRect = new Rectangle(b.x, b.y, 5, 10);
                if (bRect.intersects(oRect)) {
                    obstacles.remove(i);
                    bullets.remove(j);
                    score += 5;
                }
            }
        }

        for (int i = powerUps.size() - 1; i >= 0; i--) {
            PowerUp p = powerUps.get(i);
            Rectangle pRect = new Rectangle(p.x, p.y, 30, 30);
            if (ship.intersects(pRect)) {
                health = Math.min(health + 1, 5);
                powerUps.remove(i);
            }
        }
    }

    private void updateTimer() {
        if (System.currentTimeMillis() - lastTime > 1000) {
            countdown--;
            lastTime = System.currentTimeMillis();
        }
    }

    private void updateLevel() {
        if (score > level * 50) level++;
    }

    public void keyPressed(int keyCode) {
        if (keyCode == KeyEvent.VK_R) {
            if (levelComplete) {
                nextLevel();
            } else {
                restartGame();
            }
            return;
        }

        if (gameOver || levelComplete) return;

        if (keyCode == KeyEvent.VK_LEFT) shipX -= 8;
        if (keyCode == KeyEvent.VK_RIGHT) shipX += 8;
        if (keyCode == KeyEvent.VK_UP) shipY -= 8;
        if (keyCode == KeyEvent.VK_DOWN) shipY += 8;
        if (keyCode == KeyEvent.VK_SPACE) {
            bullets.add(new Bullet(shipX + 22, shipY - 5));
            playSound("laser.wav");
        }
        if (keyCode == KeyEvent.VK_S) shieldOn = !shieldOn;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        drawStars(g);
        drawShip(g);
        drawBullets(g);
        drawObstacles(g);
        drawPowerUps(g);
        drawUI(g);

        if (gameOver) drawGameOver(g);
        if (levelComplete) drawLevelComplete(g);
    }

    private void drawStars(Graphics g) {
        for (Star s : stars) {
            g.setColor(s.color);
            g.fillOval(s.x, s.y, 2, 2);
        }
    }

    private void drawShip(Graphics g) {
        if (shipImg != null) {
            g.drawImage(shipImg, shipX, shipY, 50, 50, this);
        } else {
            g.setColor(Color.CYAN);
            g.fillRect(shipX, shipY, 50, 50);
        }

        if (shieldOn) {
            g.setColor(Color.BLUE);
            g.drawOval(shipX - 10, shipY - 10, 70, 70);
        }
    }

    private void drawBullets(Graphics g) {
        g.setColor(Color.YELLOW);
        for (Bullet b : bullets) g.fillRect(b.x, b.y, 5, 10);
    }

    private void drawObstacles(Graphics g) {
        if (rockImg != null) {
            for (Obstacle o : obstacles) {
                g.drawImage(rockImg, o.x, o.y, 40, 40, this);
            }
        } else {
            Color[] colors = {Color.RED, Color.ORANGE, Color.MAGENTA, Color.PINK};
            for (Obstacle o : obstacles) {
                g.setColor(colors[o.frame]);
                g.fillRect(o.x, o.y, 40, 40);
            }
        }
    }

    private void drawPowerUps(Graphics g) {
        g.setColor(Color.GREEN);
        for (PowerUp p : powerUps) g.fillOval(p.x, p.y, 30, 30);
    }

    private void drawUI(Graphics g) {
        g.setColor(Color.BLUE);
        g.setFont(new Font("Arial", Font.BOLD, 20));
        g.drawString("Score: " + score, 20, 30);
        g.drawString("Health: " + health, 200, 30);
        g.drawString("Shield (S): " + (shieldOn ? "ON" : "OFF"), 380, 30);
        g.drawString("Time: " + countdown, 600, 30);
        g.drawString("Level: " + level, 600, 60);
    }

    private void drawGameOver(Graphics g) {
        g.setColor(Color.RED);
        g.setFont(new Font("Arial", Font.BOLD, 80));
        g.drawString("GAME OVER", 200, 280);
        g.setFont(new Font("Arial", Font.BOLD, 30));
        g.drawString("Final Score: " + score, 280, 340);
        g.drawString("Press R to Restart", 260, 390);
    }

    private void drawLevelComplete(Graphics g) {
        g.setColor(Color.GREEN);
        g.setFont(new Font("Arial", Font.BOLD, 70));
        g.drawString("LEVEL CLEAR", 180, 280);
        g.setFont(new Font("Arial", Font.BOLD, 30));
        g.drawString("Press R to Next Level", 240, 350);
    }
}

class Star {
    int x, y;
    Color color;
    public Star(int x, int y, Color color) {
        this.x = x;
        this.y = y;
        this.color = color;
    }
}

class Obstacle {
    int x, y, frame;
    public Obstacle(int x, int y, int frame) {
        this.x = x;
        this.y = y;
        this.frame = frame;
    }
}

class PowerUp {
    int x, y;
    public PowerUp(int x, int y) {
        this.x = x;
        this.y = y;
    }
}

class Bullet {
    int x, y;
    public Bullet(int x, int y) {
        this.x = x;
        this.y = y;
    }
}
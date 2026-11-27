
package com.drawsync;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.net.URL;
import java.util.function.Consumer;

public class DrawSync {

    enum Tool {
        PENCIL, LINE, RECTANGLE, CIRCLE, ERASER
    }

    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {

            JFrame frame = new JFrame("DrawSync - Collaborative Whiteboard");

            // Set custom application icon
            URL iconURL = DrawSync.class.getResource("/app-icon.png");

            if (iconURL != null) {
                ImageIcon appIcon = new ImageIcon(iconURL);
                frame.setIconImage(appIcon.getImage());
            } else {
                System.out.println("Application icon not found!");
            }

            frame.setSize(1100, 700);
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setLocationRelativeTo(null);
            frame.setLayout(new BorderLayout());

            NetworkManager network = new NetworkManager();

            // Top toolbar
            JPanel toolbar = new JPanel();
            toolbar.setBackground(new Color(235, 225, 255));

            // Add DrawSync logo
            URL logoURL = DrawSync.class.getResource("/logo.png");

            if (logoURL != null) {

                ImageIcon originalLogo = new ImageIcon(logoURL);

                Image scaledLogo = originalLogo.getImage()
                    .getScaledInstance(150, 41, Image.SCALE_SMOOTH);

                JLabel logoLabel = new JLabel(
                    new ImageIcon(scaledLogo)
                );

                toolbar.add(logoLabel);

            } else {
                System.out.println("DrawSync logo not found!");
            }

            JLabel status = new JLabel("Welcome to DrawSync");

            status.setBorder(
                BorderFactory.createEmptyBorder(10, 5, 10, 5)
            );

            DrawCanvas canvas = new DrawCanvas();
            canvas.setMessageSender(network::sendMessage);

            JButton pencil = new JButton("Pencil");
            JButton line = new JButton("Line");
            JButton rectangle = new JButton("Rectangle");
            JButton circle = new JButton("Circle");
            JButton eraser = new JButton("Eraser");
            JButton clear = new JButton("Clear Board");

            JButton host = new JButton("Host");
            JButton join = new JButton("Join");

            toolbar.add(pencil);
            toolbar.add(line);
            toolbar.add(rectangle);
            toolbar.add(circle);
            toolbar.add(eraser);
            toolbar.add(clear);
            toolbar.add(host);
            toolbar.add(join);

            // Pencil
            pencil.addActionListener(e -> {
                canvas.setTool(Tool.PENCIL);
                status.setText("Pencil selected");
            });

            // Line
            line.addActionListener(e -> {
                canvas.setTool(Tool.LINE);
                status.setText("Line selected");
            });

            // Rectangle
            rectangle.addActionListener(e -> {
                canvas.setTool(Tool.RECTANGLE);
                status.setText("Rectangle selected");
            });

            // Circle
            circle.addActionListener(e -> {
                canvas.setTool(Tool.CIRCLE);
                status.setText("Circle selected");
            });

            // Eraser
            eraser.addActionListener(e -> {
                canvas.setTool(Tool.ERASER);
                status.setText("Eraser selected");
            });

            // Clear Board
            clear.addActionListener(e -> {
                canvas.clearBoard();
                network.sendMessage("CLEAR");
                status.setText("Board cleared");
            });

            // Start server and connect host
            host.addActionListener(e -> {

                try {

                    network.startHost(message ->
                        SwingUtilities.invokeLater(() ->
                            canvas.applyRemoteMessage(message)
                        )
                    );

                    status.setText("Hosting on port 5000");
                    host.setEnabled(false);

                    JOptionPane.showMessageDialog(
                        frame,
                        "Server started!\nAnother user can join using 127.0.0.1."
                    );

                } catch (Exception ex) {

                    JOptionPane.showMessageDialog(
                        frame,
                        "Could not start server:\n" + ex.getMessage(),
                        "Connection Error",
                        JOptionPane.ERROR_MESSAGE
                    );
                }
            });

            // Join another user's server
            join.addActionListener(e -> {

                String ip = JOptionPane.showInputDialog(
                    frame,
                    "Enter Host IP Address:",
                    "127.0.0.1"
                );

                if (ip == null || ip.trim().isEmpty()) {
                    return;
                }

                try {

                    network.connectToServer(
                        ip.trim(),
                        message -> SwingUtilities.invokeLater(() ->
                            canvas.applyRemoteMessage(message)
                        )
                    );

                    status.setText("Connected to " + ip.trim());
                    join.setEnabled(false);

                } catch (Exception ex) {

                    JOptionPane.showMessageDialog(
                        frame,
                        "Could not connect:\n" + ex.getMessage(),
                        "Connection Error",
                        JOptionPane.ERROR_MESSAGE
                    );
                }
            });

            // Add components to frame
            frame.add(toolbar, BorderLayout.NORTH);
            frame.add(canvas, BorderLayout.CENTER);
            frame.add(status, BorderLayout.SOUTH);

            // Close network connections when application closes
            frame.addWindowListener(new WindowAdapter() {

                @Override
                public void windowClosing(WindowEvent e) {
                    network.close();
                }
            });

            frame.setVisible(true);
        });
    }

    // Drawing Canvas
    static class DrawCanvas extends JPanel {

        private Tool currentTool = Tool.PENCIL;

        private BufferedImage image;

        private int startX, startY;
        private int currentX, currentY;
        private int lastX, lastY;

        private boolean previewShape = false;

        private Consumer<String> messageSender;

        DrawCanvas() {

            setBackground(Color.WHITE);

            addComponentListener(new ComponentAdapter() {

                @Override
                public void componentResized(ComponentEvent e) {
                    resizeImage();
                }
            });

            addMouseListener(new MouseAdapter() {

                @Override
                public void mousePressed(MouseEvent e) {

                    startX = e.getX();
                    startY = e.getY();

                    currentX = startX;
                    currentY = startY;

                    lastX = startX;
                    lastY = startY;

                    // Enable preview only for shape tools
                    previewShape = (
                        currentTool == Tool.LINE ||
                        currentTool == Tool.RECTANGLE ||
                        currentTool == Tool.CIRCLE
                    );
                }

                @Override
                public void mouseReleased(MouseEvent e) {

                    currentX = e.getX();
                    currentY = e.getY();

                    if (currentTool == Tool.LINE ||
                        currentTool == Tool.RECTANGLE ||
                        currentTool == Tool.CIRCLE) {

                        drawShape();

                        sendMessage(
                            "SHAPE|" + currentTool + "|" +
                            startX + "|" + startY + "|" +
                            currentX + "|" + currentY
                        );
                    }

                    // Stop preview after drawing
                    previewShape = false;

                    repaint();
                }
            });

            addMouseMotionListener(new MouseMotionAdapter() {

                @Override
                public void mouseDragged(MouseEvent e) {

                    currentX = e.getX();
                    currentY = e.getY();

                    if (currentTool == Tool.PENCIL ||
                        currentTool == Tool.ERASER) {

                        drawSegment(
                            lastX, lastY, currentX, currentY,
                            currentTool == Tool.ERASER
                        );

                        sendMessage(
                            "SEG|" + currentTool + "|" +
                            lastX + "|" + lastY + "|" +
                            currentX + "|" + currentY
                        );

                        lastX = currentX;
                        lastY = currentY;
                    }

                    repaint();
                }
            });
        }

        void setMessageSender(Consumer<String> sender) {
            messageSender = sender;
        }

        private void sendMessage(String message) {

            if (messageSender != null) {
                messageSender.accept(message);
            }
        }

        void setTool(Tool tool) {
            currentTool = tool;
        }

        // Resize drawing image
        private void resizeImage() {

            if (getWidth() <= 0 || getHeight() <= 0) {
                return;
            }

            BufferedImage newImage = new BufferedImage(
                getWidth(),
                getHeight(),
                BufferedImage.TYPE_INT_RGB
            );

            Graphics2D g = newImage.createGraphics();

            g.setColor(Color.WHITE);
            g.fillRect(0, 0, getWidth(), getHeight());

            if (image != null) {
                g.drawImage(image, 0, 0, null);
            }

            g.dispose();

            image = newImage;

            repaint();
        }

        private void ensureImage() {

            if (image == null) {
                resizeImage();
            }
        }

        // Draw pencil or eraser segment
        private void drawSegment(
            int x1, int y1, int x2, int y2, boolean erase) {

            ensureImage();

            if (image == null) {
                return;
            }

            Graphics2D g = image.createGraphics();

            g.setColor(erase ? Color.WHITE : Color.BLACK);

            g.setStroke(new BasicStroke(
                erase ? 20 : 3,
                BasicStroke.CAP_ROUND,
                BasicStroke.JOIN_ROUND
            ));

            g.drawLine(x1, y1, x2, y2);

            g.dispose();

            repaint();
        }

        // Draw shapes on permanent image
        private void drawShapeOnImage(
            Tool tool, int x1, int y1, int x2, int y2) {

            ensureImage();

            if (image == null) {
                return;
            }

            Graphics2D g = image.createGraphics();

            g.setColor(Color.BLACK);
            g.setStroke(new BasicStroke(3));

            int x = Math.min(x1, x2);
            int y = Math.min(y1, y2);

            int width = Math.abs(x2 - x1);
            int height = Math.abs(y2 - y1);

            switch (tool) {

                case LINE:
                    g.drawLine(x1, y1, x2, y2);
                    break;

                case RECTANGLE:
                    g.drawRect(x, y, width, height);
                    break;

                case CIRCLE:
                    g.drawOval(x, y, width, height);
                    break;

                default:
                    break;
            }

            g.dispose();

            repaint();
        }

        private void drawShape() {

            drawShapeOnImage(
                currentTool, startX, startY, currentX, currentY
            );
        }

        // Process drawing received from another user
        void applyRemoteMessage(String message) {

            try {

                String[] data = message.split("\\|");

                switch (data[0]) {

                    case "SEG": {

                        Tool tool = Tool.valueOf(data[1]);

                        int x1 = Integer.parseInt(data[2]);
                        int y1 = Integer.parseInt(data[3]);
                        int x2 = Integer.parseInt(data[4]);
                        int y2 = Integer.parseInt(data[5]);

                        drawSegment(
                            x1, y1, x2, y2,
                            tool == Tool.ERASER
                        );

                        break;
                    }

                    case "SHAPE": {

                        Tool tool = Tool.valueOf(data[1]);

                        int x1 = Integer.parseInt(data[2]);
                        int y1 = Integer.parseInt(data[3]);
                        int x2 = Integer.parseInt(data[4]);
                        int y2 = Integer.parseInt(data[5]);

                        drawShapeOnImage(tool, x1, y1, x2, y2);

                        break;
                    }

                    case "CLEAR":
                        clearBoard();
                        break;

                    default:
                        System.out.println("Unknown drawing message");
                }

            } catch (Exception ex) {

                System.out.println(
                    "Could not process drawing message: " + ex.getMessage()
                );
            }
        }

        // Clear complete drawing board
        void clearBoard() {

            previewShape = false;

            ensureImage();

            if (image != null) {

                Graphics2D g = image.createGraphics();

                g.setColor(Color.WHITE);

                g.fillRect(
                    0, 0, image.getWidth(), image.getHeight()
                );

                g.dispose();
            }

            repaint();
        }

        // Paint canvas and shape preview
        @Override
        protected void paintComponent(Graphics g) {

            super.paintComponent(g);

            ensureImage();

            if (image != null) {
                g.drawImage(image, 0, 0, null);
            }

            // Temporary shape preview while dragging
            if (previewShape) {

                Graphics2D g2 = (Graphics2D) g.create();

                g2.setColor(Color.BLACK);
                g2.setStroke(new BasicStroke(3));

                int x = Math.min(startX, currentX);
                int y = Math.min(startY, currentY);

                int width = Math.abs(currentX - startX);
                int height = Math.abs(currentY - startY);

                if (currentTool == Tool.LINE) {

                    g2.drawLine(
                        startX, startY, currentX, currentY
                    );

                } else if (currentTool == Tool.RECTANGLE) {

                    g2.drawRect(x, y, width, height);

                } else if (currentTool == Tool.CIRCLE) {

                    g2.drawOval(x, y, width, height);
                }

                g2.dispose();
            }
        }
    }
}

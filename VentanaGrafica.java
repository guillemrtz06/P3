import javax.swing.*;
import java.awt.*;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class VentanaGrafica extends JFrame {

    public static class RegistroEstado {
        public int instante;
        public List<Particion> particiones;
        public String evento;

        public RegistroEstado(int instante, List<Particion> particiones, String evento) {
            this.instante = instante;
            this.particiones = particiones;
            this.evento = evento;
        }
    }

    public VentanaGrafica(List<RegistroEstado> historial, String algoritmo, int memTotal) {
        setTitle("Mapa de Memoria - Algoritmo " + algoritmo.toUpperCase());
        setSize(920, 600);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);

        JPanel panelDibujo = new JPanel() {
            private final Map<String, Color> colores = new HashMap<>();
            private final Color[] paleta = {
                new Color(78, 121, 167), new Color(242, 142, 43), new Color(225, 87, 89),
                new Color(118, 183, 178), new Color(89, 161, 79), new Color(237, 201, 72),
                new Color(176, 122, 161), new Color(255, 157, 167)
            };

            private Color getColor(String estado) {
                if (estado.equals("hueco")) return new Color(225, 230, 235);
                return colores.computeIfAbsent(estado, k -> paleta[colores.size() % paleta.length]);
            }

            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                int y = 30;
                int altoBarra = 42;
                int margenIzq = 190;
                int anchoTotal = 660;

                for (RegistroEstado reg : historial) {
                    // Texto a la izquierda (instante y evento)
                    g2.setColor(Color.DARK_GRAY);
                    g2.setFont(new Font("Monospaced", Font.BOLD, 12));
                    g2.drawString("t = " + reg.instante, 15, y + 18);
                    g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
                    g2.drawString(reg.evento, 15, y + 34);

                    // Dibujar cada partición proporcional a su tamaño
                    for (Particion p : reg.particiones) {
                        int x = margenIzq + (int) (((double) p.inicio / memTotal) * anchoTotal);
                        int w = (int) (((double) p.tamano / memTotal) * anchoTotal);

                        g2.setColor(getColor(p.estado));
                        g2.fillRect(x, y, w, altoBarra);

                        g2.setColor(Color.BLACK);
                        g2.drawRect(x, y, w, altoBarra);

                        g2.setFont(new Font("SansSerif", p.esHueco() ? Font.PLAIN : Font.BOLD, 11));
                        String texto = p.estado + " (" + p.tamano + ")";
                        FontMetrics fm = g2.getFontMetrics();
                        if (fm.stringWidth(texto) < w - 4) {
                            g2.drawString(texto, x + (w - fm.stringWidth(texto)) / 2, y + 25);
                        } else {
                            g2.drawString(p.estado, x + 3, y + 25);
                        }
                    }
                    y += altoBarra + 25;
                }
                setPreferredSize(new Dimension(880, y + 20));
                revalidate();
            }
        };

        panelDibujo.setBackground(Color.WHITE);
        JScrollPane scroll = new JScrollPane(panelDibujo);
        add(scroll);
        setVisible(true);
    }
}
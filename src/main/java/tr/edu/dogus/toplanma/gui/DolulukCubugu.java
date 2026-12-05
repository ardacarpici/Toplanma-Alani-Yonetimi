package tr.edu.dogus.toplanma.gui;

import javax.swing.JComponent;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

// Hazır JProgressBar'ın rengi bazı temalarda değiştirilemediği için kendi çizdiğimiz doluluk çubuğu
public class DolulukCubugu extends JComponent {

    private double oran;

    public DolulukCubugu(double oran) {
        this.oran = oran;
        setPreferredSize(new Dimension(200, 22));
    }

    public void setOran(double oran) {
        this.oran = oran;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        // Kenarların tırtıklı görünmemesi için yumuşatma açılıyor
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();
        g2.setColor(new Color(0xE0E0E0));
        g2.fillRoundRect(0, 0, w, h, h, h);

        int dolu = (int) (w * Math.min(oran, 1.0));
        g2.setColor(Renkler.dolulukRengi(oran));
        g2.fillRoundRect(0, 0, dolu, h, h, h);

        String yazi = String.format("%%%.0f", oran * 100);
        g2.setFont(getFont().deriveFont(Font.BOLD, 12f));
        FontMetrics fm = g2.getFontMetrics();
        int x = (w - fm.stringWidth(yazi)) / 2;
        int y = (h - fm.getHeight()) / 2 + fm.getAscent();
        g2.setColor(Color.BLACK);
        g2.drawString(yazi, x, y);
        g2.dispose();
    }
}

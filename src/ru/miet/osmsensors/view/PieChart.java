package ru.miet.osmsensors.view;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.geom.Arc2D;
import java.awt.geom.Rectangle2D;

import javax.swing.JPanel;

@SuppressWarnings("serial")
public class PieChart extends JPanel{
	int okCount, warnCount, errCount, okPercent, warnPercent, errPercent;
	double centerX, centerY, radius;
	Arc2D okArc, warnArc, errArc;
	public PieChart() {
		super();
		setPreferredSize(new Dimension(400, 200));
		okCount = 1;
		warnCount = 0;
		errCount = 0;
		okPercent = 100;
		warnPercent = 0;
		errPercent = 0;
		centerX = 100;
		centerY = 100;
		radius = 75;
		okArc = new Arc2D.Double(centerX-radius, centerY-radius, 2*radius, 2*radius, 0, 360, Arc2D.PIE);
		warnArc = new Arc2D.Double(centerX-radius, centerY-radius, 2*radius, 2*radius, 0, 0, Arc2D.PIE);
		errArc = new Arc2D.Double(centerX-radius, centerY-radius, 2*radius, 2*radius, 0, 0, Arc2D.PIE);
	}
	
	public void recalc(int ok, int warn, int err) {
		okCount = ok;
		warnCount = warn;
		errCount = err;
		okPercent = Math.round(ok/((float)ok + warn + err) * 100);
		warnPercent = Math.round(warn/((float)ok + warn + err) * 100);
		errPercent = Math.round(err/((float)ok + warn + err) * 100);
		double phi1 = ok/((double)ok + warn + err) * 360;
		double phi2 = warn/((double)ok + warn + err) * 360;
		
		okArc = new Arc2D.Double(centerX - radius, centerY - radius, 2*radius, 2*radius, 90 - phi1, phi1, Arc2D.PIE);
		warnArc = new Arc2D.Double(centerX - radius, centerY - radius, 2*radius, 2*radius, 90 - phi1 - phi2, phi2, Arc2D.PIE);
		errArc = new Arc2D.Double(centerX - radius, centerY - radius, 2*radius, 2*radius, -270, 360 - phi1 - phi2, Arc2D.PIE);
		
		repaint();
	}
	
	public void paintComponent(Graphics g) {
		super.paintComponent(g);
		Graphics2D g2 = (Graphics2D)g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    	g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    	
		g2.setColor(Color.GREEN);
		g2.fill(okArc);
		g2.fillRect((int)(centerX + radius + 20), (int)centerY - 30, 10, 10);
		g2.setColor(Color.YELLOW);
		g2.fill(warnArc);
		g2.fillRect((int)(centerX + radius + 20), (int)centerY - 5, 10, 10);
		g2.setColor(Color.RED);
		g2.fill(errArc);
		g2.fillRect((int)(centerX + radius + 20), (int)centerY + 20, 10, 10);
		
		g2.setColor(Color.BLACK);
		FontRenderContext frc = g2.getFontRenderContext();
		Rectangle2D bounds = g2.getFont().createGlyphVector(frc, "E").getVisualBounds();
		double baselineOffset = -bounds.getCenterY();
		g2.drawString("OK - " + String.valueOf(okPercent)+"%", (int)(centerX + radius + 40), (int)Math.round(centerY - 30 + 5.0 + baselineOffset));
		g2.drawString("WARNING - " + String.valueOf(warnPercent)+"%", (int)(centerX + radius + 40), (int)Math.round(centerY - 5 + 5.0 + baselineOffset));
		g2.drawString("ERROR - " + String.valueOf(errPercent)+"%", (int)(centerX + radius + 40), (int)Math.round(centerY + 20 + 5.0 + baselineOffset));
	}
}

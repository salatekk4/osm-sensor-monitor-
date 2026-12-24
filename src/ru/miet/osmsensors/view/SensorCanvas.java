package ru.miet.osmsensors.view;

import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.*;
import javax.swing.*;
import javax.swing.SwingUtilities;
import java.util.List;
import java.util.HashSet;
import java.lang.InterruptedException;
import org.jxmapviewer.JXMapViewer;
import org.jxmapviewer.JXMapKit;
import ru.miet.osmsensors.model.*;

@SuppressWarnings("serial")
public class SensorCanvas extends JPanel {
	private Sensor[] sensors;
	private Sensor[] allSensors;
	
	private MapViewport viewport;
	private JXMapKit mapKit;
	private JXMapViewer mapViewer;
	
	private JLayeredPane layeredPane;
	
	private JPanel tablePanel;
	private JScrollPane scrollPane;
	private SensorTableModel sensorTable;
	private JTable table;
	private SensorFieldPanel fieldPanel;
	
	private JButton addButton;
	private JButton changeButton;
	private JButton deleteButton;
	private JButton clearButton;
	
	private SensorInfoPanel infoPanel;
	
	private PieChart pieChart;
	private JButton graphButton;
	private GraphPanel graphPanel;
	private Thread graphUpdater;
	
	private boolean showLabels = false;
	
	
	public SensorCanvas() {
		sensors = new Sensor[0];
		allSensors = new Sensor[0];
		viewport = new MapViewport();
		setLayout(new BorderLayout());
		setBackground(Color.WHITE);
		setPreferredSize(new Dimension(800, 600));
		showLabels = (sensors.length <= 40);
		
		MapLoader map = new MapLoader();
		mapKit = map.getMapKit();
		mapViewer = mapKit.getMainMap();
		
		tablePanel = new JPanel();
		tablePanel.setLayout(new GridBagLayout());
		tablePanel.setPreferredSize(new Dimension(400, 370));
		
		scrollPane = new JScrollPane();
		scrollPane.setPreferredSize(new Dimension(400, 300));
		
		sensorTable = new SensorTableModel();
		table = new JTable(sensorTable);
		scrollPane.setViewportView(table);
		
		addButton = new JButton("Добавить");
		changeButton = new JButton("Изменить");
		deleteButton = new JButton("Удалить");
		clearButton = new JButton("Сброс");
		JButton[] buttons = {addButton, changeButton, deleteButton, clearButton};
		String[] eventNames = {"addSensor", "updateSensor", "deleteSensor", "clearForm"};
		for (int i = 0; i < buttons.length; i++) {
			String eventName = eventNames[i];
			buttons[i].addActionListener(e -> firePropertyChange(eventName, null, fieldPanel.getFormData()));
		}
		
		fieldPanel = new SensorFieldPanel();
		
		infoPanel = new SensorInfoPanel();
		infoPanel.setVisible(false);
		
		pieChart = new PieChart();
		
		graphPanel = new GraphPanel();
		graphButton = new JButton("Открыть графики");
		graphButton.addActionListener(e -> {
			if (!graphPanel.isVisible()) {
				graphPanel.setVisible(true);
				graphButton.setText("Закрыть графики");
			}
			else {
				graphPanel.setVisible(false);
				graphButton.setText("Открыть графики");
			}
		});
		graphUpdater = new Thread() {
			public void run() {
				try {
					for (;;) {
						int ok = 0;
						int warning = 0;
						int error = 0;
						for (Sensor sensor: allSensors) {
							if (sensor.getStatus().equals("OK")) {
								ok++;
							}
							else if (sensor.getStatus().equals("WARNING")) {
								warning++;
							}
							else error++;
						}
						graphPanel.update(ok, warning, error);
						sleep(1000);
					}
				} catch(InterruptedException e) {
					return;
				}
			}
		};
		graphUpdater.start();
		
		GridBagConstraints gbc = new GridBagConstraints();
		gbc.gridx = 0;
		gbc.gridy = 0;
		gbc.gridwidth = 4;
		gbc.weighty = 1;
		gbc.weightx = 1;
		gbc.anchor = GridBagConstraints.FIRST_LINE_END;
		tablePanel.add(scrollPane, gbc);
		gbc.gridy = 1;
		gbc.gridwidth = 1;
		gbc.anchor = GridBagConstraints.CENTER;
		gbc.fill = GridBagConstraints.BOTH;
		for (int i = 0; i < 4; i++) {
			gbc.gridx = i;
			tablePanel.add(buttons[i], gbc);
		}
		gbc.gridy = 2;
		gbc.gridx = 0;
		gbc.gridwidth = 4;
		gbc.fill = GridBagConstraints.NONE;
		tablePanel.add(fieldPanel, gbc);
		
		layeredPane = new JLayeredPane() {
			public Dimension getPreferredSize() {
				return getParent().getSize();
			}
			
			public void doLayout() {
				mapKit.setBounds(0, 0, getWidth()-400, getHeight());
				tablePanel.setBounds(getWidth()-400, 0, 400, 390);
				SwingUtilities.invokeLater(() -> {
					Sensor selectedSensor = infoPanel.getSensor();
					Point2D infoPoint = (selectedSensor != null) ? mapViewer.convertGeoPositionToPoint(new org.jxmapviewer.viewer.GeoPosition(infoPanel.getSensor().getY(), infoPanel.getSensor().getX())) : new Point2D.Double(0, 0);
					infoPanel.recalcPosition(infoPoint);
				});
				pieChart.setBounds(getWidth()-400, tablePanel.getHeight(), 400, 200);
				graphButton.setBounds(getWidth()-400, tablePanel.getHeight()+pieChart.getHeight(), 400, getHeight()-tablePanel.getHeight()-pieChart.getHeight());
				graphPanel.setBounds(0, 0, getWidth()-400, getHeight());
			}
		};
		layeredPane.add(mapKit, JLayeredPane.DEFAULT_LAYER);
		layeredPane.add(tablePanel, JLayeredPane.DEFAULT_LAYER+50);
		layeredPane.add(infoPanel, JLayeredPane.DEFAULT_LAYER+50);
		layeredPane.add(pieChart, JLayeredPane.DEFAULT_LAYER+50);
		layeredPane.add(graphButton, JLayeredPane.DEFAULT_LAYER+50);
		layeredPane.add(graphPanel, JLayeredPane.DEFAULT_LAYER+50);
		
		add(layeredPane, BorderLayout.CENTER);
		
		mapKit.getMainMap().setOverlayPainter((g2, viewer, w, h) -> {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        	g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        	viewport.setPanelSize(getWidth(), getHeight());
        	viewport.setPadding(40);
        	viewport.fitTo(sensors);
        	List<SensorRenderData> data = viewport.toRenderData(sensors);
        	for (SensorRenderData renderData: data) {
        		Sensor sensor = renderData.getSensor();
        		Point2D point = viewer.convertGeoPositionToPoint(new org.jxmapviewer.viewer.GeoPosition(sensor.getY(), sensor.getX()));
        		double x = point.getX();
        		double y = point.getY();
        		int osmZoom = viewer.getTileFactory().getInfo().getTotalMapZoom() - viewer.getZoom();
        		double metersPerPixel = 40075016.686 * Math.cos(Math.toRadians(sensor.getY())) / (256 * Math.pow(2, osmZoom));
        		double r = Math.max(sensor.getRadius() / metersPerPixel, 4);
        		Ellipse2D circle = new Ellipse2D.Double(x - r, y - r, 2*r, 2*r);
        		g2.setColor(renderData.getFillColor());
        		g2.fill(circle);
        		g2.setColor(renderData.getColor());
        		g2.draw(circle);
        		if (sensor.isAlarm()) {
        			g2.setColor(new Color(185, 28, 28));
        			g2.setStroke(new BasicStroke(2.0f));
        			circle = new Ellipse2D.Double(x-r-1.5, y-r-1.5, 2*r+3, 2*r+3);
        			g2.draw(circle);
        			g2.setColor(renderData.getColor());
        			g2.setStroke(new BasicStroke(1.0f));
        		}
        		if (showLabels) {
        			g2.drawString(renderData.getLabel(), (int)x, (int)y);
        		}
        	}
		});
		
		mapViewer.addMouseListener(new MouseAdapter() {
			public void mousePressed(MouseEvent e) {
				for (Sensor sensor: sensors) {
					Point2D point = mapViewer.convertGeoPositionToPoint(new org.jxmapviewer.viewer.GeoPosition(sensor.getY(), sensor.getX()));
	        		int osmZoom = mapViewer.getTileFactory().getInfo().getTotalMapZoom() - mapViewer.getZoom();
	        		double metersPerPixel = 40075016.686 * Math.cos(Math.toRadians(sensor.getY())) / (256 * Math.pow(2, osmZoom));
	        		double r = Math.max(sensor.getRadius() / metersPerPixel, 4);
					if (e.getPoint().distance(point) <= r) {
						firePropertyChange("selectSensorById", null, sensor.getId());
						fieldPanel.setSensor(sensor);
						infoPanel.setSensor(sensor, point);
						infoPanel.setVisible(true);
						break;
					}
					else infoPanel.setVisible(false);
				}
			}
		});
	}
	
	public void setSensorsCore(Sensor[] sensors) {
		this.sensors = (sensors != null) ? sensors : new Sensor[0];
		showLabels = (this.sensors.length <= 40);
		mapKit.repaint();
		sensorTable.setSensors(this.sensors);
		infoPanel.setSensor(null, new Point2D.Double(0, 0));
		infoPanel.setVisible(false);
		fieldPanel.setSensor(null);
		int ok = 0;
		int warn = 0;
		int err = 0;
		for (Sensor sensor: this.sensors) {
			if (sensor.getStatus().equals("OK")) {
				ok++;
			}
			else if (sensor.getStatus().equals("WARNING")) {
				warn++;
			}
			else err++;
		}
		if (ok + warn + err != 0) pieChart.recalc(ok, warn, err);
	}
	
	public void setSensors(Sensor[] sensors) {
		setSensorsCore(sensors);
		allSensors = sensors;
	}
	
	public void setSensors(Sensor[] allSensors, Sensor[] passedFilters) {
		setSensorsCore(passedFilters);
		this.allSensors = allSensors;
	}
	
	public void fitMapToSensors() {
		HashSet<org.jxmapviewer.viewer.GeoPosition> points = new HashSet<org.jxmapviewer.viewer.GeoPosition> ();
		for (Sensor sensor: sensors) {
			points.add(new org.jxmapviewer.viewer.GeoPosition(sensor.getY(), sensor.getX()));
		}
		mapViewer.zoomToBestFit(points, 0.9);
	}
	
	public void paintComponent(Graphics g) {
		super.paintComponent(g);
		layeredPane.moveToFront(tablePanel);
		layeredPane.moveToFront(infoPanel);
		layeredPane.moveToFront(pieChart);
		layeredPane.moveToFront(graphButton);
		layeredPane.moveToFront(graphPanel);
	}
}

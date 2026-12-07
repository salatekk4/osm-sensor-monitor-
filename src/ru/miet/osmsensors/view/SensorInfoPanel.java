package ru.miet.osmsensors.view;

import javax.swing.JPanel;
import javax.swing.JLabel;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.geom.Point2D;
import ru.miet.osmsensors.model.Sensor;

@SuppressWarnings("serial")
public class SensorInfoPanel extends JPanel{
	private Sensor sensor;
	
	private JLabel typeHeader;
	private JLabel latHeader;
	private JLabel lonHeader;
	private JLabel radiusHeader;
	private JLabel valueHeader;
	private JLabel statusHeader;
	private JLabel alarmHeader;
	
	private JLabel idLabel;
	private JLabel typeLabel;
	private JLabel latLabel;
	private JLabel lonLabel;
	private JLabel radiusLabel;
	private JLabel valueLabel;
	private JLabel statusLabel;
	private JLabel alarmLabel;
	
	private final double sidePanelWidth;
	
	public SensorInfoPanel() {
		super(new GridBagLayout());
		setPreferredSize(new Dimension(150, 150));
		sidePanelWidth = 400;
		sensor = null;
		
		typeHeader = new JLabel(" Тип:");
		latHeader = new JLabel(" Широта:");
		lonHeader = new JLabel(" Долгота:");
		radiusHeader = new JLabel(" Радиус:");
		valueHeader = new JLabel(" Значение:");
		statusHeader = new JLabel(" Статус:");
		alarmHeader = new JLabel(" Авария:");
		
		idLabel = new JLabel("");
		typeLabel = new JLabel("");
		latLabel = new JLabel("");
		lonLabel = new JLabel("");
		radiusLabel = new JLabel("");
		valueLabel = new JLabel("");
		statusLabel = new JLabel("");
		alarmLabel = new JLabel("");
		
		JLabel[] headers = {typeHeader, latHeader, lonHeader, radiusHeader, valueHeader, statusHeader, alarmHeader};
		JLabel[] labels = {typeLabel, latLabel, lonLabel, radiusLabel, valueLabel, statusLabel, alarmLabel};
		
		GridBagConstraints gbc = new GridBagConstraints();
		gbc.gridy = 0;
		gbc.gridx = 0;
		gbc.gridwidth = 2;
		gbc.weighty = 1;
		gbc.weightx = 1;
		add(idLabel, gbc);
		gbc.gridwidth = 1;
		gbc.anchor = GridBagConstraints.WEST;
		gbc.fill = GridBagConstraints.HORIZONTAL;
		for (int i = 0; i < 7; i++) {
			gbc.gridy = i+1;
			gbc.gridx = 0;
			headers[i].setAlignmentX(JLabel.LEFT_ALIGNMENT);
			add(headers[i], gbc);
			gbc.gridx = 1;
			labels[i].setAlignmentX(JLabel.LEFT_ALIGNMENT);
			add(labels[i], gbc);
		}
	}
	
	public void recalcPosition(Point2D point) {
		int x = (int)Math.max(point.getX(), 5);
		x = (int)Math.min(x, getParent().getWidth()-sidePanelWidth-getPreferredSize().getWidth()-5);
		int y = (int)Math.max(point.getY(), 5);
		y = (int)Math.min(y, getParent().getHeight()-getPreferredSize().getHeight()-5);
		setBounds(x, y, (int)getPreferredSize().getWidth(), (int)getPreferredSize().getHeight());
	}
	
	public void setSensor(Sensor sensor, Point2D point) {
		this.sensor = sensor;
		
		idLabel.setText((sensor != null) ? "#"+String.valueOf(sensor.getId()) : "");
		typeLabel.setText((sensor != null) ? sensor.getType() : "");
		latLabel.setText((sensor != null) ? String.format("%6.3f", sensor.getY()) : "");
		lonLabel.setText((sensor != null) ? String.format("%6.3f", sensor.getX()) : "");
		radiusLabel.setText((sensor != null) ? String.format("%5.3f", sensor.getRadius()) : "");
		valueLabel.setText((sensor != null) ? String.format("%6.3f", sensor.getValue()) : "");
		statusLabel.setText((sensor != null) ? sensor.getStatus() : "");
		alarmLabel.setText((sensor != null) ? (sensor.isAlarm() ? "ДА" : "нет") : "");
			
		recalcPosition(point);
	}
	
	public Sensor getSensor() {
		return sensor;
	}
}

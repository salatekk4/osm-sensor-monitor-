package ru.miet.osmsensors.view;

import javax.swing.JPanel;
import javax.swing.JLabel;
import java.awt.GridLayout;
import ru.miet.osmsensors.model.Sensor;

@SuppressWarnings("serial")
public class SensorInfoPanel extends JPanel{
	private JLabel idHeader;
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
	
	public SensorInfoPanel() {
		super(new GridLayout());
		idHeader = new JLabel("ID:");
		typeHeader = new JLabel("Тип:");
		latHeader = new JLabel("Широта:");
		lonHeader = new JLabel("Долгота:");
		radiusHeader = new JLabel("Радиус:");
		valueHeader = new JLabel("Значение:");
		statusHeader = new JLabel("Статус:");
		alarmHeader = new JLabel("Авария:");
		
		idLabel = new JLabel("");
		typeLabel = new JLabel("");
		latLabel = new JLabel("");
		lonLabel = new JLabel("");
		radiusLabel = new JLabel("");
		valueLabel = new JLabel("");
		statusLabel = new JLabel("");
		alarmLabel = new JLabel("");
	}
	
	public SensorInfoPanel(Sensor sensor) {
		this();
		idLabel.setText(String.valueOf(sensor.getId()));
		typeLabel.setText(sensor.getType());
		latLabel.setText(String.format("%6.3f", sensor.getY()));
		lonLabel.setText(String.format("%6.3f", sensor.getX()));
		radiusLabel.setText(String.format("%5.3f", sensor.getRadius()));
		valueLabel.setText(String.format("%6.3f", sensor.getValue()));
		statusLabel.setText(sensor.getStatus());
		alarmLabel.setText(sensor.isAlarm() ? "ДА" : "нет");		
	}
	
	public void setSensor(Sensor sensor) {
		idLabel.setText(String.valueOf(sensor.getId()));
		typeLabel.setText(sensor.getType());
		latLabel.setText(String.format("%6.3f", sensor.getY()));
		lonLabel.setText(String.format("%6.3f", sensor.getX()));
		radiusLabel.setText(String.format("%5.3f", sensor.getRadius()));
		valueLabel.setText(String.format("%6.3f", sensor.getValue()));
		statusLabel.setText(sensor.getStatus());
		alarmLabel.setText(sensor.isAlarm() ? "ДА" : "нет");
	}
}

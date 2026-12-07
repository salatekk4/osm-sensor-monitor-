package ru.miet.osmsensors.view;

import java.awt.Dimension;
import java.awt.GridLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import ru.miet.osmsensors.model.Sensor;

@SuppressWarnings("serial")
public class SensorFieldPanel extends JPanel{
	private JTextField idField;
	private JTextField latField;
	private JTextField lonField;
	private JTextField radiusField;
	private JTextField valueField;
	private JTextField typeField;
	private JTextField statusField;
	private JTextField alarmField;
	
	private JLabel idLabel;
	private JLabel latLabel;
	private JLabel lonLabel;
	private JLabel radiusLabel;
	private JLabel valueLabel;
	private JLabel typeLabel;
	private JLabel statusLabel;
	private JLabel alarmLabel;
	
	public SensorFieldPanel() {
		super(new GridLayout(2, 8));
		setPreferredSize(new Dimension(400, 60));
		
		idField = new JTextField();
		typeField = new JTextField();
		latField = new JTextField();
		lonField = new JTextField();
		radiusField = new JTextField();
		valueField = new JTextField();
		statusField = new JTextField();
		alarmField = new JTextField();
		
		idLabel = new JLabel("ID");
		typeLabel = new JLabel("Тип");
		latLabel = new JLabel("Широта");
		lonLabel = new JLabel("Долгота");
		radiusLabel = new JLabel("Радиус");
		valueLabel = new JLabel("Знач.");
		statusLabel = new JLabel("Статус");
		alarmLabel = new JLabel("Авария");
		
		JTextField[] fields = {idField, typeField, latField, lonField, radiusField, valueField, statusField, alarmField};
		JLabel[] labels = {idLabel, typeLabel, latLabel, lonLabel, radiusLabel, valueLabel, statusLabel, alarmLabel};
		
		for (int i = 0; i < 8; i++) {
			labels[i].setOpaque(false);
			add(labels[i]);
		}
		for (int i = 0; i < 8; i++) {
			add(fields[i]);
		}
	}
	
	public void setId(int value) {
		idField.setText(String.valueOf(value));
	}
	
	public void setType(String value) {
		typeField.setText(value);
	}
	
	public void setLatitude(double value) {
		latField.setText(String.format("%6.3f", value));
	}
	
	public void setLongitude(double value) {
		lonField.setText(String.format("%6.3f", value));
	}
	
	public void setRadius(double value) {
		radiusField.setText(String.format("%5.3f", value));
	}
	
	public void setValue(double value) {
		valueField.setText(String.format("%6.3f", value));
	}
	
	public void setStatus(String value) {
		statusField.setText(value);
	}
	
	public void setAlarm(boolean value) {
		alarmField.setText(value ? "ДА" : "нет");
	}
	
	public void setSensor(Sensor sensor) {
		idField.setText((sensor != null) ? String.valueOf(sensor.getId()) : "");
		typeField.setText((sensor != null) ? sensor.getType() : "");
		latField.setText((sensor != null) ? String.format("%6.3f", sensor.getY()) : "");
		lonField.setText((sensor != null) ? String.format("%6.3f", sensor.getX()) : "");
		radiusField.setText((sensor != null) ? String.format("%5.3f", sensor.getRadius()) : "");
		valueField.setText((sensor != null) ? String.format("%6.3f", sensor.getValue()) : "");
		statusField.setText((sensor != null) ? sensor.getStatus() : "");
		alarmField.setText((sensor != null) ? (sensor.isAlarm() ? "ДА" : "нет") : "");
	}
}

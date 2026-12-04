package ru.miet.osmsensors.view;

import java.awt.Dimension;
import java.awt.GridLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import ru.miet.osmsensors.model.Sensor;

@SuppressWarnings("serial")
public class SensorFieldPanel extends JPanel {
    /** Значения формы в том виде, в котором их ввёл пользователь. */
    public record Input(String id, String longitude, String latitude, String radius,
                        String value, String type, String status) {}

    private final JTextField id = new JTextField();
    private final JTextField type = new JTextField();
    private final JTextField latitude = new JTextField();
    private final JTextField longitude = new JTextField();
    private final JTextField radius = new JTextField();
    private final JTextField value = new JTextField();
    private final JTextField status = new JTextField();
    private final JTextField alarm = new JTextField();

    public SensorFieldPanel() {
        super(new GridLayout(2, 8));
        setPreferredSize(new Dimension(420, 50));
        String[] titles = {"ID", "Тип", "Широта", "Долгота", "Радиус, м", "Значение", "Статус", "Авария"};
        JTextField[] inputs = {id, type, latitude, longitude, radius, value, status, alarm};
        for (int i = 0; i < titles.length; i++) {
            JLabel label = new JLabel(titles[i]);
            label.setLabelFor(inputs[i]);
            add(label);
        }
        for (JTextField field : inputs) add(field);
        id.setToolTipText("Неотрицательное целое число");
        type.setToolTipText("T, CO2 или N2");
        status.setToolTipText("OK, WARNING или ERROR");
        alarm.setEditable(false);
    }

    public Input input() {
        return new Input(id.getText(), longitude.getText(), latitude.getText(), radius.getText(),
                value.getText(), type.getText(), status.getText());
    }

    public void setSensor(Sensor sensor) {
        id.setText(sensor == null ? "" : Integer.toString(sensor.getId()));
        type.setText(sensor == null ? "" : sensor.getType());
        latitude.setText(sensor == null ? "" : Double.toString(sensor.getY()));
        longitude.setText(sensor == null ? "" : Double.toString(sensor.getX()));
        radius.setText(sensor == null ? "" : Double.toString(sensor.getRadius()));
        value.setText(sensor == null ? "" : Double.toString(sensor.getValue()));
        status.setText(sensor == null ? "" : sensor.getStatus());
        alarm.setText(sensor == null ? "" : sensor.isAlarm() ? "ДА" : "нет");
        for (JTextField field : new JTextField[] {id, latitude, longitude, radius, value}) {
            field.setCaretPosition(0);
        }
    }
}

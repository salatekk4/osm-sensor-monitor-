package ru.miet.osmsensors.view;

import java.awt.Color;
import java.awt.BasicStroke;
import javax.swing.JPanel;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.plot.XYPlot;
import org.jfree.chart.plot.ValueMarker;
import org.jfree.chart.renderer.xy.XYItemRenderer;
import org.jfree.chart.ui.RectangleAnchor;
import org.jfree.chart.ui.TextAnchor;
import org.jfree.chart.axis.NumberAxis;
import org.jfree.data.xy.XYSeries;
import org.jfree.data.xy.XYSeriesCollection;

@SuppressWarnings("serial")
public class GraphPanel extends JPanel{
	private XYSeries okData, warnData, errData;
	private XYSeriesCollection dataset;
	private JFreeChart chart;
	private XYPlot plot;
	private ValueMarker marker;
	private ChartPanel chartPanel;
	private int total, currentTime;
	private final int updatePeriod;
	
	public GraphPanel() {
		super();
		setBackground(Color.WHITE);
		setVisible(false);
		total = 0;
		updatePeriod = 1;
		currentTime = 0;
		okData = new XYSeries("OK");
		okData.setMaximumItemCount(50);
		warnData = new XYSeries("WARNING");
		warnData.setMaximumItemCount(50);
		errData = new XYSeries("ERROR");
		errData.setMaximumItemCount(50);
		dataset = new XYSeriesCollection(okData);
		dataset.addSeries(warnData);
		dataset.addSeries(errData);
		chart = ChartFactory.createXYLineChart("", "Время, с", "Число датчиков", dataset, PlotOrientation.VERTICAL, true, true, false);
		plot = chart.getXYPlot();
		plot.setBackgroundPaint(Color.WHITE);
		plot.setDomainGridlinePaint(Color.LIGHT_GRAY);
		plot.setRangeGridlinePaint(Color.LIGHT_GRAY);
		NumberAxis xAxis = (NumberAxis)plot.getDomainAxis();
		xAxis.setAutoRangeIncludesZero(false);
		xAxis.setLowerMargin(0);
		xAxis.setUpperMargin(0);
		XYItemRenderer renderer = plot.getRenderer();
		renderer.setSeriesPaint(0, Color.GREEN);
		renderer.setSeriesPaint(1, Color.YELLOW);
		renderer.setSeriesPaint(2, Color.RED);
		marker = new ValueMarker(total);
		marker.setPaint(Color.BLACK);
		marker.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER,  10.0f, new float[]{6.0f, 4.0f}, 0.0f));
		marker.setLabel("Все датчики");
		marker.setLabelPaint(Color.BLACK);
		marker.setLabelAnchor(RectangleAnchor.TOP_LEFT);
		marker.setLabelTextAnchor(TextAnchor.BOTTOM_LEFT);
		marker.setLabelBackgroundColor(Color.WHITE);
		plot.addRangeMarker(marker);
		chartPanel = new ChartPanel(chart);
		add(chartPanel);
	}
	
	public void doLayout() {
		chartPanel.setBounds(0, 0, getWidth(), getHeight());
	}
	
	public void update(int ok, int warning, int error) {
		total = ok + warning + error;
		if (total > 0 || currentTime > 0) {
			okData.add(currentTime, ok);
			warnData.add(currentTime, warning);
			errData.add(currentTime, error);
			double max = Math.max(plot.getRangeAxis().getUpperBound(), total * 1.1);
			plot.getRangeAxis().setUpperBound(max);
			marker.setValue(total);
			currentTime += updatePeriod;
		}
	}
}

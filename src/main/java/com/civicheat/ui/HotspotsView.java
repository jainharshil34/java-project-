package com.civicheat.ui;

import com.civicheat.dto.response.HotspotResponse;
import com.civicheat.enums.IssueCategory;
import com.civicheat.service.HeatmapService;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.NumberField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

import java.util.List;

/**
 * Pure Java view showing ranked spatial hotspot clusters computed by GridHotspotClusterer.
 */
@Route(value = "hotspots", layout = MainLayout.class)
@PageTitle("Hotspots | CivicHeat Java UI")
public class HotspotsView extends VerticalLayout {

    private final HeatmapService heatmapService;
    private final Grid<HotspotResponse> grid = new Grid<>(HotspotResponse.class, false);
    private final ComboBox<IssueCategory> categoryBox = new ComboBox<>("Category");
    private final NumberField daysField = new NumberField("Past Days");
    private final NumberField cellSizeField = new NumberField("Grid Cell (m)");

    public HotspotsView(HeatmapService heatmapService) {
        this.heatmapService = heatmapService;
        setSizeFull();
        setPadding(true);
        setSpacing(true);

        add(new H2("Spatial Hotspot Clusters"));

        categoryBox.setItems(IssueCategory.values());
        categoryBox.setClearButtonVisible(true);

        daysField.setValue(14.0);
        cellSizeField.setValue(200.0);

        Button refreshBtn = new Button("Compute Clusters", e -> loadHotspots());
        refreshBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        HorizontalLayout controls = new HorizontalLayout(categoryBox, daysField, cellSizeField, refreshBtn);
        controls.setDefaultVerticalComponentAlignment(Alignment.BASELINE);
        add(controls);

        grid.addColumn(h -> h.getDominantCategory().name()).setHeader("Dominant Category").setAutoWidth(true);
        grid.addColumn(HotspotResponse::getCount).setHeader("Incidents").setAutoWidth(true);
        grid.addColumn(h -> String.format("%.1f", h.getAverageSeverity())).setHeader("Avg Severity").setAutoWidth(true);
        grid.addColumn(h -> String.format("%.0f%%", h.getHeatIntensity() * 100)).setHeader("Heat Intensity").setAutoWidth(true);
        grid.addColumn(h -> String.format("%.5f, %.5f", h.getCentroidLat(), h.getCentroidLng()))
                .setHeader("Centroid (Lat, Lng)").setFlexGrow(1);

        grid.setSizeFull();
        add(grid);

        loadHotspots();
    }

    private void loadHotspots() {
        Integer days = daysField.getValue() != null ? daysField.getValue().intValue() : null;
        Double cellSize = cellSizeField.getValue() != null ? cellSizeField.getValue() : 200.0;
        List<HotspotResponse> hotspots = heatmapService.getHotspots(
                null, null, null, null, categoryBox.getValue(), days, cellSize);
        grid.setItems(hotspots);
    }
}

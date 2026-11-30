package com.civicheat.ui;

import com.civicheat.dto.response.ComplaintResponse;
import com.civicheat.dto.response.HeatmapStatsResponse;
import com.civicheat.service.ComplaintService;
import com.civicheat.service.HeatmapService;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.util.List;

/**
 * Pure Java Dashboard View displaying live platform KPIs, category/status counts, and top severe complaints.
 */
@Route(value = "", layout = MainLayout.class)
@PageTitle("Dashboard | CivicHeat Java UI")
public class DashboardView extends VerticalLayout {

    public DashboardView(HeatmapService heatmapService, ComplaintService complaintService) {
        setSizeFull();
        setPadding(true);
        setSpacing(true);

        H2 heading = new H2("Platform Overview");
        add(heading);

        HeatmapStatsResponse stats = heatmapService.getPlatformStats();

        HorizontalLayout kpiRow = new HorizontalLayout(
                createKpiCard("Total Complaints", String.valueOf(stats.getTotalComplaints()), "#2563eb"),
                createKpiCard("Active / Open", String.valueOf(stats.getActiveComplaints()), "#d97706"),
                createKpiCard("Resolved", String.valueOf(stats.getResolvedComplaints()), "#16a34a"),
                createKpiCard("Avg Resolution", stats.getAverageResolutionTimeHours() + " hrs", "#7c3aed")
        );
        kpiRow.setWidthFull();
        add(kpiRow);

        // Category breakdown pills
        HorizontalLayout catRow = new HorizontalLayout();
        catRow.getStyle().set("flex-wrap", "wrap");
        stats.getCategoryCounts().forEach((cat, count) -> {
            Span pill = new Span(cat.name() + ": " + count);
            pill.getStyle()
                    .set("background", "#f1f5f9")
                    .set("padding", "0.35rem 0.75rem")
                    .set("border-radius", "9999px")
                    .set("font-size", "0.85rem")
                    .set("font-weight", "600");
            catRow.add(pill);
        });
        add(new H3("Incidents by Category"), catRow);

        // Top Severe Complaints Grid
        add(new H3("Highest Severity Complaints"));
        Grid<ComplaintResponse> grid = new Grid<>(ComplaintResponse.class, false);
        grid.addColumn(ComplaintResponse::getTitle).setHeader("Title").setFlexGrow(2);
        grid.addColumn(c -> c.getCategory().name()).setHeader("Category").setAutoWidth(true);
        grid.addColumn(c -> c.getSeverityLevel() + " (" + c.getSeverityScore() + ")").setHeader("Severity").setAutoWidth(true);
        grid.addColumn(c -> c.getStatus().name()).setHeader("Status").setAutoWidth(true);
        grid.addColumn(ComplaintResponse::getDepartmentName).setHeader("Department").setAutoWidth(true);
        grid.addColumn(ComplaintResponse::getUpvoteCount).setHeader("Upvotes").setAutoWidth(true);

        List<ComplaintResponse> topComplaints = complaintService.getComplaints(
                null, null, null, null, null, null, null, null, null,
                PageRequest.of(0, 15, Sort.by("severityScore").descending())
        ).getContent();
        grid.setItems(topComplaints);
        grid.setWidthFull();
        grid.setHeight("380px");
        add(grid);
    }

    private Div createKpiCard(String label, String value, String accentColor) {
        Div card = new Div();
        card.getStyle()
                .set("flex", "1")
                .set("padding", "1.25rem")
                .set("border-radius", "12px")
                .set("border", "1px solid #e2e8f0")
                .set("background", "#ffffff")
                .set("box-shadow", "0 1px 3px rgba(0,0,0,0.06)");

        Span lbl = new Span(label);
        lbl.getStyle().set("display", "block").set("font-size", "0.85rem").set("color", "#64748b");

        Span val = new Span(value);
        val.getStyle().set("display", "block").set("font-size", "1.75rem").set("font-weight", "800").set("color", accentColor);

        card.add(lbl, val);
        return card;
    }
}

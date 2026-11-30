package com.civicheat.ui;

import com.civicheat.dto.request.ComplaintCreateRequest;
import com.civicheat.dto.response.ComplaintDetailResponse;
import com.civicheat.enums.IssueCategory;
import com.civicheat.service.ComplaintService;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.NumberField;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

import java.util.List;

/**
 * Pure Java form for submitting a new civic issue directly through ComplaintService.
 */
@Route(value = "report", layout = MainLayout.class)
@PageTitle("Report Issue | CivicHeat Java UI")
public class ReportIssueView extends VerticalLayout {

    public ReportIssueView(ComplaintService complaintService) {
        setPadding(true);
        setSpacing(true);
        setMaxWidth("720px");

        add(new H2("Report a Civic Issue"));

        TextField titleField = new TextField("Issue Title");
        titleField.setPlaceholder("e.g. Deep pothole near Central Metro");
        titleField.setRequired(true);

        ComboBox<IssueCategory> categoryField = new ComboBox<>("Category", IssueCategory.values());
        categoryField.setRequired(true);
        categoryField.setValue(IssueCategory.POTHOLE);

        TextArea descriptionField = new TextArea("Description");
        descriptionField.setPlaceholder("Describe the hazard, landmarks, and urgency...");
        descriptionField.setRequired(true);
        descriptionField.setMinHeight("120px");

        TextField addressField = new TextField("Street Address / Landmark");

        NumberField latField = new NumberField("Latitude");
        latField.setValue(28.6139);

        NumberField lngField = new NumberField("Longitude");
        lngField.setValue(77.2090);

        FormLayout form = new FormLayout(titleField, categoryField, descriptionField, addressField, latField, lngField);
        form.setColspan(descriptionField, 2);
        form.setColspan(titleField, 2);
        add(form);

        Button submitBtn = new Button("Submit Complaint", e -> {
            if (titleField.isEmpty() || descriptionField.isEmpty() || categoryField.isEmpty()
                    || latField.isEmpty() || lngField.isEmpty()) {
                Notification.show("Please fill in all required fields.", 3000, Notification.Position.MIDDLE)
                        .addThemeVariants(NotificationVariant.LUMO_ERROR);
                return;
            }
            try {
                ComplaintCreateRequest req = ComplaintCreateRequest.builder()
                        .title(titleField.getValue().trim())
                        .description(descriptionField.getValue().trim())
                        .category(categoryField.getValue())
                        .address(addressField.getValue() != null ? addressField.getValue().trim() : null)
                        .latitude(latField.getValue())
                        .longitude(lngField.getValue())
                        .build();

                ComplaintDetailResponse created = complaintService.createComplaint(
                        req, List.of(), "citizen.demo@civicheat.local");

                Notification notif = Notification.show(
                        "Submitted! Routed to " + created.getDepartmentName()
                                + " | Severity: " + created.getSeverityLevel() + " (" + created.getSeverityScore() + ")",
                        5000, Notification.Position.TOP_END);
                notif.addThemeVariants(NotificationVariant.LUMO_SUCCESS);

                titleField.clear();
                descriptionField.clear();
                addressField.clear();
            } catch (Exception ex) {
                Notification.show("Error: " + ex.getMessage(), 4000, Notification.Position.MIDDLE)
                        .addThemeVariants(NotificationVariant.LUMO_ERROR);
            }
        });
        submitBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        add(submitBtn);
    }
}

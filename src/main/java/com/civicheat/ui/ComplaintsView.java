package com.civicheat.ui;

import com.civicheat.dto.request.AddCommentRequest;
import com.civicheat.dto.response.CommentResponse;
import com.civicheat.dto.response.ComplaintDetailResponse;
import com.civicheat.dto.response.ComplaintResponse;
import com.civicheat.enums.ComplaintStatus;
import com.civicheat.enums.IssueCategory;
import com.civicheat.mapper.ComplaintMapper;
import com.civicheat.repository.ComplaintRepository;
import com.civicheat.service.CommentService;
import com.civicheat.service.ComplaintService;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H4;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.util.List;

/**
 * Pure Java Complaints Explorer with search, filtering, upvoting, and live discussion dialog.
 */
@Route(value = "complaints", layout = MainLayout.class)
@PageTitle("Complaints Explorer | CivicHeat Java UI")
public class ComplaintsView extends VerticalLayout {

    private final ComplaintService complaintService;
    private final ComplaintRepository complaintRepository;
    private final ComplaintMapper complaintMapper;
    private final CommentService commentService;

    private final Grid<ComplaintResponse> grid = new Grid<>(ComplaintResponse.class, false);
    private final TextField searchField = new TextField();
    private final ComboBox<IssueCategory> categoryFilter = new ComboBox<>("Category");
    private final ComboBox<ComplaintStatus> statusFilter = new ComboBox<>("Status");

    public ComplaintsView(
            ComplaintService complaintService,
            ComplaintRepository complaintRepository,
            ComplaintMapper complaintMapper,
            CommentService commentService) {
        this.complaintService = complaintService;
        this.complaintRepository = complaintRepository;
        this.complaintMapper = complaintMapper;
        this.commentService = commentService;

        setSizeFull();
        setPadding(true);
        setSpacing(true);

        add(new H2("Complaints Explorer"));

        searchField.setPlaceholder("Search title or description...");
        searchField.setClearButtonVisible(true);
        searchField.setWidth("280px");

        categoryFilter.setItems(IssueCategory.values());
        categoryFilter.setClearButtonVisible(true);

        statusFilter.setItems(ComplaintStatus.values());
        statusFilter.setClearButtonVisible(true);

        Button searchBtn = new Button("Search / Filter", e -> refreshGrid());
        searchBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        HorizontalLayout toolbar = new HorizontalLayout(searchField, categoryFilter, statusFilter, searchBtn);
        toolbar.setDefaultVerticalComponentAlignment(Alignment.BASELINE);
        add(toolbar);

        grid.addColumn(ComplaintResponse::getTitle).setHeader("Title").setFlexGrow(2);
        grid.addColumn(c -> c.getCategory().name()).setHeader("Category").setAutoWidth(true);
        grid.addColumn(c -> c.getSeverityLevel() + " (" + c.getSeverityScore() + ")").setHeader("Severity").setAutoWidth(true);
        grid.addColumn(c -> c.getStatus().name()).setHeader("Status").setAutoWidth(true);
        grid.addColumn(ComplaintResponse::getDepartmentName).setHeader("Department").setAutoWidth(true);
        grid.addColumn(ComplaintResponse::getUpvoteCount).setHeader("Upvotes").setAutoWidth(true);
        grid.addComponentColumn(c -> {
            Button btn = new Button("Details", ev -> openDetailsDialog(c));
            btn.addThemeVariants(ButtonVariant.LUMO_SMALL);
            return btn;
        }).setHeader("Action").setAutoWidth(true);

        grid.setSizeFull();
        add(grid);

        refreshGrid();
    }

    private void refreshGrid() {
        String q = searchField.getValue() != null ? searchField.getValue().trim() : "";
        List<ComplaintResponse> items;
        if (!q.isEmpty()) {
            items = complaintRepository
                    .findByTitleContainingIgnoreCaseOrDescriptionContainingIgnoreCase(
                            q, q, PageRequest.of(0, 100, Sort.by("createdAt").descending()))
                    .map(complaintMapper::toResponse)
                    .getContent();
        } else {
            items = complaintService.getComplaints(
                    categoryFilter.getValue(),
                    statusFilter.getValue(),
                    null, null, null, null, null, null, null,
                    PageRequest.of(0, 100, Sort.by("createdAt").descending())
            ).getContent();
        }
        grid.setItems(items);
    }

    private void openDetailsDialog(ComplaintResponse summary) {
        ComplaintDetailResponse detail = complaintService.getComplaintById(summary.getId());

        Dialog dialog = new Dialog();
        dialog.setHeaderTitle(detail.getTitle());
        dialog.setWidth("640px");

        VerticalLayout body = new VerticalLayout();
        body.setPadding(false);
        body.setSpacing(true);

        body.add(new Span("Category: " + detail.getCategory()
                + "  |  Status: " + detail.getStatus()
                + "  |  Severity: " + detail.getSeverityLevel() + " (" + detail.getSeverityScore() + ")"));
        body.add(new Paragraph(detail.getDescription()));
        body.add(new Span("Department: " + (detail.getDepartmentName() != null ? detail.getDepartmentName() : "Unassigned")));

        // Upvote button
        Button upvoteBtn = new Button("👍 Upvote (" + detail.getUpvoteCount() + ")", e -> {
            try {
                ComplaintResponse updated = complaintService.upvoteComplaint(detail.getId(), "citizen.demo@civicheat.local");
                e.getSource().setText("👍 Upvote (" + updated.getUpvoteCount() + ")");
                Notification.show("Upvoted!", 2500, Notification.Position.BOTTOM_END);
                refreshGrid();
            } catch (Exception ex) {
                Notification.show(ex.getMessage(), 3000, Notification.Position.BOTTOM_END);
            }
        });
        upvoteBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SMALL);
        body.add(upvoteBtn);

        // Comments section
        body.add(new H4("Community Discussion"));
        VerticalLayout commentsBox = new VerticalLayout();
        commentsBox.setPadding(false);
        commentsBox.setSpacing(true);
        loadComments(detail.getId(), commentsBox);
        body.add(commentsBox);

        TextField commentInput = new TextField();
        commentInput.setPlaceholder("Write a comment...");
        commentInput.setWidthFull();
        Button postCommentBtn = new Button("Post Comment", e -> {
            String text = commentInput.getValue() != null ? commentInput.getValue().trim() : "";
            if (text.length() < 3) {
                Notification.show("Comment must be at least 3 characters", 2500, Notification.Position.BOTTOM_END);
                return;
            }
            AddCommentRequest req = new AddCommentRequest();
            req.setContent(text);
            commentService.addComment(detail.getId(), req, "citizen.demo@civicheat.local");
            commentInput.clear();
            loadComments(detail.getId(), commentsBox);
            Notification.show("Comment posted!", 2500, Notification.Position.BOTTOM_END);
        });
        HorizontalLayout commentRow = new HorizontalLayout(commentInput, postCommentBtn);
        commentRow.setWidthFull();
        body.add(commentRow);

        dialog.add(body);
        dialog.getFooter().add(new Button("Close", e -> dialog.close()));
        dialog.open();
    }

    private void loadComments(java.util.UUID complaintId, VerticalLayout container) {
        container.removeAll();
        List<CommentResponse> comments = commentService.getComments(complaintId, PageRequest.of(0, 20)).getContent();
        if (comments.isEmpty()) {
            container.add(new Span("No comments yet."));
            return;
        }
        for (CommentResponse c : comments) {
            Span line = new Span(c.getAuthorName() + ": " + c.getContent());
            line.getStyle().set("font-size", "0.875rem");
            container.add(line);
        }
    }
}

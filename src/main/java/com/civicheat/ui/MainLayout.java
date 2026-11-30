package com.civicheat.ui;

import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.sidenav.SideNav;
import com.vaadin.flow.component.sidenav.SideNavItem;
import com.vaadin.flow.theme.lumo.LumoUtility;

/**
 * Root Pure-Java Vaadin AppLayout shell for CivicHeat (/ui).
 */
public class MainLayout extends AppLayout {

    public MainLayout() {
        setPrimarySection(Section.DRAWER);

        DrawerToggle toggle = new DrawerToggle();
        H1 title = new H1("CivicHeat Java UI");
        title.addClassNames(LumoUtility.FontSize.LARGE, LumoUtility.Margin.NONE);

        Span badge = new Span("100% Pure Java • Vaadin Flow");
        badge.getStyle()
                .set("background", "rgba(37, 99, 235, 0.15)")
                .set("color", "#2563eb")
                .set("padding", "0.2rem 0.6rem")
                .set("border-radius", "9999px")
                .set("font-size", "0.75rem")
                .set("font-weight", "600");

        Anchor mapLink = new Anchor("/", "Live Leaflet Map ↗");
        mapLink.setTarget("_blank");
        mapLink.getStyle().set("margin-left", "auto").set("font-size", "0.875rem");

        HorizontalLayout header = new HorizontalLayout(toggle, title, badge, mapLink);
        header.setDefaultVerticalComponentAlignment(FlexComponent.Alignment.CENTER);
        header.setWidthFull();
        header.addClassNames(LumoUtility.Padding.Vertical.SMALL, LumoUtility.Padding.Horizontal.MEDIUM);

        addToNavbar(header);

        SideNav nav = new SideNav();
        nav.addItem(new SideNavItem("Dashboard", DashboardView.class, VaadinIcon.DASHBOARD.create()));
        nav.addItem(new SideNavItem("Complaints Explorer", ComplaintsView.class, VaadinIcon.LIST_UL.create()));
        nav.addItem(new SideNavItem("Report Issue", ReportIssueView.class, VaadinIcon.PLUS_CIRCLE.create()));
        nav.addItem(new SideNavItem("Hotspots & Clusters", HotspotsView.class, VaadinIcon.FIRE.create()));

        Div navWrapper = new Div(nav);
        navWrapper.addClassNames(LumoUtility.Padding.SMALL);
        addToDrawer(navWrapper);
    }
}

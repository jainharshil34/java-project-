package com.civicheat.config;

import com.civicheat.entity.Complaint;
import com.civicheat.entity.ComplaintStatusHistory;
import com.civicheat.entity.Department;
import com.civicheat.entity.User;
import com.civicheat.enums.ComplaintStatus;
import com.civicheat.enums.IssueCategory;
import com.civicheat.enums.Role;
import com.civicheat.enums.SeverityLevel;
import com.civicheat.repository.ComplaintRepository;
import com.civicheat.repository.DepartmentRepository;
import com.civicheat.repository.UserRepository;
import com.civicheat.util.GeoUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Generates ~300 realistic geotagged civic issue incidents clustered around a configurable city center for dev demo purposes.
 */
@Slf4j
@Component
@Profile({"dev", "local"})
@Order(2)
@RequiredArgsConstructor
public class DevDataSeeder implements CommandLineRunner {

    private final ComplaintRepository complaintRepository;
    private final DepartmentRepository departmentRepository;
    private final UserRepository userRepository;
    private final CivicHeatProperties properties;
    private final PasswordEncoder passwordEncoder;

    private static final String[] POTHOLE_TITLES = {
            "Deep asphalt pothole damaging vehicle rims near Connaught Place Outer Circle",
            "Craters on pedestrian crossing near AIIMS Hospital Ring Road",
            "Severe road sinkhole after monsoon rain near Karol Bagh Metro",
            "Broken road pavement causing dangerous traffic hazard on Vikas Marg",
            "Multiple potholes on bicycle and bus lane near Nehru Place"
    };

    private static final String[] GARBAGE_TITLES = {
            "Overflowing public waste bin attracting stray animals near Chandni Chowk",
            "Illegal trash dumping on sidewalk near Lajpat Nagar Central Market",
            "Uncollected domestic garbage pile near Saket District Centre",
            "Hazardous construction debris blocking roadway near Rohini Sector 14",
            "Foul smelling waste accumulation near Hauz Khas market"
    };

    private static final String[] STREETLIGHT_TITLES = {
            "Flickering streetlight creating dangerous dark corner on Ring Road",
            "Completely dark street corner near India Gate pedestrian walkway",
            "Broken street pole with exposed electrical wiring near Janpath",
            "Outage of entire block streetlamps near Rajiv Chowk Metro station",
            "Dim streetlight creating high accident risk at Dhaula Kuan junction"
    };

    private static final String[] WATER_LEAK_TITLES = {
            "High pressure Delhi Jal Board water pipe burst flooding road near ITO",
            "Subsurface main water pipe leakage causing sinkhole near South Extension",
            "Broken drinking water pipeline spraying into traffic on MG Road",
            "Sewage overflow contamination near Dwarka Sector 10 school",
            "Persistent clean water pipe leak flooding residential lane in Greater Kailash"
    };

    private static final String[] NOISE_TITLES = {
            "Excessive late night commercial construction noise near Defence Colony",
            "Continuous high decibel industrial generator noise near Okhla Phase 3",
            "Illegal public loudspeaker broadcast after midnight near Chandni Chowk",
            "Unregulated heavy vehicle transit noise near Safdarjung Hospital zone",
            "Loud vibration and acoustic pollution near Mayapuri Industrial Area"
    };

    @Override
    public void run(String... args) {
        if (!properties.getSeeder().isEnabled()) {
            return;
        }

        long existingCount = complaintRepository.count();
        if (existingCount >= 10) {
            log.info("Database already populated with {} complaints. Skipping demo seeder.", existingCount);
            return;
        }

        log.info("Seeding realistic civic incidents around city center ({}, {})...",
                properties.getSeeder().getCenterLat(), properties.getSeeder().getCenterLng());

        // 1. Ensure Demo Citizen User
        User demoCitizen = userRepository.findByEmail("citizen.demo@civicheat.local")
                .orElseGet(() -> userRepository.save(User.builder()
                        .email("citizen.demo@civicheat.local")
                        .password(passwordEncoder.encode("Password123!"))
                        .fullName("Civic Citizen")
                        .phone("+1-555-0199")
                        .role(Role.CITIZEN)
                        .build()));

        // 2. Fetch or create departments
        Map<IssueCategory, Department> deptMap = getOrCreateDepartments();

        // 2b. Ensure Demo Department Officer
        if (!userRepository.existsByEmail("officer@civicheat.gov")) {
            userRepository.save(User.builder()
                    .email("officer@civicheat.gov")
                    .password(passwordEncoder.encode("Officer@123"))
                    .fullName("Officer Roads Demo")
                    .phone("+1-555-0188")
                    .role(Role.OFFICER)
                    .department(deptMap.get(IssueCategory.POTHOLE))
                    .build());
        }

        // 3. Define multi-zone & multi-city cluster centers so the heatmap covers wide regions
        double centerLat = properties.getSeeder().getCenterLat();
        double centerLng = properties.getSeeder().getCenterLng();

        double[][] clusterCenters = {
                // Delhi NCR zones (spread across the entire metro)
                {centerLat, centerLng},                               // Connaught Place / Central
                {centerLat + 0.045, centerLng + 0.055},               // East Delhi / Anand Vihar
                {centerLat - 0.065, centerLng + 0.025},               // South Delhi / Saket
                {centerLat + 0.075, centerLng - 0.075},               // North-West / Rohini
                {centerLat - 0.035, centerLng - 0.115},               // West / Dwarka
                {centerLat - 0.145, centerLng - 0.165},               // Gurugram Cyber City
                {centerLat - 0.045, centerLng + 0.155},               // Noida Sector 18
                {centerLat + 0.035, centerLng + 0.015},               // Civil Lines / North
                // Mumbai zones
                {19.0760, 72.8777},                                   // Mumbai Central / BKC
                {19.1197, 72.8464},                                   // Andheri West
                {18.9388, 72.8354},                                   // South Mumbai / Colaba
                // Bengaluru zones
                {12.9716, 77.5946},                                   // Bengaluru MG Road
                {12.9352, 77.6245},                                   // Koramangala
                {13.0358, 77.5970},                                   // Hebbal
                // Pune zones
                {18.5204, 73.8567},                                   // Pune Shivajinagar
                {18.5679, 73.9143},                                   // Viman Nagar
                // Hyderabad zones
                {17.3850, 78.4867},                                   // Hyderabad Central
                {17.4435, 78.3772}                                    // HITEC City
        };

        Random random = new Random(42); // Deterministic seed for reproducible demo clusters
        List<Complaint> complaintsToSave = new ArrayList<>();
        int targetTotal = Math.max(properties.getSeeder().getCount(), 1000);

        for (int i = 0; i < targetTotal; i++) {
            // Cycle through all categories evenly so every category has dense multi-city heatmaps
            IssueCategory category = IssueCategory.values()[i % IssueCategory.values().length];
            Department department = deptMap.getOrDefault(category, deptMap.get(IssueCategory.POTHOLE));

            // Pick a cluster center (90% tightly clustered into vivid hotspots, 10% wider scatter)
            double lat;
            double lng;
            int clusterIdx = random.nextInt(clusterCenters.length);
            double[] cluster = clusterCenters[clusterIdx];
            if (random.nextDouble() < 0.90) {
                // Gaussian scatter within ~500m of zone center
                lat = cluster[0] + (random.nextGaussian() * 0.0045);
                lng = cluster[1] + (random.nextGaussian() * 0.0045);
            } else {
                lat = cluster[0] + ((random.nextDouble() - 0.5) * 0.05);
                lng = cluster[1] + ((random.nextDouble() - 0.5) * 0.05);
            }

            String title = pickTitle(category, random);
            String desc = title + " reported by citizen. Emergency hazard identified near pedestrian area requiring urgent municipal inspection.";

            int severityScore = 20 + random.nextInt(75);
            SeverityLevel level = severityScore >= 75 ? SeverityLevel.CRITICAL :
                                  severityScore >= 50 ? SeverityLevel.HIGH :
                                  severityScore >= 25 ? SeverityLevel.MEDIUM : SeverityLevel.LOW;

            ComplaintStatus status = pickStatus(random);
            Instant createdAt = Instant.now().minus(random.nextInt(20), ChronoUnit.DAYS).minus(random.nextInt(24), ChronoUnit.HOURS);
            Instant resolvedAt = (status == ComplaintStatus.RESOLVED) ? createdAt.plus(random.nextInt(48) + 4, ChronoUnit.HOURS) : null;

            Complaint complaint = Complaint.builder()
                    .title(title)
                    .description(desc)
                    .category(category)
                    .latitude(Math.round(lat * 1000000.0) / 1000000.0)
                    .longitude(Math.round(lng * 1000000.0) / 1000000.0)
                    .location(GeoUtils.createPoint(lat, lng))
                    .severityScore(severityScore)
                    .severityLevel(level)
                    .status(status)
                    .upvoteCount(random.nextInt(15))
                    .reporter(demoCitizen)
                    .department(department)
                    .createdAt(createdAt)
                    .updatedAt(createdAt)
                    .resolvedAt(resolvedAt)
                    .build();

            ComplaintStatusHistory history = ComplaintStatusHistory.builder()
                    .complaint(complaint)
                    .previousStatus(null)
                    .newStatus(status)
                    .changedBy(demoCitizen)
                    .remarks("Initial submission and routing to " + department.getName())
                    .createdAt(createdAt)
                    .build();

            complaint.getStatusHistories().add(history);
            complaintsToSave.add(complaint);
        }

        complaintRepository.saveAll(complaintsToSave);
        log.info("Successfully seeded {} realistic demo civic complaints.", complaintsToSave.size());
    }

    private String pickTitle(IssueCategory cat, Random rand) {
        return switch (cat) {
            case POTHOLE -> POTHOLE_TITLES[rand.nextInt(POTHOLE_TITLES.length)];
            case GARBAGE -> GARBAGE_TITLES[rand.nextInt(GARBAGE_TITLES.length)];
            case STREETLIGHT -> STREETLIGHT_TITLES[rand.nextInt(STREETLIGHT_TITLES.length)];
            case WATER_LEAK -> WATER_LEAK_TITLES[rand.nextInt(WATER_LEAK_TITLES.length)];
            case NOISE -> NOISE_TITLES[rand.nextInt(NOISE_TITLES.length)];
        };
    }

    private ComplaintStatus pickStatus(Random rand) {
        double r = rand.nextDouble();
        if (r < 0.25) return ComplaintStatus.SUBMITTED;
        if (r < 0.55) return ComplaintStatus.ASSIGNED;
        if (r < 0.80) return ComplaintStatus.IN_PROGRESS;
        return ComplaintStatus.RESOLVED;
    }

    private Map<IssueCategory, Department> getOrCreateDepartments() {
        Department roads = getOrSaveDept("Roads & Infrastructure", "ROADS_INFRA", "roads@civicheat.local");
        Department sanitation = getOrSaveDept("Sanitation", "SANITATION", "sanitation@civicheat.local");
        Department electricity = getOrSaveDept("Electricity", "ELECTRICITY", "electricity@civicheat.local");
        Department water = getOrSaveDept("Water Supply", "WATER_SUPPLY", "water@civicheat.local");
        Department pollution = getOrSaveDept("Pollution Control", "POLLUTION_CONTROL", "pollution@civicheat.local");

        return Map.of(
                IssueCategory.POTHOLE, roads,
                IssueCategory.GARBAGE, sanitation,
                IssueCategory.STREETLIGHT, electricity,
                IssueCategory.WATER_LEAK, water,
                IssueCategory.NOISE, pollution
        );
    }

    private Department getOrSaveDept(String name, String code, String email) {
        return departmentRepository.findByName(name)
                .orElseGet(() -> departmentRepository.save(Department.builder()
                        .name(name)
                        .code(code)
                        .contactEmail(email)
                        .build()));
    }
}

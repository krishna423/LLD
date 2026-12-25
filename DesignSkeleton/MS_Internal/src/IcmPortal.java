import java.time.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class IcmPortal {

// ============================================================
// 1. ENUMS
// ============================================================

    enum Severity {
        SEV0, SEV1, SEV2, SEV3
    }

    enum IncidentStatus {
        NEW, ACTIVE, MITIGATED, RESOLVED, CLOSED
    }

    enum UserRole {
        ENGINEER, INCIDENT_MANAGER, TEAM_ADMIN
    }

    enum NotificationType {
        INCIDENT_CREATED,
        INCIDENT_ASSIGNED,
        SEVERITY_CHANGED,
        STATUS_CHANGED,
        COMMENT_ADDED,
        INCIDENT_ESCALATED
    }

    enum AssignmentType {
        TEAM, INDIVIDUAL
    }

// ============================================================
// 2. DOMAIN MODELS
// ============================================================

    static class Incident {

        String incidentId;
        String title;
        String description;

        Severity severity;
        IncidentStatus status;

        String serviceId;
        String assignedTeamId;
        String assignedTo;
        String createdBy;

        String resolution;

        LocalDateTime createdAt;
        LocalDateTime updatedAt;
        LocalDateTime responseDeadline;
        LocalDateTime mitigationDeadline;

        int version;
        int escalationLevel;

        Incident(String incidentId, IncidentRequest request) {
            this.incidentId = incidentId;
            this.title = request.title;
            this.description = request.description;
            this.severity = request.severity;
            this.serviceId = request.serviceId;
            this.createdBy = request.createdBy;
            this.status = IncidentStatus.NEW;
            this.createdAt = LocalDateTime.now();
            this.updatedAt = createdAt;
            this.version = 0;
        }
    }

    static class IncidentRequest {

        String title;
        String description;
        Severity severity;
        String serviceId;
        String createdBy;

        IncidentRequest(String title, String description,
                        Severity severity, String serviceId,
                        String createdBy) {
            this.title = title;
            this.description = description;
            this.severity = severity;
            this.serviceId = serviceId;
            this.createdBy = createdBy;
        }
    }

    class IncidentFilter {

        Severity severity;
        IncidentStatus status;
        String teamId;
        String serviceId;
        String assignedTo;
    }

    static class Assignment {

        String incidentId;
        String teamId;
        String userId;
        String assignedBy;
        LocalDateTime assignedAt;

        Assignment(String incidentId, String teamId,
                   String userId, String assignedBy) {
            this.incidentId = incidentId;
            this.teamId = teamId;
            this.userId = userId;
            this.assignedBy = assignedBy;
            this.assignedAt = LocalDateTime.now();
        }
    }

    static class User {

        String userId;
        String name;
        String email;
        UserRole role;

        User(String userId, String name,
             String email, UserRole role) {
            this.userId = userId;
            this.name = name;
            this.email = email;
            this.role = role;
        }
    }

    static class Team {

        String teamId;
        String teamName;
        Set<String> memberIds = new HashSet<>();

        Team(String teamId, String teamName) {
            this.teamId = teamId;
            this.teamName = teamName;
        }
    }

    static class Comment {

        String commentId;
        String incidentId;
        String userId;
        String message;
        LocalDateTime createdAt;

        Comment(String incidentId, String userId, String message) {
            this.commentId = UUID.randomUUID().toString();
            this.incidentId = incidentId;
            this.userId = userId;
            this.message = message;
            this.createdAt = LocalDateTime.now();
        }
    }

    static class IncidentHistory {

        String historyId;
        String incidentId;
        String field;
        String oldValue;
        String newValue;
        String changedBy;
        LocalDateTime changedAt;

        IncidentHistory(String incidentId, String field,
                        String oldValue, String newValue,
                        String changedBy) {

            this.historyId = UUID.randomUUID().toString();
            this.incidentId = incidentId;
            this.field = field;
            this.oldValue = oldValue;
            this.newValue = newValue;
            this.changedBy = changedBy;
            this.changedAt = LocalDateTime.now();
        }
    }

    static class Notification {

        String notificationId;
        String incidentId;
        String recipientId;
        NotificationType type;
        String message;
        LocalDateTime createdAt;

        Notification(String incidentId, String recipientId,
                     NotificationType type, String message) {

            this.notificationId = UUID.randomUUID().toString();
            this.incidentId = incidentId;
            this.recipientId = recipientId;
            this.type = type;
            this.message = message;
            this.createdAt = LocalDateTime.now();
        }
    }

    class EscalationPolicy {

        String policyId;
        Severity severity;
        int responseSlaMinutes;
        int mitigationSlaMinutes;
        List<String> escalationTargets;

        EscalationPolicy(String policyId, Severity severity,
                         int responseSlaMinutes,
                         int mitigationSlaMinutes,
                         List<String> escalationTargets) {

            this.policyId = policyId;
            this.severity = severity;
            this.responseSlaMinutes = responseSlaMinutes;
            this.mitigationSlaMinutes = mitigationSlaMinutes;
            this.escalationTargets = escalationTargets;
        }
    }

// ============================================================
// 3. INTERFACES
// ============================================================

    interface IncidentService {
        String createIncident(IncidentRequest request);
        Incident getIncident(String incidentId);
        List<Incident> searchIncidents(IncidentFilter filter);
        void updateSeverity(String incidentId, Severity severity, String updatedBy);
        void transitionStatus(String incidentId, IncidentStatus newStatus, String updatedBy);
        void resolveIncident(String incidentId, String resolution, String resolvedBy);
        void closeIncident(String incidentId, String closedBy);
    }

    interface IncidentTransferService {
        void assignToTeam(String incidentId, String teamId, String assignedBy);
        void assignToUser(String incidentId, String userId, String assignedBy);
        void reassign(String incidentId, String newTeamId, String newUserId, String reassignedBy);
        Assignment getAssignment(String incidentId);
    }

    interface WorkflowService {
        boolean canTransition(IncidentStatus current, IncidentStatus next);
        void validateTransition(IncidentStatus current, IncidentStatus next);
    }

    interface CommentService {

        void addComment(String incidentId, String userId, String message);
        List<Comment> getComments(String incidentId);
    }

    interface NotificationService {
        void notifyIncidentCreated(Incident incident);
        void notifyAssignmentChanged(Incident incident);
        void notifyStatusChanged(Incident incident);
        void notifyEscalation(Incident incident);
        void notifyCommentAdded(Incident incident);
    }

    interface SLAService {
        LocalDateTime calculateResponseDeadline(Severity severity, LocalDateTime createdAt);
        LocalDateTime calculateMitigationDeadline(Severity severity, LocalDateTime createdAt);
        boolean isResponseSlaBreached(Incident incident);
        boolean isMitigationSlaBreached(Incident incident);
        void escalateIncident(Incident incident);
    }

    interface AuditService {
        void recordChange(String incidentId, String field, String oldValue, String newValue, String changedBy);
        List<IncidentHistory> getHistory(String incidentId);
    }

// ============================================================
// 4. SLA STRATEGY PATTERN
// ============================================================

    interface SLAPolicyStrategy {
        LocalDateTime responseDeadline(LocalDateTime createdAt);
        LocalDateTime mitigationDeadline(LocalDateTime createdAt);
    }

    static class Sev0SLAPolicy implements SLAPolicyStrategy {

        public LocalDateTime responseDeadline(LocalDateTime createdAt) {
            return createdAt.plusMinutes(5);
        }

        public LocalDateTime mitigationDeadline(LocalDateTime createdAt) {
            return createdAt.plusMinutes(30);
        }
    }

    static class Sev1SLAPolicy implements SLAPolicyStrategy {

        public LocalDateTime responseDeadline(LocalDateTime createdAt) {
            return createdAt.plusMinutes(15);
        }

        public LocalDateTime mitigationDeadline(LocalDateTime createdAt) {
            return createdAt.plusHours(2);
        }
    }

    static class Sev2SLAPolicy implements SLAPolicyStrategy {

        public LocalDateTime responseDeadline(LocalDateTime createdAt) {
            return createdAt.plusHours(1);
        }

        public LocalDateTime mitigationDeadline(LocalDateTime createdAt) {
            return createdAt.plusHours(8);
        }
    }

    static class Sev3SLAPolicy implements SLAPolicyStrategy {

        public LocalDateTime responseDeadline(LocalDateTime createdAt) {
            return createdAt.plusHours(4);
        }

        public LocalDateTime mitigationDeadline(LocalDateTime createdAt) {
            return createdAt.plusHours(24);
        }
    }

// ============================================================
// 5. WORKFLOW ENGINE - STATE MACHINE
// ============================================================

    static class IncidentWorkflowEngine implements WorkflowService {

        private final Map<IncidentStatus, Set<IncidentStatus>> transitions =
                Map.of(
                        IncidentStatus.NEW,
                        Set.of(IncidentStatus.ACTIVE),

                        IncidentStatus.ACTIVE,
                        Set.of(IncidentStatus.MITIGATED, IncidentStatus.RESOLVED),

                        IncidentStatus.MITIGATED,
                        Set.of(IncidentStatus.ACTIVE, IncidentStatus.RESOLVED),

                        IncidentStatus.RESOLVED, Set.of(IncidentStatus.CLOSED),

                        IncidentStatus.CLOSED,
                        Set.of()
                );

        @Override
        public boolean canTransition(IncidentStatus current, IncidentStatus next) {
            return transitions
                    .getOrDefault(current, Set.of())
                    .contains(next);
        }

        @Override
        public void validateTransition(IncidentStatus current, IncidentStatus next) {

            if (!canTransition(current, next)) {
                throw new IllegalStateException(
                        "Invalid transition: " + current + " -> " + next
                );
            }
        }
    }

// ============================================================
// 6. AUDIT SERVICE IMPLEMENTATION
// ============================================================

    static class AuditServiceImpl implements AuditService {

        private final Map<String, List<IncidentHistory>> historyStore =
                new ConcurrentHashMap<>();

        @Override
        public void recordChange(String incidentId, String field,
                                 String oldValue, String newValue,
                                 String changedBy) {

            IncidentHistory history = new IncidentHistory(
                    incidentId, field, oldValue, newValue, changedBy
            );

            historyStore.computeIfAbsent(
                    incidentId, k -> new ArrayList<>()
            ).add(history);
        }

        @Override
        public List<IncidentHistory> getHistory(String incidentId) {

            return new ArrayList<>(historyStore.getOrDefault(incidentId, List.of())
            );
        }
    }

// ============================================================
// 7. NOTIFICATION SERVICE IMPLEMENTATION
// ============================================================

    static class NotificationServiceImpl implements NotificationService {

        private final List<Notification> notifications =
                new java.util.concurrent.CopyOnWriteArrayList<>();

        private void send(String incidentId, String recipientId,
                          NotificationType type, String message) {

            if (recipientId == null) return;

            notifications.add(new Notification(
                    incidentId, recipientId, type, message
            ));

            System.out.println("Notification: " + message);
        }

        @Override
        public void notifyIncidentCreated(Incident incident) {

            send(incident.incidentId, incident.createdBy, NotificationType.INCIDENT_CREATED, "Incident created: " + incident.incidentId);
        }

        @Override
        public void notifyAssignmentChanged(Incident incident) {

            send(incident.incidentId, incident.assignedTo, NotificationType.INCIDENT_ASSIGNED, "Incident assigned: " + incident.incidentId);
        }

        @Override
        public void notifyStatusChanged(Incident incident) {

            send(incident.incidentId, incident.createdBy,
                    NotificationType.STATUS_CHANGED,
                    "Incident status changed to: " + incident.status);
        }

        @Override
        public void notifyEscalation(Incident incident) {

            send(incident.incidentId, incident.assignedTo,
                    NotificationType.INCIDENT_ESCALATED,
                    "Incident escalated: " + incident.incidentId);
        }

        @Override
        public void notifyCommentAdded(Incident incident) {

            send(incident.incidentId, incident.createdBy,
                    NotificationType.COMMENT_ADDED,
                    "New comment on incident: " + incident.incidentId);
        }

        List<Notification> getNotifications() {
            return new ArrayList<>(notifications);
        }
    }

// ============================================================
// 8. COMMENT SERVICE IMPLEMENTATION
// ============================================================

    static class CommentServiceImpl implements CommentService {

        private final Map<String, List<Comment>> commentStore =
                new ConcurrentHashMap<>();

        private final IncidentService incidentService;
        private final NotificationService notificationService;

        CommentServiceImpl(IncidentService incidentService,
                           NotificationService notificationService) {

            this.incidentService = incidentService;
            this.notificationService = notificationService;
        }

        @Override
        public void addComment(String incidentId,
                               String userId, String message) {

            Incident incident = incidentService.getIncident(incidentId);

            if (message == null || message.isBlank()) {
                throw new IllegalArgumentException("Comment cannot be empty");
            }

            Comment comment = new Comment(incidentId, userId, message);

            commentStore.computeIfAbsent(
                    incidentId, k -> new ArrayList<>()
            ).add(comment);

            notificationService.notifyCommentAdded(incident);
        }

        @Override
        public List<Comment> getComments(String incidentId) {

            return new ArrayList<>(
                    commentStore.getOrDefault(incidentId, List.of())
            );
        }
    }

// ============================================================
// 9. ASSIGNMENT SERVICE IMPLEMENTATION
// ============================================================

    static class IncidentTransferServiceImpl implements IncidentTransferService {

        private final Map<String, Assignment> assignments =
                new ConcurrentHashMap<>();

        private final Map<String, Team> teams =
                new ConcurrentHashMap<>();

        private final Map<String, User> users =
                new ConcurrentHashMap<>();

        private final IncidentService incidentService;
        private final AuditService auditService;
        private final NotificationService notificationService;

        IncidentTransferServiceImpl(IncidentService incidentService,
                                    AuditService auditService,
                                    NotificationService notificationService) {

            this.incidentService = incidentService;
            this.auditService = auditService;
            this.notificationService = notificationService;
        }

        void registerTeam(Team team) {
            teams.put(team.teamId, team);
        }

        void registerUser(User user) {
            users.put(user.userId, user);
        }

        @Override
        public synchronized void assignToTeam(
                String incidentId, String teamId, String assignedBy) {

            Team team = teams.get(teamId);

            if (team == null) {
                throw new IllegalArgumentException("Team not found");
            }

            assign(incidentId, teamId, null, assignedBy);
        }

        @Override
        public synchronized void assignToUser(
                String incidentId, String userId, String assignedBy) {

            User user = users.get(userId);

            if (user == null) {
                throw new IllegalArgumentException("User not found");
            }

            assign(incidentId, null, userId, assignedBy);
        }

        @Override
        public synchronized void reassign(
                String incidentId, String newTeamId,
                String newUserId, String reassignedBy) {

            if (newTeamId != null && !teams.containsKey(newTeamId)) {
                throw new IllegalArgumentException("Team not found");
            }

            if (newUserId != null && !users.containsKey(newUserId)) {
                throw new IllegalArgumentException("User not found");
            }

            if (newTeamId == null && newUserId == null) {
                throw new IllegalArgumentException("New owner is required");
            }

            assign(incidentId, newTeamId, newUserId, reassignedBy);
        }

        private void assign(String incidentId, String teamId,
                            String userId, String assignedBy) {

            Incident incident = incidentService.getIncident(incidentId);

            Assignment previous = assignments.get(incidentId);

            String oldTeam = incident.assignedTeamId;
            String oldUser = incident.assignedTo;

            incident.assignedTeamId = teamId;
            incident.assignedTo = userId;
            incident.updatedAt = LocalDateTime.now();
            incident.version++;

            assignments.put(
                    incidentId,
                    new Assignment(incidentId, teamId, userId, assignedBy)
            );

            auditService.recordChange(
                    incidentId, "ASSIGNMENT",
                    oldTeam + "/" + oldUser,
                    teamId + "/" + userId,
                    assignedBy
            );

            notificationService.notifyAssignmentChanged(incident);
        }

        @Override
        public Assignment getAssignment(String incidentId) {
            return assignments.get(incidentId);
        }
    }

// ============================================================
// 10. SLA SERVICE IMPLEMENTATION
// ============================================================

    static class SLAServiceImpl implements SLAService {

        private final Map<Severity, SLAPolicyStrategy> strategies =
                new EnumMap<>(Severity.class);

        private final NotificationService notificationService;
        private final AuditService auditService;

        SLAServiceImpl(NotificationService notificationService,
                       AuditService auditService) {

            this.notificationService = notificationService;
            this.auditService = auditService;

            strategies.put(Severity.SEV0, new Sev0SLAPolicy());
            strategies.put(Severity.SEV1, new Sev1SLAPolicy());
            strategies.put(Severity.SEV2, new Sev2SLAPolicy());
            strategies.put(Severity.SEV3, new Sev3SLAPolicy());
        }

        @Override
        public LocalDateTime calculateResponseDeadline(
                Severity severity, LocalDateTime createdAt) {

            return getStrategy(severity).responseDeadline(createdAt);
        }

        @Override
        public LocalDateTime calculateMitigationDeadline(
                Severity severity, LocalDateTime createdAt) {

            return getStrategy(severity).mitigationDeadline(createdAt);
        }

        private SLAPolicyStrategy getStrategy(Severity severity) {

            SLAPolicyStrategy strategy = strategies.get(severity);

            if (strategy == null) {
                throw new IllegalArgumentException("Unknown severity");
            }

            return strategy;
        }

        @Override
        public boolean isResponseSlaBreached(Incident incident) {

            return incident.status == IncidentStatus.NEW
                    && LocalDateTime.now().isAfter(incident.responseDeadline);
        }

        @Override
        public boolean isMitigationSlaBreached(Incident incident) {

            return incident.status != IncidentStatus.MITIGATED
                    && incident.status != IncidentStatus.RESOLVED
                    && incident.status != IncidentStatus.CLOSED
                    && LocalDateTime.now().isAfter(incident.mitigationDeadline);
        }

        @Override
        public void escalateIncident(Incident incident) {

            if (incident.status == IncidentStatus.CLOSED ||
                    incident.status == IncidentStatus.RESOLVED) {
                return;
            }

            incident.escalationLevel++;

            auditService.recordChange(
                    incident.incidentId,
                    "ESCALATION_LEVEL",
                    String.valueOf(incident.escalationLevel - 1),
                    String.valueOf(incident.escalationLevel),
                    "SLA_MONITOR"
            );

            notificationService.notifyEscalation(incident);
        }
    }

// ============================================================
// 11. INCIDENT SERVICE IMPLEMENTATION - ORCHESTRATOR
// ============================================================

    static class IncidentServiceImpl implements IncidentService {

        private final Map<String, Incident> incidentStore =
                new ConcurrentHashMap<>();

        private final SLAService slaService;
        private final AuditService auditService;
        private final NotificationService notificationService;
        private final WorkflowService workflowService;

        IncidentServiceImpl(SLAService slaService,
                            AuditService auditService,
                            NotificationService notificationService,
                            WorkflowService workflowService) {

            this.slaService = slaService;
            this.auditService = auditService;
            this.notificationService = notificationService;
            this.workflowService = workflowService;
        }

        @Override
        public synchronized String createIncident(IncidentRequest request) {

            validateRequest(request);

            String incidentId = UUID.randomUUID().toString();

            Incident incident = new Incident(incidentId, request);

            incident.responseDeadline =
                    slaService.calculateResponseDeadline(
                            incident.severity, incident.createdAt
                    );

            incident.mitigationDeadline =
                    slaService.calculateMitigationDeadline(
                            incident.severity, incident.createdAt
                    );

            incidentStore.put(incidentId, incident);

            auditService.recordChange(
                    incidentId, "STATUS",
                    null, IncidentStatus.NEW.name(),
                    request.createdBy
            );

            notificationService.notifyIncidentCreated(incident);

            return incidentId;
        }

        private void validateRequest(IncidentRequest request) {

            if (request == null ||
                    request.title == null || request.title.isBlank() ||
                    request.severity == null ||
                    request.serviceId == null ||
                    request.createdBy == null) {

                throw new IllegalArgumentException(
                        "Invalid incident request"
                );
            }
        }

        @Override
        public Incident getIncident(String incidentId) {

            Incident incident = incidentStore.get(incidentId);

            if (incident == null) {
                throw new NoSuchElementException("Incident not found");
            }

            return incident;
        }

        @Override
        public List<Incident> searchIncidents(IncidentFilter filter) {

            return incidentStore.values().stream()
                    .filter(i -> filter == null ||
                            (filter.severity == null ||
                                    i.severity == filter.severity))
                    .filter(i -> filter == null ||
                            (filter.status == null ||
                                    i.status == filter.status))
                    .filter(i -> filter == null ||
                            (filter.teamId == null ||
                                    Objects.equals(i.assignedTeamId, filter.teamId)))
                    .filter(i -> filter == null ||
                            (filter.serviceId == null ||
                                    Objects.equals(i.serviceId, filter.serviceId)))
                    .filter(i -> filter == null ||
                            (filter.assignedTo == null ||
                                    Objects.equals(i.assignedTo, filter.assignedTo)))
                    .toList();
        }

        @Override
        public synchronized void updateSeverity(
                String incidentId, Severity newSeverity, String updatedBy) {

            Incident incident = getIncident(incidentId);

            if (newSeverity == null) {
                throw new IllegalArgumentException("Severity is required");
            }

            Severity oldSeverity = incident.severity;

            if (oldSeverity == newSeverity) return;

            incident.severity = newSeverity;

            incident.responseDeadline =
                    slaService.calculateResponseDeadline(
                            newSeverity, incident.createdAt
                    );

            incident.mitigationDeadline =
                    slaService.calculateMitigationDeadline(
                            newSeverity, incident.createdAt
                    );

            incident.updatedAt = LocalDateTime.now();
            incident.version++;

            auditService.recordChange(
                    incidentId, "SEVERITY",
                    oldSeverity.name(), newSeverity.name(),
                    updatedBy
            );
        }

        @Override
        public synchronized void transitionStatus(
                String incidentId, IncidentStatus newStatus,
                String updatedBy) {

            Incident incident = getIncident(incidentId);

            workflowService.validateTransition(
                    incident.status, newStatus
            );

            IncidentStatus oldStatus = incident.status;

            incident.status = newStatus;
            incident.updatedAt = LocalDateTime.now();
            incident.version++;

            auditService.recordChange(
                    incidentId, "STATUS",
                    oldStatus.name(), newStatus.name(),
                    updatedBy
            );

            notificationService.notifyStatusChanged(incident);
        }

        @Override
        public synchronized void resolveIncident(
                String incidentId, String resolution, String resolvedBy) {

            if (resolution == null || resolution.isBlank()) {
                throw new IllegalArgumentException(
                        "Resolution details are mandatory"
                );
            }

            Incident incident = getIncident(incidentId);

            workflowService.validateTransition(
                    incident.status, IncidentStatus.RESOLVED
            );

            incident.resolution = resolution;

            transitionStatus(
                    incidentId, IncidentStatus.RESOLVED, resolvedBy
            );
        }

        @Override
        public synchronized void closeIncident(
                String incidentId, String closedBy) {

            transitionStatus(
                    incidentId, IncidentStatus.CLOSED, closedBy
            );
        }
    }

// ============================================================
// 12. MAIN CLASS - APPLICATION ENTRY POINT
// ============================================================

    public class IncidentPortalDemo {

        public static void main(String[] args) {

            // Dependency initialization

            AuditService auditService = new AuditServiceImpl();

            NotificationServiceImpl notificationService =
                    new NotificationServiceImpl();

            WorkflowService workflowService =
                    new IncidentWorkflowEngine();

            SLAService slaService =
                    new SLAServiceImpl(notificationService, auditService);

            IncidentService incidentService =
                    new IncidentServiceImpl(
                            slaService,
                            auditService,
                            notificationService,
                            workflowService
                    );

            IncidentTransferServiceImpl assignmentService =
                    new IncidentTransferServiceImpl(
                            incidentService,
                            auditService,
                            notificationService
                    );

            CommentService commentService =
                    new CommentServiceImpl(
                            incidentService,
                            notificationService
                    );

            // Register users and teams

            User engineer = new User(
                    "U101", "Krishna",
                    "krishna@example.com", UserRole.ENGINEER
            );

            User manager = new User(
                    "U102", "Manager",
                    "manager@example.com", UserRole.INCIDENT_MANAGER
            );

            Team backendTeam = new Team(
                    "T101", "Backend Engineering"
            );

            backendTeam.memberIds.add(engineer.userId);

            assignmentService.registerUser(engineer);
            assignmentService.registerUser(manager);
            assignmentService.registerTeam(backendTeam);

            // 1. Create incident

            IncidentRequest request = new IncidentRequest(
                    "Payment API Down",
                    "Payment API returning HTTP 500",
                    Severity.SEV1,
                    "PAYMENT_SERVICE",
                    manager.userId
            );

            String incidentId =
                    incidentService.createIncident(request);

            System.out.println("\nCreated Incident: " + incidentId);

            // 2. Assign incident to team

            assignmentService.assignToTeam(
                    incidentId, "T101", manager.userId
            );

            // 3. Assign incident to engineer

            assignmentService.assignToUser(
                    incidentId, "U101", manager.userId
            );

            // 4. Move incident to ACTIVE

            incidentService.transitionStatus(
                    incidentId,
                    IncidentStatus.ACTIVE,
                    engineer.userId
            );

            // 5. Add investigation comment

            commentService.addComment(
                    incidentId,
                    engineer.userId,
                    "Identified database connection pool exhaustion"
            );

            // 6. Mitigate incident

            incidentService.transitionStatus(
                    incidentId,
                    IncidentStatus.MITIGATED,
                    engineer.userId
            );

            // 7. Resolve incident

            incidentService.resolveIncident(
                    incidentId,
                    "Database connection pool configuration fixed",
                    engineer.userId
            );

            // 8. Close incident

            incidentService.closeIncident(
                    incidentId,
                    manager.userId
            );

            // 9. Display final incident

            Incident incident = incidentService.getIncident(incidentId);

            System.out.println("\n========== FINAL INCIDENT ==========");
            System.out.println("ID: " + incident.incidentId);
            System.out.println("Title: " + incident.title);
            System.out.println("Severity: " + incident.severity);
            System.out.println("Status: " + incident.status);
            System.out.println("Assigned Team: " + incident.assignedTeamId);
            System.out.println("Assigned User: " + incident.assignedTo);
            System.out.println("Resolution: " + incident.resolution);

            // 10. Display audit history

            System.out.println("\n========== AUDIT HISTORY ==========");

            for (IncidentHistory history :
                    auditService.getHistory(incidentId)) {

                System.out.println(
                        history.field + " : " +
                                history.oldValue + " -> " +
                                history.newValue +
                                " | By: " + history.changedBy
                );
            }

            // 11. Display comments

            System.out.println("\n========== COMMENTS ==========");

            for (Comment comment :
                    commentService.getComments(incidentId)) {

                System.out.println(
                        comment.userId + ": " + comment.message
                );
            }
        }
    }

}

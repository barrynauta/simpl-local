<div style="background-color:#f8f8f8;border:1px solid #d1d5da;border-radius:8px;padding:14px 18px;margin-bottom:20px;">
📍 You are here [🏠 Home](https://code.europa.eu/simpl/simpl-open) / [Foundations](https://code.europa.eu/simpl/simpl-open/foundations) / [Business Processes](https://code.europa.eu/simpl/simpl-open/foundations/business-processes) / [BP03C - End-User Role Request](https://code.europa.eu/simpl/simpl-open/foundations/business-processes/-/tree/main/bp03c-end-user-role-request?ref_type=heads) / Dynamic view
</div>

# BP03C Dynamic View

## Source

> **See also: [Business process overview](business-process.md)** — narrative description of this business process, including actors, prerequisites, outcomes, and the full hierarchy of sub-processes.

---

## Trace

End users who have logged in but have not yet been assigned a role cannot operate their agent. This process (Individual User Onboarding) allows end users to request roles directly rather than waiting for an administrator to assign them.

**Step 1 - Role Request Submission**

After logging into the participant agent, the end user creates a role request specifying the desired role or set of roles. Once submitted, the system notifies Simpl-Open administrators that a new request is pending review.

**Step 2 - Role Request Review**

An administrator reviews all pending role requests. They can either approve the request — assigning one or more roles to the requester — or reject it, in which case no roles are assigned. After the decision, the system sends a notification to the end user confirming whether their request was approved or rejected.

![BP03C sequence diagram](media/bp03c-sequence.png)
*Figure: Sequence of interactions for an end-user role request and administrator review.*

---

## Participants

- [**fe-users-roles**](https://code.europa.eu/simpl/simpl-open/governance/participant-management/user-roles/fe-users-roles) - Users & Roles (receives role requests; enables administrator review and approval/rejection)
- [**notification-service**](https://code.europa.eu/simpl/simpl-open/administration/notification-and-messaging/notification/notification-service) - Notification Service (notifies administrator of new request; notifies end user of decision)

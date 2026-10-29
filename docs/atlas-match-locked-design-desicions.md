# AtlasMatch — Locked Design Decisions

**Document type:** Product and Technical Design Reference  
**Project:** AtlasMatch  
**Status:** Baseline decisions consolidated  
**Last updated:** October 18, 2026

---

## 1. Project Overview

### 1.1 Vision

AtlasMatch is a World Cup travel and fan community platform designed to help international visitors discover Morocco, plan their trips, and connect with other football fans around the 2030 FIFA World Cup.

The objective is to provide **one easy-to-use toolbox for the entire visitor journey**, from choosing a match to exploring the host city, organizing a trip, meeting other supporters, and sharing experiences.

AtlasMatch combines football discovery, travel planning, and community features in one coherent product.

### 1.2 Core product promise

> Choose a match or city → discover the destination → plan your trip → connect with other fans → share your experience.

The platform should feel like one unified application. Users should not feel as though they are leaving AtlasMatch when moving between football, travel, trip planning, and community features.

### 1.3 Project constraints

- AtlasMatch is a self-defined project, and its scope may evolve.
- The priority is balanced delivery: a complete, usable application rather than a large collection of unfinished features.
- The MVP must demonstrate real end-to-end functionality, persistent data, authorization, testing, and a documented API.
- Advanced features must not compromise the delivery of the core product.

---

## 2. Product Scope and Priorities

The following priorities define the agreed implementation order.

### 2.1 Must — MVP requirements

| Feature | Required functionality |
|---|---|
| Authentication and profiles | Register, log in, maintain a profile, and access protected resources |
| Cities and stadiums | Discover Moroccan host cities and their stadiums |
| Matches | Browse matches and navigate from a match to its host city |
| Travel catalog | Discover accommodation, restaurants, and transportation options |
| Trip planner | Create and persist trips with dates; add, edit, remove, and reorder itinerary entries |
| Fan community | Provide a persistent community area for fans to connect and discuss their experiences |

These features form the minimum complete product.

### 2.2 Should — Important secondary features

- **Reviews and ratings:** Allow users to share structured feedback about relevant travel experiences and services.
- **Real-time chat:** Enable fans to communicate through live messaging.

These features should be implemented after the core discovery, persistence, and trip-planning flows are established, unless the delivery schedule allows them to be developed alongside the MVP.

### 2.3 Could — Optional additions

- Favorites for saving interesting destinations, matches, or travel options.

### 2.4 Post-MVP

The following are explicitly deferred and must not become prerequisites for the initial release:

- Interactive maps.
- AI-generated itineraries.
- Integrated bookings and payments.
- Full English, French, and Arabic localization.

The architecture should avoid unnecessarily blocking these future capabilities, but the MVP must not attempt to implement them prematurely.

---

## 3. Core User Journey

The primary journey is:

1. **Match:** Find a match of interest.
2. **City:** Discover the city hosting the match.
3. **Explore:** Browse destination information and attractions.
4. **Travel:** Explore accommodation, food, and transportation options.
5. **Plan:** Create an itinerary and organize the trip.
6. **Connect:** Join the fan community.
7. **Discuss:** Exchange information and experiences with other fans.
8. **Experience:** Visit Morocco and attend the event.
9. **Review:** Share feedback about relevant experiences.
10. **Help future visitors:** Contribute information that helps other travelers make better decisions.

Every major feature should support this journey or provide a clear reason to exist independently.

---

## 4. Business Model and Platform Boundaries

### 4.1 AtlasMatch is a discovery and planning platform

AtlasMatch initially operates as a referral-oriented platform.

Its responsibility is to help visitors discover options, compare information, plan their journeys, and connect with relevant third-party services.

AtlasMatch is not itself a hotel operator, restaurant operator, or transportation operator.

### 4.2 Third-party transactions

The intended boundary is:

- AtlasMatch presents and organizes travel information.
- Third-party providers supply the actual services.
- External providers handle transactions and service fulfillment in the initial model.

The exact commercial model for each travel category remains open.

Integrated booking, payment processing, and other transactional capabilities are post-MVP.

### 4.3 Unified user experience

Even when an external provider ultimately fulfills a service, AtlasMatch must maintain a coherent experience across its own discovery and planning features.

The initial implementation should not pretend to provide native booking or payment capabilities that do not exist.

---

## 5. Visual Identity and UI Decisions

### 5.1 Product identity

AtlasMatch follows a **football-first visual identity** with a strong travel-discovery experience.

The interface must balance football information with destination photography and travel planning. It should feel like a purposeful product rather than a generic travel directory or a conventional sports scoreboard.

### 5.2 Locked UI direction

- Dark mode is the default appearance.
- Light mode is an optional alternative.
- Pitch-lime green is the primary accent.
- Navigation adapts to the active section.
- Match cards are compact and information-dense.
- Destination cards are photography-led.
- The homepage balances match discovery and city discovery.
- Shared components and visual rules must be used across the application.

### 5.3 Design principles

**Football-first, not football-only.** Football establishes the product identity, while travel planning remains equally important to the user journey.

**Information hierarchy.** Match details, dates, locations, prices where available, and itinerary information must be easy to scan.

**Consistent interactions.** Cards, filters, navigation, forms, loading states, and error states should behave consistently across sections.

**Purposeful visual design.** Typography, spacing, and color should establish hierarchy without unnecessary decoration.

**Responsive layouts.** The interface should remain usable on desktop and mobile-sized screens.

### 5.4 Proposed visual tokens

The following values are the working design proposal, distinct from the higher-level UI decisions above.

| Token | Proposed value |
|---|---|
| Stadium green | `#12372D` |
| Pitch-lime accent | `#D9F36A` |
| Display typography | Barlow Condensed |
| Body typography | Inter or a comparable sans-serif |
| Content width | Approximately 1200–1280 px |
| Base spacing unit | 4 px |
| Common corner radii | 8, 12, and 16 px |

Moroccan red (`#C1272D`) and green (`#006233`) remain part of the project's cultural identity. They should be used deliberately within the broader visual system rather than allowing multiple competing primary accents.

Final token values and contrast combinations should be verified during UI implementation.

---

## 6. Technical Architecture Baseline

### 6.1 Technology stack

| Layer | Selected technology |
|---|---|
| Frontend | Angular |
| Backend | Spring Boot |
| Database | PostgreSQL |
| Database migrations | Flyway |
| API style | REST |
| Authentication | JWT-based authentication |
| Real-time communication | WebSocket with STOMP |
| Deployment and environment | Docker |

This is the established technical baseline for the project.

Specific library versions, deployment topology, and detailed implementation choices may be refined without changing the overall stack.

### 6.2 Frontend architecture

The frontend should be organized around product features and reusable UI components.

The intended separation is:

- **Feature areas:** Own their section-specific behavior, navigation, and interactions.
- **Presentational components:** Render data and communicate user actions without owning business workflows.
- **Shared UI components:** Provide consistent cards, controls, layouts, and feedback states.
- **Authentication and API integration:** Handle identity, API communication, and protected navigation through explicit boundaries.

Angular standalone components and signals are the proposed implementation direction where they provide a clear benefit.

The application should not introduce layers of abstraction that merely wrap Angular without improving maintainability or testability.

### 6.3 Backend architecture

The backend is responsible for:

- Authentication and authorization.
- Business rules and input validation.
- Persistent domain data.
- Trip and itinerary operations.
- Travel catalog and match data.
- Community interactions.
- Reviews and real-time communication as those features are implemented.

Controllers should not become the place where all business logic lives. Request handling, domain rules, and persistence responsibilities should remain clearly separated without creating unnecessary abstraction layers.

### 6.4 API and persistence

- REST is the standard interface for ordinary resource operations.
- PostgreSQL is the persistent source of truth for application data.
- Flyway manages schema changes through versioned migrations.
- Frontend state must not be treated as a substitute for persistence.
- API contracts should be documented and tested.
- Validation and error responses must be consistent enough for the frontend to handle predictably.

### 6.5 Real-time communication

WebSocket with STOMP is the selected baseline for real-time chat.

Real-time messaging complements the REST API; it does not replace REST for ordinary resource management.

Authorization, message validation, and conversation access must be enforced by the backend.

---

## 7. Core Domain Boundaries

The domain model must support the core user journey without prematurely modeling every possible World Cup travel scenario.

The principal concepts are:

- **User:** An authenticated platform user with a profile.
- **City:** A destination containing relevant location and travel information.
- **Stadium:** A venue associated with a host city.
- **Match:** A scheduled football event associated with a venue and its host city.
- **Travel item:** A catalog entry representing accommodation, a restaurant, or a transportation option.
- **Trip:** A user's persistent travel plan.
- **Itinerary entry:** An ordered item within a trip, potentially referencing a match or a travel catalog entry.
- **Community discussion:** A persistent space for fan interaction.
- **Message:** A communication item within the real-time community experience.
- **Review:** Structured user feedback about a relevant entity or experience.
- **Favorite:** An optional saved reference to an item.

These are conceptual boundaries, not a finalized database schema. Exact relationships, field names, cardinalities, and database constraints should be established during domain modeling.

### 7.1 Trip and itinerary rules

The trip planner must support:

- Creating a trip.
- Persisting trip dates.
- Editing trip details.
- Adding and removing itinerary entries.
- Reordering itinerary entries.
- Loading the saved trip after navigating away or restarting the application.
- Ensuring that only authorized users can modify their trips.

Itinerary entries should reference existing matches or catalog entries where applicable instead of duplicating all their underlying information.

The MVP does **not** require:

- Automatic route optimization.
- Automatic conflict detection between scheduled activities.
- Complex multi-city scheduling.
- AI-generated travel plans.

These are separate problems and should not delay basic trip management.

---

## 8. Authentication, Authorization, and Data Integrity

Security is part of the core implementation, not a feature to add after the UI is finished.

The following requirements apply:

1. Protected operations require appropriate authentication.
2. The backend verifies authorization independently of frontend controls.
3. Users cannot modify another user's private trips merely by changing an identifier in a request.
4. Incoming data is validated on the server.
5. Invalid requests produce deliberate, documented error responses.
6. Database relationships and constraints protect data integrity.
7. Community and chat operations enforce access rules.
8. Secrets and environment-specific configuration must not be committed as application defaults.

JWT is the chosen authentication mechanism, but token lifetime, refresh behavior, revocation, and storage details must be specified as part of the security implementation.

---

## 9. Reviews, Ratings, and Community

### 9.1 Reviews and ratings

The intended review system supports multi-criteria feedback rather than relying exclusively on a single overall score.

The exact criteria should reflect the entity being reviewed. For example, different travel categories may need different evaluation criteria.

Review eligibility, editing rules, moderation, and aggregation behavior require explicit implementation decisions before the feature is considered complete.

### 9.2 Fan community

The community is a core product feature, not merely a marketing page.

It should allow users to participate in discussions relevant to matches, cities, and the travel experience.

### 9.3 Real-time chat

Chat should be integrated into the same product experience and use the selected WebSocket/STOMP architecture.

The feature must account for message persistence requirements, authorization, connection lifecycle, and error handling. Real-time delivery must not be confused with durable message storage.

---

## 10. Engineering and Delivery Standards

A feature is not complete merely because its happy path works in a browser.

### 10.1 Required quality criteria

- End-to-end persistence.
- Correct ownership and authorization.
- Input validation and predictable error handling.
- Loading, empty, success, and error states in the UI.
- Automated tests for important behavior.
- Documented API contracts.
- A working CI pipeline.
- Database migrations that can be applied reproducibly.
- A reproducible development and deployment setup.

### 10.2 Testing responsibilities

Testing should cover the appropriate layer:

- **Backend unit tests:** Domain rules, validation, and service behavior.
- **API/integration tests:** Persistence, authentication, authorization, and HTTP behavior.
- **Frontend tests:** Component behavior and feature interactions.
- **End-to-end tests:** Important complete journeys, especially authentication, discovery, and trip creation.

Tests should verify observable behavior and important invariants rather than simply mirror the internal implementation.

### 10.3 Scope discipline

The implementation order should favor complete vertical slices.

For example, trip creation should include the UI, API, persistence, authorization, validation, and tests before being considered complete.

A smaller set of complete features is preferable to a larger set of disconnected screens.

---

## 11. Explicitly Deferred or Unresolved Decisions

The following must not be treated as settled implementation details merely because the high-level direction is established.

| Area | Status |
|---|---|
| Exact database schema | Requires detailed domain modeling |
| Final UI token values and accessibility verification | Working proposal; validate during implementation |
| Angular state and routing details | Implementation-level decisions |
| JWT lifetime, refresh, and revocation policy | Requires a security decision |
| Exact review criteria and moderation rules | Requires feature specification |
| Chat conversation model and retention policy | Requires feature specification |
| Commercial model for each travel category | Open |
| External provider integrations | Not required for MVP |
| Interactive maps | Post-MVP |
| AI itinerary generation | Post-MVP |
| Integrated bookings and payments | Post-MVP |
| Full EN/FR/AR localization | Post-MVP |

The principle is to keep the architecture flexible where a real future requirement justifies flexibility, without implementing hypothetical functionality in advance.

---

## 12. Definition of MVP Completion

AtlasMatch is ready for its initial release when the following conditions are met:

- [ ] Users can register, authenticate, and manage their profiles.
- [ ] Users can discover cities, stadiums, and matches.
- [ ] Users can browse the core travel catalog.
- [ ] Users can create, edit, and persist dated trips.
- [ ] Users can add, remove, and reorder itinerary entries.
- [ ] Trip ownership and authorization are enforced by the backend.
- [ ] Users can participate in the basic fan community.
- [ ] Reviews and real-time chat are implemented to the agreed release scope.
- [ ] Important frontend, backend, and integration behaviors are tested.
- [ ] Database migrations and API documentation are available.
- [ ] The application builds and runs through a reproducible setup.
- [ ] CI verifies the required build and test steps.

Reviews and chat remain secondary in priority, so their exact release inclusion should follow the agreed delivery schedule. The essential requirement is that the core discovery and trip-planning experience works end to end.

---

## 13. Decision Governance

This document is the baseline reference for AtlasMatch's established direction.

When a new design or implementation question arises:

1. Check whether this document already establishes the decision.
2. Preserve locked decisions unless there is a concrete reason to revise them.
3. Identify whether a proposed change affects scope, architecture, security, or delivery.
4. Document significant changes and their rationale.
5. Keep proposed implementation details distinct from approved product requirements.

A technical choice should be revisited when it creates a demonstrable problem or a new requirement—not simply because another technology or architecture is available.

---

## 14. Guiding Principle

**AtlasMatch should make the complete World Cup travel journey easier, not merely collect travel and football features in one application.**

Every design and engineering decision should support that goal while maintaining a coherent interface, reliable data, appropriate security, and a realistic delivery scope.

The priority is a complete, dependable foundation that can evolve after the MVP without requiring unnecessary complexity from the beginning.

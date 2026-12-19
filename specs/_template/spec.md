# Feature Spec: {{FEATURE_NAME}}

| Field | Value |
|---|---|
| Feature ID | {{NNN}} |
| Branch | `{{NNN}}-{{short-name}}` |
| Status | Draft / In review / Approved |
| Owner | {{NAME}} |
| Created | {{YYYY-MM-DD}} |

> This file says **what** and **why**. No tech choices here; those go in `plan.md`.
> Mark anything unknown where it occurs, with the marker FR-003 shows.

## 1. Problem / goal
{{Two or three sentences: who has the problem, what it costs them, what "done" looks like.}}

## 2. User stories
Order by priority. Each story should be testable and shippable on its own.

### US1 — {{title}} (Priority: P1)
**As a** {{role}}, **I want** {{capability}}, **so that** {{benefit}}.

**Acceptance scenarios**
1. **Given** {{state}}, **when** {{action}}, **then** {{result}}.
2. **Given** {{state}}, **when** {{action}}, **then** {{result}}.

### US2 — {{title}} (Priority: P2)
**As a** {{role}}, **I want** {{capability}}, **so that** {{benefit}}.

**Acceptance scenarios**
1. **Given** ..., **when** ..., **then** ...

## 3. Edge cases
- What happens when {{there is no data yet / the week rolls over / the app is closed half-way / a document is malformed}}?
- {{...}}

## 4. Functional requirements
- **FR-001:** The system must {{...}}.
- **FR-002:** Users must be able to {{...}}.
- **FR-003:** The system must {{...}} [NEEDS CLARIFICATION: {{question}}].

## 5. Non-functional requirements
- **NFR-001 Performance:** {{e.g. a year of sessions opens without a visible wait}}
- **NFR-002 Existing data:** {{e.g. sessions saved before this change still show}}
- **NFR-003 Accessibility:** {{e.g. readable at the largest font size}}

## 6. Key entities
| Entity | What it represents | Key fields |
|---|---|---|
| {{Meal}} | {{...}} | {{Date, Name, Calories}} |

## 7. Success criteria
Measurable and tech-free.
- **SC-001:** {{e.g. a set is logged in two taps}}
- **SC-002:** {{...}}

## 8. Out of scope
- {{...}}

## 9. Open questions
- [ ] {{question}} — owner: {{name}}

## Review checklist
- [ ] No implementation details (frameworks, tables, endpoints)
- [ ] Every requirement is testable
- [ ] Every clarification marker answered and removed
- [ ] Approved by {{name}} on {{date}}

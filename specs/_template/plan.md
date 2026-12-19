# Implementation Plan: {{FEATURE_NAME}}

| Field | Value |
|---|---|
| Feature ID | {{NNN}} |
| Spec | [spec.md](./spec.md) |
| Status | Draft / Approved |
| Approved by | {{NAME}} on {{YYYY-MM-DD}} |

> This file says **how**, in this app's stack. Every item must trace back to a requirement in `spec.md`.
> Write "None" in a section that doesn't apply.

## 1. Summary
{{One paragraph: the approach in plain words.}}

## 2. Technical context
| Item | Value |
|---|---|
| Packages touched | {{data, data/db, ui, ui/screens, ui/components}} |
| New permissions | {{none / list with reason}} |
| New dependencies | {{none / list with reason}} |

## 3. Rules check (against CLAUDE.md)
- [ ] Layers kept (screen → ViewModel → repository → storage)
- [ ] Logic is in pure functions in `data/` where it can be
- [ ] Loading, empty and content states; colour and type from the theme
- [ ] Data saved by older builds still reads
- [ ] No new library or permission without a reason above

## 4. Design

### 4.1 Screens and navigation
| Screen / dialog / component | File | `Screen` entry and tab | Requirement |
|---|---|---|---|
| `{{FuelScreen}}` | `{{ui/screens/FuelScreen.kt}}` | `{{Screen.Fuel, Fuel tab}}` | US1 |

### 4.2 State
| ViewModel | State exposed | Events (functions) | Requirement |
|---|---|---|---|
| `{{FuelViewModel}}` | `{{meals: StateFlow<List<Meal>?>}}` | `{{save(meal), delete(id)}}` | FR-001 |

### 4.3 Logic and repositories
| Change | File | Requirement |
|---|---|---|
| Pure function `{{projectMeals}}` | `{{data/Meal.kt}}` | FR-001 |
| Repository `{{MealRepository}}` | `{{data/MealRepository.kt}}` | FR-001 |

### 4.4 Saved data
| Store | Change | What older installs hold, and how it still reads |
|---|---|---|
| Room (`data/db/`) | {{none / version 3 → 4}} | {{migration}} |
| DataStore record | {{none / new field}} | {{default when the field is missing}} |
| Plan document | {{none / new column}} | {{documents without it still import}} |

### 4.5 Platform pieces
{{Permissions, notifications, foreground service, file sharing.}}

## 5. Test approach
| Level | What | Tool |
|---|---|---|
| Unit | {{functions and models in `data/`, saved formats}} | JUnit 4 |
| Instrumented | {{none / migration / Compose screen}} | {{androidTest, plus room-testing for migrations}} |
| Manual | {{acceptance scenarios to check on a device}} | |

## 6. Risks and decisions
| Decision / risk | Why | Alternatives rejected |
|---|---|---|
| {{...}} | {{...}} | {{...}} |

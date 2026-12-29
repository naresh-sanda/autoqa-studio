# AutoQA Studio — MySQL Database Scripts (Sprint-by-Sprint Tracker)

This folder tracks all MySQL 8.x schema and seed scripts **sprint by sprint** for DBA review, manual execution, and auditability.
At runtime, Spring Boot **Flyway** executes the mirrored migrations from `src/main/resources/db/migration/` automatically and records every applied version in `flyway_schema_history`.

---

## Sprint Script Registry

| Sprint | Standalone Script Folder | Flyway Migration | Tables / Changes | Status |
|---|---|---|---|---|
| **Sprint 1** | `db/scripts/sprint-01/` | `V1__sprint1_init_schema.sql` | Core 15 tables: `tenants`, `app_settings`, `users`, `projects`, `environments`, `encrypted_secrets`, `test_suites`, `test_cases`, `test_steps`, `test_runs`, `test_run_results`, `step_execution_logs`, `locator_healing_events`, `test_schedules`, `llm_audit_logs` | Implemented |
| **Sprint 2** | `db/scripts/sprint-02/` | `V2__sprint2_custom_testing_rules.sql` | `testing_rules`, `rule_packs` (4-Tier Custom Testing Rules Engine + 4 built-in packs) | Implemented |
| **Sprint 6** | `db/scripts/sprint-06/` | `V3__sprint6_multimodal_qa_tables.sql` | `visual_baselines`, `visual_diff_results`, `a11y_audit_results`, `performance_metrics`, `auth_profiles` | Implemented |
| **Sprint 7** | `db/scripts/sprint-07/` | `V4__sprint7_datasets_and_matrix.sql` | `test_datasets`, `execution_matrix_configs` | Implemented |

---

## Running Standalone Scripts Manually (Optional)

If you want to initialize a fresh MySQL 8 instance manually outside Flyway:

```powershell
mysql -u root -p < db/scripts/sprint-01/01_init_schema.sql
mysql -u root -p < db/scripts/sprint-01/02_seed_dev_data.sql
```

> **Note:** In standard local/prod Spring Boot startup, Flyway applies `src/main/resources/db/migration/V*.sql` automatically and `DataSeeder` seeds the dev admin account (`admin@autoqa.local` / `Admin@123!`) when running with the `dev` profile.

# Rates publication and scoped UI cleanup

Ticket 408 · 21 November 2026. The active bank rules and anonymous immutable publication a01361cd-80e4-4440-a752-6429becf5d4b have matching SHA-256 591aefc44f956363eaa21155129587c1a70fbaecd972a945a6221a1b50467329 across policy versions, packages, credit, taxes, payroll and service availability. All three active financial policy versions are zero. Inspection used SELECT-only read transactions; no financial policy, contract or bank publication was changed.

The new eleven-page handbook alpha-1.0.1.2-20261121 uses that verified snapshot and current shared formula/claim/publication schedules. Its publication date is distinct from the bank snapshot date. The old 18 November PDF is preserved byte-for-byte. The manifest records the source publication, data path, policy versions and PDF digest 09e57315d35dea73e92221720bb38e8e9541cadec7d9635acfe330b43f431bc2. Existing versioned public-bank snapshot downloads remain available. Generator: website/scripts/render-rates-guide.py (ReportLab), explicit immutable input website/web/downloads/rates-guide-20261121.json; no automatic rewrite of prior editions. All pages were rendered and visually checked for readable tables, wrapping, repeated headings and margins.

## Exact cleanup

Removed twelve redundant legacy CHOAM placeholder definitions and duplicate stock-router targets already handled earlier by the shared design-page router. The two remaining legacy company views and actual commodity exchange bridge remain. This is presentation cleanup, not a claim that planned stock trading became operational. No active financial/security/audit code, shared page component, contract, history or old PDF was deleted.

The two targeted presentation sources shrink from 79149 to 74909 bytes: 4240 bytes removed. Complete tracked website source/artifact blob payload before this batch: 549466704 bytes; after this batch: 549550325 bytes; net 83621 bytes added, including the new immutable PDF, explicit public source data and reproducible renderer. These are repository payload bytes, not server disk allocation or a claim of reclaimed production disk space. Pre-existing uncommitted generated artifacts are excluded.

The existing shared CP page/form/table components and separate POL palette are retained. No unavailable replacement is used as justification to delete an active implementation.

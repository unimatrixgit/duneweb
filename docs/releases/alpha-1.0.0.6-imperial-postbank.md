# Alpha 1.0.0.6 — Imperial Postbank

Draft work package. The requested pull name is retained; the deployed website remains Alpha 1.0.1.0 until a separate release decision.

## Objective
Complete the Imperial Postbank workspace against authoritative account and transaction services, preserving the CP V2 design and server-side permissions.

## First step — explicit Owner reset, 13 November 2026
Reset all bank balances to zero, delete every account without a player UUID (including official/community accounts), and erase bank transaction history. Owner explicitly selected this scope, without history. Inventory the live stores and take a private recovery backup before mutation. Do not change roles, inventory, ranks, paid shop receipts or unrelated records. Report actual affected counts and verify zero balances and removed records. Do not recreate seeded accounts or grants automatically.

## Menu scan and proposed functions
| Existing menu | Current implementation | Proposed next function |
| --- | --- | --- |
| Treasury Overview | Same existing account import as My Accounts | Distinct dashboard: personal totals, recent activity and service notices |
| My Accounts | Existing account service | Compact current/savings/community/official groups; detail view with account holder and authorisers |
| Wire Transfer | Existing bank client | One transfer form: accessible debit accounts, accessible or external credit account, lookup, reference, review and idempotent confirmation |
| Account Ledger | Existing transaction import | Per-account searchable statement; holder names with expandable account numbers and downloadable statement |
| Transfer History | Same transaction import as Account Ledger | Transfer-only status and receipts; distinguish pending, failed and confirmed |
| Beneficiaries | Design only | Saved verified recipients, search and removal |
| Credit Applications | Design only | Request amount and motivation; fixed approved terms 5% once / 28 days |
| My Loans | Design only | Agreements, outstanding principal, interest, due date and repayment |
| Credit Directorate | Design only | Authorised staff decisions, borrower acceptance, payout bounded by available revenue funds |
| Bank Dashboard | Design only | Operational totals, account lifecycle and restricted administration |
| Imperial Revenue | Existing read-only treasury API | Actual collections and revenue account management after reset/rebuild |
| Corporate Accounts | Design only | Company-held accounts with explicit account authorisers |
| Treasury Audit | Design only | Restricted reconciliation, reset evidence and financial event audit |

## Sequence and acceptance
1. Execute the explicitly authorised reset with private rollback evidence and exact counts.
2. Reconcile the surviving UUID-linked account registry and define account lifecycle before adding new accounts.
3. Complete account overview and the unified transfer flow before credit, fees or new revenue features.
4. Integrate each remaining page in bounded batches; unconnected actions remain visibly unavailable.
5. Verify permissions per account, decimal money handling, concurrent overdraft protection, duplicate request replay and conservation. Use isolated fixtures for transactional tests unless a live operation is expressly authorised.

Website first. No game plugin code changes in this work package without later scope approval. This opening pull contains the brief only; it does not claim implementation, reset or deployment.

## Bank reset execution evidence — 13 November 2026
Executed the explicitly confirmed destructive reset against both authoritative stores. Gameplay: nine current balances and nine savings balances set to zero; seven non-player wallet rows removed (one faction, five official, one staff). Cleared bank ledgers, bank transfer receipts, fee accruals and savings interest state; verified empty within the reset transaction. Website registry: 23 accounts before, seven non-UUID accounts removed (one faction, six server), eight associated authorisations removed, 16 UUID-keyed account registrations retained. No site roles, game memberships, inventory or paid shop receipt records changed.

Private rollback copies: gameplay `/root/postbank-reset-20261113T165203Z`; website `/var/lib/dunerealms-maintenance/postbank-reset-20261113T165220Z`. These contain sensitive pre-reset data and must never be committed or published. This is a point-in-time reset, not a claim that existing game services can never create a new account or earn new currency afterward. No plugin code was modified. Seven-column desktop portal CSS is committed, not yet deployed by this pull.

## Client identity API
`GET /api/bank/client` returns the signed-in user's linked-player client identity: `{ "clientNumber": "012345678901", "linked": true }` (illustrative number only). Unlinked and game-link-exempt service identities return null/false. The client number is a string so leading zeroes survive JSON/UI handling. No UUID or account override is accepted; the route rechecks the authenticated link before returning.

SHA-256 of a versioned, canonical UUID namespace produces a 12-digit candidate. The new additive `bank_clients` table persists assignments with unique UUID and number constraints; bounded alternate hash candidates resolve collisions without changing existing numbers. This is an identifier, not a secret or authorisation token. UUID relinking follows the linked player, not the website username. No balances or account privileges are inferred from it.

The Accounts menu now starts with My Banking Information: actual client identity plus explicitly planned banking-profile fields. The existing profile/mandate features are not claimed connected. Focused client/legacy bank import tests: six passed; navigation tests: three passed; Worker build passed. Local full CP cutover tests could not load absent mysql2 in this new worktree; complete-source CI is required before merge/deployment.

## Authoritative foundation scope — 13 November 2026 evening
Owner resumed coding, website-only, one central API with a completely separate bank SQL database. The old website and gameplay databases are read-only sources of identity/organisation metadata; no old balance, account or financial history is imported. Do not delete or reset the old data during this cutover. All personal users must choose Start or Flow and accept before their client number, package and first account are generated. Imported Clan/Company/House/Office/Staff entities stay Not activated until an authorised user accepts a package. Company registry is currently empty; provide an integration contract without inventing companies. Server account is excluded and remains Not linked. Credentials are private and outside Git.

Final catalogue: Start (free,108,no options/no instant); Flow (5DM,102+103,one extra current at3DM,max2,5instant/month); Connect (10DM,clan/company105,two extras at3DM,max3,15instant); Scale (25DM,clan/company105+reserved106,nine extras at2DM,max10,40instant); Civic (free,House/Office107,10instant); Public (free,human Staff979,25instant). Personal identifiers derive from the central account UUID, not an in-game bank account; professional prefixes CL/HO/PO/CO/ST use10digits. Future server prefix OF. Codes103savings,104Savings+,106securities. No 979 investments. Own-person investments remain distinct from public/civic money.

Batch1 pages: My Banking Information, Banking Overview, Accounts & Packages. Single shell-owned page banner; no repeated Your accounts heading; English UI. Footer + Workspace details contains the ONLY Reload workspace action, no separate Refresh bank. Errors stay visible. The new public API dispatch is inside the current central CP process; POSTBANK_ENABLED retires old /api/bank routes and /api/v1/me/bank, with no game fallback. New Postbank DB config loaded from a private path. Atomic acceptance with unique entity/client keys, zero balances, permissions rechecked before commit, duplicate replay safe. Securities remains a clearly restricted planned account, no trading. Monthly billing collection is explicitly planned in this foundation batch (no silent charge).

Owner approved local coding, push and CI/live promotion per3pages. After the FULL agreed bank foundation (not after the first3pages), perform a website-wide retrospective pass for the new banner/diagnostic/reload design rules. Owner will inspect visual results. Required next bank pages: unified transfer (From all accessible debit accounts; To accessible accounts or search user/IBAN), activity/statements, staff account/client/transfer views. Own-account transfers have no extra UI review/approval step; authorisation, funds and idempotency checks remain mandatory. Tax/Revenue/Bank administration payment forms have FIXED From title and external recipient search. P&O NEVER appears as a manual source/target.

Deferred planning only: P&O sys_payroll_po is a clientless979 issuer with infinite DISPLAY funding, no ordinary manual transfers; staff menu account+history. Future base NET25DM, economy indexbaseline100 pending livefeed, editable gross wage; monthly automatic payroll, Force(currentmonth idempotent), all-or-nothing rollback latest batch if funds available. Excel upload/download next-payroll draft with gross base,bonus,OT hours/rate/reason, generated paystub memo; no immediate payout on upload. Owner chose simplified Belgian game payroll taxes. Withholdings +future securities taxes go to staff Tax Treasury; bank earnings go to separate finite Bank Treasury. Payroll/tax/trading implementation explicitly postponed by latest Owner “werk enkel de basis eerst”. Do not enable payroll, billing taxes or real trades in batch1. No company fixtures or paid transactions.

Actual server: separate DB dunerealms_postbank and dune_postbank credentials created, only own-schema privileges; private credential /home/dunerealms/.config/postbank-database.json, root recovery /var/lib/dunerealms-maintenance/postbank-bootstrap-20261113T193358Z. Schema12tables initialised, currently no clients/accounts activated by agent. No old databases changed by bootstrap.

## Approved banking visual standard — 13 November 2026
Modern professional banking within the established DuneRealms Dev/Alpha theme. Use deep emerald surfaces, warm gold typography/borders, restrained glossy lighting, subtle desert geometry and original vector product marks. Package choices are spacious selectable panels, never debit-card mockups. Apply this to every eligible package (Start, Flow, Connect, Scale, Civic, Public), with distinct accents, clear price/inclusions, keyboard-accessible radio selection and an explicit selected state. Reuse product marks on active package summaries; colour-code current, savings, corporate, civic, securities and official accounts without relying on colour alone. Keep a single shell page banner and collapsed bottom Workspace details, with one Reload workspace action.
Transfers: From contains accounts the actor is authorised to debit; To contains available accounts plus user/IBAN search. Only transfers between the actor's OWN accounts omit an extra confirmation checkbox; managed entities are not automatically own accounts. Server-side rights, funds, limits and duplicate-request protection remain mandatory. P&O is never a manual payment account.

## Accounts & Packages management follow-up
Owner requested Change package on Accounts & Packages, compact package-brand headings (Package — Entity except personal packages), and removal of the repeated entity/name/state/client-number block. Client number, entity type and operating authority now appear only under Account details.

POST /api/bank/packages/change accepts entityId, packageId, expectedPackageKey, packageKey, termsVersion, accepted and requestId. Only an actual entity operator can change an eligible active package; bank administrator status grants no personal override. The request revalidates the central session and authority before commit, locks entity/package/account rows, rejects stale state and stores a fingerprinted request receipt plus audit. Replaying the same request does not create another savings account or repeat the change. Existing client numbers, account numbers, balances, reservations and history are retained; original product number codes remain stable after a package switch.

Upgrading opens an included missing account at zero or reactivates its dormant record. Downgrades reject funded/reserved excluded products and excess current accounts; empty excluded savings/securities records become dormant rather than being deleted. Securities stays a planned service. New prices are disclosed and stored, but automated monthly billing remains planned. No money is debited by package switching. Payroll, game banking and securities trading remain outside scope.

Validation: 16 focused checks passed, covering stable numbers/balances, replay, dormant-account reuse, funded/reserved downgrade rejection, stale concurrent requests, foreign package access, revoked authority, audit-failure rollback, origin and current-consent checks. Worker build passed. Full CI and exact production promotion are still required before claiming live.

### Balance Guard preference — approved follow-up
Owner approved 1 DM per month per enabled eligible account. It applies to non-official accounts subject to the below-zero/client-lockdown policy; official 979 and system accounts are excluded. This batch stores the opt-in via POST /api/bank/accounts/options, checks actual operator authority and current consent, rejects stale updates, and records an idempotent audit receipt. The UI explicitly labels protection and billing as not active yet. No charge or automatic blocking is executed in this preference-only batch. Future monthly processing must block the opted-in account before an otherwise negative debit and avoid the related client-wide lockdown; do not apply protection or fees retroactively.

## Three-page payment foundation batch
Wire Transfer, Transactions & Statements and Payment History now use the independent bank database through the central API. Transfer-options lists currently authorised accounts; debit requires actual operator authority. Beneficiary lookup accepts a literal partial holder name or a full checksum-valid DR account number, returns at most ten active payable matches and is rate limited. Own personal-account transfers omit the additional beneficiary checkbox; managed/external transfers require confirmation. P&O/system accounts, securities, dormant and closed accounts cannot participate.

Amounts are exact decimal strings converted to integer minor units. The transaction locks banking entities in canonical order and both financial rows before checking available funds and revalidating the session/authority. Request IDs and fingerprints prevent a replay from creating another order. Standard instructions reserve funds and are processed in bounded batches of 25 at fixed four-hour Brussels settlement windows (00:00, 04:00, 08:00, 12:00, 16:00, 20:00). The worker reloads actor authority, rejects expired permissions/inactive accounts and releases the hold. Multiple workers lock the same order before posting, so its paired ledger entries and balances commit once. Instant payments post atomically and consume the current package allowance in the Brussels calendar month. No paid instant surcharge, transfer tax, loan, overdraft, game balance link or payroll is enabled by this batch. Fee billing remains explicitly planned.

The UI retains the same request on an uncertain response and does not automatically resend. Statements show a wide reference, named counterparties with expandable account numbers, signed direction colours, queued/posted/rejected state, posted balance where applicable and 25-row pagination. Queries cannot select another actor's account. Only the bottom collapsed workspace control reloads the view.

Validation before CI: 37 focused bank/cutover/navigation checks passed; isolated real MySQL checks passed five concurrent reservations, two simultaneous posting workers with exactly five posts, balanced ledger legs, instant quota enforcement, recipient lookup and ten statement records. All temporary QA tables were removed; no real customer funds were used. Worker build and complete-source CI remain required before release. Bank administrative views are the following batch; deferred credit/payroll/tax work stays separate.

Owner timing correction: standard payments wait for the next fixed four-hour cutoff and the worker drains eligible instructions in chunks of 25; newer orders wait for the following window. Restart recovery uses the last cutoff and cannot immediately post newly submitted standard orders. Instant still posts within its request transaction. Calendar calculations use Europe/Brussels including daylight-saving changes.

## Bank administration and interface follow-up
Operations Dashboard, Business Accounts and Audit Log now read real independent-bank records through separately permissioned administrative API routes. Views provide current counts, client/type search, pagination, account inspection and account-specific transactions. Corporate views include only actual clan/company entities. No fake companies or admin personal-scope override is introduced. Payment Control permits only an explicit bank manager to cancel a queued standard instruction, with a reason and confirmation, atomically releasing its hold. It cannot reverse posted money or force early settlement. Administrative reads recheck the current session and bank authority before returning private data.

Owner UI requests: My Details / My Accounts / My Products / Transfers / Transactions / Beneficiaries; loan/admin labels use ordinary banking names. Transfer History is merged into Transactions, and old bookmarks route there. Clicking a personal account card opens its filtered transactions; the details/options controls remain independently usable. The transfer screen uses modern account panels, Standard/Instant product choices, a live summary and bank branding. Balance Guard is a separate commercial option box with one checkbox, default off for new settings, and Save account; the redundant consent checkbox is removed. Existing explicit price/terms acceptance and official-account exclusion remain enforced by the API.

Java is a future payment-instruction client only. The prepared game contract includes mode and idempotent requestId, uses the same four-hour standard calendar and immediate instant posting, and must not duplicate banking balances, rights or settlement logic. No game endpoint/plugin is enabled here.

## Required final bank deployment gate — temporary test funds
Owner explicitly authorised 10,000 DM on each of the four displayed managed accounts, total 40,000 DM, for testing. This was posted once as balanced temporary system-funding ledger entries, with a durable duplicate guard and private pre-operation backup. No game balances or other customer accounts were credited. The Owner requires testsaldi to return to zero at the FINAL bank deployment. This is a final-release gate, NOT an automatic reset on each CI/deployment. Preserve clients, account numbers and history; take a new private backup and reconcile/cancel pending reservations before any final zeroing. Do not run that final reset during intermediate batches, and do not reissue the test grant.

Validation for the administration/interface batch: 47 focused bank/admin/cutover/navigation/design checks passed, including separate personal/admin scope, read-only denial, atomic cancellation, authority revocation, system-funding ledger visibility and final-session recheck. The menu design-audit count decreases by one because the duplicate transfer-history menu was removed.

Owner redundancy correction: My Banking Information/My Details and Overview were functionally identical, so the duplicate menu entry is removed and its bookmark maps to My Accounts. My Accounts focuses on balances, account details and transaction links. My Products focuses on package selection/change, prices and per-account service options rather than repeating the balance-card view.

Permanent Owner UX rule: a complex bank engine must retain a simple, user-friendly GUI. Use clear ordinary banking labels, one destination for each function, sensible defaults and contextual actions. Keep account/client/technical details expandable; show advanced controls only to their authorised audience. Preserve clear price and payment-result information; do not expose implementation complexity as navigation or user tasks.

## Remaining work — consolidated alpha pull
Owner changed the workflow: retain one active workbranch and one open pull per alpha milestone, not one feature pull per small batch. This continuation contains the remaining Imperial Postbank foundation work; update this pull with further commits until ready. Already deployed work remains documented above.

In progress: saved beneficiaries (private per actor; validated references, no payment authority), 30-day bounded/searchable transaction view, and free monthly PDF account statements for all packages. Statement PDFs must carry the bank logo, account/period, opening/closing balances, transaction details and proper page layout. Preserve the full ledger; the 30-day limit applies to interactive searches, not data retention. Account/period indexes and private closed-month caching must avoid scanning every account or all history for each user request.

This pull is not ready to merge until the UI, query bounds/indexing, statement generation/visual verification and permission/idempotency tests are complete. No new loan, payroll, tax, interest, CEO/auction, game integration or mobile code belongs here. The future mobile app has its separate Alpha 1.2.0.0 planning pull. No final balance reset on intermediate work.

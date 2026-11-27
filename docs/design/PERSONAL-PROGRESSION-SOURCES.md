# Personal progression: authoritative sources

Ticket 404 source audit, 21 November 2026. Definitions and numerical rewards remain in the existing progression catalogue/configuration. This document describes implemented readers separately from future producers; it does not enable unavailable objectives.

| Branch / metrics | Authoritative evidence currently read | Remaining boundary |
| --- | --- | --- |
| Onboarding: `onboarding`, `faction`, `profile` | Current linked account; completed first-login state; faction choice bound to the current Minecraft UUID; non-empty display name and profile biography of at least ten characters | Browser assertions are not accepted |
| Onboarding: `guild-travel`, `citizen-introduction` | Typed Personal QSM reader; committed domain producer still required | Requires the existing travel/introduction domain to publish a verified event; visiting a page is not travel |
| Economy: `bank-transfer` | Posted Postbank standard/instant order from a personal account to a different account/client since season start | Reservations and own-client transfers do not count |
| Economy / careers: `earned-minor`, `wage-received` | Posted payroll orders into the player's personal bank entity since season start | The current earned-income reader covers payroll only; other verified income sources remain to be connected |
| Economy: `bank-deposit`, `shop-purchase` | Typed Personal QSM reader; committed domain producer still required | Account balances, an open checkout or an unverified purchase are not substituted for a deposit or settled purchase |
| Spice: `spice-harvest` | Typed Personal QSM harvest reader; Minecraft producer remains outside this release | A future game event must prove harvested quantity; owning or buying spice is insufficient |
| Survival: `arrakduin-visit`, `arrakduin-active-minutes`, `sietch-discovery`, `oasis-discovery`, `accessible-planets`, `advanced-survival` | Typed Personal QSM reader; Minecraft producer remains outside this release | No elapsed browser time, example discoveries or guessed world visits |
| Careers: `jobs-completed`, `employment` | Typed Personal QSM reader; job/employment producer still required | A political vacancy/application is not silently treated as a completed gameplay job |
| Community: `forum-registration`, `forum-contributions` | Central-to-MyBB account mapping and visible native posts in visible threads since season start; at least forty trimmed characters; first qualifying post per thread/day; duplicate normalized message text excluded | The existing reader reports unavailable when native evidence is inaccessible |
| Community: `recognition` | Typed Personal QSM reader; eligible-award producer still required | A displayed badge alone does not establish an eligible quest award |
| Civic: `political-interface` | Authenticated server-side political workspace visit recorded through the progression service | The browser cannot submit a counter |
| Civic: `civic-activity`, `civic-ballot-equivalent`, `civic-additional` | Allocated positive political ballots linked through the verified voter register since season start | Additional count excludes the first ballot; unrelated civic equivalents are not fabricated |
| Civic: `public-event-equivalent` | Typed Personal QSM reader; participation producer still required | Opening an event page is not event attendance |
| Equipment: `faction-kit`, `starter-kit-repair` | Original current-player/UUID/season Q0 delivery and repair QSM, including actual 50% durability snapshot, four parts and real surrender proof | Existing QST delivery outbox and native kit acknowledgement; no browser ownership assertion or fabricated physical surrender |
| Equipment: `equipment-use`, `mark-upgrade`, `rarity-enhancement`, `equipment-mark` | Typed Personal QSM reader; committed equipment producer still required | Generic activity cannot replace the dedicated Q0 physical proof |
| Kit trade: `kit-design`, `kit-publication` | Active personal-sale blueprint with a meaningful name; active published positive-price listing bound to the blueprint's current version | A stale blueprint/listing does not qualify |
| Kit trade: `eligible-kit-sales` | Typed Personal QSM reader; settled-sale producer still required | Catalogue sales labels or unsettled checkouts are not credited |
| Optional acquisitions: `acquired-company`, paid `acquired-clan` | Posted deed-purchase job and balanced bank debit/credit, consumed seller XFR, applied dossier and matching buyer/parent/price/payment bindings | Listing publication, reservation, self-founding and a bare parent relation do not count |
| Optional acquisitions: conquered `acquired-clan` | Consumed rebellion QST; recorded and unrevoked defender-victory QSM; completed office decision receipt; matching office tenure and immutable `entity-parent-changed` audit | Declaration or capture alone does not count. A lost rebel clan is credited only after the holder executes the existing claim decision. Other conquest producers are not implicitly trusted |

The collector reports availability per source. An unavailable reader supplies no fabricated progress. Execution channel/artwork comes from the definition's execution requirements, independently of whether its reader is connected.

## Acquisition linkage

`deed-acquisition-proof.mjs` verifies existing instruments and receipts; `progression-runtime.mjs` passes that proof into `createQuestProgression.recordAcquisition`. The existing acquisition ledger deduplicates account/kind/entity. Optional company thresholds remain 1/3/5 and clan thresholds 1/5/10. Optional double XP and exclusion from mandatory completion remain unchanged.

Historical conquest evidence is independent of the current parent relation or the claimant still holding the office today. The receipt must prove that actor held the matching office when the acquisition completed. This preserves earned history without granting current organisation authority. Revoked evidence or changed bindings reject new recording. No additional office, clan, bank or game mutation is performed by this reader.

Proof reads reuse the central transaction connection held by the acquisition operation. No second central pool connection is requested while that operation is holding its locks.

## Completion and remaining scope

The existing level-cap completion operation settles mandatory rewards once through quest claims without inventing underlying facts; optional quests remain separate. Carry-over and Gazette milestone services remain separate existing consumers. The acquisition correction is not completion evidence for missing game/equipment/reward adapters, Council decisions, repeatable POL quests or the gated reset. No production captures or fake payments are used as tests.

## Shared typed activity keys

`quest-activity-events.mjs` is shared with Reputation through fixed server-side namespaces, with separate existing season registries, evidence tables and key scopes. The private Personal endpoint is `POST /internal/progression/personal/event`, protected by the existing game-link service authorization. Exact bounded fields: eventId, accountId, minecraftUuid, seasonId, metric, quantity, occurredAt, reference. Original committed domain receipts only; no browser assertion, free-form namespace, arbitrary metric, alternate recipient or reward override. Personal evidence needs no NPC identity; Reputation retains its current SID validation.

Each domain producer must commit the actual travel/deposit/sale/harvest/job/award/attendance/equipment event before publishing its original unique reference. This release supplies the verified consumer and transport, not a Minecraft producer or a claim that currently absent external events already exist. A zero-event response explicitly lists pending metrics. Existing profile, forum, bank payroll/transfers, elections, acquisitions, atelier and Q0 readers remain authoritative and cannot be overridden through this endpoint.

Collection reuses the existing observer, facts and QST claim engine. Under the claim transaction, current UUID, season, immutable payload and unrevoked original key are revalidated. A previously cached counter cannot authorize a new reward from revoked, altered or relinked evidence. Namespace isolation prevents Reputation evidence from granting Personal progress. Existing mandatory XP-threshold settlement is still permitted without creating domain facts; optional acquisitions and verified-only Q0 repair retain their requirements. No new quest engine, scheduler or game script is introduced.

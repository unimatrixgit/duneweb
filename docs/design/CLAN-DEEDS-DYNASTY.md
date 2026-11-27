# Clan deed, dynasty and public page

17 November 2026. Ordinary membership ranks stay Owner, Officer and Member.
Dynastic appointments are a separate record attached to the ownership deed.

The Ruler follows the clan's registered owner. A Keyed/Royal mother's Heir may
come from its own clan or any active daughter/sister clan in the same rooted
hierarchy. Consort is honorary, carries no extra management authority, and may
come from another independent clan for future political alliances. A person
cannot simultaneously occupy both Heir and Consort on the same deed.

Appointment eligibility is checked again during the audited, versioned write.
Appointments bind to the current membership timestamp, so leaving/rejoining
does not revive an old grant. Charter loss removes Heir authority. The Ruler
alone appoints or clears these roles; an Heir cannot silently appoint themselves
or change the succession list. Protected franchise institutions retain their
existing identity and roster restrictions.

Clan management, claims, existing bank authority projection, emblems, mailbox
access and system-board projection consult the same deed authority. Consort
never appears in the operator projection. Membership rows, personal voting,
bank ownership and balances are not rewritten by an appointment. The parent
link on the deed is reserved for the later authorised ownership-transfer flow;
this release does not invent or create conquest relationships.

The public page is `/clans/<TAG>` on www.dunerealms.com, backed by a public-only
projection. It shows the crest, introduction, membership cards, a Ruler/Consort/
Heir tree and the registered deed. Private application details, account IDs,
mail, funds, codes and claim coordinates are excluded. Vacancies are explicit.
Settings remain in Clan CP and use the same records as the public page.

## Date convention

Deeds display `Est. DD.MM.10,191 A.G.` for dates in civil year 2026, advancing
the display year with civil years and using Brussels dates. This owner-approved
DuneRealms convention adopts the After Guild era; it is not presented as a
canonical conversion of Earth dates. Stored timestamps, bank windows and
election schedules remain unchanged.

Reference: https://dune.fandom.com/wiki/Universal_Standard_Calendar

## Future intrigue and political deeds

A subordinate clan leader appointed Heir may eventually inherit the mother
clan after a successful ruler-assassination mission, alongside rebellion and
buy-out routes. Do not automatically remove this conflicting appointment.
An ordinary PvP death is not an inheritance trigger. Mission success,
counterplay, permanence and succession validation still need agreed rules.

Consort may later influence a preferred Heir through a mission. That is a
future political/alliance mechanic, not an extra permission in this release.

Political offices use a separate **Writ of Office**, with a **Ledger of Service**
history sourced from existing `political_office_terms`. The three-term sash
must reuse `political_election_honours` and the existing consecutive-term rule;
never count merely displaying, generating or reissuing a writ as a new term.

## Shared progression and household specialist

Clan progression is kit progression: basic, original/keyed, royal are read from the clan charter, never from decorative titles or political office. The future clan kit generator must call clanKitAuthority on every request. The current global/staff kit generator is not opened to clan specialists.

The owner appoints an arms specialist through the versioned, audited deed appointment flow. The public portrait sits outside the family connectors. The current membership binding invalidates the appointment on departure/rejoin. This appointment grants clan kit-generation eligibility only, not succession, banking or clan-management rights.

Tradition names: Atreides Master-at-Arms; Harkonnen Arms Overseer; Corrino Master of the Guard; Ordos Arsenal Director; Fremen Warleader; Spacing Guild Security Master; Bene Gesserit Weapons Master. Guildmaster-Designate and Mother Superior-Designate replace Mentat as heir titles.

The political deed is the office instrument and determines current office/title. The office register is the historical record. readPoliticalIdentity exposes these as separate projections: active verified offices and register-backed recognitions. A historical honour cannot establish a current Emperor. Ter Electus reuses the existing same-office consecutive-three-term honour; it does not create a second counter or grant powers.

## Imperial Envoy

Kynes-inspired clan representative. Appointed by the Ruler through the same versioned deed flow as the other specialist; public portrait is outside family connectors. clanElectionAuthority delegates organisation election management only. It cannot grant ownership, kit access, bank access or another person's personal vote. The ordinary personal ballot APIs remain authenticated-voter-only. The future organisation election control flow must consume this capability rather than impersonating the owner.

Arms specialist also receives clan warfare management through clanWarAuthority. War and kit scopes do not confer deed ownership, bank mandates or political powers. Actual war actions must enforce this scope alongside campaign eligibility and clan charter rules; a capability alone cannot start an ineligible conquest.

## Basic clan membership

Basic clan limit: five actual members including the Ruler. Intended household positions: Ruler, Heir (key-unlocked), arms specialist, Imperial Envoy, plus an ordinary member. Positions are appointments, not duplicate memberships. An outside Consort counts toward their own home clan's five members and never toward the clan where they are appointed Consort. Existing over-limit test clans are not pruned; further acceptance is blocked. The acceptance transaction checks capacity after the clan version lock so concurrent admissions cannot exceed five.

## Fictional Consort default portrait

User CP radio group: Gender Consort default — Male / Female / Neutral. An explicit fictional illustration preference, not real gender or sexual orientation. Saved per website account in site_character_preferences and read for the Ruler's public clan page. Neutral is default. An actual Consort appointment always takes precedence and remains a member of the original clan. Empty Basic roles use example characters; absent Consort cards at higher tiers also use an illustration. Examples never write membership, appointments or authority.

Final preset: Owner Male, Consort Female, Heir Male. Three independent User CP radio groups. Owner default controls the fictional title form and Owner example; Consort and Heir defaults control unappointed example portraits. Actual appointed characters keep their own identity and profile title form. VEYR is the public Basic-clan test case; no memberships or appointments are created for examples.

# Realm CP 1.0.1.1

Official product name: **J.A.R.V.I.S. — Java Archive Reader Visual Interface System**. Shared UI wording is exported by `website/control-panel/public/jarvis-brand.mjs`.

The Company and Politics CPs now use the existing clan dashboard and settings
presentation, through one shared organisation shell. Company records come only
from the authorised company register. Protected political House membership is a
read projection of unambiguous current office deeds; ordinary faction citizens
are not automatically members and personal clan membership is unchanged.
Membership is checked again on each request and expires with the office deed.

The old authored CPs remain accessible at `/company-cp-reference` and
`/politics-cp-reference`, with preserved browser entrypoints and their original
navigation/style dependencies. They are reference implementations for the next
design sessions. Their underlying API permission gates remain in effect.

The shared illustrated banner exposes three official-style switches only on the
Clan, Company and Politics surfaces. Forums and other pages have no CP switcher.
Realm Nexus links all three from the simplified shared main header. Main-header
and workspace highlights still use the existing menu manager and permission rules.

Claim presentation reads the existing tariff catalogue: clan, company, protected.
The company/protected adapters show their own tariff references and do not load
another clan's live claims. Unconnected mutations and records stay explicitly
unavailable. No company or political claim balance/land ownership is fabricated.

J.A.R.V.I.S. keeps existing CLAN and COM founding rights, with separate POL decision
keys. New POL-CLAN keys are scoped to a live, unambiguous office deed and its exact
expiry. CLAN-SUB / COM-SUB keys are parent-scoped, require a transactional authority
adapter and cannot consume independent founding rights. The clan issuer requires
a current Keyed/Royal mother deed; its private API checks game access and origin.
Actual subhouse creation, purchase, conquest and release still need their domain
handlers. The new key family does not itself transfer a deed or grant Royal rights.
Staff issuance/replacement is explicitly deferred until preparation for live launch.

Recruitment quotes reuse the actual clan charter and member count. Basic is free;
Keyed/Royal cost 10 DM plus 0.25 DM per occupied member per advertised place.
The owner counts. Publishing must snapshot and recheck the quote and reserve
payment. Clan recruitment now publishes one place per advertisement, reserves
paid fees from the organisation current account and settles to Tax at the existing
four-hour bank window. Applications use the existing clan membership transaction;
acceptance closes the advertisement and queues mailbox notices. Board/Discord
delivery remains disabled until destination adapters are connected; no promotion
credits are spent while disabled. Company recruitment uses its own deed and member register. Political Houses
remain office-deed-only; free recruitment cannot appoint officeholders.

Git/release version is 1.0.1.1. The user manages any saved header-version override.
No game services are restarted or updated by this web rollout. PR337 stays open.

Next: connect Board/Discord promotion delivery and remaining political decision adapters before cleanup. PR392 is held; its earlier shell must not overwrite the newer CP changes. Later kit/item update integrates
tools, weapons and banners into clan equipment using existing generator code,
MK I-XIV metadata and native rarity. No equipment-stat effects are enabled here.

Local governance and deed ownership are distinct for subordinated Houses. Their
local leadership retains access to Heir, Consort and specialist appointments;
local succession does not inherit the mother's deed or restore independent
political powers. The mother retains final deed authority. This remains a required
rule for the later relationship/transfer handlers, not a claimed completed feature.

## Completion of the visible copies

PR393 adds the missing Company/Politics upper tiles, shared searchable register renderer and direct public profile routes. Reuse `clan-directory-view.mjs` with its `kind` option; Company profiles are `/companies/<slug>` and protected political Houses are `/political-houses/<office-key>`. `public-organisations.mjs` projects active companies and verified current office terms. Missing company roster information remains unpublished; no fabricated population, charter or deed is inferred.

PR394 connects Company identity and Company/Politics MOTD through one `organisation-editor.mjs` and `organisation-settings-route.mjs`. The existing `organisation_motd` table remains authoritative. Company founders/CEOs manage company identity; current sole officeholders manage political MOTD while protected office identity remains fixed. Writes require origin/session/game access, locked current authority, revision checks and audit. The shared dashboard uses `loadMotd` for display only.

Official requested news can be seeded once from `scripts/news-announcements.json`, separately from development patchnote bundles; the existing news outboxes handle distribution. The summary explicitly identifies the unconnected J.A.R.V.I.S. posting work.

Register browsing follows the clan access convention: available to signed-in community users; individual company and political House profiles remain publicly readable. Anonymous register pages offer sign-in rather than returning organisation rows.

## J.A.R.V.I.S. organisation contexts

Company Exchange verifies the active company founder/CEO register, separately
from personal clan membership. It does not infer a charter, member count or quota
from legacy leadership records. Protected political Exchange verifies exactly one
current matching office deed, rejecting ambiguous, expired and unrelated terms.
Its membership remains office-deed driven; recruitment cannot appoint officeholders.
Both workspaces now load their scoped records and explain unavailable domain actions
without treating a legitimate workspace as a service failure. Company recruitment
now uses the verified company deed/member register and shared membership request builder.
Political candidacy links to the existing election service. The political context
remains read-only; Company recruitment now follows its own deed and the shared
payment/application flow. Shared clan recruitment remains live.

## Company deed and recruitment completion

See COMPANY-DEEDS-RECRUITMENT.md for the current domain contract. Companies can
register as Basic, apply their owner COM founding right, recruit through J.A.R.V.I.S.
and publish a real public roster/charter. The original Clan request/review code now
uses the same membership-recruitment.mjs transaction builder. Both domains share
jarvis-request-domains.mjs for private application attachments, listing closure
and mailbox decisions. Bank publication fees retain their existing Tax settlement.
